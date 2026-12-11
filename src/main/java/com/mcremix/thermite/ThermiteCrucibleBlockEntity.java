package com.mcremix.thermite;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

import com.mcremix.registry.ModRefinery;
import com.mcremix.thermite.ThermiteCrucibleBlock.Fill;
import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraftforge.items.ItemStackHandler;

/**
 * What goes on in a {@link ThermiteCrucibleBlock Thermite Crucible} (0.124.0): its charges, the ribbon stuck in them,
 * and the burn.
 * <ul>
 * <li><b>Charging</b>: up to {@link ThermiteCrucibleBlock#HOLDS} charges of one thermite (anything a
 * {@link ThermiteRecipe} takes), by hand, hopper or funnel, and a magnesium ribbon for a fuse. An empty hand takes them
 * back, the ribbon first.</li>
 * <li><b>Lighting</b>: flint and steel or a fire charge on it lights the ribbon, a hand's or a deployer's; with no ribbon
 * the spark does nothing, as a spark does nothing to real thermite. The ribbon burns down with a white light in
 * {@link #FUSE_TICKS} ticks.</li>
 * <li><b>Burning</b>: the charges burn for their recipe's time, five seconds for vanadium thermite, throwing
 * {@link #SPARKS_PER_TICK} sparks a tick up to {@link #SPARKS_REACH} blocks; a spark landing beside anything that burns
 * sets it alight, as fire spreading does (and only while fire spreads, by the doFireTick rule), and anything standing
 * over the crucible or right beside it catches fire.</li>
 * <li><b>Cooling</b>: the melt glows {@link #GLOW_TICKS} ticks, too hot to take, then has set: a button of metal and a
 * crust of alumina for each charge, which an empty hand, a hopper or a funnel takes out.</li>
 * </ul>
 */
public class ThermiteCrucibleBlockEntity extends SmartBlockEntity implements IHaveGoggleInformation {
	/** Ticks a lit ribbon takes to burn down into the charges. */
	public static final int FUSE_TICKS = 20;
	/** Ticks the burnt charges glow before they can be taken out. */
	public static final int GLOW_TICKS = 60;
	/** How far its sparks fly, in blocks: out from it each way, and up. */
	public static final int SPARKS_REACH = 3;
	/** Sparks it throws a tick while it burns. */
	public static final int SPARKS_PER_TICK = 3;
	/** Ticks between its setting alight whatever stands over it or right beside it. */
	public static final int SCORCH_EVERY = 5;

	/** Where it has got to. */
	public enum Phase {
		EMPTY, CHARGED, LIGHTING, BURNING, GLOWING, COOLED
	}

	/** Its charges: one thermite, up to four of it, kept while they burn. */
	private ItemStack charge = ItemStack.EMPTY;
	/** Whether a ribbon stands in its unlit charges. */
	private boolean fused;
	/** Ticks left of the ribbon burning down, of the charges burning, and of the melt glowing. */
	private int fuse, burn, glow;
	/** What its charges left: buttons and alumina. */
	private final ItemStackHandler left = new ItemStackHandler(2) {
		@Override
		protected void onContentsChanged(int slot) {
			setChanged();
		}
	};
	private final LazyOptional<IItemHandler> hatch = LazyOptional.of(Hatch::new);
	private boolean syncQueued;

	public ThermiteCrucibleBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	@Override
	public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
	}

	// ------------------------------------------------------------------------------------------------ what it holds

	public Phase phase() {
		if (fuse > 0)
			return Phase.LIGHTING;
		if (burn > 0)
			return Phase.BURNING;
		if (glow > 0)
			return Phase.GLOWING;
		if (!leftEmpty())
			return Phase.COOLED;
		return charge.isEmpty() ? Phase.EMPTY : Phase.CHARGED;
	}

	public ItemStack charge() {
		return charge.copy();
	}

	public boolean fused() {
		return fused;
	}

	/** Ticks it has still to burn. */
	public int burning() {
		return burn;
	}

	/** What its charges left, waiting to be taken out. */
	public List<ItemStack> left() {
		List<ItemStack> out = new ArrayList<>();
		for (int slot = 0; slot < left.getSlots(); slot++)
			if (!left.getStackInSlot(slot).isEmpty())
				out.add(left.getStackInSlot(slot).copy());
		return out;
	}

	private boolean leftEmpty() {
		for (int slot = 0; slot < left.getSlots(); slot++)
			if (!left.getStackInSlot(slot).isEmpty())
				return false;
		return true;
	}

	/** Whether it would take {@code stack} as a charge: a thermite, the one already in it, with room, and not alight. */
	public boolean takesCharge(ItemStack stack) {
		Phase phase = phase();
		return (phase == Phase.EMPTY || phase == Phase.CHARGED) && ThermiteRecipe.of(level, stack).isPresent()
			&& (charge.isEmpty() || ItemStack.isSameItemSameTags(charge, stack))
			&& charge.getCount() < ThermiteCrucibleBlock.HOLDS;
	}

	/** Puts in as many of {@code stack} as it takes; returns what is left of it. */
	public ItemStack addCharge(ItemStack stack, boolean simulate) {
		if (!takesCharge(stack))
			return stack;
		int taken = Math.min(stack.getCount(), ThermiteCrucibleBlock.HOLDS - charge.getCount());
		if (!simulate) {
			charge = ItemHandlerHelper.copyStackWithSize(stack, charge.getCount() + taken);
			level.playSound(null, worldPosition, SoundEvents.SAND_PLACE, SoundSource.BLOCKS, 0.8f, 1.1f);
			syncState();
		}
		return ItemHandlerHelper.copyStackWithSize(stack, stack.getCount() - taken);
	}

	/** Whether it would take a ribbon now: charges in it, unlit, and none in them yet. */
	public boolean takesFuse(ItemStack stack) {
		return stack.is(ModRefinery.MAGNESIUM_RIBBON.get()) && phase() == Phase.CHARGED && !fused;
	}

	/** Sticks a ribbon into its charges; false if it doesn't take one now. */
	public boolean addFuse(boolean simulate) {
		if (phase() != Phase.CHARGED || fused)
			return false;
		if (!simulate) {
			fused = true;
			level.playSound(null, worldPosition, SoundEvents.CHAIN_PLACE, SoundSource.BLOCKS, 0.5f, 1.6f);
			syncState();
		}
		return true;
	}

	/** Lights its ribbon: false if it has no unlit charges with a ribbon in them. */
	public boolean light() {
		if (phase() != Phase.CHARGED || !fused)
			return false;
		fused = false;
		fuse = FUSE_TICKS;
		level.playSound(null, worldPosition, SoundEvents.FLINTANDSTEEL_USE, SoundSource.BLOCKS, 1, 1);
		level.playSound(null, worldPosition, SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 0.4f, 1.8f);
		syncState();
		return true;
	}

	/** Takes out what its charges left, once they have cooled. */
	public List<ItemStack> takeLeft() {
		if (phase() != Phase.COOLED)
			return List.of();
		List<ItemStack> out = left();
		for (int slot = 0; slot < left.getSlots(); slot++)
			left.setStackInSlot(slot, ItemStack.EMPTY);
		syncState();
		return out;
	}

	/** What breaking it gives back: unlit charges and their ribbon, or what burnt ones left; burning ones are lost. */
	public List<ItemStack> contents() {
		List<ItemStack> out = new ArrayList<>();
		switch (phase()) {
			case CHARGED, LIGHTING -> {
				out.add(charge.copy());
				if (fused)
					out.add(new ItemStack(ModRefinery.MAGNESIUM_RIBBON.get()));
			}
			case COOLED -> out.addAll(left());
			default -> {
			}
		}
		return out;
	}

	// ------------------------------------------------------------------------------------------------ hands

	/** Flint and steel, or a fire charge: what lights a ribbon. */
	public static boolean lighter(ItemStack stack) {
		return stack.is(Items.FLINT_AND_STEEL) || stack.is(Items.FIRE_CHARGE);
	}

	InteractionResult use(Player player, InteractionHand hand) {
		ItemStack held = player.getItemInHand(hand);
		boolean client = level.isClientSide;
		Phase phase = phase();
		// what the charges left: anything in hand takes it out, once it has set
		if (phase == Phase.COOLED) {
			if (!client) {
				for (ItemStack stack : takeLeft())
					player.getInventory().placeItemBackInInventory(stack);
				level.playSound(null, worldPosition, SoundEvents.DEEPSLATE_BREAK, SoundSource.BLOCKS, 0.6f, 1.4f);
			}
			return InteractionResult.sidedSuccess(client);
		}
		if (phase == Phase.LIGHTING || phase == Phase.BURNING || phase == Phase.GLOWING) {
			if (held.isEmpty() && !client)
				player.displayClientMessage(Component.translatable("esoterra_core.thermite_crucible.too_hot"), true);
			// nor does flint and steel set a fire on top of it
			return held.isEmpty() || lighter(held) ? InteractionResult.sidedSuccess(client) : InteractionResult.PASS;
		}
		if (lighter(held)) {
			if (!client) {
				if (phase == Phase.EMPTY)
					player.displayClientMessage(Component.translatable("esoterra_core.thermite_crucible.empty"), true);
				else if (!fused) {
					// a spark on thermite: nothing, but a fizzle
					player.displayClientMessage(Component.translatable("esoterra_core.thermite_crucible.no_fuse"),
						true);
					level.playSound(null, worldPosition, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.3f, 1.6f);
				} else if (light()) {
					if (held.is(Items.FLINT_AND_STEEL))
						held.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(hand));
					else if (!player.getAbilities().instabuild)
						held.shrink(1);
				}
			}
			return InteractionResult.sidedSuccess(client);
		}
		if (held.is(ModRefinery.MAGNESIUM_RIBBON.get())) {
			if (phase == Phase.EMPTY) {
				if (!client)
					player.displayClientMessage(Component.translatable("esoterra_core.thermite_crucible.empty"), true);
				return InteractionResult.sidedSuccess(client);
			}
			if (!takesFuse(held))
				return InteractionResult.PASS;
			if (!client && addFuse(false) && !player.getAbilities().instabuild)
				held.shrink(1);
			return InteractionResult.sidedSuccess(client);
		}
		if (ThermiteRecipe.of(level, held).isPresent()) {
			if (!takesCharge(held))
				return InteractionResult.PASS;
			if (!client) {
				ItemStack rest = addCharge(ItemHandlerHelper.copyStackWithSize(held, 1), false);
				if (rest.isEmpty() && !player.getAbilities().instabuild)
					held.shrink(1);
			}
			return InteractionResult.sidedSuccess(client);
		}
		if (held.isEmpty() && phase == Phase.CHARGED) {
			// an empty hand takes back what it was given, the ribbon first
			if (!client) {
				ItemStack back;
				if (fused) {
					fused = false;
					back = new ItemStack(ModRefinery.MAGNESIUM_RIBBON.get());
				} else {
					back = ItemHandlerHelper.copyStackWithSize(charge, 1);
					charge.shrink(1);
				}
				player.getInventory().placeItemBackInInventory(back);
				syncState();
			}
			return InteractionResult.sidedSuccess(client);
		}
		return InteractionResult.PASS;
	}

	// ------------------------------------------------------------------------------------------------ working

	@Override
	public void tick() {
		super.tick();
		if (level == null)
			return;
		if (level.isClientSide) {
			effects(level.random);
			return;
		}
		if (fuse > 0) {
			if (--fuse == 0)
				ignite();
			else if (fuse % 4 == 0)
				level.playSound(null, worldPosition, SoundEvents.FIRE_AMBIENT, SoundSource.BLOCKS, 0.6f, 1.8f);
		} else if (burn > 0) {
			burn((ServerLevel) level);
			if (--burn == 0)
				burnt();
			else if (burn % 10 == 0)
				syncQueued = true;
		} else if (glow > 0 && --glow == 0) {
			level.playSound(null, worldPosition, SoundEvents.LAVA_EXTINGUISH, SoundSource.BLOCKS, 0.5f, 1.2f);
			syncState();
		}
		if (syncQueued) {
			syncQueued = false;
			sendData();
		}
	}

	/** The ribbon has burnt down into the charges: they catch, with a roar, if they are still a thermite. */
	private void ignite() {
		ThermiteRecipe recipe = ThermiteRecipe.of(level, charge).orElse(null);
		if (recipe != null) {
			burn = Math.max(20, recipe.getProcessingDuration());
			level.playSound(null, worldPosition, SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 1.2f, 0.5f);
			level.playSound(null, worldPosition, SoundEvents.BLAZE_SHOOT, SoundSource.BLOCKS, 1, 0.6f);
		}
		syncState();
	}

	/** A tick of burning: its roar and hiss, its sparks, and whatever is over it or beside it catching. */
	private void burn(ServerLevel server) {
		RandomSource random = server.random;
		if (burn % 4 == 0)
			server.playSound(null, worldPosition, SoundEvents.FIRE_AMBIENT, SoundSource.BLOCKS, 1.6f,
				0.5f + random.nextFloat() * 0.3f);
		if (random.nextInt(3) == 0)
			server.playSound(null, worldPosition, SoundEvents.LAVA_POP, SoundSource.BLOCKS, 0.8f,
				0.8f + random.nextFloat() * 0.6f);
		if (server.getGameRules().getBoolean(GameRules.RULE_DOFIRETICK))
			for (int i = 0; i < SPARKS_PER_TICK; i++)
				spark(server, random);
		if (burn % SCORCH_EVERY == 0)
			for (LivingEntity living : server.getEntitiesOfClass(LivingEntity.class, scorched()))
				if (!living.fireImmune())
					living.setSecondsOnFire(5);
	}

	/** Where standing sets you alight while it burns: over it, two blocks up, and right beside it. */
	public AABB scorched() {
		return new AABB(worldPosition).inflate(0.75, 0, 0.75).expandTowards(0, 2, 0);
	}

	/** A spark landing somewhere in reach: in the air beside anything that burns, it sets it alight. */
	private void spark(ServerLevel server, RandomSource random) {
		int reach = SPARKS_REACH;
		BlockPos at = worldPosition.offset(random.nextInt(2 * reach + 1) - reach, random.nextInt(reach + 2) - 1,
			random.nextInt(2 * reach + 1) - reach);
		if (at.equals(worldPosition) || !server.isEmptyBlock(at) || !besideFlammable(server, at))
			return;
		BlockState fire = BaseFireBlock.getState(server, at);
		if (fire.canSurvive(server, at))
			server.setBlock(at, fire, Block.UPDATE_ALL_IMMEDIATE);
	}

	private static boolean besideFlammable(ServerLevel server, BlockPos at) {
		for (Direction side : Direction.values()) {
			BlockPos next = at.relative(side);
			if (server.getBlockState(next).isFlammable(server, next, side.getOpposite()))
				return true;
		}
		return false;
	}

	/** The charges have burnt down: each leaves what its recipe gives, glowing a while before it can be taken. */
	private void burnt() {
		ThermiteRecipe recipe = ThermiteRecipe.of(level, charge).orElse(null);
		if (recipe != null)
			for (int i = 0; i < charge.getCount(); i++)
				for (ItemStack made : recipe.leaves())
					ItemHandlerHelper.insertItemStacked(left, made, false);
		charge = ItemStack.EMPTY;
		glow = GLOW_TICKS;
		level.playSound(null, worldPosition, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.8f, 0.6f);
		syncState();
	}

	/** Its block state, so its model and light, as what is in it stands, and the client told. */
	private void syncState() {
		BlockState state = getBlockState();
		Phase phase = phase();
		Fill fill = switch (phase) {
			case EMPTY -> Fill.EMPTY;
			case CHARGED, LIGHTING -> Fill.CHARGE;
			case BURNING -> Fill.BURNING;
			case GLOWING -> Fill.GLOWING;
			case COOLED -> Fill.SLAG;
		};
		// what the charges left stands as high as they did
		int height = switch (phase) {
			case EMPTY -> 0;
			case CHARGED, LIGHTING, BURNING -> charge.getCount();
			case GLOWING, COOLED -> Math.max(1, state.getValue(ThermiteCrucibleBlock.LEVEL));
		};
		BlockState next = state.setValue(ThermiteCrucibleBlock.FILL, fill)
			.setValue(ThermiteCrucibleBlock.LEVEL, Mth.clamp(height, 0, ThermiteCrucibleBlock.HOLDS))
			.setValue(ThermiteCrucibleBlock.FUSED, fused && phase == Phase.CHARGED || phase == Phase.LIGHTING);
		if (next != state)
			level.setBlock(worldPosition, next, Block.UPDATE_ALL);
		setChanged();
		syncQueued = true;
	}

	// ------------------------------------------------------------------------------------------------ the client

	/**
	 * What shows, each tick on the client: the ribbon burning down with a blinding white point and the white smoke of
	 * its oxide; then the burn, white-hot sparks shooting out of the mouth with drops of melt and a column of the white
	 * smoke of alumina; then the crust fuming white as it cools.
	 */
	private void effects(RandomSource random) {
		Phase phase = phase();
		if (phase == Phase.EMPTY || phase == Phase.CHARGED || phase == Phase.COOLED)
			return;
		double x = worldPosition.getX() + 0.5, z = worldPosition.getZ() + 0.5;
		double top = worldPosition.getY() + ThermiteCrucibleBlock.fillTop(
			getBlockState().getValue(ThermiteCrucibleBlock.LEVEL));
		switch (phase) {
			case LIGHTING -> {
				double y = top + 4 / 16d * fuse / FUSE_TICKS;
				level.addParticle(ParticleTypes.END_ROD, x + 0.03, y, z, (random.nextFloat() - 0.5f) * 0.03,
					0.02 + random.nextFloat() * 0.02, (random.nextFloat() - 0.5f) * 0.03);
				if (random.nextInt(2) == 0)
					level.addParticle(ParticleTypes.WHITE_ASH, x, y + 0.1, z, 0, 0.02, 0);
				level.addParticle(ParticleTypes.CLOUD, x, y + 0.1, z, 0, 0.03, 0);
			}
			case BURNING -> {
				for (int i = 0; i < 4; i++) {
					double angle = random.nextDouble() * Math.PI * 2, out = 0.08 + random.nextDouble() * 0.25;
					level.addParticle(ParticleTypes.FIREWORK, x, top, z, Math.cos(angle) * out,
						0.25 + random.nextDouble() * 0.35, Math.sin(angle) * out);
				}
				level.addParticle(ParticleTypes.FLAME, x + (random.nextFloat() - 0.5f) * 0.4, top,
					z + (random.nextFloat() - 0.5f) * 0.4, 0, 0.06, 0);
				// drops of melt spat out over the rim: until 0.125.0 the game's lava drops, whose soot flecked the
				// burn with black specks
				if (random.nextInt(3) == 0)
					meltDrop(x, top, z);
				// the smoke of burning aluminium is its oxide, white: until the first look in the game it was
				// Minecraft's large smoke, black as soot
				if (random.nextInt(3) == 0)
					level.addParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE, x + (random.nextFloat() - 0.5f) * 0.3,
						top + 0.4, z + (random.nextFloat() - 0.5f) * 0.3, 0, 0.07, 0);
			}
			case GLOWING -> {
				// the crust's last white fume, thinning as it cools, and now and then a spit of melt
				if (random.nextInt(8) == 0)
					level.addParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE, x + (random.nextFloat() - 0.5f) * 0.3, top,
						z + (random.nextFloat() - 0.5f) * 0.3, 0, 0.03, 0);
				if (random.nextInt(20) == 0)
					meltDrop(x, top, z);
			}
			default -> {
			}
		}
	}

	/** A drop of melt leaping out of the mouth (MeltDropParticle). */
	private void meltDrop(double x, double y, double z) {
		if (ModRefinery.MELT_DROP.isPresent())
			level.addParticle(ModRefinery.MELT_DROP.get(), x, y, z, 0, 0, 0);
	}

	// ------------------------------------------------------------------------------------------------ goggles

	@Override
	public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
		tooltip.add(line(Component.translatable("block.esoterra_core.thermite_crucible")));
		String key = "esoterra_core.goggles.thermite_crucible.";
		switch (phase()) {
			case EMPTY -> tooltip.add(line(Component.translatable(key + "empty").withStyle(ChatFormatting.GRAY)));
			case CHARGED -> {
				tooltip.add(line(Component.translatable(key + "charges", charge.getCount(), ThermiteCrucibleBlock.HOLDS)
					.withStyle(ChatFormatting.GRAY)));
				tooltip.add(line(Component.literal(" ").append(charge.getHoverName()).withStyle(ChatFormatting.GOLD)));
				tooltip.add(line(Component.translatable(key + (fused ? "fused" : "not_fused"))
					.withStyle(fused ? ChatFormatting.GREEN : ChatFormatting.DARK_GRAY)));
			}
			case LIGHTING -> tooltip.add(line(Component.translatable(key + "lighting").withStyle(ChatFormatting.GOLD)));
			case BURNING -> tooltip.add(line(Component.translatable(key + "burning", Mth.ceil(burn / 20f))
				.withStyle(ChatFormatting.GOLD)));
			case GLOWING -> tooltip.add(line(Component.translatable(key + "glowing").withStyle(ChatFormatting.RED)));
			case COOLED -> {
				tooltip.add(line(Component.translatable(key + "ready").withStyle(ChatFormatting.GREEN)));
				for (ItemStack stack : left())
					tooltip.add(line(Component.literal(" " + stack.getCount() + " ").append(stack.getHoverName())
						.withStyle(ChatFormatting.GRAY)));
			}
		}
		return true;
	}

	private static Component line(Component text) {
		return Component.literal("    ").append(text);
	}

	// ------------------------------------------------------------------------------------------------ hoppers

	/**
	 * What hoppers, funnels and chutes see: its charges (slot 0) and its ribbon (slot 1), which they can put in but not
	 * take out, and what the charges left (slots 2 and 3), which they can take out once it has cooled.
	 */
	private class Hatch implements IItemHandler {
		@Override
		public int getSlots() {
			return 2 + left.getSlots();
		}

		@Nonnull
		@Override
		public ItemStack getStackInSlot(int slot) {
			if (slot == 0)
				return charge;
			if (slot == 1)
				return fused ? new ItemStack(ModRefinery.MAGNESIUM_RIBBON.get()) : ItemStack.EMPTY;
			return left.getStackInSlot(slot - 2);
		}

		@Nonnull
		@Override
		public ItemStack insertItem(int slot, @Nonnull ItemStack stack, boolean simulate) {
			if (slot == 0)
				return addCharge(stack, simulate);
			if (slot == 1 && takesFuse(stack) && addFuse(simulate))
				return ItemHandlerHelper.copyStackWithSize(stack, stack.getCount() - 1);
			return stack;
		}

		@Nonnull
		@Override
		public ItemStack extractItem(int slot, int amount, boolean simulate) {
			if (slot < 2 || phase() != Phase.COOLED)
				return ItemStack.EMPTY;
			ItemStack out = left.extractItem(slot - 2, amount, simulate);
			if (!simulate && !out.isEmpty())
				syncState();
			return out;
		}

		@Override
		public int getSlotLimit(int slot) {
			return slot == 0 ? ThermiteCrucibleBlock.HOLDS : slot == 1 ? 1 : 64;
		}

		@Override
		public boolean isItemValid(int slot, @Nonnull ItemStack stack) {
			return slot == 0 ? ThermiteRecipe.of(level, stack).isPresent()
				: slot == 1 && stack.is(ModRefinery.MAGNESIUM_RIBBON.get());
		}
	}

	@Nonnull
	@Override
	public <T> LazyOptional<T> getCapability(@Nonnull Capability<T> cap, @Nullable Direction side) {
		if (cap == ForgeCapabilities.ITEM_HANDLER)
			return hatch.cast();
		return super.getCapability(cap, side);
	}

	@Override
	public void invalidate() {
		super.invalidate();
		hatch.invalidate();
	}

	// ------------------------------------------------------------------------------------------------ saving

	@Override
	protected void write(CompoundTag tag, boolean clientPacket) {
		super.write(tag, clientPacket);
		tag.put("Charge", charge.save(new CompoundTag()));
		tag.putBoolean("Fused", fused);
		tag.putInt("Fuse", fuse);
		tag.putInt("Burn", burn);
		tag.putInt("Glow", glow);
		tag.put("Left", left.serializeNBT());
	}

	@Override
	protected void read(CompoundTag tag, boolean clientPacket) {
		super.read(tag, clientPacket);
		charge = ItemStack.of(tag.getCompound("Charge"));
		fused = tag.getBoolean("Fused");
		fuse = tag.getInt("Fuse");
		burn = tag.getInt("Burn");
		glow = tag.getInt("Glow");
		left.deserializeNBT(tag.getCompound("Left"));
	}
}
