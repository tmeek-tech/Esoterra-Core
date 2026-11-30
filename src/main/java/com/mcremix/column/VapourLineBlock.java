package com.mcremix.column;

import java.util.Locale;

import com.mcremix.registry.ModColumn;
import com.simibubi.create.api.contraption.BlockMovementChecks;
import com.simibubi.create.content.equipment.wrench.IWrenchable;

import net.createmod.catnip.math.VoxelShaper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ClientboundLevelEventPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A block of a steel condenser's vapour line (Taran, 0.55.1: "solid so you can't walk through it"), which its condenser
 * lays wherever the line's run is open ({@link VapourLine}): you bump into it, stand on it, and can't build into it. It
 * draws itself as the condenser drew the whole line before, a length of eight pixel pipe or a bend ({@link #PIECE},
 * turned by {@link #FACING}), fresh or rusted as its condenser ({@link #RUSTED}). It has no item: mining it mines its
 * condenser, which drops, and the line goes with it; a wrench picks the condenser up from it; and a column section
 * placed on the bend over a column's top takes the bend's place, so the column still grows and the line moves up. A
 * block of line no condenser runs through any more goes by itself.
 */
public class VapourLineBlock extends Block implements IWrenchable {
	public enum Piece implements StringRepresentable {
		STRAIGHT, ELBOW;

		@Override
		public String getSerializedName() {
			return name().toLowerCase(Locale.ROOT);
		}
	}

	public static final EnumProperty<Piece> PIECE = EnumProperty.create("piece", Piece.class);
	/** The side a bend turns out of; a straight length's is always north. */
	public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
	public static final BooleanProperty RUSTED = BooleanProperty.create("rusted");

	/** As the partial models draw them (tools/gen_column.py): the pipe and its flange at the foot. */
	private static final VoxelShape STRAIGHT = Shapes.or(Block.box(4, 0, 4, 12, 16, 12), Block.box(3, 0, 3, 13, 1, 13));
	/** Rising from below and turning out of the north side, flanged at both ends. */
	private static final VoxelShaper ELBOW = VoxelShaper.forHorizontal(Shapes.or(Block.box(4, 0, 4, 12, 12, 12),
		Block.box(4, 4, 0, 12, 12, 4), Block.box(3, 0, 3, 13, 1, 13), Block.box(3, 3, 0, 13, 13, 1)), Direction.NORTH);

	public VapourLineBlock(Properties properties) {
		super(properties);
		registerDefaultState(stateDefinition.any().setValue(PIECE, Piece.STRAIGHT).setValue(FACING, Direction.NORTH)
			.setValue(RUSTED, false));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder.add(PIECE, FACING, RUSTED));
	}

	/** The block that lays {@code piece} of a run, rusted or not. */
	public static BlockState state(VapourLine.Piece piece, boolean rusted) {
		BlockState state = ModColumn.VAPOUR_LINE.getDefaultState().setValue(RUSTED, rusted);
		return piece.elbow() ? state.setValue(PIECE, Piece.ELBOW).setValue(FACING, piece.facing()) : state;
	}

	/** Whether {@code state} is a block of line laying {@code piece}, so that its condenser need not draw it. */
	public static boolean lays(BlockState state, VapourLine.Piece piece) {
		return state.is(ModColumn.VAPOUR_LINE.get()) && isElbow(state) == piece.elbow()
			&& (!piece.elbow() || state.getValue(FACING) == piece.facing());
	}

	public static boolean isElbow(BlockState state) {
		return state.getValue(PIECE) == Piece.ELBOW;
	}

	@Override
	@SuppressWarnings("deprecation")
	public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return isElbow(state) ? ELBOW.get(state.getValue(FACING)) : STRAIGHT;
	}

	@Override
	@SuppressWarnings("deprecation")
	public boolean isPathfindable(BlockState state, BlockGetter level, BlockPos pos, PathComputationType type) {
		return false;
	}

	// ------------------------------------------------------------------------------------------------ its condenser

	/**
	 * Mined, its condenser is mined as its miner would mine it, dropping as it would for their tool, and takes its line
	 * up with it. Where they may not break the condenser, only this block goes, and the condenser lays it again.
	 */
	@Override
	public void playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
		if (player instanceof ServerPlayer miner) {
			SteelCondenserBlockEntity condenser = VapourLine.owner(level, pos, state, null);
			if (condenser != null) {
				BlockPos at = condenser.getBlockPos();
				BlockState condenserState = condenser.getBlockState();
				// the condenser shows its breaking to everyone else as it goes; its miner's game, mining this, would not
				if (miner.gameMode.destroyBlock(at))
					miner.connection.send(new ClientboundLevelEventPacket(LevelEvent.PARTICLES_DESTROY_BLOCK, at,
						Block.getId(condenserState), false));
			}
		}
		super.playerWillDestroy(level, pos, state, player);
	}

	/**
	 * Only a section of the column goes in its place, and only on the bend over the column's top, so the column can
	 * grow. It is asked both as the block clicked and as the block beside the face clicked, and either way the placing
	 * has not yet settled where it goes, so the context names the block beside the face: it is that block, or the one
	 * clicked.
	 */
	@Override
	@SuppressWarnings("deprecation")
	public boolean canBeReplaced(BlockState state, BlockPlaceContext context) {
		if (!(context.getItemInHand().getItem() instanceof BlockItem item)
			|| !(item.getBlock() instanceof ColumnSectionBlock section))
			return false;
		Level level = context.getLevel();
		BlockPos beside = context.getClickedPos();
		for (BlockPos at : new BlockPos[] { beside, beside.relative(context.getClickedFace().getOpposite()) })
			if (level.getBlockState(at) == state && level.getBlockState(at.below()).is(section))
				return true;
		return false;
	}

	@Override
	public ItemStack getCloneItemStack(BlockGetter level, BlockPos pos, BlockState state) {
		return new ItemStack(ModColumn.STEEL_CONDENSER.get());
	}

	/** A wrench picks its condenser up from it, as from the condenser. */
	@Override
	public InteractionResult onSneakWrenched(BlockState state, UseOnContext context) {
		Level level = context.getLevel();
		SteelCondenserBlockEntity condenser = level.isClientSide ? null
			: VapourLine.owner(level, context.getClickedPos(), state, null);
		if (condenser == null)
			return level.isClientSide ? InteractionResult.SUCCESS : InteractionResult.PASS;
		BlockPos at = condenser.getBlockPos();
		BlockState condenserState = condenser.getBlockState();
		if (!(condenserState.getBlock() instanceof IWrenchable wrenchable))
			return InteractionResult.PASS;
		return wrenchable.onSneakWrenched(condenserState, new UseOnContext(level, context.getPlayer(),
			context.getHand(), context.getItemInHand(),
			new BlockHitResult(context.getClickLocation(), context.getClickedFace(), at, context.isInside())));
	}

	/** It has nothing to turn: its condenser sets which way it goes. */
	@Override
	public InteractionResult onWrenched(BlockState state, UseOnContext context) {
		return InteractionResult.PASS;
	}

	// ------------------------------------------------------------------------------------------------ going by itself

	@Override
	@SuppressWarnings("deprecation")
	public void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moving) {
		super.onPlace(state, level, pos, old, moving);
		if (!level.isClientSide && !old.is(this))
			level.scheduleTick(pos, this, 2);
	}

	/** Something beside it changed, perhaps its condenser or its column: it looks again whether it is still wanted. */
	@Override
	@SuppressWarnings("deprecation")
	public BlockState updateShape(BlockState state, Direction direction, BlockState neighbour, LevelAccessor level,
		BlockPos pos, BlockPos neighbourPos) {
		if (!level.isClientSide() && !level.getBlockTicks().hasScheduledTick(pos, this))
			level.scheduleTick(pos, this, 2);
		return state;
	}

	@Override
	@SuppressWarnings("deprecation")
	public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		if (VapourLine.loose(level, pos, state, null))
			level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
	}

	/** Now and then, as well, in case it was left with no condenser some way nothing beside it saw. */
	@Override
	public boolean isRandomlyTicking(BlockState state) {
		return true;
	}

	@Override
	@SuppressWarnings("deprecation")
	public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		tick(state, level, pos, random);
	}

	/** A contraption leaves it where it is, as if it were air: its condenser lays it again wherever it stands. */
	public static void registerMovementChecks() {
		BlockMovementChecks.registerMovementNecessaryCheck((state, level, pos) -> state.is(ModColumn.VAPOUR_LINE.get())
			? BlockMovementChecks.CheckResult.FAIL : BlockMovementChecks.CheckResult.PASS);
	}

	// ------------------------------------------------------------------------------------------------ turning

	@Override
	@SuppressWarnings("deprecation")
	public BlockState rotate(BlockState state, Rotation rotation) {
		return isElbow(state) ? state.setValue(FACING, rotation.rotate(state.getValue(FACING))) : state;
	}

	@Override
	@SuppressWarnings("deprecation")
	public BlockState mirror(BlockState state, Mirror mirror) {
		return isElbow(state) ? state.setValue(FACING, mirror.mirror(state.getValue(FACING))) : state;
	}
}
