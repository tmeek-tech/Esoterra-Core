package com.mcremix.thermite;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import com.mcremix.registry.ModRefinery;
import com.simibubi.create.foundation.block.IBE;

import net.minecraft.core.BlockPos;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A Thermite Crucible (0.124.0, the element goal's fourth stage, card 36's pick): a pot of fire brick to burn thermite
 * in. It takes up to {@link #HOLDS} charges of one thermite and a magnesium ribbon stuck in them for a fuse; flint and
 * steel, or a fire charge, lights the ribbon, which burns down with a white light in a second and lights the charges,
 * as nothing cooler than burning magnesium will. They burn for five seconds in a shower of white-hot sparks that set
 * alight what burns nearby and anyone standing over it, glow a while as they cool, and leave a button of metal and a
 * crust of alumina for each charge, which an empty hand, a hopper or a funnel takes out ({@link ThermiteCrucibleBlockEntity}).
 * The crucible takes the heat, and is used again.
 */
public class ThermiteCrucibleBlock extends Block implements IBE<ThermiteCrucibleBlockEntity> {
	/** Charges of thermite it takes at once. */
	public static final int HOLDS = 4;

	/** What fills it: nothing, unlit charges, the charges burning, glowing as they cool, and what they left. */
	public enum Fill implements StringRepresentable {
		EMPTY, CHARGE, BURNING, GLOWING, SLAG;

		@Override
		public String getSerializedName() {
			return name().toLowerCase(Locale.ROOT);
		}
	}

	public static final EnumProperty<Fill> FILL = EnumProperty.create("fill", Fill.class);
	/** How many charges it holds, or held, which is how high what fills it stands: 0 when empty. */
	public static final IntegerProperty LEVEL = IntegerProperty.create("level", 0, HOLDS);
	/** Whether a magnesium ribbon stands in its unlit charges. */
	public static final BooleanProperty FUSED = BooleanProperty.create("fused");

	/** Its narrow foot and wider body, in pixels, as tools/gen_refinery.py draws them. */
	private static final VoxelShape SHAPE = Shapes.or(Block.box(3, 0, 3, 13, 3, 13), Block.box(2, 3, 2, 14, 10, 14));
	/** The floor of its hollow and the height a level of charges adds to it, in pixels (gen_refinery's fill_top). */
	public static final float FLOOR = 3, PER_LEVEL = 1.5f;

	public ThermiteCrucibleBlock(Properties properties) {
		super(properties);
		registerDefaultState(defaultBlockState().setValue(FILL, Fill.EMPTY).setValue(LEVEL, 0).setValue(FUSED, false));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder.add(FILL, LEVEL, FUSED));
	}

	/** The light it gives: white-hot while it burns, a red glow while it cools. */
	public static int light(BlockState state) {
		return switch (state.getValue(FILL)) {
			case BURNING -> 15;
			case GLOWING -> 9;
			default -> 0;
		};
	}

	/** How high, in blocks from its bottom, what fills it stands at {@code level} charges. */
	public static double fillTop(int level) {
		return (FLOOR + PER_LEVEL * level) / 16d;
	}

	@Override
	@SuppressWarnings("deprecation")
	public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPE;
	}

	@Override
	@SuppressWarnings("deprecation")
	public boolean isPathfindable(BlockState state, BlockGetter level, BlockPos pos, PathComputationType type) {
		return false;
	}

	@Override
	@SuppressWarnings("deprecation")
	public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
		BlockHitResult hit) {
		return onBlockEntityUse(level, pos, crucible -> crucible.use(player, hand));
	}

	/**
	 * It comes away as itself, with what is in it: unlit charges and their ribbon, or what they left. Charges burning or
	 * glowing are lost.
	 */
	@Override
	@SuppressWarnings("deprecation")
	public List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
		List<ItemStack> drops = new ArrayList<>(super.getDrops(state, params));
		BlockEntity be = params.getOptionalParameter(LootContextParams.BLOCK_ENTITY);
		if (be instanceof ThermiteCrucibleBlockEntity crucible)
			drops.addAll(crucible.contents());
		return drops;
	}

	@Override
	@SuppressWarnings("deprecation")
	public boolean hasAnalogOutputSignal(BlockState state) {
		return true;
	}

	/** A comparator reads it: nothing empty, 1 to 4 for its unlit charges, 15 once what they left can be taken. */
	@Override
	@SuppressWarnings("deprecation")
	public int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
		return switch (state.getValue(FILL)) {
			case EMPTY -> 0;
			case CHARGE -> state.getValue(LEVEL);
			case BURNING, GLOWING -> 5;
			case SLAG -> 15;
		};
	}

	@Override
	public Class<ThermiteCrucibleBlockEntity> getBlockEntityClass() {
		return ThermiteCrucibleBlockEntity.class;
	}

	@Override
	public BlockEntityType<? extends ThermiteCrucibleBlockEntity> getBlockEntityType() {
		return ModRefinery.THERMITE_CRUCIBLE_BE.get();
	}
}
