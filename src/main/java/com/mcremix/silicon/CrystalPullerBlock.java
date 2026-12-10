package com.mcremix.silicon;

import javax.annotation.Nullable;

import com.mcremix.registry.ModSilicon;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.simibubi.create.foundation.block.IBE;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;

/**
 * The Crystal Puller's furnace (0.116.0, the crystal growth card's pick): a water-jacketed steel chamber with a viewport
 * in its front, in which a quartz crucible of polysilicon and a dopant is melted over the heat under it, and its
 * pull chamber ({@link CrystalPullerHeadBlock}) on top, whose shaft draws a single crystal up out of the melt. It
 * stands on its heat as a basin does: Blazing, a seething blaze burner or an electric heater past 1,200 °C. Pipes and
 * funnels go in at any side of either block ({@link CrystalPullerBlockEntity}): polysilicon, dopants and crucibles in,
 * argon in, boules out.
 */
public class CrystalPullerBlock extends HorizontalDirectionalBlock implements IBE<CrystalPullerBlockEntity>,
	IWrenchable {
	/** Glowing through its viewport: a charge is molten in it. */
	public static final BooleanProperty LIT = BlockStateProperties.LIT;

	public CrystalPullerBlock(Properties properties) {
		super(properties);
		registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH).setValue(LIT, false));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder.add(FACING, LIT));
	}

	/** Its viewport faces whoever places it; it needs room above for its pull chamber. */
	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		Level level = context.getLevel();
		BlockPos above = context.getClickedPos().above();
		if (above.getY() >= level.getMaxBuildHeight() || !level.getBlockState(above).canBeReplaced(context))
			return null;
		return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
	}

	/** The pull chamber on top, its window on the same side as the viewport. */
	public static BlockState head(BlockState puller) {
		return ModSilicon.CRYSTAL_PULLER_HEAD.getDefaultState().setValue(CrystalPullerHeadBlock.FACING,
			puller.getValue(FACING));
	}

	@Override
	public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
		super.setPlacedBy(level, pos, state, placer, stack);
		level.setBlock(pos.above(), head(state), Block.UPDATE_ALL);
	}

	/**
	 * With its pull chamber gone, as when a drill or an explosion takes it, the furnace comes apart too, a tick later,
	 * dropping itself and what it held (a hand breaking the chamber breaks the furnace first, so it drops but once).
	 */
	@Override
	public BlockState updateShape(BlockState state, Direction direction, BlockState neighbour, LevelAccessor level,
		BlockPos pos, BlockPos neighbourPos) {
		if (direction == Direction.UP && !(neighbour.getBlock() instanceof CrystalPullerHeadBlock))
			level.scheduleTick(pos, this, 1);
		return super.updateShape(state, direction, neighbour, level, pos, neighbourPos);
	}

	@Override
	@SuppressWarnings("deprecation")
	public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		if (!(level.getBlockState(pos.above()).getBlock() instanceof CrystalPullerHeadBlock))
			level.destroyBlock(pos, true);
	}

	/**
	 * What a charge takes, in hand, goes in, as much as fits; an empty hand takes out a finished boule, or failing that
	 * the last kind of thing put in that has not gone into the crucible yet.
	 */
	@Override
	public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
		BlockHitResult hit) {
		ItemStack held = player.getItemInHand(hand);
		return onBlockEntityUse(level, pos, puller -> {
			if (!held.isEmpty()) {
				if (!CrystalPullingRecipe.takes(level, held))
					return InteractionResult.PASS;
				// the client tries it on its copy of the charge, so both sides answer alike when it is full
				ItemStack left = puller.addCharge(held.copy(), level.isClientSide);
				if (left.getCount() == held.getCount())
					return InteractionResult.PASS;
				if (!level.isClientSide && !player.isCreative())
					player.setItemInHand(hand, left);
				return InteractionResult.sidedSuccess(level.isClientSide);
			}
			ItemStack taken = level.isClientSide ? ItemStack.EMPTY : puller.takeByHand();
			if (!level.isClientSide && taken.isEmpty())
				return InteractionResult.PASS;
			if (!level.isClientSide)
				player.getInventory().placeItemBackInInventory(taken);
			return InteractionResult.sidedSuccess(level.isClientSide);
		});
	}

	@Override
	public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
		IBE.onRemove(state, level, pos, newState);
	}

	@Override
	public InteractionResult onWrenched(BlockState state, UseOnContext context) {
		return InteractionResult.PASS;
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

	@Override
	public Class<CrystalPullerBlockEntity> getBlockEntityClass() {
		return CrystalPullerBlockEntity.class;
	}

	@Override
	public BlockEntityType<? extends CrystalPullerBlockEntity> getBlockEntityType() {
		return ModSilicon.CRYSTAL_PULLER_BE.get();
	}
}
