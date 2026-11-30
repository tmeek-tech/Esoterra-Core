package com.mcremix.assembly;

import java.util.Map;
import java.util.function.Supplier;

import com.mcremix.registry.ModAssembly;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.simibubi.create.foundation.block.IBE;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * A multiblock's core, set down by its item before the multiblock is built round it (0.63.0): the Arc Furnace's
 * transformer, a blast furnace section's middle, a hot blast stove's burner, a rocket section's heart. It faces the
 * way the multiblock will, towards whoever set it down (or the way the section under it faces), and when every block
 * of its {@link Blueprint} is in round it, it forms the multiblock. Until then its block entity shows the blocks still
 * missing as ghosts ({@link SectionCoreBlockEntity}); an empty hand on it, or goggles, list them.
 * <p>
 * Its name is its multiblock's, so the item, its tooltip and its recipes are the ones that set the whole down before.
 */
public class SectionCoreBlock extends Block implements IBE<SectionCoreBlockEntity>, IWrenchable {
	public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

	private final Supplier<Blueprint> blueprint;
	/** The formed multiblock's block it is named after. */
	private final Supplier<? extends Block> named;

	public SectionCoreBlock(Properties properties, Supplier<Blueprint> blueprint, Supplier<? extends Block> named) {
		super(properties);
		this.blueprint = blueprint;
		this.named = named;
		registerDefaultState(defaults(stateDefinition.any().setValue(FACING, Direction.NORTH)));
	}

	/** Its default state, for a core with more to keep than its facing (a crumpled engine). */
	protected BlockState defaults(BlockState state) {
		return state;
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder.add(FACING));
	}

	public Blueprint blueprint() {
		return blueprint.get();
	}

	public static Direction facing(BlockState state) {
		return state.hasProperty(FACING) ? state.getValue(FACING) : Direction.NORTH;
	}

	@Override
	public String getDescriptionId() {
		return named.get().getDescriptionId();
	}

	/** Towards whoever sets it down, unless the multiblock would rather face another way (the section under it). */
	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		Direction preferred = blueprint().preferred(context.getLevel(), context.getClickedPos());
		return defaultBlockState().setValue(FACING,
			preferred != null ? preferred : context.getHorizontalDirection().getOpposite());
	}

	/** The core a formed multiblock's core goes back to, faced {@code facing}: as it was set down. */
	public BlockState unformed(Direction facing, BlockState formed) {
		return defaultBlockState().setValue(FACING, facing);
	}

	/** Its item, for a core in this state: what the formed multiblock's core drops. */
	public ItemStack drop(BlockState state) {
		return new ItemStack(this);
	}

	/** Set down, it looks whether the multiblock round it is already built. */
	@Override
	@SuppressWarnings("deprecation")
	public void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moving) {
		super.onPlace(state, level, pos, old, moving);
		if (!level.isClientSide && !old.is(this))
			Assembly.queue(level, pos);
	}

	/**
	 * An empty hand on it says what is still missing; with nothing missing it assembles, or, if someone stands where it
	 * would, says to clear the space.
	 */
	@Override
	@SuppressWarnings("deprecation")
	public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
		BlockHitResult hit) {
		if (!player.getItemInHand(hand).isEmpty())
			return InteractionResult.PASS;
		if (!level.isClientSide) {
			Blueprint.Plan plan = blueprint().plan(level, pos, state);
			if (!plan.complete() || !blueprint().tryForm(level, pos))
				player.displayClientMessage(needs(plan), true);
		}
		return InteractionResult.sidedSuccess(level.isClientSide);
	}

	/** "Needs 6 Steel Casing, 2 Bricks" and, if anything is in the way, how many blocks are. */
	public static MutableComponent needs(Blueprint.Plan plan) {
		MutableComponent list = Component.empty();
		boolean first = true;
		for (Map.Entry<Block, Integer> entry : plan.missing().entrySet()) {
			if (!first)
				list.append(", ");
			first = false;
			list.append(Component.translatable("mcremix.assembly.count", entry.getValue(),
				entry.getKey().getName()));
		}
		MutableComponent line = first ? Component.translatable("mcremix.assembly.clear")
			: Component.translatable("mcremix.assembly.needs", list);
		if (plan.blocked() > 0)
			line.append(" ").append(Component.translatable("mcremix.assembly.blocked", plan.blocked())
				.withStyle(ChatFormatting.RED));
		return line.withStyle(ChatFormatting.GOLD);
	}

	@Override
	public InteractionResult onWrenched(BlockState state, UseOnContext context) {
		Level level = context.getLevel();
		BlockPos pos = context.getClickedPos();
		BlockState turned = state.setValue(FACING, state.getValue(FACING).getClockWise());
		if (!level.isClientSide)
			level.setBlock(pos, turned, Block.UPDATE_ALL);
		IWrenchable.playRotateSound(level, pos);
		return InteractionResult.SUCCESS;
	}

	@Override
	@SuppressWarnings("deprecation")
	public BlockState rotate(BlockState state, Rotation rotation) {
		return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
	}

	@Override
	@SuppressWarnings("deprecation")
	public BlockState mirror(BlockState state, Mirror mirror) {
		return state.rotate(mirror.getRotation(state.getValue(FACING)));
	}

	@Override
	public Class<SectionCoreBlockEntity> getBlockEntityClass() {
		return SectionCoreBlockEntity.class;
	}

	@Override
	public BlockEntityType<? extends SectionCoreBlockEntity> getBlockEntityType() {
		return ModAssembly.CORE_BE.get();
	}

	/** Whether {@code state} is a core of any multiblock. */
	public static boolean isCore(BlockState state) {
		return state.getBlock() instanceof SectionCoreBlock;
	}

	/** The core block of {@code state}, or null. */
	public static SectionCoreBlock of(BlockState state) {
		return state.getBlock() instanceof SectionCoreBlock core ? core : null;
	}
}
