package com.mcremix.decor;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import javax.annotation.Nullable;

import org.patryk3211.powergrid.electricity.base.ElectricBlock;
import org.patryk3211.powergrid.electricity.base.IDecoratedTerminal;
import org.patryk3211.powergrid.electricity.base.TerminalBoundingBox;
import org.patryk3211.powergrid.electricity.base.terminals.BlockStateTerminalCollection;

import org.joml.Vector3f;

import com.mcremix.registry.ModDecor;
import com.simibubi.create.foundation.block.IBE;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A straight glass tube of argon with an electrode sealed into each end: a Power Grid device with a terminal on each
 * end cap ({@link ArgonTubeBlockEntity}). High voltage across it makes the gas glow violet. Set end to end along their
 * axis, tubes join into one line ({@link #JOINS_NEG}, {@link #JOINS_POS}): the caps where they meet shrink to a thin
 * collar, and each still has its terminals there, so a line is wired in series with short jumpers between tubes, as
 * real sign tubes are, or each tube fed on its own. It glows in its {@link #COLOUR}: violet, argon's own, until a
 * Chimney Spider Spine from Exploration Remix is used on it, which lights its whole line in the spine's colour
 * ({@link TubeColour}); a tube set on to the end of a line takes the line's colour.
 */
public class ArgonTubeBlock extends ElectricBlock implements IBE<ArgonTubeBlockEntity> {
	public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.AXIS;
	public static final BooleanProperty LIT = BlockStateProperties.LIT;
	/** Whether another tube on the same axis carries the line on from its negative and positive end. */
	public static final BooleanProperty JOINS_NEG = BooleanProperty.create("joins_neg"),
		JOINS_POS = BooleanProperty.create("joins_pos");
	/** The colour it glows. */
	public static final EnumProperty<TubeColour> COLOUR = EnumProperty.create("colour", TubeColour.class);
	/** The most tubes a spine colours each way along a line from the one it is used on. */
	public static final int REACH = 256;
	/** Power Grid's colours for the + and - terminals. */
	private static final int RED = 16726843, BLUE = 3899647;
	/** Filled as shapes are asked for, by the server and, in single player, the client at once (0.46.1). */
	private static final Map<BlockState, VoxelShape> SHAPES = new ConcurrentHashMap<>();

	public ArgonTubeBlock(Properties properties) {
		super(properties);
		registerDefaultState(defaultBlockState().setValue(AXIS, Direction.Axis.Y).setValue(LIT, false)
			.setValue(JOINS_NEG, false).setValue(JOINS_POS, false).setValue(COLOUR, TubeColour.VIOLET));
		setTerminalCollection(BlockStateTerminalCollection.builder(this)
			.forAllStates(state -> terminals(state.getValue(AXIS)))
			.withShapeMapper(state -> SHAPES.computeIfAbsent(state, ArgonTubeBlock::shape))
			.build());
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder);
		builder.add(AXIS, LIT, JOINS_NEG, JOINS_POS, COLOUR);
	}

	/** A box laid along {@code axis}: {@code a0} to {@code a1} along it, {@code c0} to {@code c1} across it, in pixels. */
	private static double[] along(Direction.Axis axis, double a0, double a1, double c0, double c1) {
		return switch (axis) {
			case X -> new double[] { a0, c0, c0, a1, c1, c1 };
			case Z -> new double[] { c0, c0, a0, c1, c1, a1 };
			default -> new double[] { c0, a0, c0, c1, a1, c1 };
		};
	}

	private static VoxelShape box(double[] b) {
		return Block.box(b[0], b[1], b[2], b[3], b[4], b[5]);
	}

	private static TerminalBoundingBox[] terminals(Direction.Axis axis) {
		double[] neg = along(axis, 0, 3, 5, 11), pos = along(axis, 13, 16, 5, 11);
		return new TerminalBoundingBox[] {
			new TerminalBoundingBox(IDecoratedTerminal.NEGATIVE, neg[0], neg[1], neg[2], neg[3], neg[4], neg[5])
				.withColor(BLUE),
			new TerminalBoundingBox(IDecoratedTerminal.POSITIVE, pos[0], pos[1], pos[2], pos[3], pos[4], pos[5])
				.withColor(RED) };
	}

	private static VoxelShape shape(BlockState state) {
		Direction.Axis axis = state.getValue(AXIS);
		return Shapes.or(box(along(axis, 0, 16, 6, 10)), box(along(axis, 0, 3, 5, 11)), box(along(axis, 13, 16, 5, 11)))
			.optimize();
	}

	private static boolean joins(BlockState state, BlockState neighbour) {
		return neighbour.getBlock() instanceof ArgonTubeBlock && neighbour.getValue(AXIS) == state.getValue(AXIS);
	}

	private static BlockState withJoins(BlockState state, LevelAccessor level, BlockPos pos) {
		Direction.Axis axis = state.getValue(AXIS);
		Direction neg = Direction.fromAxisAndDirection(axis, Direction.AxisDirection.NEGATIVE);
		return state.setValue(JOINS_NEG, joins(state, level.getBlockState(pos.relative(neg))))
			.setValue(JOINS_POS, joins(state, level.getBlockState(pos.relative(neg.getOpposite()))));
	}

	/**
	 * It lies along the axis of the face it is set against, as a log does, and set on to the end of a line it takes the
	 * line's colour: the colour of the tube it joins at its negative end, or else at its positive end.
	 */
	@Nullable
	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		BlockState state = defaultBlockState().setValue(AXIS, context.getClickedFace().getAxis());
		BlockPos pos = context.getClickedPos();
		state = withJoins(state, context.getLevel(), pos);
		Direction neg = Direction.fromAxisAndDirection(state.getValue(AXIS), Direction.AxisDirection.NEGATIVE);
		BlockState joined = state.getValue(JOINS_NEG) ? context.getLevel().getBlockState(pos.relative(neg))
			: state.getValue(JOINS_POS) ? context.getLevel().getBlockState(pos.relative(neg.getOpposite())) : null;
		return joined == null ? state : state.setValue(COLOUR, joined.getValue(COLOUR));
	}

	/**
	 * A coloured Chimney Spider Spine used on a tube lights its whole line in its colour, and is used up (not in
	 * creative). On a line already all that colour it does nothing, and the spine is kept.
	 */
	@Override
	public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
		BlockHitResult hit) {
		ItemStack held = player.getItemInHand(hand);
		TubeColour colour = TubeColour.ofSpine(held);
		if (colour == null)
			return super.use(state, level, pos, player, hand, hit);
		List<BlockPos> line = line(level, pos);
		if (line.stream().allMatch(at -> level.getBlockState(at).getValue(COLOUR) == colour))
			return InteractionResult.PASS;
		if (!level.isClientSide) {
			colour(level, line, colour);
			player.awardStat(Stats.ITEM_USED.get(held.getItem()));
			if (!player.getAbilities().instabuild)
				held.shrink(1);
			level.playSound(null, pos, SoundEvents.DYE_USE, SoundSource.BLOCKS, 1, 1);
			level.gameEvent(player, GameEvent.BLOCK_CHANGE, pos);
		}
		return InteractionResult.sidedSuccess(level.isClientSide);
	}

	/**
	 * The tubes of the line through {@code pos}, it first: each tube joined on along its axis either way, up to
	 * {@link #REACH} each way, and none in a chunk that is not loaded. Empty if no tube is at {@code pos}.
	 */
	public static List<BlockPos> line(Level level, BlockPos pos) {
		List<BlockPos> line = new ArrayList<>();
		BlockState state = level.getBlockState(pos);
		if (!(state.getBlock() instanceof ArgonTubeBlock))
			return line;
		line.add(pos);
		for (Direction.AxisDirection way : Direction.AxisDirection.values()) {
			Direction step = Direction.fromAxisAndDirection(state.getValue(AXIS), way);
			BlockPos at = pos;
			for (int i = 0; i < REACH; i++) {
				at = at.relative(step);
				if (!level.isLoaded(at) || !joins(state, level.getBlockState(at)))
					break;
				line.add(at);
			}
		}
		return line;
	}

	/**
	 * Colours the tubes at {@code line} {@code colour}, each lit or dark as it was, with a puff of dust in that colour
	 * at each that changes; how many change.
	 */
	public static int colour(Level level, List<BlockPos> line, TubeColour colour) {
		Vector3f dust = new Vector3f((colour.rgb >> 16 & 255) / 255f, (colour.rgb >> 8 & 255) / 255f,
			(colour.rgb & 255) / 255f);
		int changed = 0;
		for (BlockPos at : line) {
			BlockState tube = level.getBlockState(at);
			if (!(tube.getBlock() instanceof ArgonTubeBlock) || tube.getValue(COLOUR) == colour)
				continue;
			level.setBlock(at, tube.setValue(COLOUR, colour), Block.UPDATE_ALL);
			if (level instanceof ServerLevel server)
				server.sendParticles(new DustParticleOptions(dust, 1), at.getX() + 0.5, at.getY() + 0.5,
					at.getZ() + 0.5, 4, 0.12, 0.3, 0.12, 0);
			changed++;
		}
		return changed;
	}

	@Override
	public BlockState updateShape(BlockState state, Direction direction, BlockState neighbour, LevelAccessor level,
		BlockPos pos, BlockPos neighbourPos) {
		if (direction.getAxis() != state.getValue(AXIS))
			return state;
		return withJoins(state, level, pos);
	}

	@Override
	public BlockState rotate(BlockState state, Rotation rotation) {
		if (rotation == Rotation.CLOCKWISE_90 || rotation == Rotation.COUNTERCLOCKWISE_90) {
			Direction.Axis axis = state.getValue(AXIS);
			if (axis == Direction.Axis.X)
				return state.setValue(AXIS, Direction.Axis.Z);
			if (axis == Direction.Axis.Z)
				return state.setValue(AXIS, Direction.Axis.X);
		}
		return state;
	}

	@Override
	public boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
		return true;
	}

	@Override
	public boolean isPathfindable(BlockState state, BlockGetter level, BlockPos pos, PathComputationType type) {
		return false;
	}

	@Override
	public Class<ArgonTubeBlockEntity> getBlockEntityClass() {
		return ArgonTubeBlockEntity.class;
	}

	@Override
	public BlockEntityType<? extends ArgonTubeBlockEntity> getBlockEntityType() {
		return ModDecor.ARGON_TUBE_BE.get();
	}
}
