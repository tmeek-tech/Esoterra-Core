package com.mcremix.blastfurnace;

import java.util.List;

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
 * Sets a whole blast furnace section down (0.53.0). Put on the top of another section it sits square on it and faces
 * its way, so a furnace stacks straight; anywhere else its middle goes where it was put, its front (the hearth's
 * taphole) towards whoever put it there. Every block it fills must be free; if one isn't, nothing goes down and it says
 * which.
 */
public class BlastFurnaceSectionItem extends BlockItem {
	public BlastFurnaceSectionItem(Block block, Properties properties) {
		super(block, properties);
	}

	public BlastFurnaceSectionBlock section() {
		return (BlastFurnaceSectionBlock) getBlock();
	}

	@Override
	public InteractionResult place(BlockPlaceContext context) {
		Level level = context.getLevel();
		if (!context.canPlace())
			return InteractionResult.FAIL;
		BlastFurnaceSectionBlock block = section();
		BlockPos at = context.getClickedPos();
		BlockPos origin = at.offset(-1, 0, -1);
		Direction facing = context.getHorizontalDirection().getOpposite();
		BlockPos below = at.below();
		BlockState under = level.getBlockState(below);
		if (under.getBlock() instanceof BlastFurnaceSectionBlock other) {
			BlockPos base = other.origin(below, under);
			if (base.getY() + other.kind.height == at.getY()) {
				origin = new BlockPos(base.getX(), at.getY(), base.getZ());
				facing = other.facing(under);
			}
		}
		Player player = context.getPlayer();

		List<BlockPos> parts = BlastFurnaceSection.parts(block.kind, origin, facing);
		for (int part = 0; part < parts.size(); part++) {
			BlockPos pos = parts.get(part);
			BlockState there = level.getBlockState(pos);
			boolean free = level.isInWorldBounds(pos) && there.canBeReplaced(context)
				&& level.isUnobstructed(block.partState(part, facing), pos, player == null ? CollisionContext.empty()
					: CollisionContext.of(player));
			if (!free) {
				if (player != null && !level.isClientSide)
					player.displayClientMessage(Component.translatable("mcremix.blast_furnace.no_room",
						pos.getX() + " " + pos.getY() + " " + pos.getZ()).withStyle(ChatFormatting.GOLD), true);
				return InteractionResult.FAIL;
			}
		}
		if (!level.isClientSide) {
			for (int part = 0; part < parts.size(); part++)
				level.setBlock(parts.get(part), block.partState(part, facing), Block.UPDATE_ALL);
			BlockPos drop = parts.get(BlastFurnaceSection.DRAWN);
			ItemStack stack = context.getItemInHand();
			BlockState placed = level.getBlockState(drop);
			placed.getBlock().setPlacedBy(level, drop, placed, player, stack);
			if (player instanceof ServerPlayer serverPlayer)
				CriteriaTriggers.PLACED_BLOCK.trigger(serverPlayer, drop, stack);
			level.gameEvent(GameEvent.BLOCK_PLACE, drop, GameEvent.Context.of(player, placed));
		}
		BlockState shown = block.defaultBlockState();
		SoundType sound = shown.getSoundType(level, origin, player);
		level.playSound(player, origin.offset(1, 0, 1), getPlaceSound(shown, level, origin, player), SoundSource.BLOCKS,
			(sound.getVolume() + 1) / 2f, sound.getPitch() * 0.8f);
		if (player == null || !player.getAbilities().instabuild)
			context.getItemInHand().shrink(1);
		return InteractionResult.sidedSuccess(level.isClientSide);
	}
}
