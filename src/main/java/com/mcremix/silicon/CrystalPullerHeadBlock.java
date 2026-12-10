package com.mcremix.silicon;

import javax.annotation.Nullable;

import com.mcremix.registry.ModSilicon;
import com.simibubi.create.api.contraption.BlockMovementChecks;
import com.simibubi.create.api.contraption.BlockMovementChecks.CheckResult;
import com.simibubi.create.api.schematic.requirement.SpecialBlockItemRequirement;
import com.simibubi.create.content.kinetics.base.KineticBlock;
import com.simibubi.create.content.schematics.requirement.ItemRequirement;
import com.simibubi.create.foundation.block.IBE;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The Crystal Puller's pull chamber (0.116.0): a steel tube with a long window in its front, standing on the furnace
 * ({@link CrystalPullerBlock}), and the pull head on top of it, where a shaft comes in from above. The shaft turns the
 * seed rod hanging down through the tube, and the crystal on it, and draws them up as they turn, so the boule growing
 * out of the melt is seen rising through the window. It comes with the furnace and goes with it, and is no item of its
 * own; turning it slowly is the point: past the recipe's top speed (16 RPM) the crystal is melted back.
 */
public class CrystalPullerHeadBlock extends KineticBlock implements IBE<CrystalPullerHeadBlockEntity>,
	SpecialBlockItemRequirement {
	public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
	private static final VoxelShape SHAPE = Shapes.or(Block.box(1, 0, 1, 15, 2, 15), Block.box(2, 2, 2, 14, 13, 14),
		Block.box(1, 13, 1, 15, 16, 15));

	public CrystalPullerHeadBlock(Properties properties) {
		super(properties);
		registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder.add(FACING));
	}

	@Override
	public Axis getRotationAxis(BlockState state) {
		return Axis.Y;
	}

	/** Its shaft comes in at the top of the pull head and nowhere else. */
	@Override
	public boolean hasShaftTowards(LevelReader world, BlockPos pos, BlockState state, Direction face) {
		return face == Direction.UP;
	}

	@Override
	public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPE;
	}

	@Override
	public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
		return level.getBlockState(pos.below()).getBlock() instanceof CrystalPullerBlock;
	}

	/** Without its furnace under it, it is gone. */
	@Override
	public BlockState updateShape(BlockState state, Direction direction, BlockState neighbour, LevelAccessor level,
		BlockPos pos, BlockPos neighbourPos) {
		if (direction == Direction.DOWN && !(neighbour.getBlock() instanceof CrystalPullerBlock))
			return Blocks.AIR.defaultBlockState();
		return super.updateShape(state, direction, neighbour, level, pos, neighbourPos);
	}

	/** A hand on the pull chamber works the furnace, as on the furnace itself. */
	@Override
	public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
		BlockHitResult hit) {
		BlockPos below = pos.below();
		BlockState puller = level.getBlockState(below);
		if (!(puller.getBlock() instanceof CrystalPullerBlock block))
			return InteractionResult.PASS;
		return block.use(puller, level, below, player, hand, hit.withPosition(below));
	}

	/**
	 * Mined, it takes the furnace with it: in creative, or with a tool that could not mine the furnace, without a drop, as
	 * a door's lower half goes without one when its upper half is broken in creative.
	 */
	@Override
	public void playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
		BlockPos below = pos.below();
		BlockState puller = level.getBlockState(below);
		if (!level.isClientSide && puller.getBlock() instanceof CrystalPullerBlock) {
			if (player.isCreative() || !player.hasCorrectToolForDrops(puller)) {
				level.setBlock(below, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS);
				level.levelEvent(player, LevelEvent.PARTICLES_DESTROY_BLOCK, below, Block.getId(puller));
			} else
				level.destroyBlock(below, true, player);
		}
		super.playerWillDestroy(level, pos, state, player);
	}

	/** A wrench picks up the whole Crystal Puller, from either block. */
	@Override
	public InteractionResult onSneakWrenched(BlockState state, UseOnContext context) {
		BlockPos below = context.getClickedPos().below();
		BlockState puller = context.getLevel().getBlockState(below);
		if (!(puller.getBlock() instanceof CrystalPullerBlock block))
			return InteractionResult.PASS;
		BlockHitResult hit = new BlockHitResult(context.getClickLocation(), context.getClickedFace(), below,
			context.isInside());
		return block.onSneakWrenched(puller, new UseOnContext(context.getLevel(), context.getPlayer(),
			context.getHand(), context.getItemInHand(), hit));
	}

	@Override
	public InteractionResult onWrenched(BlockState state, UseOnContext context) {
		return InteractionResult.PASS;
	}

	@Override
	public ItemStack getCloneItemStack(BlockGetter level, BlockPos pos, BlockState state) {
		return new ItemStack(ModSilicon.CRYSTAL_PULLER.get());
	}

	/** A schematicannon puts it up for nothing: its furnace is what the schematic costs. */
	@Override
	public ItemRequirement getRequiredItems(BlockState state, @Nullable BlockEntity blockEntity) {
		return ItemRequirement.NONE;
	}

	@Override
	public BlockState rotate(BlockState state, Rotation rotation) {
		return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
	}

	@Override
	@SuppressWarnings("deprecation")
	public BlockState mirror(BlockState state, Mirror mirror) {
		return state.rotate(mirror.getRotation(state.getValue(FACING)));
	}

	@Override
	public boolean isPathfindable(BlockState state, BlockGetter level, BlockPos pos, PathComputationType type) {
		return false;
	}

	/** A contraption carries the furnace and its pull chamber together, the chamber stood on it as a torch is on a block. */
	public static void registerMovementChecks() {
		BlockMovementChecks.registerAttachedCheck((state, level, pos, direction) -> {
			if (state.getBlock() instanceof CrystalPullerHeadBlock)
				return CheckResult.of(direction == Direction.DOWN);
			if (state.getBlock() instanceof CrystalPullerBlock && direction == Direction.UP)
				return CheckResult.SUCCESS;
			return CheckResult.PASS;
		});
	}

	@Override
	public Class<CrystalPullerHeadBlockEntity> getBlockEntityClass() {
		return CrystalPullerHeadBlockEntity.class;
	}

	@Override
	public BlockEntityType<? extends CrystalPullerHeadBlockEntity> getBlockEntityType() {
		return ModSilicon.CRYSTAL_PULLER_HEAD_BE.get();
	}
}
