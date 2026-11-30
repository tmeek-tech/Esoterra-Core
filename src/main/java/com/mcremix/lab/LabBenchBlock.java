package com.mcremix.lab;

import com.simibubi.create.content.equipment.wrench.IWrenchable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A lab bench (Taran, 2026-11-30: "Add a bench block that holds glassware. It should have a base that's textured like
 * andesite casing unless it's placed on top of another bench"): the black iron rod lab glass is clamped to, standing on
 * a small andesite casing base, twelve pixels square. Glass clicked onto it goes into it, as one block
 * ({@link LabGlassBlock#BENCH}), its clamp gripping the glass, and an empty hand lifts the glass back out, leaving the
 * bench. Every piece goes in, a hand flask too ({@link FlaskBlock}). Benches stack, the rod running up through them,
 * and only the lowest keeps its base ({@link #BASE}): one with a bench under it, empty or holding glass, has none.
 */
public class LabBenchBlock extends Block implements IWrenchable {
	/** Whether it stands on its own andesite casing base: it does unless a bench is under it. */
	public static final BooleanProperty BASE = BooleanProperty.create("base");
	/** The rod up the base's back corner, a little thicker than drawn so it is easy to click. */
	static final VoxelShape ROD = Block.box(12, 0, 12, 14, 16, 14);
	/** The casing base under it all, smaller than the block (Taran, 2026-11-30). */
	static final VoxelShape PLATE = Block.box(2, 0, 2, 14, 1, 14);
	private static final VoxelShape WITH_BASE = Shapes.or(ROD, PLATE);

	public LabBenchBlock(Properties properties) {
		super(properties);
		registerDefaultState(defaultBlockState().setValue(BASE, true));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder.add(BASE));
	}

	/** Whether {@code state} is a bench: an empty one, or lab glass in one. */
	public static boolean isBench(BlockState state) {
		return state.getBlock() instanceof LabBenchBlock
			|| state.getBlock() instanceof LabGlassBlock && state.getValue(LabGlassBlock.BENCH);
	}

	/** Whether a bench at {@code pos} stands on its own base: it does unless a bench is under it. */
	public static boolean baseAt(BlockGetter level, BlockPos pos) {
		return !isBench(level.getBlockState(pos.below()));
	}

	/** The rod, and the base if it has one, as a shape to add to what stands in it. */
	public static VoxelShape shape(boolean base) {
		return base ? WITH_BASE : ROD;
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		return defaultBlockState().setValue(BASE, baseAt(context.getLevel(), context.getClickedPos()));
	}

	@Override
	public BlockState updateShape(BlockState state, Direction direction, BlockState neighbour, LevelAccessor level,
		BlockPos pos, BlockPos neighbourPos) {
		return direction == Direction.DOWN ? state.setValue(BASE, !isBench(neighbour)) : state;
	}

	/** Lab glass clicked onto it goes into it, in its place, rather than beside it. */
	@Override
	public boolean canBeReplaced(BlockState state, BlockPlaceContext context) {
		return context.getItemInHand().getItem() instanceof BlockItem item && item.getBlock() instanceof LabGlassBlock;
	}

	/**
	 * Picked out as a whole block, so glass clicked anywhere at an empty bench goes into it, not past its thin rod and
	 * base onto whatever is behind; walked into, it is just its rod and base.
	 */
	@Override
	public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return Shapes.block();
	}

	@Override
	public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return shape(state.getValue(BASE));
	}

	@Override
	public boolean isPathfindable(BlockState state, BlockGetter level, BlockPos pos, PathComputationType type) {
		return false;
	}

	@Override
	public boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
		return true;
	}
}
