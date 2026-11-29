package com.mcremix.arcfurnace;

import java.util.List;

import com.mcremix.registry.ModBlocks;

import net.minecraft.ChatFormatting;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.shapes.CollisionContext;

/**
 * Places a whole Arc Furnace (0.49.0): its middle column where it is put, its spout towards whoever places it. Every
 * block it fills must be free; if one isn't, nothing is placed and it says which.
 */
public class ArcFurnaceItem extends BlockItem {
	public ArcFurnaceItem(Block block, Properties properties) {
		super(block, properties);
	}

	/** The state of each of a furnace's blocks, faced {@code facing}, in part order. */
	public static BlockState partState(int part, Direction facing) {
		if (part == ArcFurnaceLayout.CORE)
			return ModBlocks.ARC_FURNACE.getDefaultState().setValue(ArcFurnaceBlock.HORIZONTAL_FACING, facing);
		return ModBlocks.ARC_FURNACE_PART.getDefaultState().setValue(ArcFurnacePartBlock.PART, part)
			.setValue(ArcFurnacePartBlock.FACING, facing);
	}

	/** Sets a whole furnace down with no questions asked, as a structure or a test would; returns its core. */
	public static BlockPos build(Level level, BlockPos origin, Direction facing) {
		List<BlockPos> parts = ArcFurnaceLayout.parts(origin, facing);
		for (int part = 0; part < parts.size(); part++)
			level.setBlock(parts.get(part), partState(part, facing), Block.UPDATE_ALL);
		return parts.get(ArcFurnaceLayout.CORE);
	}

	@Override
	public InteractionResult place(BlockPlaceContext context) {
		Level level = context.getLevel();
		if (!context.canPlace())
			return InteractionResult.FAIL;
		Direction facing = context.getHorizontalDirection().getOpposite();
		BlockPos origin = context.getClickedPos().offset(-1, 0, -1);
		Player player = context.getPlayer();

		List<BlockPos> parts = ArcFurnaceLayout.parts(origin, facing);
		for (int part = 0; part < parts.size(); part++) {
			BlockPos at = parts.get(part);
			BlockState there = level.getBlockState(at);
			boolean free = level.isInWorldBounds(at) && there.canBeReplaced(context)
				&& level.isUnobstructed(partState(part, facing), at, player == null ? CollisionContext.empty()
					: CollisionContext.of(player));
			if (!free) {
				if (player != null && !level.isClientSide)
					player.displayClientMessage(Component.translatable("mcremix.arc_furnace.no_room",
						at.getX() + " " + at.getY() + " " + at.getZ()).withStyle(ChatFormatting.GOLD), true);
				return InteractionResult.FAIL;
			}
		}
		if (!level.isClientSide) {
			BlockPos core = build(level, origin, facing);
			ItemStack stack = context.getItemInHand();
			updateCustomBlockEntityTag(level, player, core, stack);
			BlockState placed = level.getBlockState(core);
			placed.getBlock().setPlacedBy(level, core, placed, player, stack);
			if (player instanceof ServerPlayer serverPlayer)
				CriteriaTriggers.PLACED_BLOCK.trigger(serverPlayer, core, stack);
			level.gameEvent(GameEvent.BLOCK_PLACE, core, GameEvent.Context.of(player, placed));
		}
		BlockState shown = getBlock().defaultBlockState();
		SoundType sound = shown.getSoundType(level, origin, player);
		level.playSound(player, origin.offset(1, 0, 1), getPlaceSound(shown, level, origin, player), SoundSource.BLOCKS,
			(sound.getVolume() + 1) / 2f, sound.getPitch() * 0.8f);
		if (player == null || !player.getAbilities().instabuild)
			context.getItemInHand().shrink(1);
		return InteractionResult.sidedSuccess(level.isClientSide);
	}
}
