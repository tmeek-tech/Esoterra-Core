package com.mcremix.platinum;

import java.util.List;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

import com.mcremix.heat.HeatLevel;
import com.mcremix.lab.LabGlass;
import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.templates.FluidTank;

/**
 * A palladium membrane at work ({@link PalladiumMembrane} has its rules). Three tanks: the fuel gas fed in, the hydrogen
 * that has come through the foil, and the methane left behind. Its ends (along its {@link PalladiumMembraneBlock#AXIS
 * axis}) take fuel gas in and give methane out; its top gives hydrogen out; its other sides have nothing for a pipe.
 * Each tick it reads the heat under it, as glassware does ({@link LabGlass#heatUnder}: a Furnace by its chamber, else
 * whatever heats a basin), and at Hot or hotter parts what it can of its feed, as fast as {@link PalladiumMembrane#rate}
 * and as its outlets have room. The feed's pressure drives what it has parted out of it (card 51's pick): hydrogen up
 * into whatever takes it on its top, methane out of its ends into whatever takes it there, so a tank set against each
 * needs no pump. Create's pumps and pipes have no fluid handler, so nothing is pushed back into a pump on an end, and a
 * pump can still draw either gas off. Hydrogen in it below Hot, whether fuel gas waiting or hydrogen not yet
 * let out, turns the foil brittle: after {@link PalladiumMembrane#CRACK_TICKS} it cracks, and then takes nothing in and
 * parts nothing until a palladium foil mends it. Goggles show its tanks, and what it is doing or why not.
 */
public class PalladiumMembraneBlockEntity extends SmartBlockEntity implements IHaveGoggleInformation {
	/** Ticks between its sending what changed to clients, at most. */
	private static final int SYNC_TICKS = 10;

	private final FluidTank feed = tank(PalladiumMembrane::takes);
	private final FluidTank through = tank(stack -> true);
	private final FluidTank left = tank(stack -> true);
	/** Its ends' handler: new each time it is turned, so that pipes let go of its old ends. */
	private LazyOptional<IFluidHandler> ends = LazyOptional.of(Ends::new);
	private final LazyOptional<IFluidHandler> top = LazyOptional.of(Top::new);

	/** The heat under it when it last looked. */
	private HeatLevel heat = HeatLevel.COLD;
	/** Ticks hydrogen has been in it below Hot: it cracks at {@link PalladiumMembrane#CRACK_TICKS}. */
	private int brittle;
	/** mB of feed it parted in its last tick. */
	private int splitting;
	private boolean dirty;
	private int syncIn;

	public PalladiumMembraneBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	private FluidTank tank(java.util.function.Predicate<FluidStack> valid) {
		return new FluidTank(PalladiumMembrane.CAPACITY, valid) {
			@Override
			protected void onContentsChanged() {
				dirty = true;
				setChanged();
			}
		};
	}

	@Override
	public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
	}

	@Override
	public void tick() {
		super.tick();
		if (level == null || level.isClientSide)
			return;
		HeatLevel now = LabGlass.heatUnder(level, worldPosition);
		if (now != heat) {
			heat = now;
			dirty = true;
		}
		BlockState state = getBlockState();
		int parted = 0;
		if (!PalladiumMembraneBlock.cracked(state)) {
			parted = split();
			if (PalladiumMembrane.hot(heat) || !hydrogenIn()) {
				if (brittle != 0) {
					brittle = 0;
					dirty = true;
				}
			} else if (++brittle >= PalladiumMembrane.CRACK_TICKS)
				crack(state);
			else
				dirty = true;
		}
		if (parted != splitting) {
			splitting = parted;
			dirty = true;
		}
		push();
		if (dirty && --syncIn <= 0) {
			syncIn = SYNC_TICKS;
			dirty = false;
			sendData();
		}
	}

	/** Whether hydrogen is in it, waiting in fuel gas or come through and not yet drawn off. */
	private boolean hydrogenIn() {
		return PalladiumMembrane.hydrogenIn(feed.getFluid()) || PalladiumMembrane.hydrogenIn(through.getFluid());
	}

	/**
	 * Parts what it can of its feed this tick: as much as its heat lets it, as its outlets have room for. Its share of
	 * hydrogen is rounded down and the rest goes with the methane, so an odd mB of fuel gas is parted too, and never
	 * stays in it to crack it once the fire goes out. Gives how much it parted.
	 */
	private int split() {
		if (feed.isEmpty())
			return 0;
		PalladiumMembrane.Split split = PalladiumMembrane.splitOf(feed.getFluid());
		if (split == null || !heat.isAtLeast(split.heat()))
			return 0;
		int in = split.feed().getAmount(), up = split.through().getAmount(), out = split.left().getAmount();
		int n = Math.min(PalladiumMembrane.rate(heat), feed.getFluidAmount());
		n = Math.min(n, room(through, split.through()) * in / up);
		n = Math.min(n, room(left, split.left()) * in / out);
		if (n <= 0)
			return 0;
		int hydrogen = n * up / in;
		int methane = up + out == in ? n - hydrogen : n * out / in;
		feed.drain(n, IFluidHandler.FluidAction.EXECUTE);
		if (hydrogen > 0)
			through.fill(amount(split.through(), hydrogen), IFluidHandler.FluidAction.EXECUTE);
		if (methane > 0)
			left.fill(amount(split.left(), methane), IFluidHandler.FluidAction.EXECUTE);
		return n;
	}

	/**
	 * Lets out what it has parted: its hydrogen up into whatever takes it on its top, then its methane out of its ends
	 * into whatever takes it at either. Nothing is pushed where nothing takes it, a pump or a pipe included.
	 */
	private void push() {
		if (!through.isEmpty())
			pushInto(Direction.UP, through);
		Direction.Axis axis = getBlockState().getValue(PalladiumMembraneBlock.AXIS);
		for (Direction end : new Direction[] { Direction.fromAxisAndDirection(axis, Direction.AxisDirection.NEGATIVE),
			Direction.fromAxisAndDirection(axis, Direction.AxisDirection.POSITIVE) })
			if (!left.isEmpty())
				pushInto(end, left);
	}

	/** Fills whatever takes fluid on {@code side} with what it will take of {@code from}'s. */
	private void pushInto(Direction side, FluidTank from) {
		BlockEntity next = level.getBlockEntity(worldPosition.relative(side));
		if (next == null)
			return;
		IFluidHandler into = next.getCapability(ForgeCapabilities.FLUID_HANDLER, side.getOpposite()).orElse(null);
		if (into == null)
			return;
		int moved = into.fill(from.getFluid().copy(), IFluidHandler.FluidAction.EXECUTE);
		if (moved > 0)
			from.drain(moved, IFluidHandler.FluidAction.EXECUTE);
	}

	/** How much more of {@code kind} {@code tank} has room for: none if it holds something else. */
	private static int room(FluidTank tank, FluidStack kind) {
		if (!tank.isEmpty() && !tank.getFluid().isFluidEqual(kind))
			return 0;
		return tank.getCapacity() - tank.getFluidAmount();
	}

	private static FluidStack amount(FluidStack kind, int amount) {
		FluidStack stack = kind.copy();
		stack.setAmount(amount);
		return stack;
	}

	/** The foil gives way: a snap and a hiss, and it parts nothing more until it is mended. */
	private void crack(BlockState state) {
		brittle = 0;
		splitting = 0;
		dirty = true;
		level.setBlock(worldPosition, state.setValue(PalladiumMembraneBlock.CRACKED, true), Block.UPDATE_ALL);
		level.playSound(null, worldPosition, SoundEvents.ITEM_BREAK, SoundSource.BLOCKS, 0.8f, 0.6f);
		level.playSound(null, worldPosition, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.4f, 1.7f);
		if (level instanceof ServerLevel server)
			server.sendParticles(ParticleTypes.CLOUD, worldPosition.getX() + .5, worldPosition.getY() + .55,
				worldPosition.getZ() + .5, 6, .3, .12, .3, .02);
	}

	/** A new foil in it: it starts afresh. */
	void mended() {
		brittle = 0;
		dirty = true;
	}

	// ------------------------------------------------------------------------------------------------ what it shows

	public FluidStack feed() {
		return feed.getFluid();
	}

	public FluidStack through() {
		return through.getFluid();
	}

	public FluidStack left() {
		return left.getFluid();
	}

	public HeatLevel heat() {
		return heat;
	}

	/** Ticks hydrogen has been in it below Hot. */
	public int brittle() {
		return brittle;
	}

	/** mB of feed it parted in its last tick. */
	public int splitting() {
		return splitting;
	}

	@Override
	public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
		tooltip.add(line(getBlockState().getBlock().getName()));
		tooltip.add(line(Component.translatable("esoterra_core.goggles.palladium_membrane.feed", feed.getFluidAmount())
			.withStyle(ChatFormatting.GRAY)));
		tooltip.add(line(Component.translatable("esoterra_core.goggles.palladium_membrane.hydrogen",
			through.getFluidAmount()).withStyle(ChatFormatting.GRAY)));
		tooltip.add(line(Component.translatable("esoterra_core.goggles.palladium_membrane.methane",
			left.getFluidAmount()).withStyle(ChatFormatting.GRAY)));
		MutableComponent status = null;
		if (PalladiumMembraneBlock.cracked(getBlockState()))
			status = Component.translatable("esoterra_core.goggles.palladium_membrane.cracked")
				.withStyle(ChatFormatting.RED);
		else if (brittle > 0)
			status = Component.translatable("esoterra_core.goggles.palladium_membrane.cracking",
				(PalladiumMembrane.CRACK_TICKS - brittle + 19) / 20).withStyle(ChatFormatting.RED);
		else if (splitting > 0)
			status = Component.translatable("esoterra_core.goggles.palladium_membrane.splitting", splitting * 20)
				.withStyle(ChatFormatting.GOLD);
		else if (!PalladiumMembrane.hot(heat))
			status = Component.translatable("esoterra_core.goggles.palladium_membrane.cold")
				.withStyle(ChatFormatting.DARK_GRAY);
		else if (!feed.isEmpty())
			status = Component.translatable("esoterra_core.goggles.palladium_membrane.full")
				.withStyle(ChatFormatting.GOLD);
		if (status != null)
			tooltip.add(line(status));
		return true;
	}

	private static Component line(Component text) {
		return Component.literal("    ").append(text);
	}

	// ------------------------------------------------------------------------------------------------ saving

	@Override
	protected void write(CompoundTag tag, boolean clientPacket) {
		super.write(tag, clientPacket);
		tag.put("Feed", feed.writeToNBT(new CompoundTag()));
		tag.put("Through", through.writeToNBT(new CompoundTag()));
		tag.put("Left", left.writeToNBT(new CompoundTag()));
		tag.putByte("Heat", (byte) heat.ordinal());
		tag.putInt("Brittle", brittle);
		tag.putInt("Splitting", splitting);
	}

	@Override
	protected void read(CompoundTag tag, boolean clientPacket) {
		super.read(tag, clientPacket);
		feed.readFromNBT(tag.getCompound("Feed"));
		through.readFromNBT(tag.getCompound("Through"));
		left.readFromNBT(tag.getCompound("Left"));
		heat = HeatLevel.byId(tag.getByte("Heat"));
		brittle = tag.getInt("Brittle");
		splitting = tag.getInt("Splitting");
	}

	// ------------------------------------------------------------------------------------------------ pipes

	/** Fuel gas in, and methane out, at its ends; hydrogen out of its top; nothing at its sides or underneath. */
	@Nonnull
	@Override
	public <T> LazyOptional<T> getCapability(@Nonnull Capability<T> cap, @Nullable Direction side) {
		if (cap == ForgeCapabilities.FLUID_HANDLER) {
			if (side == Direction.UP)
				return top.cast();
			if (side == null || side.getAxis() == getBlockState().getValue(PalladiumMembraneBlock.AXIS))
				return ends.cast();
			return LazyOptional.empty();
		}
		return super.getCapability(cap, side);
	}

	@Override
	public void invalidateCaps() {
		super.invalidateCaps();
		ends.invalidate();
		top.invalidate();
	}

	/**
	 * Turned (a wrench on its top), its ends are where its sides were: what a pipe or pump held of its old ends lets
	 * go, so nothing goes on feeding it through a side.
	 */
	@Override
	public void setBlockState(BlockState state) {
		BlockState was = getBlockState();
		super.setBlockState(state);
		if (was.hasProperty(PalladiumMembraneBlock.AXIS) && state.hasProperty(PalladiumMembraneBlock.AXIS)
			&& was.getValue(PalladiumMembraneBlock.AXIS) != state.getValue(PalladiumMembraneBlock.AXIS)) {
			ends.invalidate();
			ends = LazyOptional.of(Ends::new);
		}
	}

	/** An end: fuel gas goes in to be parted (not into a cracked one), and methane comes out. */
	private class Ends implements IFluidHandler {
		@Override
		public int getTanks() {
			return 2;
		}

		@Nonnull
		@Override
		public FluidStack getFluidInTank(int tank) {
			return tank == 0 ? feed.getFluid() : left.getFluid();
		}

		@Override
		public int getTankCapacity(int tank) {
			return PalladiumMembrane.CAPACITY;
		}

		@Override
		public boolean isFluidValid(int tank, @Nonnull FluidStack stack) {
			return tank == 0 && PalladiumMembrane.takes(stack);
		}

		@Override
		public int fill(FluidStack resource, FluidAction action) {
			return PalladiumMembraneBlock.cracked(getBlockState()) ? 0 : feed.fill(resource, action);
		}

		@Nonnull
		@Override
		public FluidStack drain(FluidStack resource, FluidAction action) {
			return left.drain(resource, action);
		}

		@Nonnull
		@Override
		public FluidStack drain(int maxDrain, FluidAction action) {
			return left.drain(maxDrain, action);
		}
	}

	/** Its top: the hydrogen that has come through the foil, out; nothing in. */
	private class Top implements IFluidHandler {
		@Override
		public int getTanks() {
			return 1;
		}

		@Nonnull
		@Override
		public FluidStack getFluidInTank(int tank) {
			return through.getFluid();
		}

		@Override
		public int getTankCapacity(int tank) {
			return PalladiumMembrane.CAPACITY;
		}

		@Override
		public boolean isFluidValid(int tank, @Nonnull FluidStack stack) {
			return false;
		}

		@Override
		public int fill(FluidStack resource, FluidAction action) {
			return 0;
		}

		@Nonnull
		@Override
		public FluidStack drain(FluidStack resource, FluidAction action) {
			return through.drain(resource, action);
		}

		@Nonnull
		@Override
		public FluidStack drain(int maxDrain, FluidAction action) {
			return through.drain(maxDrain, action);
		}
	}
}
