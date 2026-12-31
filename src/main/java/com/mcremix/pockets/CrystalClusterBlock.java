package com.mcremix.pockets;

import javax.annotation.Nullable;

import com.simibubi.create.api.schematic.requirement.SpecialBlockItemRequirement;
import com.simibubi.create.content.schematics.requirement.ItemRequirement;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Crystals of one mineral standing on a face of the rock in a pocket, floor, wall or roof (0.170.0): a crust of small
 * ones, a fair cluster, or the big ones of the pocket's heart, which reach well out of their block. They shine a little,
 * so a pocket shows itself the moment its wall is broken, and glint. A cluster used on one of its own kind makes it a size
 * bigger, as a candle joins candles, so what Silk Touch brings home can be built back up. Models, loot and text come from
 * tools/gen_pockets.py, their shapes from tools/shape_pockets.py.
 */
public class CrystalClusterBlock extends Block implements SimpleWaterloggedBlock, SpecialBlockItemRequirement {
	public static final int MAX_SIZE = 3;
	public static final IntegerProperty SIZE = IntegerProperty.create("size", 1, MAX_SIZE);
	public static final DirectionProperty FACING = BlockStateProperties.FACING;
	public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;

	/** How far each size stands out of the rock and how far in from its block's sides it keeps, in pixels. */
	private static final int[] HEIGHT = { 4, 9, 16 }, INSET = { 1, 2, 3 };
	private static final VoxelShape[][] SHAPES = shapes();

	/** The colour these glint in. */
	private final int glint;

	public CrystalClusterBlock(Properties properties, int glint) {
		super(properties);
		this.glint = glint;
		registerDefaultState(stateDefinition.any().setValue(SIZE, 1).setValue(FACING, Direction.UP)
			.setValue(WATERLOGGED, false));
	}

	/** The light each size gives: enough between them to see a pocket's far wall by. */
	public static int light(BlockState state) {
		return 1 + 3 * state.getValue(SIZE);
	}

	private static VoxelShape[][] shapes() {
		VoxelShape[][] shapes = new VoxelShape[MAX_SIZE][6];
		for (int n = 0; n < MAX_SIZE; n++) {
			int h = HEIGHT[n], i = INSET[n], o = 16 - i;
			shapes[n][Direction.UP.ordinal()] = box(i, 0, i, o, h, o);
			shapes[n][Direction.DOWN.ordinal()] = box(i, 16 - h, i, o, 16, o);
			shapes[n][Direction.NORTH.ordinal()] = box(i, i, 16 - h, o, o, 16);
			shapes[n][Direction.SOUTH.ordinal()] = box(i, i, 0, o, o, h);
			shapes[n][Direction.EAST.ordinal()] = box(0, i, i, h, o, o);
			shapes[n][Direction.WEST.ordinal()] = box(16 - h, i, i, 16, o, o);
		}
		return shapes;
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(SIZE, FACING, WATERLOGGED);
	}

	@Override
	public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPES[state.getValue(SIZE) - 1][state.getValue(FACING).ordinal()];
	}

	@Override
	public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
		Direction facing = state.getValue(FACING);
		BlockPos rock = pos.relative(facing.getOpposite());
		return level.getBlockState(rock).isFaceSturdy(level, rock, facing);
	}

	/** One used on a cluster of its kind makes it a size bigger; anywhere else a small one stands on the face clicked. */
	@Override
	@Nullable
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		BlockPos pos = context.getClickedPos();
		BlockState here = context.getLevel().getBlockState(pos);
		if (here.is(this))
			return here.setValue(SIZE, Math.min(MAX_SIZE, here.getValue(SIZE) + 1));
		BlockState state = defaultBlockState().setValue(FACING, context.getClickedFace())
			.setValue(WATERLOGGED, context.getLevel().getFluidState(pos).getType() == Fluids.WATER);
		return state.canSurvive(context.getLevel(), pos) ? state : null;
	}

	@Override
	public boolean canBeReplaced(BlockState state, BlockPlaceContext context) {
		if (!context.isSecondaryUseActive() && context.getItemInHand().is(asItem()) && state.getValue(SIZE) < MAX_SIZE)
			return true;
		return super.canBeReplaced(state, context);
	}

	@Override
	public BlockState updateShape(BlockState state, Direction side, BlockState neighbour, LevelAccessor level, BlockPos pos,
		BlockPos neighbourPos) {
		if (state.getValue(WATERLOGGED))
			level.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
		if (side == state.getValue(FACING).getOpposite() && !state.canSurvive(level, pos))
			return Blocks.AIR.defaultBlockState();
		return super.updateShape(state, side, neighbour, level, pos, neighbourPos);
	}

	@Override
	public FluidState getFluidState(BlockState state) {
		return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
	}

	/** They ring when an arrow hits them, as amethyst does. */
	@Override
	public void onProjectileHit(Level level, BlockState state, BlockHitResult hit, Projectile projectile) {
		if (!level.isClientSide)
			level.playSound(null, hit.getBlockPos(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1,
				0.5f + level.random.nextFloat() * 1.2f);
	}

	@Override
	public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
		if (random.nextInt(4) < state.getValue(SIZE))
			Glints.on(level, state.getShape(level, pos).bounds().move(pos), random, glint);
	}

	@Override
	public BlockState rotate(BlockState state, Rotation rotation) {
		return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
	}

	@Override
	public BlockState mirror(BlockState state, Mirror mirror) {
		return state.rotate(mirror.getRotation(state.getValue(FACING)));
	}

	/** A schematicannon lays an item for each size it is. */
	@Override
	public ItemRequirement getRequiredItems(BlockState state, @Nullable BlockEntity blockEntity) {
		return new ItemRequirement(ItemRequirement.ItemUseType.CONSUME, new ItemStack(asItem(), state.getValue(SIZE)));
	}
}
