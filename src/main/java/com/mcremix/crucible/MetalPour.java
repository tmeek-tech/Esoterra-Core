package com.mcremix.crucible;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import com.mcremix.fluids.MoltenMetal;
import com.mcremix.fluids.Spills;
import com.simibubi.create.content.kinetics.belt.behaviour.TransportedItemStackHandlerBehaviour;
import com.simibubi.create.content.kinetics.belt.behaviour.TransportedItemStackHandlerBehaviour.TransportedResult;
import com.simibubi.create.content.kinetics.belt.transport.TransportedItemStack;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;

/**
 * A stream of molten metal falling from a lip onto what is under it (0.53.0; the crucible's own since 0.12.0): the
 * crucible's, a blast furnace's taphole and a Bessemer converter's mouth all pour so. The stream falls down a column
 * onto the first thing in its way, and that takes what it can: sand molds, set down or on a depot or belt, fill and
 * set there; a crucible, a converter, a tank or a basin take it in.
 */
public final class MetalPour {
	/** How far a stream falls looking for something to land on. */
	public static final int MAX_FALL = 16;
	/** How near the middle of a depot or belt a mold must be to be under the stream. */
	private static final float UNDER_STREAM = .3f;

	private MetalPour() {}

	/** The first thing in the stream's way, looking down the column from its top, or null if it falls all the way. */
	@Nullable
	public static BlockPos landing(Level level, BlockPos column) {
		BlockPos at = column;
		for (int i = 0; i < MAX_FALL; i++, at = at.below())
			if (!level.getBlockState(at).getCollisionShape(level, at).isEmpty())
				return at;
		return null;
	}

	/**
	 * How high up a block the stream lands, in blocks: on top of it, or in the runner of a sand mold turned to a stream
	 * running out {@code pours}, below its rim.
	 */
	public static double top(Level level, BlockPos pos, Direction pours) {
		BlockState state = level.getBlockState(pos);
		if (state.getBlock() instanceof SandMoldBlock mold && state.getValue(SandMoldBlock.FACING) == pours.getOpposite())
			return mold.runnerFloor();
		VoxelShape shape = state.getCollisionShape(level, pos);
		return shape.isEmpty() ? 0 : shape.max(Axis.Y);
	}

	/**
	 * Whatever the stream lands on takes what it can: molds on a depot or belt, a crucible (not {@code from}, the one
	 * pouring), or what takes fluid from above, as a tank, basin, converter or sand mold set down does. Returns how much.
	 */
	public static int catchAt(Level level, BlockPos solid, FluidStack poured, @Nullable CrucibleBlockEntity from) {
		if (poured.isEmpty())
			return 0;
		if (level.getBlockEntity(solid) instanceof CrucibleBlockEntity other) {
			CrucibleBlockEntity into = other.controller();
			return into == null || into == from ? 0 : into.add(poured.copy());
		}
		TransportedItemStackHandlerBehaviour molds =
			BlockEntityBehaviour.get(level, solid, TransportedItemStackHandlerBehaviour.TYPE);
		if (molds != null)
			return cast(molds, poured);
		BlockEntity be = level.getBlockEntity(solid);
		if (be == null)
			return 0;
		return be.getCapability(ForgeCapabilities.FLUID_HANDLER, Direction.UP)
			.map(tank -> tank.fill(poured.copy(), FluidAction.EXECUTE)).orElse(0);
	}

	/** Fills a sand mold under the stream, one at a time; one of a stack is taken off it to fill. */
	private static int cast(TransportedItemStackHandlerBehaviour handler, FluidStack poured) {
		MoltenMetal metal = MoltenMetal.of(poured);
		if (metal == null)
			return 0;
		int[] taken = { 0 };
		handler.handleCenteredProcessingOnAllItems(UNDER_STREAM, t -> {
			if (taken[0] > 0 || !(t.stack.getItem() instanceof SandMoldItem mold) || SandMoldItem.cooling(t.stack) > 0)
				return null;
			if (t.stack.getCount() == 1) {
				taken[0] = mold.fill(t.stack, metal, poured.getAmount());
				if (taken[0] > 0) {
					t.lockedExternally = true;
					handler.blockEntity.setChanged();
				}
				return null;
			}
			TransportedItemStack one = t.copy();
			one.stack = t.stack.copyWithCount(1);
			taken[0] = mold.fill(one.stack, metal, poured.getAmount());
			if (taken[0] == 0)
				return null;
			TransportedItemStack rest = t.copy();
			rest.stack = t.stack.copyWithCount(t.stack.getCount() - 1);
			return TransportedResult.convertToAndLeaveHeld(List.of(rest), one);
		});
		return taken[0];
	}

	/** Full molds under the stream set, held where they are, and break out once they have. */
	public static void tendMolds(Level level, @Nullable BlockPos solid) {
		TransportedItemStackHandlerBehaviour handler = solid == null ? null
			: BlockEntityBehaviour.get(level, solid, TransportedItemStackHandlerBehaviour.TYPE);
		if (handler == null)
			return;
		handler.handleCenteredProcessingOnAllItems(UNDER_STREAM, t -> {
			if (!(t.stack.getItem() instanceof SandMoldItem mold) || SandMoldItem.cooling(t.stack) <= 0)
				return null;
			t.lockedExternally = true;
			if (!SandMoldItem.cool(t.stack)) {
				handler.blockEntity.setChanged();
				return null;
			}
			SandMoldItem.hiss(level, handler.getWorldPositionOf(t));
			List<TransportedItemStack> out = new ArrayList<>();
			for (ItemStack stack : mold.breakOut(t.stack)) {
				TransportedItemStack piece = t.copy();
				piece.stack = stack;
				piece.lockedExternally = false;
				out.add(piece);
			}
			return TransportedResult.convertTo(out);
		});
	}

	/**
	 * Metal spilt where a stream lands, as a crucible or a converter tipped over nothing that takes it spills it: set
	 * down a bucket at a time where it landed, so a big pour runs and a small one sets.
	 */
	public static final class Spill {
		private FluidStack fluid = FluidStack.EMPTY;
		@Nullable
		private BlockPos at;

		/** Spills {@code poured} at {@code at}, under a stream that falls from the height {@code lip}. */
		public void add(Level level, BlockPos at, FluidStack poured, int lip) {
			if (!fluid.isEmpty() && (!at.equals(this.at) || !fluid.isFluidEqual(poured)))
				flush(level, lip);
			if (fluid.isEmpty()) {
				fluid = poured.copy();
				this.at = at;
			} else
				fluid.grow(poured.getAmount());
			while (fluid.getAmount() >= MoltenMetal.SOURCE) {
				Spills.spill(level, spots(lip), new FluidStack(fluid, MoltenMetal.SOURCE));
				fluid.shrink(MoltenMetal.SOURCE);
			}
		}

		/** What has spilt short of a bucket sets where it landed. */
		public void flush(Level level, int lip) {
			if (!fluid.isEmpty() && at != null)
				Spills.spill(level, spots(lip), fluid);
			fluid = FluidStack.EMPTY;
			at = null;
		}

		/** Where spilt metal can go, lowest first: where it landed, and up the stream to the lip if that is taken. */
		private List<BlockPos> spots(int lip) {
			List<BlockPos> spots = new ArrayList<>(List.of(at));
			for (BlockPos up = at.above(); up.getY() <= lip; up = up.above())
				spots.add(up);
			return spots;
		}

		public void write(CompoundTag tag) {
			if (!fluid.isEmpty() && at != null) {
				tag.put("Spill", fluid.writeToNBT(new CompoundTag()));
				tag.put("SpillAt", NbtUtils.writeBlockPos(at));
			}
		}

		public void read(CompoundTag tag) {
			fluid = tag.contains("Spill") ? FluidStack.loadFluidStackFromNBT(tag.getCompound("Spill"))
				: FluidStack.EMPTY;
			at = tag.contains("SpillAt") ? NbtUtils.readBlockPos(tag.getCompound("SpillAt")) : null;
		}
	}

	/**
	 * Something that pours a stream of metal down a column, so a sand mold set down in that column turns its runner to
	 * it: a crucible, a blast furnace's hearth, a Bessemer converter.
	 */
	public interface Spout {
		/** The column its stream falls down, from where it leaves the lip; null if this block pours nothing. */
		@Nullable
		BlockPos pourColumn();

		/** The way the stream runs out of it. */
		Direction pourFacing();
	}
}
