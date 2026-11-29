package com.mcremix.car;

import java.util.List;

import com.mcremix.fluids.Chemical;
import com.simibubi.create.content.fluids.FluidFX;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;

/**
 * A tree tap at work (0.48.0). From a living tree (its trunk topped with leaves that grew there, not placed ones) it
 * drips {@link #PER_DRIP} mB of latex every {@link #DRIP_TICKS} ticks into what stands under it, as a basin or a tank
 * takes fluid from above: a mB a second. With nothing there to take it, it drips onto the ground and is lost.
 */
public class TreeTapBlockEntity extends SmartBlockEntity {
	public static final int PER_DRIP = 5, DRIP_TICKS = 100;
	/** How far up a trunk is looked for its leaves: a giant jungle tree's, and a bit. */
	private static final int TRUNK = 40;

	private int timer;
	/** Whether the tree it is in lives, as last looked; looked again every so often, as trees are cut down. */
	private boolean living;
	private int looked = -1;

	public TreeTapBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	@Override
	public void addBehaviours(List<BlockEntityBehaviour> behaviours) {}

	@Override
	public void tick() {
		super.tick();
		if (level == null)
			return;
		if (level.isClientSide) {
			if (living && level.random.nextInt(25) == 0)
				drip();
			return;
		}
		if (looked < 0 || level.getGameTime() - looked > 400) {
			looked = (int) level.getGameTime();
			boolean now = alive();
			if (now != living) {
				living = now;
				sendData();
			}
		}
		if (!living || ++timer < DRIP_TICKS)
			return;
		timer = 0;
		BlockEntity below = level.getBlockEntity(worldPosition.below());
		if (below == null)
			return;
		IFluidHandler handler = below.getCapability(ForgeCapabilities.FLUID_HANDLER, Direction.UP).orElse(null);
		if (handler != null)
			handler.fill(Chemical.LATEX.stack(PER_DRIP), IFluidHandler.FluidAction.EXECUTE);
	}

	/** A drop of latex falls from the spout's lip. */
	private void drip() {
		Direction facing = getBlockState().getValue(TreeTapBlock.FACING);
		double x = worldPosition.getX() + 0.5 - facing.getStepX() * 0.5 + facing.getStepX() * 0.32;
		double z = worldPosition.getZ() + 0.5 - facing.getStepZ() * 0.5 + facing.getStepZ() * 0.32;
		FluidStack latex = Chemical.LATEX.stack(1000);
		level.addParticle(FluidFX.getDrippingParticle(latex), x, worldPosition.getY() + 0.36, z, 0, 0, 0);
	}

	/** Whether the tree it is in lives: its trunk goes up into leaves that grew on it. */
	public boolean alive() {
		Direction facing = getBlockState().getValue(TreeTapBlock.FACING);
		BlockPos log = worldPosition.relative(facing.getOpposite());
		if (!TreeTapBlock.tappable(level.getBlockState(log)))
			return false;
		BlockPos.MutableBlockPos at = log.mutable();
		int top = log.getY();
		for (int i = 0; i < TRUNK && level.getBlockState(at.move(Direction.UP)).is(BlockTags.LOGS); i++)
			top = at.getY();
		// leaves that grew there, near the trunk's top
		BlockPos.MutableBlockPos near = new BlockPos.MutableBlockPos();
		for (int dy = -2; dy <= 3; dy++)
			for (int dx = -3; dx <= 3; dx++)
				for (int dz = -3; dz <= 3; dz++) {
					BlockState state = level.getBlockState(near.set(log.getX() + dx, top + dy, log.getZ() + dz));
					if (state.is(BlockTags.LEAVES) && state.hasProperty(LeavesBlock.PERSISTENT)
						&& !state.getValue(LeavesBlock.PERSISTENT))
						return true;
				}
		return false;
	}

	public boolean living() {
		return living;
	}

	@Override
	protected void write(CompoundTag tag, boolean clientPacket) {
		super.write(tag, clientPacket);
		tag.putBoolean("Living", living);
		if (!clientPacket)
			tag.putInt("Timer", timer);
	}

	@Override
	protected void read(CompoundTag tag, boolean clientPacket) {
		super.read(tag, clientPacket);
		living = tag.getBoolean("Living");
		if (!clientPacket)
			timer = tag.getInt("Timer");
	}
}
