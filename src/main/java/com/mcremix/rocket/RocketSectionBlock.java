package com.mcremix.rocket;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import javax.annotation.Nullable;

import com.mcremix.assembly.Blueprint;
import com.simibubi.create.api.contraption.BlockMovementChecks;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.simibubi.create.foundation.block.IBE;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.fluids.FluidUtil;

/**
 * A rocket section's blocks (0.47.0): the parts of one section three blocks across, placed and broken whole
 * ({@link RocketSectionItem}); but for the launch pad's, which since 0.70.0 form from what it is built of and come
 * apart into it ({@link RocketSection#PAD}). Its core draws the whole section and holds what it holds; the other parts draw nothing,
 * let light through and pass on whatever is asked of them to the core or to the rocket ({@link RocketPartBlockEntity}).
 * Breaking any part breaks the section, which drops as one item.
 */
public abstract class RocketSectionBlock<T extends RocketPartBlockEntity> extends Block implements IBE<T>, IWrenchable {
	public static final IntegerProperty PART_9 = IntegerProperty.create("part", 0, 8);
	public static final IntegerProperty PART_18 = IntegerProperty.create("part", 0, 17);
	public static final IntegerProperty PART_45 = IntegerProperty.create("part", 0, 44);
	public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

	/** Set while a section takes its other parts away, so they don't each do the same. */
	private static final ThreadLocal<Boolean> REMOVING = ThreadLocal.withInitial(() -> false);
	private static final Map<RocketSection.Kind, VoxelShape[]> SHAPES = new ConcurrentHashMap<>();

	public final RocketSection.Kind kind;

	protected RocketSectionBlock(Properties properties, RocketSection.Kind kind) {
		super(properties);
		this.kind = kind;
		BlockState state = stateDefinition.any().setValue(partProperty(), 0);
		if (state.hasProperty(FACING))
			state = state.setValue(FACING, Direction.NORTH);
		registerDefaultState(defaults(state));
	}

	/** Its part property, by how many parts it has; called from the constructor, so a constant. */
	protected abstract IntegerProperty partProperty();

	/**
	 * What it forms from, for a section built of ordinary blocks rather than set down whole (the pad, since 0.70.0);
	 * null for the rest.
	 */
	@Nullable
	protected Blueprint blueprint() {
		return null;
	}

	/** Whether its section faces a way: the nose's hatch and the cargo hold's door do. */
	protected boolean faces() {
		return false;
	}

	protected BlockState defaults(BlockState state) {
		return state;
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder.add(partProperty()));
		if (faces())
			builder.add(FACING);
	}

	// ------------------------------------------------------------------------------------------------ parts

	public int part(BlockState state) {
		return state.getValue(partProperty());
	}

	public boolean isCore(BlockState state) {
		return part(state) == kind.core();
	}

	public Direction facing(BlockState state) {
		return state.hasProperty(FACING) ? state.getValue(FACING) : Direction.NORTH;
	}

	/** The section's lowest north-west corner, from one of its parts. */
	public BlockPos origin(BlockPos pos, BlockState state) {
		return pos.subtract(RocketSection.offset(part(state)));
	}

	public BlockPos corePos(BlockPos pos, BlockState state) {
		return origin(pos, state).offset(RocketSection.offset(kind.core()));
	}

	/** A part of a section facing this way. */
	public BlockState partState(int part, Direction facing) {
		BlockState state = defaultBlockState().setValue(partProperty(), part);
		return state.hasProperty(FACING) ? state.setValue(FACING, facing) : state;
	}

	/** A part as the section is placed from this item: as it is, but for what the item kept (a crumpled engine). */
	public BlockState placedState(BlockState state, ItemStack stack) {
		return state;
	}

	/** Whether the block at {@code pos} is the part of this section that belongs there. */
	public boolean holds(BlockGetter level, BlockPos origin, int part, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		return state.is(this) && part(state) == part;
	}

	@Nullable
	public static RocketSectionBlock<?> of(BlockState state) {
		return state.getBlock() instanceof RocketSectionBlock<?> block ? block : null;
	}

	// ------------------------------------------------------------------------------------------------ whole

	/**
	 * Whatever takes one part away takes the rest, which drop nothing: the section drops once, from the part that was
	 * broken (every part's loot is the section's item), so a drill or an explosion that takes any part leaves the item,
	 * or from its core, broken by a player ({@link #playerWillDestroy}). Not while moving, when Create lifts a rocket's
	 * blocks one at a time.
	 */
	@Override
	@SuppressWarnings("deprecation")
	public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
		Blueprint blueprint = blueprint();
		if (blueprint != null)
			blueprint.removed(state, level, pos, newState, moving);
		else if (!moving && !newState.is(this) && !level.isClientSide && !REMOVING.get()) {
			BlockPos origin = origin(pos, state);
			REMOVING.set(true);
			try {
				for (int part = 0; part < kind.parts(); part++) {
					BlockPos at = origin.offset(RocketSection.offset(part));
					if (!at.equals(pos) && holds(level, origin, part, at))
						level.setBlock(at, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
				}
			} finally {
				REMOVING.set(false);
			}
		}
		removed(state, level, pos, newState, moving);
		IBE.onRemove(state, level, pos, newState);
	}

	/** Before its block entity goes: a cargo hold's core spills what it holds. */
	protected void removed(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {}

	/**
	 * Broken anywhere by a player, it drops from its core, as if the core were broken; a pad's part drops what was built
	 * into its place, from where it is.
	 */
	@Override
	public void playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
		if (!level.isClientSide && !isCore(state) && blueprint() == null) {
			BlockPos core = corePos(pos, state);
			BlockState coreState = level.getBlockState(core);
			if (coreState.is(this))
				level.destroyBlock(core, !player.isCreative() && player.hasCorrectToolForDrops(coreState), player);
		}
		super.playerWillDestroy(level, pos, state, player);
	}

	/** A wrench picks up the whole section from any part, as if from its core; a pad's part, just that part. */
	@Override
	public InteractionResult onSneakWrenched(BlockState state, UseOnContext context) {
		if (isCore(state) || blueprint() != null)
			return IWrenchable.super.onSneakWrenched(state, context);
		BlockPos core = corePos(context.getClickedPos(), state);
		BlockState coreState = context.getLevel().getBlockState(core);
		if (!coreState.is(this))
			return InteractionResult.PASS;
		return IWrenchable.super.onSneakWrenched(coreState, new UseOnContext(context.getLevel(),
			context.getPlayer(), context.getHand(), context.getItemInHand(),
			new BlockHitResult(context.getClickLocation(), context.getClickedFace(), core, context.isInside())));
	}

	@Override
	public InteractionResult onWrenched(BlockState state, UseOnContext context) {
		return InteractionResult.PASS;
	}

	@Override
	public ItemStack getCloneItemStack(BlockState state, HitResult target, BlockGetter level, BlockPos pos,
		Player player) {
		Blueprint blueprint = blueprint();
		return blueprint != null ? blueprint.pick(state) : new ItemStack(this);
	}

	/** A section set down whole drops its item (its loot table's); a pad's part what was built into its place. */
	@Override
	@SuppressWarnings("deprecation")
	public List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
		Blueprint blueprint = blueprint();
		return blueprint != null ? blueprint.drops(state, params) : super.getDrops(state, params);
	}

	/**
	 * Used with a bucket or other fluid container on a part that takes fuel (a tank or the pad), it pours in or fills
	 * up there and boards no one; otherwise it boards the rocket, or starts or holds its count
	 * ({@link RocketNoseBlockEntity#used}).
	 */
	@Override
	@SuppressWarnings("deprecation")
	public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
		BlockHitResult hit) {
		if (player.isShiftKeyDown() && !player.isPassenger())
			return InteractionResult.PASS;
		if (FluidUtil.getFluidHandler(player.getItemInHand(hand)).isPresent()
			&& FluidUtil.getFluidHandler(level, pos, hit.getDirection()).isPresent()) {
			if (!level.isClientSide)
				FluidUtil.interactWithFluidHandler(player, hand, level, pos, hit.getDirection());
			return InteractionResult.sidedSuccess(level.isClientSide);
		}
		RocketStack stack = RocketStack.of(level, pos);
		if (stack.nose() == null)
			return InteractionResult.PASS;
		if (level.isClientSide)
			return InteractionResult.SUCCESS;
		RocketNoseBlockEntity nose = stack.noseEntity(level);
		return nose != null && nose.used(player) ? InteractionResult.SUCCESS : InteractionResult.PASS;
	}

	/**
	 * Every part of a section holds on to the next, so a contraption that takes one takes the section, and a rocket
	 * never leaves part of one behind.
	 */
	public static void registerMovementChecks() {
		BlockMovementChecks.registerAttachedCheck((state, level, pos, direction) -> {
			RocketSectionBlock<?> block = of(state);
			if (block == null)
				return BlockMovementChecks.CheckResult.PASS;
			BlockPos origin = block.origin(pos, state);
			BlockPos next = pos.relative(direction);
			BlockPos local = next.subtract(origin);
			if (local.getX() < 0 || local.getX() > 2 || local.getZ() < 0 || local.getZ() > 2 || local.getY() < 0
				|| local.getY() >= block.kind.height)
				return BlockMovementChecks.CheckResult.PASS;
			int part = RocketSection.part(local.getX(), local.getY(), local.getZ());
			return block.holds(level, origin, part, next) ? BlockMovementChecks.CheckResult.SUCCESS
				: BlockMovementChecks.CheckResult.PASS;
		});
	}

	// ------------------------------------------------------------------------------------------------ looks

	/** Only the core draws, and only it ticks. */
	@Override
	public <S extends BlockEntity> BlockEntityTicker<S> getTicker(Level level, BlockState state,
		BlockEntityType<S> type) {
		return isCore(state) ? IBE.super.getTicker(level, state, type) : null;
	}

	@Override
	public boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
		return true;
	}

	@Override
	@SuppressWarnings("deprecation")
	public float getShadeBrightness(BlockState state, BlockGetter level, BlockPos pos) {
		return 1;
	}

	@Override
	@SuppressWarnings("deprecation")
	public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		VoxelShape[] shapes = SHAPES.computeIfAbsent(kind, RocketSectionBlock::shapes);
		return shapes[Math.min(part(state), shapes.length - 1)];
	}

	@Override
	@SuppressWarnings("deprecation")
	public boolean isPathfindable(BlockState state, BlockGetter level, BlockPos pos, PathComputationType type) {
		return false;
	}

	@Override
	@SuppressWarnings("deprecation")
	public BlockState rotate(BlockState state, Rotation rotation) {
		return state.hasProperty(FACING) ? state.setValue(FACING, rotation.rotate(state.getValue(FACING))) : state;
	}

	@Override
	@SuppressWarnings("deprecation")
	public BlockState mirror(BlockState state, Mirror mirror) {
		return state.hasProperty(FACING) ? state.rotate(mirror.getRotation(state.getValue(FACING))) : state;
	}

	/**
	 * Each part's share of the section's rough shape, in pixels across the whole section: an octagon of a body three
	 * blocks across, the engine's bell and fins, the nose's cone stepping in, the pad's deck.
	 */
	private static VoxelShape[] shapes(RocketSection.Kind kind) {
		List<AABB> boxes = new ArrayList<>();
		switch (kind) {
			case PAD -> boxes.add(new AABB(0, 0, 0, 48, 16, 48));
			case ENGINE -> {
				octagon(boxes, 12, 32);
				boxes.add(new AABB(10, 2, 10, 38, 12, 38));
				// the fins' feet, on the ground at the middle of each side (the rest of them reaches past the section)
				boxes.add(new AABB(23, 0, 0, 25, 12, 3));
				boxes.add(new AABB(23, 0, 45, 25, 12, 48));
				boxes.add(new AABB(0, 0, 23, 3, 12, 25));
				boxes.add(new AABB(45, 0, 23, 48, 12, 25));
			}
			case NOSE -> {
				octagon(boxes, 0, 24);
				for (int y = 24; y < 80; y += CONE_STEP) {
					double half = coneWidth(y - 24 + CONE_STEP / 2.0) / 2;
					boxes.add(new AABB(24 - half, y, 24 - half, 24 + half, y + CONE_STEP, 24 + half));
				}
			}
			case DECOUPLER -> octagon(boxes, 0, 16);
			default -> octagon(boxes, 0, 32);
		}
		VoxelShape[] shapes = new VoxelShape[kind.parts()];
		for (int part = 0; part < kind.parts(); part++) {
			BlockPos cell = RocketSection.offset(part);
			AABB box = new AABB(cell.getX() * 16, cell.getY() * 16, cell.getZ() * 16, cell.getX() * 16 + 16,
				cell.getY() * 16 + 16, cell.getZ() * 16 + 16);
			VoxelShape shape = Shapes.empty();
			for (AABB piece : boxes) {
				if (!piece.intersects(box))
					continue;
				AABB in = piece.intersect(box).move(-box.minX, -box.minY, -box.minZ);
				if (in.getXsize() < 0.5 || in.getYsize() < 0.5 || in.getZsize() < 0.5)
					continue;
				shape = Shapes.or(shape, Block.box(in.minX, in.minY, in.minZ, in.maxX, in.maxY, in.maxZ));
			}
			shapes[part] = shape.isEmpty() ? Block.box(6, 6, 6, 10, 10, 10) : shape.optimize();
		}
		return shapes;
	}

	/** The nose's cone rises in steps this many pixels tall, over its cabin, 24 pixels up the nose, to its tip at 80. */
	public static final int CONE_STEP = 4;

	/**
	 * How wide the nose's cone is {@code h} pixels over its foot, across its flats: a cone bowed out a little, as noses
	 * are, from the body's 46 to a point 56 pixels up. Its shape steps up this curve; tools/gen_rocket_looks.py draws it
	 * smooth (0.54.0).
	 */
	public static double coneWidth(double h) {
		return Math.round(46 * Math.pow(Math.max(0, 1 - h / 56), 0.75));
	}

	/** A body three blocks across, its corners cut away in two steps. */
	private static void octagon(List<AABB> boxes, double y0, double y1) {
		boxes.add(new AABB(1, y0, 14, 47, y1, 34));
		boxes.add(new AABB(14, y0, 1, 34, y1, 14));
		boxes.add(new AABB(14, y0, 34, 34, y1, 47));
		for (int x : new int[] {0, 1})
			for (int z : new int[] {0, 1}) {
				double nx = x == 0 ? 7 : 34, nz = z == 0 ? 7 : 34;
				boxes.add(new AABB(nx, y0, nz, nx + 7, y1, nz + 7));
			}
	}
}
