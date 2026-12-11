package com.mcremix.earths;

import java.util.EnumMap;
import java.util.Map;

import javax.annotation.Nullable;

import com.mcremix.registry.ModEarths;
import com.simibubi.create.foundation.block.IBE;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FaceAttachedHorizontalDirectionalBlock;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A sacrificial anode (0.122.0, the element goal's second stage; design/periodic-table.md's uses table): a bar of
 * magnesium or zinc cast round a steel strap, bolted to a block as a button is, on a floor, a wall or a ceiling. Bolted
 * to iron or steel, it corrodes in the iron's place: iron and steel joined to that block through iron and steel, out to
 * its metal's reach, stays bright where it would rust ({@link SacrificialAnodes}), and the anode is eaten away instead,
 * in four looks, until nothing is left of it. It works underwater, where hull anodes do, so it can be waterlogged.
 */
public class SacrificialAnodeBlock extends FaceAttachedHorizontalDirectionalBlock
	implements IBE<SacrificialAnodeBlockEntity>, SimpleWaterloggedBlock {
	/** How far it is eaten: 0 fresh, 1 pitted, 2 half gone, 3 nearly gone; eaten past 3, it is gone. */
	public static final IntegerProperty WEAR = IntegerProperty.create("wear", 0, 3);
	/**
	 * Whether it sits lower, its feet down on a pipe or shaft whose top is below its block's face (0.122.0: on a pipe
	 * it floated a gap above it in a dev client).
	 */
	public static final BooleanProperty SUNK = BooleanProperty.create("sunk");
	/** How much lower a sunk anode sits, in pixels: a pipe's top is 4 below its block's face, a shaft's 6. */
	static final int SINK = 4;
	public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
	/** Its looks, fresh to nearly gone: each takes a quarter of its life. */
	public static final int LOOKS = 4;

	/**
	 * Its boxes lying on a floor with its bar running east and west, in pixels (x0, y0, z0, x1, y1, z1), by wear, as
	 * tools/gen_earths.py models it: two iron feet, and the bar on them, chamfered by a narrower course on top. Eaten,
	 * the bar shrinks round its strap. The model's feet also reach down into what it's bolted to, standing it on a pipe
	 * or shaft; the shape keeps to its own block.
	 */
	static final double[][][] BOXES = {
		{ { 3, 0, 7, 5, 2, 9 }, { 11, 0, 7, 13, 2, 9 }, { 2, 2, 5, 14, 5, 11 }, { 3, 5, 6, 13, 6, 10 } },
		{ { 3, 0, 7, 5, 2, 9 }, { 11, 0, 7, 13, 2, 9 }, { 2, 2, 5, 14, 5, 11 }, { 3, 5, 6, 13, 6, 10 } },
		{ { 3, 0, 7, 5, 2, 9 }, { 11, 0, 7, 13, 2, 9 }, { 3, 2, 6, 13, 4, 10 }, { 4, 4, 7, 12, 5, 9 } },
		{ { 3, 0, 7, 5, 2, 9 }, { 11, 0, 7, 13, 2, 9 }, { 4, 2, 6, 12, 4, 10 }, { 2, 2, 7, 4, 3, 9 },
			{ 12, 2, 7, 14, 3, 9 } },
	};
	/** Its shapes by face, facing, sunk (1) or not (0), and wear. */
	private static final Map<AttachFace, Map<Direction, VoxelShape[][]>> SHAPES = new EnumMap<>(AttachFace.class);

	static {
		for (AttachFace face : AttachFace.values()) {
			Map<Direction, VoxelShape[][]> byFacing = new EnumMap<>(Direction.class);
			for (Direction facing : Direction.Plane.HORIZONTAL) {
				VoxelShape[][] bySink = new VoxelShape[2][BOXES.length];
				for (int sunk = 0; sunk < 2; sunk++)
					for (int wear = 0; wear < BOXES.length; wear++) {
						VoxelShape shape = Shapes.empty();
						for (double[] box : BOXES[wear]) {
							// a sunk one's boxes lower, what goes below its block left out: the shape keeps to its block
							double[] lowered = box.clone();
							lowered[1] = Math.max(0, box[1] - sunk * SINK);
							lowered[4] = box[4] - sunk * SINK;
							if (lowered[4] > lowered[1])
								shape = Shapes.or(shape, turned(lowered, face, facing));
						}
						bySink[sunk][wear] = shape.optimize();
					}
				byFacing.put(facing, bySink);
			}
			SHAPES.put(face, byFacing);
		}
	}

	public final AnodeMetal metal;

	public SacrificialAnodeBlock(Properties properties, AnodeMetal metal) {
		super(properties);
		this.metal = metal;
		registerDefaultState(stateDefinition.any().setValue(FACE, AttachFace.WALL).setValue(FACING, Direction.NORTH)
			.setValue(WEAR, 0).setValue(SUNK, false).setValue(WATERLOGGED, false));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACE, FACING, WEAR, SUNK, WATERLOGGED);
	}

	/**
	 * A floor model's box turned as the block's state turns its model, as vanilla's buttons are turned (x by 90 for a
	 * wall and 180 for a ceiling, then y by the facing).
	 */
	public static VoxelShape turned(double[] box, AttachFace face, Direction facing) {
		double[][] corners = new double[8][];
		int i = 0;
		for (int a = 0; a < 2; a++)
			for (int b = 0; b < 2; b++)
				for (int c = 0; c < 2; c++)
					corners[i++] = new double[] { box[a * 3], box[1 + b * 3], box[2 + c * 3] };
		int yTurns = switch (face) {
			case FLOOR, WALL -> facing.get2DDataValue() + 2;
			case CEILING -> facing.get2DDataValue();
		};
		double[] min = { 16, 16, 16 }, max = { 0, 0, 0 };
		for (double[] p : corners) {
			double x = p[0], y = p[1], z = p[2];
			if (face == AttachFace.WALL) {
				double ny = z, nz = 16 - y;
				y = ny;
				z = nz;
			} else if (face == AttachFace.CEILING) {
				y = 16 - y;
				z = 16 - z;
			}
			// get2DDataValue: south 0, west 1, north 2, east 3; north turns 0 times, east once, south twice, west
			// three times (a ceiling's facing turns two more, as vanilla's buttons do)
			for (int t = 0; t < (yTurns % 4); t++) {
				double nx = 16 - z, nz = x;
				x = nx;
				z = nz;
			}
			for (int k = 0; k < 3; k++) {
				double v = k == 0 ? x : k == 1 ? y : z;
				min[k] = Math.min(min[k], v);
				max[k] = Math.max(max[k], v);
			}
		}
		return Block.box(min[0], min[1], min[2], max[0], max[1], max[2]);
	}

	@Override
	@SuppressWarnings("deprecation")
	public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPES.get(state.getValue(FACE)).get(state.getValue(FACING))[state.getValue(SUNK) ? 1 : 0]
			[state.getValue(WEAR)];
	}

	@Override
	@SuppressWarnings("deprecation")
	public boolean isPathfindable(BlockState state, BlockGetter level, BlockPos pos, PathComputationType type) {
		return false;
	}

	@Override
	@Nullable
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		BlockState state = super.getStateForPlacement(context);
		if (state == null)
			return null;
		state = state.setValue(WATERLOGGED,
			context.getLevel().getFluidState(context.getClickedPos()).getType() == Fluids.WATER);
		return state.setValue(SUNK, sunk(context.getLevel(), context.getClickedPos(), state));
	}

	/** Whether the face it's bolted to isn't whole, as a pipe's or a shaft's isn't, so it sits down onto it. */
	public static boolean sunk(BlockGetter level, BlockPos pos, BlockState state) {
		BlockPos mount = mount(state, pos);
		return !level.getBlockState(mount).isFaceSturdy(level, mount, getConnectedDirection(state));
	}

	@Override
	@SuppressWarnings("deprecation")
	public BlockState updateShape(BlockState state, Direction side, BlockState neighbour, LevelAccessor level,
		BlockPos pos, BlockPos neighbourPos) {
		if (state.getValue(WATERLOGGED))
			level.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
		BlockState updated = super.updateShape(state, side, neighbour, level, pos, neighbourPos);
		// what it's bolted to changed shape (a pipe turned into a casing, say): sit on its new face
		if (updated.is(this) && neighbourPos.equals(mount(updated, pos)))
			updated = updated.setValue(SUNK, sunk(level, pos, updated));
		return updated;
	}

	@Override
	@SuppressWarnings("deprecation")
	public FluidState getFluidState(BlockState state) {
		return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
	}

	/**
	 * It bolts onto anything a button could go on, and onto iron and steel of any shape besides: a pipe, a shaft or a
	 * bracket, whose faces aren't whole.
	 */
	@Override
	@SuppressWarnings("deprecation")
	public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
		return super.canSurvive(state, level, pos) || SacrificialAnodes.conducts(level.getBlockState(mount(state, pos)));
	}

	/** The block it is bolted to: the one behind it, under it on a floor, over it on a ceiling. */
	public static BlockPos mount(BlockState state, BlockPos pos) {
		return pos.relative(getConnectedDirection(state).getOpposite());
	}

	/**
	 * It took a step of rust in the iron's place: now and then that eats it a look further, and eaten past its last look
	 * it is gone, with a fizz, leaving the water it stood in.
	 */
	public void wear(ServerLevel level, BlockPos pos, BlockState state, RandomSource random) {
		if (random.nextFloat() >= metal.wearChance())
			return;
		int wear = state.getValue(WEAR);
		if (wear < LOOKS - 1) {
			level.setBlock(pos, state.setValue(WEAR, wear + 1), Block.UPDATE_ALL);
			return;
		}
		level.setBlock(pos, state.getValue(WATERLOGGED) ? Blocks.WATER.defaultBlockState()
			: Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
		level.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.4f, 1.6f);
		level.sendParticles(ParticleTypes.WHITE_ASH, pos.getX() + .5, pos.getY() + .5, pos.getZ() + .5, 12, .25, .25,
			.25, 0.01);
	}

	@Override
	public Class<SacrificialAnodeBlockEntity> getBlockEntityClass() {
		return SacrificialAnodeBlockEntity.class;
	}

	@Override
	public BlockEntityType<? extends SacrificialAnodeBlockEntity> getBlockEntityType() {
		return ModEarths.ANODE_BE.get();
	}
}
