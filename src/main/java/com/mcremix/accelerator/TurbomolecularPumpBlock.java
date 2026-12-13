package com.mcremix.accelerator;

import com.mcremix.registry.ModAccelerator;
import com.simibubi.create.content.kinetics.base.HorizontalKineticBlock;
import com.simibubi.create.foundation.block.IBE;

import net.createmod.catnip.math.VoxelShaper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A Turbomolecular Pump (0.135.0, card 145's pick: turbo pumps on shafts at 256 RPM, none needed on the moon): a stack
 * of slanted titanium rotor blades spun so fast that they bat gas molecules out of what they face, down to a vacuum
 * thin enough for a beam to go round a cyclotron millions of times without hitting anything. Its inlet flange faces
 * the way it does, onto one of a magnet's two back ports; its shaft goes in at the back. It has to turn at
 * {@link CyclotronBlockEntity#PUMP_SPEED} RPM at least.
 */
public class TurbomolecularPumpBlock extends HorizontalKineticBlock implements IBE<TurbomolecularPumpBlockEntity> {
	private static final VoxelShaper SHAPE = VoxelShaper.forHorizontal(Shapes.or(box(2, 2, 0, 14, 14, 2),
		box(3, 3, 2, 13, 13, 12), box(4, 4, 12, 12, 12, 16)), Direction.NORTH);

	public TurbomolecularPumpBlock(Properties properties) {
		super(properties);
	}

	/**
	 * Clicking the side of a block points its inlet into it, so one placed against a magnet's back port pumps it. Placed
	 * on the ground it points the way its placer looks; sneaking turns it round.
	 */
	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		Direction clicked = context.getClickedFace();
		Direction facing = clicked.getAxis().isHorizontal() ? clicked.getOpposite() : context.getHorizontalDirection();
		if (context.getPlayer() != null && context.getPlayer().isShiftKeyDown())
			facing = facing.getOpposite();
		return defaultBlockState().setValue(HORIZONTAL_FACING, facing);
	}

	@Override
	public Axis getRotationAxis(BlockState state) {
		return state.getValue(HORIZONTAL_FACING).getAxis();
	}

	@Override
	public boolean hasShaftTowards(LevelReader world, BlockPos pos, BlockState state, Direction face) {
		return face == state.getValue(HORIZONTAL_FACING).getOpposite();
	}

	@Override
	protected boolean areStatesKineticallyEquivalent(BlockState oldState, BlockState newState) {
		return super.areStatesKineticallyEquivalent(oldState, newState)
			&& oldState.getValue(HORIZONTAL_FACING) == newState.getValue(HORIZONTAL_FACING);
	}

	@Override
	public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPE.get(state.getValue(HORIZONTAL_FACING));
	}

	@Override
	public boolean isPathfindable(BlockState state, BlockGetter level, BlockPos pos, PathComputationType type) {
		return false;
	}

	@Override
	public Class<TurbomolecularPumpBlockEntity> getBlockEntityClass() {
		return TurbomolecularPumpBlockEntity.class;
	}

	@Override
	public BlockEntityType<? extends TurbomolecularPumpBlockEntity> getBlockEntityType() {
		return ModAccelerator.TURBOMOLECULAR_PUMP_BE.get();
	}
}
