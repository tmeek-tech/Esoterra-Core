package com.mcremix.uranium;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;

import com.mcremix.registry.ModUranium;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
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
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A Lead Pig (0.131.0, card 92's pick), the thick lead pot radioactive things are kept and carried in: it holds one
 * stack, and lets a hundredth of its radiation out ({@link com.mcremix.radiation.Radiation#LEAD_PIG}), standing or in a
 * pocket, as it comes away whole with what it holds. Use it with something in hand to put that in, with an empty hand
 * to take it out; funnels and hoppers reach it as they reach a chest. Since 0.152.0 it is cast as the game's pig, its
 * back the lid, set down with its snout toward the player.
 */
public class LeadPigBlock extends Block implements EntityBlock {
	public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;

	/** The pig's outline facing each way: legs, body and lid, knob, head and snout (gen_uranium.pig_model's). */
	private static final Map<Direction, VoxelShape> SHAPES = new EnumMap<>(Direction.class);

	static {
		for (Direction facing : Direction.Plane.HORIZONTAL)
			SHAPES.put(facing, Shapes.or(turned(facing, 5, 0, 7, 7, 3, 9), turned(facing, 9, 0, 7, 11, 3, 9),
				turned(facing, 5, 0, 12, 7, 3, 14), turned(facing, 9, 0, 12, 11, 3, 14), turned(facing, 4, 3, 6, 12, 10, 15),
				turned(facing, 7, 10, 9, 9, 11, 11), turned(facing, 5, 4, 2, 11, 10, 6),
				turned(facing, 6, 5, 1, 10, 8, 2)));
	}

	/** A box of the pig drawn facing north, turned as the block state turns its model. */
	private static VoxelShape turned(Direction facing, double x0, double y0, double z0, double x1, double y1,
		double z1) {
		return switch (facing) {
			case EAST -> box(16 - z1, y0, x0, 16 - z0, y1, x1);
			case SOUTH -> box(16 - x1, y0, 16 - z1, 16 - x0, y1, 16 - z0);
			case WEST -> box(z0, y0, 16 - x1, z1, y1, 16 - x0);
			default -> box(x0, y0, z0, x1, y1, z1);
		};
	}

	public LeadPigBlock(Properties properties) {
		super(properties);
		registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING);
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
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
	public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPES.get(state.getValue(FACING));
	}

	@Override
	public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
		BlockHitResult hit) {
		if (!(level.getBlockEntity(pos) instanceof LeadPigBlockEntity pig))
			return InteractionResult.PASS;
		ItemStack inHand = player.getItemInHand(hand);
		if (!inHand.isEmpty()) {
			if (inHand.is(asItem()))
				return InteractionResult.PASS;
			ItemStack left = pig.slot().insertItem(0, inHand.copy(), level.isClientSide);
			if (left.getCount() == inHand.getCount())
				return InteractionResult.PASS;
			if (!level.isClientSide) {
				player.setItemInHand(hand, left);
				lid(level, pos, 0.8f);
			}
			return InteractionResult.sidedSuccess(level.isClientSide);
		}
		if (pig.held().isEmpty() || hand != InteractionHand.MAIN_HAND)
			return InteractionResult.PASS;
		if (!level.isClientSide) {
			player.setItemInHand(hand, pig.slot().extractItem(0, 64, false));
			lid(level, pos, 0.7f);
		}
		return InteractionResult.sidedSuccess(level.isClientSide);
	}

	/** The heavy lid lifted and set down again. */
	private static void lid(Level level, BlockPos pos, float pitch) {
		level.playSound(null, pos, SoundEvents.IRON_TRAPDOOR_CLOSE, SoundSource.BLOCKS, 0.6f, pitch);
	}

	@Override
	public boolean hasAnalogOutputSignal(BlockState state) {
		return true;
	}

	@Override
	public int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
		if (!(level.getBlockEntity(pos) instanceof LeadPigBlockEntity pig) || pig.held().isEmpty())
			return 0;
		ItemStack held = pig.held();
		return 1 + Math.round(14f * held.getCount() / held.getMaxStackSize());
	}

	@Nullable
	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return ModUranium.LEAD_PIG_BE.create(pos, state);
	}

	/** What a pig's item holds, under its name. */
	@Override
	public void appendHoverText(ItemStack stack, @Nullable BlockGetter level, List<Component> tooltip, TooltipFlag flag) {
		CompoundTag tag = BlockItem.getBlockEntityData(stack);
		if (tag == null || !tag.contains(LeadPigBlockEntity.ITEM, Tag.TAG_COMPOUND))
			return;
		ItemStack held = ItemStack.of(tag.getCompound(LeadPigBlockEntity.ITEM));
		if (!held.isEmpty())
			tooltip.add(Component.translatable("block.esoterra_core.lead_pig.holds", held.getCount(), held.getHoverName())
				.withStyle(ChatFormatting.GRAY));
	}
}
