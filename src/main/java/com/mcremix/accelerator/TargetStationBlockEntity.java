package com.mcremix.accelerator;

import java.util.List;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

import com.mcremix.radiation.Radiating;
import com.mcremix.radiation.Radioactivity;
import com.mcremix.registry.ModAccelerator;
import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;

/**
 * A target station at work (0.135.0): it holds the target wheel, the empty Atom Traps waiting in its port and the filled
 * ones waiting to go, which go out of its front into whatever stands there and takes them, a chest, a funnel or a belt.
 * The cyclotron whose beamline ends in it turns its wheel under the beam and has it catch each atom made; while the
 * beam runs its window glows in the beam's colour and it gives off a strong radiation, {@link #BEAM_DOSE} a second a
 * block away, on top of its wheel's own (card 137).
 */
public class TargetStationBlockEntity extends SmartBlockEntity implements IHaveGoggleInformation, FormedHeart, Radiating {
	/** Empty traps it holds, and filled ones that can wait in the port. */
	public static final int TRAPS = 16, WAITING = 16;
	/** The beam's own radiation at a block from the target chamber, a dose a second. */
	public static final double BEAM_DOSE = 3;

	private ItemStack wheel = ItemStack.EMPTY;
	private ItemStack traps = ItemStack.EMPTY;
	private ItemStack waiting = ItemStack.EMPTY;
	@Nullable
	private BlockPos cyclotron;
	private long claimedUntil, glowUntil;
	/** The beam's colour while it runs on the wheel, 0 when it doesn't. */
	private int glow;
	private boolean contentsChanged;
	/** How far round the wheel has turned, on a client. */
	public float spin, lastSpin;

	private final LazyOptional<IItemHandler> items = LazyOptional.of(Slots::new);

	public TargetStationBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	@Override
	public void addBehaviours(List<BlockEntityBehaviour> behaviours) {}

	public Direction facing() {
		return getBlockState().getValue(FormedPartBlock.FACING);
	}

	/** The station's lowest north-west corner. */
	public BlockPos origin() {
		return TargetStationLayout.STATION.origin(worldPosition, TargetStationLayout.HEART, facing());
	}

	/** Where a point {@code (x, y, z)} pixels across the station, as drawn facing north, is in the world. */
	public Vec3 world(double x, double y, double z) {
		return Vec3.atLowerCornerOf(origin()).add(TargetStationLayout.STATION.turn(x, y, z, facing()));
	}

	/** The block before its trap port, which filled traps go out into. */
	public BlockPos port() {
		return TargetStationLayout.STATION.at(origin(), TargetStationLayout.PORT, facing());
	}

	public ItemStack wheel() {
		return wheel;
	}

	public ItemStack traps() {
		return traps;
	}

	/** Filled traps waiting in the port. */
	public ItemStack waiting() {
		return waiting;
	}

	public boolean running() {
		return glow != 0;
	}

	public int glow() {
		return glow;
	}

	@Nullable
	public BlockPos cyclotron() {
		return cyclotron;
	}

	public static boolean isWheel(ItemStack stack) {
		return stack.getItem() instanceof TargetWheelItem;
	}

	public static boolean isEmptyTrap(ItemStack stack) {
		return stack.is(ModAccelerator.ATOM_TRAP.get().asItem());
	}

	// ------------------------------------------------------------------------------------------------ its cyclotron

	/** A cyclotron at {@code from} claims it, and while its beam runs on the wheel, has it glow {@code colour}. */
	void claim(BlockPos from, int colour) {
		if (level == null)
			return;
		long now = level.getGameTime();
		// a new claim is sent to clients at once, for goggles on the part to read its magnet, glowing or not
		if (!from.equals(cyclotron))
			changed();
		cyclotron = from.immutable();
		claimedUntil = now + RfCavityBlockEntity.CLAIM_HOLDS;
		if (colour != 0)
			glowUntil = now + RfCavityBlockEntity.ASK_HOLDS;
		glow(colour);
	}

	private void glow(int colour) {
		if (glow == colour)
			return;
		glow = colour;
		if (getBlockState().getValue(FormedPartBlock.LIT) != (colour != 0))
			level.setBlock(worldPosition, getBlockState().setValue(FormedPartBlock.LIT, colour != 0),
				Block.UPDATE_CLIENTS);
		changed();
	}

	/** The wheel wears a point; worn through, it is bare again. */
	void wearWheel() {
		if (wheel.isEmpty() || !wheel.isDamageableItem())
			return;
		wheel.setDamageValue(wheel.getDamageValue() + 1);
		if (wheel.getDamageValue() >= wheel.getMaxDamage()) {
			wheel = new ItemStack(ModAccelerator.TARGET_WHEEL.get());
			Vec3 at = world(TargetStationLayout.WHEEL_X, TargetStationLayout.WHEEL_Y, TargetStationLayout.WHEEL_Z);
			level.playSound(null, at.x, at.y, at.z, SoundEvents.ITEM_BREAK, SoundSource.BLOCKS, 0.5f, 0.7f);
		}
		changed();
	}

	/** Whether the port has room for another filled trap of this kind. */
	boolean fits(ItemStack trap) {
		return waiting.isEmpty() || ItemStack.isSameItemSameTags(waiting, trap) && waiting.getCount() < WAITING;
	}

	/** An atom is caught: an empty trap is filled, to wait in the port or go out of it. */
	void caught(ItemStack trap) {
		traps.shrink(1);
		if (traps.isEmpty())
			traps = ItemStack.EMPTY;
		if (waiting.isEmpty())
			waiting = trap;
		else
			waiting.grow(trap.getCount());
		Vec3 at = world(TargetStationLayout.PORT_X, TargetStationLayout.PORT_Y, 2);
		level.playSound(null, at.x, at.y, at.z, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1f, 0.6f);
		level.playSound(null, at.x, at.y, at.z, SoundEvents.BEACON_POWER_SELECT, SoundSource.BLOCKS, 0.4f, 1.8f);
		changed();
	}

	@Override
	public void tick() {
		super.tick();
		if (level == null)
			return;
		if (level.isClientSide) {
			lastSpin = spin;
			if (glow != 0)
				spin += 9;
			return;
		}
		long now = level.getGameTime();
		if (glow != 0 && now > glowUntil)
			glow(0);
		if (cyclotron != null && now > claimedUntil) {
			cyclotron = null;
			changed();
		}
		pushOut();
		if (contentsChanged) {
			contentsChanged = false;
			sendData();
		}
	}

	/** Filled traps go out into whatever stands before the port and takes them. */
	private void pushOut() {
		if (waiting.isEmpty() || level.getGameTime() % 10 != 0)
			return;
		BlockEntity be = level.getBlockEntity(port());
		if (be == null)
			return;
		IItemHandler into = be.getCapability(ForgeCapabilities.ITEM_HANDLER, facing().getOpposite()).resolve()
			.orElse(null);
		if (into == null)
			return;
		ItemStack rest = ItemHandlerHelper.insertItemStacked(into, waiting.copy(), false);
		if (rest.getCount() != waiting.getCount()) {
			waiting = rest;
			changed();
		}
	}

	private void changed() {
		setChanged();
		contentsChanged = true;
	}

	// ------------------------------------------------------------------------------------------------ radiation

	/** Its wheel's own, and while the beam runs, the beam's. */
	@Override
	public double radioactivity() {
		return Radioactivity.of(wheel) + (glow != 0 ? BEAM_DOSE : 0);
	}

	// ------------------------------------------------------------------------------------------------ hands

	/**
	 * A hand puts in a target wheel (swapping the one there) or empty traps; an empty hand takes out the atoms caught,
	 * then the wheel, then the empty traps.
	 */
	@Override
	public InteractionResult use(Player player, InteractionHand hand) {
		if (level == null)
			return InteractionResult.PASS;
		ItemStack held = player.getItemInHand(hand);
		if (held.isEmpty())
			return takeOut(player);
		if (isWheel(held)) {
			if (!level.isClientSide) {
				ItemStack old = wheel;
				wheel = held.split(1);
				if (!old.isEmpty())
					IonInjectorBlockEntity.give(player, old);
				level.playSound(null, worldPosition, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 0.8f, 0.8f);
				changed();
			}
			return InteractionResult.sidedSuccess(level.isClientSide);
		}
		if (isEmptyTrap(held)) {
			int room = TRAPS - traps.getCount();
			if (room <= 0)
				return InteractionResult.PASS;
			if (!level.isClientSide) {
				ItemStack moved = held.split(room);
				if (traps.isEmpty())
					traps = moved;
				else
					traps.grow(moved.getCount());
				level.playSound(null, worldPosition, SoundEvents.LANTERN_PLACE, SoundSource.BLOCKS, 0.7f, 1.2f);
				changed();
			}
			return InteractionResult.sidedSuccess(level.isClientSide);
		}
		return InteractionResult.PASS;
	}

	private InteractionResult takeOut(Player player) {
		if (waiting.isEmpty() && wheel.isEmpty() && traps.isEmpty())
			return InteractionResult.PASS;
		if (!level.isClientSide) {
			if (!waiting.isEmpty()) {
				IonInjectorBlockEntity.give(player, waiting);
				waiting = ItemStack.EMPTY;
			} else if (!wheel.isEmpty()) {
				IonInjectorBlockEntity.give(player, wheel);
				wheel = ItemStack.EMPTY;
			} else {
				IonInjectorBlockEntity.give(player, traps);
				traps = ItemStack.EMPTY;
			}
			level.playSound(null, worldPosition, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.5f, 1f);
			changed();
		}
		return InteractionResult.sidedSuccess(level.isClientSide);
	}

	// ------------------------------------------------------------------------------------------------ handlers

	@Override
	public <T> LazyOptional<T> formedCapability(Capability<T> cap, @Nullable Direction side) {
		return cap == ForgeCapabilities.ITEM_HANDLER ? items.cast() : LazyOptional.empty();
	}

	@Nonnull
	@Override
	public <T> LazyOptional<T> getCapability(@Nonnull Capability<T> cap, @Nullable Direction side) {
		LazyOptional<T> found = formedCapability(cap, side);
		return found.isPresent() ? found : super.getCapability(cap, side);
	}

	@Override
	public void invalidateCaps() {
		super.invalidateCaps();
		items.invalidate();
	}

	/** Its slots: the target wheel (a coated one in, a bare one out), the empty traps (in) and the filled ones (out). */
	private class Slots implements IItemHandler {
		@Override
		public int getSlots() {
			return 3;
		}

		@Override
		public ItemStack getStackInSlot(int slot) {
			return switch (slot) {
				case 0 -> wheel;
				case 1 -> traps;
				case 2 -> waiting;
				default -> ItemStack.EMPTY;
			};
		}

		@Override
		public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
			if (stack.isEmpty() || !isItemValid(slot, stack))
				return stack;
			ItemStack there = getStackInSlot(slot);
			if (!there.isEmpty() && !ItemStack.isSameItemSameTags(there, stack))
				return stack;
			int room = getSlotLimit(slot) - there.getCount();
			if (room <= 0)
				return stack;
			int moved = Math.min(room, stack.getCount());
			if (!simulate) {
				ItemStack now = there.isEmpty() ? stack.copyWithCount(moved) : there.copyWithCount(there.getCount() + moved);
				if (slot == 0)
					wheel = now;
				else
					traps = now;
				changed();
			}
			return moved == stack.getCount() ? ItemStack.EMPTY : stack.copyWithCount(stack.getCount() - moved);
		}

		@Override
		public ItemStack extractItem(int slot, int amount, boolean simulate) {
			ItemStack there = getStackInSlot(slot);
			boolean out = slot == 2 || slot == 0 && !there.isEmpty() && !AcceleratingRecipe.isTarget(level, there);
			if (!out || there.isEmpty() || amount <= 0)
				return ItemStack.EMPTY;
			int moved = Math.min(amount, there.getCount());
			ItemStack taken = there.copyWithCount(moved);
			if (!simulate) {
				ItemStack rest = there.getCount() == moved ? ItemStack.EMPTY : there.copyWithCount(there.getCount() - moved);
				if (slot == 2)
					waiting = rest;
				else
					wheel = rest;
				changed();
			}
			return taken;
		}

		@Override
		public int getSlotLimit(int slot) {
			return switch (slot) {
				case 0 -> 1;
				case 1 -> TRAPS;
				default -> WAITING;
			};
		}

		@Override
		public boolean isItemValid(int slot, ItemStack stack) {
			return switch (slot) {
				case 0 -> AcceleratingRecipe.isTarget(level, stack);
				case 1 -> isEmptyTrap(stack);
				default -> false;
			};
		}
	}

	// ------------------------------------------------------------------------------------------------ goggles

	@Override
	public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
		tooltip.add(CyclotronBlockEntity.line(Component.translatable("esoterra_core.goggles.target_station")));
		if (wheel.isEmpty())
			tooltip.add(CyclotronBlockEntity.line(Component.translatable("esoterra_core.goggles.target_station.no_wheel")
				.withStyle(ChatFormatting.GOLD)));
		else
			tooltip.add(CyclotronBlockEntity.line(Component.translatable("esoterra_core.goggles.cyclotron.wheel",
				wheel.getHoverName(), CyclotronBlockEntity.time(
					(long) (wheel.getMaxDamage() - wheel.getDamageValue()) * CyclotronBlockEntity.WEAR_EVERY))
				.withStyle(ChatFormatting.GRAY)));
		tooltip.add(CyclotronBlockEntity.line(Component.translatable("esoterra_core.goggles.cyclotron.traps",
			traps.getCount(), waiting.getCount()).withStyle(ChatFormatting.DARK_GRAY)));
		if (cyclotron == null)
			tooltip.add(CyclotronBlockEntity.line(Component.translatable("esoterra_core.goggles.target_station.alone")
				.withStyle(ChatFormatting.GOLD)));
		else if (level != null && level.getBlockEntity(cyclotron) instanceof CyclotronBlockEntity magnet)
			magnet.addStatusLine(tooltip);
		return true;
	}

	// ------------------------------------------------------------------------------------------------ saving

	@Override
	protected void write(CompoundTag tag, boolean clientPacket) {
		super.write(tag, clientPacket);
		tag.put("Wheel", wheel.save(new CompoundTag()));
		tag.put("Traps", traps.save(new CompoundTag()));
		tag.put("Waiting", waiting.save(new CompoundTag()));
		tag.putInt("Glow", glow);
		if (cyclotron != null)
			tag.put("Cyclotron", NbtUtils.writeBlockPos(cyclotron));
	}

	@Override
	protected void read(CompoundTag tag, boolean clientPacket) {
		super.read(tag, clientPacket);
		wheel = ItemStack.of(tag.getCompound("Wheel"));
		traps = ItemStack.of(tag.getCompound("Traps"));
		waiting = ItemStack.of(tag.getCompound("Waiting"));
		glow = tag.getInt("Glow");
		cyclotron = tag.contains("Cyclotron") ? NbtUtils.readBlockPos(tag.getCompound("Cyclotron")) : null;
	}

	/** What it holds goes when it does: the wheel, the traps empty and filled. */
	@Override
	public void destroy() {
		super.destroy();
		if (level == null || level.isClientSide)
			return;
		for (ItemStack stack : new ItemStack[] { wheel, traps, waiting })
			if (!stack.isEmpty())
				Containers.dropItemStack(level, worldPosition.getX() + 0.5, worldPosition.getY() + 0.5,
					worldPosition.getZ() + 0.5, stack.copy());
		wheel = traps = waiting = ItemStack.EMPTY;
	}
}
