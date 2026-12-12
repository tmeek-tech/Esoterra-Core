package com.mcremix.uranium;

import java.util.List;

import javax.annotation.Nullable;

import com.mcremix.registry.ModUranium;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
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
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A Lead Pig (0.131.0, card 92's pick), the thick lead pot radioactive things are kept and carried in: it holds one
 * stack, and lets a hundredth of its radiation out ({@link com.mcremix.radiation.Radiation#LEAD_PIG}), standing or in a
 * pocket, as it comes away whole with what it holds. Use it with something in hand to put that in, with an empty hand
 * to take it out; funnels and hoppers reach it as they reach a chest.
 */
public class LeadPigBlock extends Block implements EntityBlock {
	private static final VoxelShape SHAPE = Shapes.or(box(4, 0, 4, 12, 9, 12), box(3.5, 9, 3.5, 12.5, 11, 12.5),
		box(7, 11, 7, 9, 12.5, 9));

	public LeadPigBlock(Properties properties) {
		super(properties);
	}

	@Override
	public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPE;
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
