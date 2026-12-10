package com.mcremix.cupel;

import java.util.List;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

import com.mcremix.crucible.CrucibleBlockEntity;
import com.mcremix.fluids.MoltenMetal;
import com.mcremix.heat.HeatLevel;
import com.mcremix.registry.ModOldMetals;
import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.items.IItemHandler;

/**
 * What a cupel holds and does ({@link CupelBlock}). Molten lead comes in from above or the sides, a crucible's stream, a
 * spout or a pipe, {@link #CAPACITY} mB at a time. On anything Searing under it the lead turns to litharge and soaks
 * into the bone ash, {@link #LEAD_PER_NUGGET} mB every {@link #TICKS_PER_NUGGET} ticks (twice as fast at Blazing), and
 * every {@link #LEAD_PER_NUGGET} mB that soaks away leaves a silver nugget's worth in the bead, as the silver a galena's
 * lead carries is left behind by real cupellation. When the last of the lead goes, the bead flashes, as a real one
 * "brightens", and an empty hand or a funnel takes it. A cupel soaks up {@link #LIFE} mB in all, then it is spent and
 * takes no more.
 */
public class CupelBlockEntity extends SmartBlockEntity implements IHaveGoggleInformation {
	/** mB of molten lead it holds at once: four ingots' worth. */
	public static final int CAPACITY = 360;
	/** mB of lead it soaks up before it is spent: sixteen ingots' worth. */
	public static final int LIFE = 1440;
	/** mB of lead that leaves a silver nugget behind as it soaks away: an ingot's worth. */
	public static final int LEAD_PER_NUGGET = 90;
	/** Ticks a nugget's worth of lead takes to soak away at Searing; Blazing takes half as long. */
	public static final int TICKS_PER_NUGGET = 200;
	/** The block event that tells clients the bead flashed. */
	static final int FLASH = 1;
	/** How long after its flash the bead still glows, in ticks, off the heat. */
	static final int GLOW_TICKS = 60;

	/** mB of molten lead in it. */
	private int lead;
	/** mB of lead soaked into it over its life. */
	private int soaked;
	/** Lead soaked towards the next whole mB, in twentieths of a mB. */
	private int soaking;
	/** mB of lead soaked since the bead last grew, towards the next nugget. */
	private int towardNugget;
	/** Silver nuggets' worth in the bead. */
	private int bead;
	/** Whether it is hot enough to work, last it looked, for the goggles and the client. */
	private boolean hot;
	/** Whether the bead has flashed since lead last came in. */
	private boolean flashed;
	/** Game time the bead last flashed, on the client, for its glow. */
	private long flashedAt = Long.MIN_VALUE / 2;
	private boolean syncQueued;

	private final LazyOptional<IFluidHandler> inlet = LazyOptional.of(Inlet::new);
	private final LazyOptional<IItemHandler> beadOut = LazyOptional.of(BeadOut::new);

	public CupelBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	@Override
	public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
	}

	public int lead() {
		return lead;
	}

	public int soaked() {
		return soaked;
	}

	public int bead() {
		return bead;
	}

	public boolean hot() {
		return hot;
	}

	/** Whether it has soaked up all it can and takes no more lead. */
	public boolean spent() {
		return soaked >= LIFE;
	}

	/** Whether the bead is bare, the last of the lead gone, and can be taken. */
	public boolean beadReady() {
		return bead > 0 && lead == 0;
	}

	/** Whether the bead is glowing on the client: on the heat, or just off it after its flash. */
	public boolean beadGlowing() {
		return hot || level != null && level.getGameTime() - flashedAt < GLOW_TICKS;
	}

	/** The heat under it, as a crucible reads it ({@link CrucibleBlockEntity#heatUnder}). */
	public HeatLevel heat() {
		return level == null ? HeatLevel.COLD : CrucibleBlockEntity.heatUnder(level, worldPosition);
	}

	/** How much more lead it has room for: what it holds at once, and what it can still soak up. */
	public int room() {
		return Math.max(0, Math.min(CAPACITY - lead, LIFE - soaked - lead));
	}

	/** Pours lead in; returns how much it took. Nothing but lead. */
	public int fill(FluidStack stack, boolean simulate) {
		if (MoltenMetal.of(stack) != MoltenMetal.LEAD)
			return 0;
		int taken = Math.min(stack.getAmount(), room());
		if (taken > 0 && !simulate) {
			lead += taken;
			flashed = false;
			changed();
			sendData();
		}
		return taken;
	}

	/** Takes the bead out as silver nuggets; empty if it isn't ready. */
	public ItemStack takeBead() {
		if (!beadReady())
			return ItemStack.EMPTY;
		ItemStack out = new ItemStack(ModOldMetals.SILVER_NUGGET.get(), bead);
		bead = 0;
		changed();
		sendData();
		return out;
	}

	private void changed() {
		setChanged();
		syncQueued = true;
	}

	@Override
	public void tick() {
		super.tick();
		if (level == null)
			return;
		if (level.isClientSide) {
			if (hot && lead > 0)
				fume(level.random);
			return;
		}
		HeatLevel heat = heat();
		boolean nowHot = heat.isAtLeast(HeatLevel.SEARING);
		if (nowHot != hot) {
			hot = nowHot;
			changed();
		}
		if (hot && lead > 0)
			soak(heat == HeatLevel.BLAZING ? 2 : 1);
		if (syncQueued && level.getGameTime() % 10 == 0) {
			syncQueued = false;
			sendData();
		}
	}

	/** A tick's soaking at {@code speed}: lead into the bone ash as litharge, its silver into the bead. */
	private void soak(int speed) {
		soaking += speed * LEAD_PER_NUGGET;
		while (soaking >= TICKS_PER_NUGGET && lead > 0) {
			soaking -= TICKS_PER_NUGGET;
			lead--;
			soaked++;
			if (++towardNugget >= LEAD_PER_NUGGET) {
				towardNugget -= LEAD_PER_NUGGET;
				bead++;
			}
		}
		if (lead == 0) {
			soaking = 0;
			if (bead > 0 && !flashed)
				flash();
		}
		int soak = soaked == 0 ? 0 : spent() ? 3 : 1 + soaked * 2 / LIFE;
		BlockState state = getBlockState();
		if (state.hasProperty(CupelBlock.SOAK) && state.getValue(CupelBlock.SOAK) != soak)
			level.setBlock(worldPosition, state.setValue(CupelBlock.SOAK, soak), 3);
		changed();
	}

	/** The last of the lead gone: the bead flashes, a chime and a burst of light, and is bare to take. */
	private void flash() {
		flashed = true;
		level.playSound(null, worldPosition, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1.2f, 1.5f);
		level.blockEvent(worldPosition, getBlockState().getBlock(), FLASH, bead);
		sendData();
	}

	@Override
	public boolean triggerEvent(int id, int param) {
		if (id != FLASH)
			return super.triggerEvent(id, param);
		if (level != null && level.isClientSide) {
			flashedAt = level.getGameTime();
			RandomSource random = level.random;
			double x = worldPosition.getX() + .5, y = worldPosition.getY() + CupelBlock.HOLLOW[1] / 16 + .1,
				z = worldPosition.getZ() + .5;
			for (int i = 0; i < 16; i++)
				level.addParticle(ParticleTypes.END_ROD, x, y, z, (random.nextDouble() - .5) * .12,
					random.nextDouble() * .1, (random.nextDouble() - .5) * .12);
			level.addParticle(ParticleTypes.FLASH, x, y + .1, z, 0, 0, 0);
		}
		return true;
	}

	/** The litharge fume off lead soaking away: now and then a wisp. */
	private void fume(RandomSource random) {
		if (random.nextInt(6) != 0)
			return;
		float[] h = CupelBlock.HOLLOW;
		double x = worldPosition.getX() + (h[0] + random.nextFloat() * (h[3] - h[0])) / 16;
		double z = worldPosition.getZ() + (h[2] + random.nextFloat() * (h[5] - h[2])) / 16;
		double y = worldPosition.getY() + h[4] / 16;
		level.addParticle(ParticleTypes.WHITE_ASH, x, y, z, 0, .02, 0);
		if (random.nextInt(4) == 0)
			level.addParticle(ParticleTypes.SMOKE, x, y, z, 0, .03, 0);
	}

	// ------------------------------------------------------------------------------------------------ saving

	@Override
	protected void write(CompoundTag tag, boolean clientPacket) {
		super.write(tag, clientPacket);
		tag.putInt("Lead", lead);
		tag.putInt("Soaked", soaked);
		tag.putInt("Soaking", soaking);
		tag.putInt("TowardNugget", towardNugget);
		tag.putInt("Bead", bead);
		tag.putBoolean("Hot", hot);
		tag.putBoolean("Flashed", flashed);
	}

	@Override
	protected void read(CompoundTag tag, boolean clientPacket) {
		super.read(tag, clientPacket);
		lead = tag.getInt("Lead");
		soaked = tag.getInt("Soaked");
		soaking = tag.getInt("Soaking");
		towardNugget = tag.getInt("TowardNugget");
		bead = tag.getInt("Bead");
		hot = tag.getBoolean("Hot");
		flashed = tag.getBoolean("Flashed");
	}

	// ------------------------------------------------------------------------------------------------ capabilities

	@Nonnull
	@Override
	public <T> LazyOptional<T> getCapability(@Nonnull Capability<T> cap, @Nullable Direction side) {
		if (cap == ForgeCapabilities.FLUID_HANDLER && side != Direction.DOWN)
			return inlet.cast();
		if (cap == ForgeCapabilities.ITEM_HANDLER && side != Direction.DOWN)
			return beadOut.cast();
		return super.getCapability(cap, side);
	}

	@Override
	public void invalidate() {
		super.invalidate();
		inlet.invalidate();
		beadOut.invalidate();
	}

	/** Takes molten lead, as much as it has room for; nothing comes back out. */
	private class Inlet implements IFluidHandler {
		@Override
		public int getTanks() {
			return 1;
		}

		@Override
		public @Nonnull FluidStack getFluidInTank(int tank) {
			return lead == 0 ? FluidStack.EMPTY : MoltenMetal.LEAD.stack(lead);
		}

		@Override
		public int getTankCapacity(int tank) {
			return CAPACITY;
		}

		@Override
		public boolean isFluidValid(int tank, @Nonnull FluidStack stack) {
			return MoltenMetal.of(stack) == MoltenMetal.LEAD;
		}

		@Override
		public int fill(FluidStack resource, FluidAction action) {
			return CupelBlockEntity.this.fill(resource, action.simulate());
		}

		@Override
		public @Nonnull FluidStack drain(FluidStack resource, FluidAction action) {
			return FluidStack.EMPTY;
		}

		@Override
		public @Nonnull FluidStack drain(int maxDrain, FluidAction action) {
			return FluidStack.EMPTY;
		}
	}

	/** The bead, as silver nuggets, for a funnel to take once the lead is gone; nothing goes in. */
	private class BeadOut implements IItemHandler {
		@Override
		public int getSlots() {
			return 1;
		}

		@Override
		public @Nonnull ItemStack getStackInSlot(int slot) {
			return beadReady() ? new ItemStack(ModOldMetals.SILVER_NUGGET.get(), bead) : ItemStack.EMPTY;
		}

		@Override
		public @Nonnull ItemStack insertItem(int slot, @Nonnull ItemStack stack, boolean simulate) {
			return stack;
		}

		@Override
		public @Nonnull ItemStack extractItem(int slot, int amount, boolean simulate) {
			if (!beadReady() || amount <= 0)
				return ItemStack.EMPTY;
			int taken = Math.min(amount, Math.min(bead, 64));
			if (!simulate) {
				bead -= taken;
				changed();
			}
			return new ItemStack(ModOldMetals.SILVER_NUGGET.get(), taken);
		}

		@Override
		public int getSlotLimit(int slot) {
			return 64;
		}

		@Override
		public boolean isItemValid(int slot, @Nonnull ItemStack stack) {
			return false;
		}
	}

	// ------------------------------------------------------------------------------------------------ goggles

	private static Component line(Component text) {
		return Component.literal("    ").append(text);
	}

	@Override
	public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
		tooltip.add(line(getBlockState().getBlock().getName()));
		HeatLevel heat = heat();
		tooltip.add(line(Component.translatable("esoterra_core.goggles.heat").withStyle(ChatFormatting.GRAY)
			.append(heat.displayName())));
		if (!heat.isAtLeast(HeatLevel.SEARING) && !spent())
			tooltip.add(line(Component.translatable("esoterra_core.goggles.needs_heat", HeatLevel.SEARING.displayName())
				.withStyle(ChatFormatting.RED)));
		tooltip.add(line(Component.translatable("esoterra_core.goggles.cupel.lead", lead, CAPACITY)
			.withStyle(ChatFormatting.GRAY)));
		tooltip.add(line(Component.translatable("esoterra_core.goggles.cupel.soaked", soaked, LIFE)
			.withStyle(ChatFormatting.GRAY)));
		if (bead > 0)
			tooltip.add(line(Component.translatable(beadReady() ? "esoterra_core.goggles.cupel.bead"
				: "esoterra_core.goggles.cupel.bead_under", bead).withStyle(beadReady() ? ChatFormatting.GREEN
				: ChatFormatting.GRAY)));
		if (spent())
			tooltip.add(line(Component.translatable("esoterra_core.goggles.cupel.spent").withStyle(ChatFormatting.GOLD)));
		return true;
	}
}
