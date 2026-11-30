package com.mcremix.lab;

import com.simibubi.create.content.equipment.wrench.IWrenchable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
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
 * and only the lowest keeps its base ({@link #BASE}): one with a bench under it, empty or holding glass, has none. One
 * with nothing under it hangs from a bench beside it, with no base ({@link BenchSupport#HANG}), and a bench nothing
 * holds up comes down, as scaffolding does ({@link BenchSupport}).
 */
public class LabBenchBlock extends Block implements IWrenchable {
	/** Whether it stands on its own andesite casing base: it does on anything but a bench, air or a liquid. */
	public static final BooleanProperty BASE = BooleanProperty.create("base");
	/** Which bench beside it it hangs from, with nothing under it. */
	public static final EnumProperty<BenchSupport.Hang> HANG = BenchSupport.HANG;
	/** The rod up the base's back corner, a little thicker than drawn so it is easy to click. */
	static final VoxelShape ROD = Block.box(12, 0, 12, 14, 16, 14);
	/** The casing base under it all, smaller than the block (Taran, 2026-11-30). */
	static final VoxelShape PLATE = Block.box(2, 0, 2, 14, 1, 14);
	private static final VoxelShape WITH_BASE = Shapes.or(ROD, PLATE);

	public LabBenchBlock(Properties properties) {
		super(properties);
		registerDefaultState(defaultBlockState().setValue(BASE, true).setValue(HANG, BenchSupport.Hang.NONE));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder.add(BASE, HANG));
	}

	/** Whether {@code state} is a bench: an empty one, or lab glass in one. */
	public static boolean isBench(BlockState state) {
		return state.getBlock() instanceof LabBenchBlock
			|| state.getBlock() instanceof LabGlassBlock && state.getValue(LabGlassBlock.BENCH);
	}

	/** The rod, and the base if it has one, as a shape to add to what stands in it. */
	public static VoxelShape shape(boolean base) {
		return base ? WITH_BASE : ROD;
	}

	/** Set down on its base, on a bench, or, with nothing under it, hanging from the bench beside it. */
	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		return BenchSupport.of(context.getLevel(), context.getClickedPos()).shape(defaultBlockState());
	}

	/** Only where something holds it up: on a block, on a bench, or beside a bench near enough to hang from. */
	@Override
	public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
		return BenchSupport.held(level, pos);
	}

	@Override
	public BlockState updateShape(BlockState state, Direction direction, BlockState neighbour, LevelAccessor level,
		BlockPos pos, BlockPos neighbourPos) {
		return BenchSupport.reshape(state, direction, level, pos);
	}

	/** Turned as a structure or contraption turns it, its bar still running to the bench it hangs from. */
	@Override
	public BlockState rotate(BlockState state, Rotation rotation) {
		return state.setValue(HANG, state.getValue(HANG).rotate(rotation));
	}

	@Override
	public BlockState mirror(BlockState state, Mirror mirror) {
		return state.setValue(HANG, state.getValue(HANG).mirror(mirror));
	}

	/** Set down where nothing holds it, as a piston or contraption may, it comes down once the tick is over. */
	@Override
	public void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moving) {
		super.onPlace(state, level, pos, old, moving);
		if (!old.is(this))
			BenchSupport.fall(level, pos);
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
