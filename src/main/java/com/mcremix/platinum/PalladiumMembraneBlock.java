package com.mcremix.platinum;

import java.util.List;

import javax.annotation.Nullable;

import com.mcremix.registry.ModPlatinum;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.simibubi.create.foundation.block.IBE;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A palladium membrane (0.126.0, the element goal's fifth stage; design/periodic-table.md's uses table, card 49's pick):
 * a palladium foil in a steel shell on two saddles, a flanged port at each end and one on top. Set over heat and fed
 * fuel gas at an end, it parts it ({@link PalladiumMembraneBlockEntity}). It lies along the way it was placed, as a log
 * does; a wrench on its top turns it. Hydrogen in it below Hot cracks the foil ({@link #CRACKED}); a palladium foil used
 * on it mends it. Broken, a cracked one comes away cracked (its loot table copies the state), and says so.
 */
public class PalladiumMembraneBlock extends Block implements IBE<PalladiumMembraneBlockEntity>, IWrenchable {
	public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;
	/** Its foil cracked: it parts nothing, and takes nothing in, until a palladium foil mends it. */
	public static final BooleanProperty CRACKED = BooleanProperty.create("cracked");

	/** Its boxes along x, as tools/gen_platinum.py models it: saddles, shell (with its rounding), end flanges, port. */
	private static final VoxelShape ALONG_X = Shapes.or(
		box(3, 0, 4, 5, 3, 12), box(11, 0, 4, 13, 3, 12),
		box(1, 3, 4, 15, 11, 12), box(1, 4, 3, 15, 10, 13),
		box(0, 2, 2, 1, 12, 14), box(15, 2, 2, 16, 12, 14),
		box(6, 11, 6, 10, 15, 10), box(5, 15, 5, 11, 16, 11)).optimize();
	private static final VoxelShape ALONG_Z = Shapes.or(
		box(4, 0, 3, 12, 3, 5), box(4, 0, 11, 12, 3, 13),
		box(4, 3, 1, 12, 11, 15), box(3, 4, 1, 13, 10, 15),
		box(2, 2, 0, 14, 12, 1), box(2, 2, 15, 14, 12, 16),
		box(6, 11, 6, 10, 15, 10), box(5, 15, 5, 11, 16, 11)).optimize();

	public PalladiumMembraneBlock(Properties properties) {
		super(properties);
		registerDefaultState(stateDefinition.any().setValue(AXIS, Direction.Axis.X).setValue(CRACKED, false));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(AXIS, CRACKED);
	}

	/** Along the way it was placed: its ends toward the player and away. */
	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		return defaultBlockState().setValue(AXIS, context.getHorizontalDirection().getAxis());
	}

	@Override
	@SuppressWarnings("deprecation")
	public BlockState rotate(BlockState state, Rotation rotation) {
		return rotation == Rotation.CLOCKWISE_90 || rotation == Rotation.COUNTERCLOCKWISE_90
			? state.setValue(AXIS, state.getValue(AXIS) == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X)
			: state;
	}

	@Override
	@SuppressWarnings("deprecation")
	public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return state.getValue(AXIS) == Direction.Axis.X ? ALONG_X : ALONG_Z;
	}

	@Override
	@SuppressWarnings("deprecation")
	public boolean isPathfindable(BlockState state, BlockGetter level, BlockPos pos, PathComputationType type) {
		return false;
	}

	/** Whether {@code state} is a cracked membrane. */
	public static boolean cracked(BlockState state) {
		return state.hasProperty(CRACKED) && state.getValue(CRACKED);
	}

	/** A palladium foil used on a cracked membrane mends it, taking the foil. */
	@Override
	@SuppressWarnings("deprecation")
	public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
		BlockHitResult hit) {
		ItemStack held = player.getItemInHand(hand);
		if (!held.is(ModPlatinum.PALLADIUM_FOIL.get()))
			return InteractionResult.PASS;
		if (!cracked(state)) {
			if (!level.isClientSide)
				player.displayClientMessage(Component.translatable("esoterra_core.palladium_membrane.not_cracked"),
					true);
			return InteractionResult.sidedSuccess(level.isClientSide);
		}
		if (!level.isClientSide) {
			level.setBlock(pos, state.setValue(CRACKED, false), Block.UPDATE_ALL);
			withBlockEntityDo(level, pos, PalladiumMembraneBlockEntity::mended);
			if (!player.getAbilities().instabuild)
				held.shrink(1);
			level.playSound(null, pos, SoundEvents.SMITHING_TABLE_USE, SoundSource.BLOCKS, 0.7f, 1.3f);
			player.displayClientMessage(Component.translatable("esoterra_core.palladium_membrane.mended"), true);
		}
		return InteractionResult.sidedSuccess(level.isClientSide);
	}

	/** A cracked one, picked up, says so: it goes back down cracked. */
	@Override
	public void appendHoverText(ItemStack stack, @Nullable BlockGetter level, List<Component> tooltip,
		TooltipFlag flag) {
		CompoundTag states = stack.getTagElement(BlockItem.BLOCK_STATE_TAG);
		if (states != null && "true".equals(states.getString(CRACKED.getName())))
			tooltip.add(Component.translatable("esoterra_core.palladium_membrane.cracked_item")
				.withStyle(ChatFormatting.RED));
	}

	@Override
	@SuppressWarnings("deprecation")
	public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
		IBE.onRemove(state, level, pos, newState);
	}

	@Override
	public Class<PalladiumMembraneBlockEntity> getBlockEntityClass() {
		return PalladiumMembraneBlockEntity.class;
	}

	@Override
	public BlockEntityType<? extends PalladiumMembraneBlockEntity> getBlockEntityType() {
		return ModPlatinum.PALLADIUM_MEMBRANE_BE.get();
	}
}
