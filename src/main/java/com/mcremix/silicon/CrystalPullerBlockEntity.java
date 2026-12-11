package com.mcremix.silicon;

import java.util.List;
import java.util.Locale;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

import com.mcremix.heat.HeatLevel;
import com.mcremix.heat.HeatSources;
import com.mcremix.kiln.KilnBlock;
import com.mcremix.machines.KindSlots;
import com.mcremix.registry.ModSilicon;
import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.processing.recipe.ProcessingOutput;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.item.ItemHelper;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.templates.FluidTank;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;

/**
 * A Crystal Puller at work (0.116.0), the Czochralski process as real wafers are grown. Its charge, the items of a
 * {@link CrystalPullingRecipe} put in by hand, funnel or chute (two polysilicon, a dopant and a quartz crucible), goes
 * into the furnace as soon as the whole of it is there, and the furnace melts it over the heat under it. Then the pull
 * head's shaft draws the crystal up out of the melt as it turns, the boule growing under the seed rod: in a minute at
 * 16 RPM, longer slower, with argon flowing over the melt as it goes. Past the recipe's top speed the crystal loses its
 * single structure, and the puller melts it back into the crucible to start the pull again (the melt-back card's pick):
 * time lost, nothing else. With too little heat the melt freezes, a little at a time, and waits; without argon or with
 * the shaft still, the crystal waits where it is. The finished boule is lifted clear and waits in the pull chamber, to
 * be taken out by hand or funnel, and the crucible, cracked as it cools as fused quartz does, is spent. Germanium's
 * carbon crucible (0.125.0) mostly goes back in with the charge waiting, for the next pull.
 */
public class CrystalPullerBlockEntity extends SmartBlockEntity implements IHaveGoggleInformation {
	/** Ticks a charge takes to melt at its heat. */
	public static final int MELT_TICKS = 200;
	public static final int GAS_CAPACITY = 1000;
	/** Kinds of thing waiting to go in, a kind to a slot: polysilicon, a dopant, crucibles and a spare. */
	public static final int CHARGE_SLOTS = 4;
	private static final int SYNC_EVERY = 20;

	/** What it is doing, for its goggles and its look. */
	public enum Status {
		IDLE(ChatFormatting.GRAY), WANTS(ChatFormatting.GOLD), FULL(ChatFormatting.GOLD), TOO_COLD(ChatFormatting.RED),
		MELTING(ChatFormatting.YELLOW), NO_GAS(ChatFormatting.RED), STILL(ChatFormatting.GOLD),
		TOO_FAST(ChatFormatting.RED), PULLING(ChatFormatting.GREEN);

		final ChatFormatting color;

		Status(ChatFormatting color) {
			this.color = color;
		}

		static Status byId(int id) {
			Status[] values = values();
			return values[Mth.clamp(id, 0, values.length - 1)];
		}
	}

	private final ItemStackHandler charge = new ItemStackHandler(CHARGE_SLOTS) {
		@Override
		protected void onContentsChanged(int slot) {
			contentsChanged();
		}

		@Override
		public boolean isItemValid(int slot, @Nonnull ItemStack stack) {
			return CrystalPullingRecipe.takes(level, stack);
		}
	};
	private final ItemStackHandler made = new ItemStackHandler(1) {
		@Override
		protected void onContentsChanged(int slot) {
			contentsChanged();
		}
	};
	private final FluidTank gas = new FluidTank(GAS_CAPACITY, stack -> CrystalPullingRecipe.takesGas(level, stack)) {
		@Override
		protected void onContentsChanged() {
			contentsChanged();
		}
	};
	private final LazyOptional<IItemHandler> items = LazyOptional.of(Items::new);
	private final LazyOptional<IFluidHandler> pipes = LazyOptional.of(Pipes::new);

	/** The recipe whose charge is in the crucible, or null while it is empty. */
	@Nullable
	private ResourceLocation loaded;
	/** How far the charge has melted, 0 to 1. */
	private float melt;
	/** How far the crystal has been drawn, 0 to 1. */
	private float pull;
	/** Gas the pull has used but not yet drawn from the tank, as it draws whole mB. */
	private float gasOwed;
	private Status status = Status.IDLE;
	/** Whether the heat under it keeps its charge molten: the crucible glows. */
	private boolean hot;
	private boolean syncQueued;
	private int syncIn;
	/** On a client, last tick's pull and melt, to draw between ticks. */
	public float prevPull, prevMelt;

	public CrystalPullerBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	@Override
	public void addBehaviours(List<BlockEntityBehaviour> behaviours) {}

	private void contentsChanged() {
		syncQueued = true;
		setChanged();
	}

	@Override
	public void tick() {
		super.tick();
		if (level == null)
			return;
		if (level.isClientSide) {
			clientTick();
			return;
		}
		HeatLevel heat = heatUnder();
		float rpm = Math.abs(headSpeed());
		CrystalPullingRecipe recipe = CrystalPullingRecipe.byId(level, loaded);
		if (loaded != null && recipe == null)
			unload();
		if (recipe == null)
			recipe = load();
		Status now;
		boolean wasHot = hot;
		hot = recipe != null && heat.isAtLeast(recipe.heat());
		if (recipe == null)
			now = KindSlots.empty(charge) ? Status.IDLE
				: CrystalPullingRecipe.charged(level, charge).isPresent() ? Status.FULL : Status.WANTS;
		else if (!hot) {
			// the melt freezes a little at a time, and waits; the crystal drawn so far stays
			melt = Math.max(0, melt - 1f / MELT_TICKS);
			now = Status.TOO_COLD;
		} else if (melt < 1) {
			melt = Math.min(1, melt + 1f / MELT_TICKS);
			now = Status.MELTING;
		} else if (pull >= 1)
			now = finish(recipe) ? Status.IDLE : Status.FULL;
		else if (rpm == 0)
			now = Status.STILL;
		else if (rpm > recipe.maxSpeed()) {
			if (pull > 0)
				meltBack();
			now = Status.TOO_FAST;
		} else if (!gasReady(recipe, recipe.progressAt(rpm)))
			now = Status.NO_GAS;
		else {
			float step = recipe.progressAt(rpm);
			pull = Math.min(1, pull + step);
			gasOwed += recipe.gasAmount() * step;
			int whole = (int) gasOwed;
			if (whole > 0) {
				gas.drain(whole, IFluidHandler.FluidAction.EXECUTE);
				gasOwed -= whole;
			}
			now = Status.PULLING;
		}
		boolean lit = loaded != null && melt > 0 && hot;
		BlockState state = getBlockState();
		if (state.hasProperty(CrystalPullerBlock.LIT) && state.getValue(CrystalPullerBlock.LIT) != lit)
			level.setBlock(worldPosition, state.setValue(CrystalPullerBlock.LIT, lit), Block.UPDATE_ALL);
		if (now != status || wasHot != hot) {
			status = now;
			sync();
		} else if ((syncQueued || status == Status.PULLING || status == Status.MELTING) && --syncIn <= 0)
			sync();
	}

	private void sync() {
		syncQueued = false;
		syncIn = SYNC_EVERY;
		setChanged();
		sendData();
	}

	/** On a client, the melt and the crystal go on between the server's word, as the server's do. */
	private void clientTick() {
		prevPull = pull;
		prevMelt = melt;
		CrystalPullingRecipe recipe = CrystalPullingRecipe.byId(level, loaded);
		if (recipe == null)
			return;
		if (status == Status.MELTING)
			melt = Math.min(1, melt + 1f / MELT_TICKS);
		else if (status == Status.TOO_COLD)
			melt = Math.max(0, melt - 1f / MELT_TICKS);
		else if (status == Status.PULLING) {
			float rpm = Math.abs(headSpeed());
			if (rpm <= recipe.maxSpeed())
				pull = Math.min(1, pull + recipe.progressAt(rpm));
		}
	}

	/** Puts a whole charge into the crucible, if one is waiting and its boule will have room when done. */
	@Nullable
	private CrystalPullingRecipe load() {
		CrystalPullingRecipe recipe = CrystalPullingRecipe.charged(level, charge).orElse(null);
		if (recipe == null || !made.insertItem(0, recipe.boule(), true).isEmpty())
			return null;
		KindSlots.takeFrom(recipe.getIngredients(), charge, false);
		loaded = recipe.getId();
		melt = pull = gasOwed = 0;
		level.playSound(null, worldPosition, SoundEvents.GLASS_PLACE, SoundSource.BLOCKS, .6f, .8f);
		sync();
		return recipe;
	}

	private void unload() {
		loaded = null;
		melt = pull = gasOwed = 0;
		sync();
	}

	/**
	 * The boule lifted clear and set aside; a quartz crucible spent, cracking as it cools, and a carbon one mostly put
	 * back for the next charge ({@link CrystalPullingRecipe#kept()}). False if there is no room for the boule yet.
	 */
	private boolean finish(CrystalPullingRecipe recipe) {
		ItemStack boule = recipe.boule();
		if (!made.insertItem(0, boule, true).isEmpty())
			return false;
		made.insertItem(0, boule, false);
		level.playSound(null, worldPosition.above(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1f, 1.2f);
		boolean kept = keep(recipe);
		if (!recipe.inCarbon())
			level.playSound(null, worldPosition, SoundEvents.GLASS_BREAK, SoundSource.BLOCKS, .3f, 1.6f);
		else if (!kept)
			// worn through at last: it crumbles
			level.playSound(null, worldPosition, SoundEvents.DEEPSLATE_BREAK, SoundSource.BLOCKS, .5f, 1.3f);
		unload();
		return true;
	}

	/**
	 * Puts what the pull gives back in with the charge waiting, as if fed in: a carbon crucible ready for the next
	 * charge. What has no room there is set down in front of the viewport. Whether anything came back.
	 */
	private boolean keep(CrystalPullingRecipe recipe) {
		boolean any = false;
		for (ProcessingOutput output : recipe.kept()) {
			ItemStack back = output.rollOutput();
			if (back.isEmpty())
				continue;
			any = true;
			ItemStack left = KindSlots.insert(charge, back, false);
			if (!left.isEmpty()) {
				Direction front = getBlockState().getValue(CrystalPullerBlock.FACING);
				Vec3 at = Vec3.atCenterOf(worldPosition).add(front.getStepX() * .7, -.2, front.getStepZ() * .7);
				ItemEntity drop = new ItemEntity(level, at.x, at.y, at.z, left);
				drop.setDeltaMovement(front.getStepX() * .1, .1, front.getStepZ() * .1);
				level.addFreshEntity(drop);
			}
		}
		return any;
	}

	/** Turned too fast, the crystal loses its structure: the puller lowers it back into the melt and starts again. */
	private void meltBack() {
		pull = 0;
		gasOwed = 0;
		level.playSound(null, worldPosition, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, .5f, 1.4f);
		if (level instanceof ServerLevel server) {
			Direction front = getBlockState().getValue(CrystalPullerBlock.FACING);
			double x = worldPosition.getX() + .5 + front.getStepX() * .52;
			double z = worldPosition.getZ() + .5 + front.getStepZ() * .52;
			server.sendParticles(ParticleTypes.SMOKE, x, worldPosition.getY() + .55, z, 6, .1, .1, .1, .01);
			server.sendParticles(ParticleTypes.LAVA, x, worldPosition.getY() + .5, z, 2, .05, .05, .05, 0);
		}
		sync();
	}

	/** Whether the gas a step of {@code step} takes, with what the steps before still owe, is all there. */
	private boolean gasReady(CrystalPullingRecipe recipe, float step) {
		if (recipe.gas() == null)
			return true;
		int needed = Math.max(1, (int) (gasOwed + recipe.gasAmount() * step));
		return recipe.gas().test(gas.getFluid()) && gas.getFluidAmount() >= needed;
	}

	/** How hot the block under it is: a Furnace by its chamber, else whatever heats a basin. */
	public HeatLevel heatUnder() {
		if (level == null)
			return HeatLevel.COLD;
		BlockPos below = worldPosition.below();
		BlockState state = level.getBlockState(below);
		if (state.getBlock() instanceof KilnBlock)
			return HeatLevel.max(HeatSources.heatAt(level, below), HeatLevel.byId(state.getValue(KilnBlock.HEAT)));
		return HeatSources.heatAt(level, below);
	}

	/** Its pull head's speed, in RPM, signed; nothing without one. */
	public float headSpeed() {
		return level != null && level.getBlockEntity(worldPosition.above()) instanceof KineticBlockEntity head
			? head.getSpeed() : 0;
	}

	// ---------------------------------------------------------------------------------------------- what it shows

	public Status status() {
		return status;
	}

	/** The recipe whose charge is in the crucible, or null. */
	@Nullable
	public CrystalPullingRecipe loadedRecipe() {
		return CrystalPullingRecipe.byId(level, loaded);
	}

	public boolean hot() {
		return hot;
	}

	public float melt(float partialTicks) {
		return Mth.lerp(partialTicks, prevMelt, melt);
	}

	public float pull(float partialTicks) {
		return pull < prevPull ? pull : Mth.lerp(partialTicks, prevPull, pull);
	}

	/** The boule finished and waiting in the pull chamber. */
	public ItemStack made() {
		return made.getStackInSlot(0);
	}

	public FluidStack gas() {
		return gas.getFluid();
	}

	public IItemHandler charge() {
		return charge;
	}

	// ---------------------------------------------------------------------------------------------- hands, funnels, pipes

	/** Puts what a charge takes in to wait, a kind to a slot, as much as fits; returns what is left. */
	public ItemStack addCharge(ItemStack stack, boolean simulate) {
		if (stack.isEmpty() || !CrystalPullingRecipe.takes(level, stack))
			return stack;
		return KindSlots.insert(charge, stack, simulate);
	}

	/** A hand takes out a finished boule, or failing that the last kind of thing put in to wait. */
	public ItemStack takeByHand() {
		if (!made.getStackInSlot(0).isEmpty())
			return made.extractItem(0, 64, false);
		return KindSlots.takeLast(charge);
	}

	/** What pipes and funnels at its sides reach: what waits to go in and its boules, and its gas. */
	public <T> LazyOptional<T> reach(Capability<T> cap) {
		if (cap == ForgeCapabilities.ITEM_HANDLER)
			return items.cast();
		if (cap == ForgeCapabilities.FLUID_HANDLER)
			return pipes.cast();
		return LazyOptional.empty();
	}

	@Nonnull
	@Override
	public <T> LazyOptional<T> getCapability(@Nonnull Capability<T> cap, @Nullable Direction side) {
		if (side != Direction.UP) {
			LazyOptional<T> through = reach(cap);
			if (through.isPresent())
				return through;
		}
		return super.getCapability(cap, side);
	}

	@Override
	public void invalidateCaps() {
		super.invalidateCaps();
		items.invalidate();
		pipes.invalidate();
	}

	/**
	 * Broken, it drops what waited to go in and its boules. A charge already melting is lost with its crucible; one
	 * that never began to melt is dropped, all but the crucible.
	 */
	@Override
	public void destroy() {
		super.destroy();
		if (level == null)
			return;
		ItemHelper.dropContents(level, worldPosition, charge);
		ItemHelper.dropContents(level, worldPosition, made);
		CrystalPullingRecipe recipe = loadedRecipe();
		if (recipe != null && melt == 0) {
			ItemStackHandler back = new ItemStackHandler(recipe.getIngredients().size());
			int slot = 0;
			for (Ingredient ingredient : recipe.getIngredients()) {
				ItemStack[] items = ingredient.getItems();
				if (items.length > 0 && !items[0].is(ModSilicon.QUARTZ_CRUCIBLE.get()))
					back.setStackInSlot(slot++, items[0].copyWithCount(1));
			}
			ItemHelper.dropContents(level, worldPosition, back);
		}
	}

	@Override
	protected AABB createRenderBoundingBox() {
		return new AABB(worldPosition, worldPosition.offset(1, 2, 1));
	}

	// ---------------------------------------------------------------------------------------------- saving

	@Override
	protected void write(CompoundTag tag, boolean clientPacket) {
		super.write(tag, clientPacket);
		tag.put("Charge", charge.serializeNBT());
		tag.put("Made", made.serializeNBT());
		tag.put("Gas", gas.writeToNBT(new CompoundTag()));
		if (loaded != null)
			tag.putString("Loaded", loaded.toString());
		tag.putFloat("Melt", melt);
		tag.putFloat("Pull", pull);
		tag.putFloat("GasOwed", gasOwed);
		tag.putByte("Status", (byte) status.ordinal());
		tag.putBoolean("Hot", hot);
	}

	@Override
	protected void read(CompoundTag tag, boolean clientPacket) {
		super.read(tag, clientPacket);
		charge.deserializeNBT(tag.getCompound("Charge"));
		made.deserializeNBT(tag.getCompound("Made"));
		gas.readFromNBT(tag.getCompound("Gas"));
		loaded = tag.contains("Loaded") ? ResourceLocation.tryParse(tag.getString("Loaded")) : null;
		melt = tag.getFloat("Melt");
		pull = tag.getFloat("Pull");
		gasOwed = tag.getFloat("GasOwed");
		status = Status.byId(tag.getByte("Status"));
		hot = tag.getBoolean("Hot");
		if (clientPacket && (loaded == null || pull < prevPull)) {
			prevPull = pull;
			prevMelt = melt;
		}
	}

	// ---------------------------------------------------------------------------------------------- goggles

	@Override
	public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
		addStatus(tooltip);
		return true;
	}

	/** Its goggle lines: what it is doing, how far along, its gas, what waits to go in and its boules. */
	public void addStatus(List<Component> tooltip) {
		tooltip.add(line(getBlockState().getBlock().getName()));
		CrystalPullingRecipe recipe = loadedRecipe();
		String key = "esoterra_core.goggles.crystal_puller." + status.name().toLowerCase(Locale.ROOT);
		MutableComponent doing = switch (status) {
			case WANTS -> {
				CrystalPullingRecipe nearest = CrystalPullingRecipe.nearest(level, charge);
				yield Component.translatable(key, nearest == null ? Component.empty()
					: KindSlots.missing(nearest.getIngredients(), charge));
			}
			case TOO_COLD -> Component.translatable(key,
				(recipe == null ? HeatLevel.BLAZING : recipe.heat()).displayName());
			case TOO_FAST, PULLING, STILL -> Component.translatable(key, recipe == null ? 16 : recipe.maxSpeed());
			case NO_GAS -> Component.translatable(key, recipe == null || recipe.gas() == null
				|| recipe.gas().getMatchingFluidStacks().isEmpty() ? Component.empty()
				: recipe.gas().getMatchingFluidStacks().get(0).getDisplayName());
			default -> Component.translatable(key);
		};
		tooltip.add(line(doing.withStyle(status.color)));
		if (recipe != null) {
			Component boule = recipe.boule().getHoverName();
			tooltip.add(line((melt < 1
				? Component.translatable("esoterra_core.goggles.crystal_puller.melted", boule, Math.round(melt * 100))
				: Component.translatable("esoterra_core.goggles.crystal_puller.drawn", boule, Math.round(pull * 100)))
				.withStyle(ChatFormatting.GRAY)));
		}
		if (!gas.isEmpty())
			tooltip.add(line(Component.translatable("esoterra_core.goggles.crystal_puller.gas",
				gas.getFluid().getDisplayName(), gas.getFluidAmount()).withStyle(ChatFormatting.GRAY)));
		for (int slot = 0; slot < CHARGE_SLOTS; slot++) {
			ItemStack held = charge.getStackInSlot(slot);
			if (!held.isEmpty())
				tooltip.add(line(Component.translatable("esoterra_core.goggles.crystal_puller.charge", held.getCount(),
					held.getHoverName()).withStyle(ChatFormatting.GRAY)));
		}
		ItemStack done = made.getStackInSlot(0);
		if (!done.isEmpty())
			tooltip.add(line(Component.translatable("esoterra_core.goggles.crystal_puller.made", done.getCount(),
				done.getHoverName()).withStyle(ChatFormatting.AQUA)));
	}

	private static Component line(Component text) {
		return Component.literal("    ").append(text);
	}

	/** Funnels and chutes: what a charge takes goes in, a kind to a slot; boules come out. */
	private class Items implements IItemHandler {
		@Override
		public int getSlots() {
			return CHARGE_SLOTS + 1;
		}

		@Nonnull
		@Override
		public ItemStack getStackInSlot(int slot) {
			return slot < CHARGE_SLOTS ? charge.getStackInSlot(slot) : made.getStackInSlot(0);
		}

		@Nonnull
		@Override
		public ItemStack insertItem(int slot, @Nonnull ItemStack stack, boolean simulate) {
			if (slot >= CHARGE_SLOTS)
				return stack;
			return addCharge(stack, simulate);
		}

		@Nonnull
		@Override
		public ItemStack extractItem(int slot, int amount, boolean simulate) {
			return slot < CHARGE_SLOTS ? ItemStack.EMPTY : made.extractItem(0, amount, simulate);
		}

		@Override
		public int getSlotLimit(int slot) {
			return 64;
		}

		@Override
		public boolean isItemValid(int slot, @Nonnull ItemStack stack) {
			return slot < CHARGE_SLOTS && CrystalPullingRecipe.takes(level, stack);
		}
	}

	/** Pipes fill its gas, argon, and take nothing back out. */
	private class Pipes implements IFluidHandler {
		@Override
		public int getTanks() {
			return 1;
		}

		@Nonnull
		@Override
		public FluidStack getFluidInTank(int tank) {
			return gas.getFluid();
		}

		@Override
		public int getTankCapacity(int tank) {
			return gas.getCapacity();
		}

		@Override
		public boolean isFluidValid(int tank, @Nonnull FluidStack stack) {
			return gas.isFluidValid(stack);
		}

		@Override
		public int fill(FluidStack resource, FluidAction action) {
			return gas.fill(resource, action);
		}

		@Nonnull
		@Override
		public FluidStack drain(FluidStack resource, FluidAction action) {
			return FluidStack.EMPTY;
		}

		@Nonnull
		@Override
		public FluidStack drain(int maxDrain, FluidAction action) {
			return FluidStack.EMPTY;
		}
	}
}
