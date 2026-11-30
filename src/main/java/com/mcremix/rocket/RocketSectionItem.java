package com.mcremix.rocket;

import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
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
 * Places a whole rocket section (0.47.0): set on top of another section, it sits square on it, so a rocket stacks
 * straight; anywhere else, its middle goes where it was placed. Every block it fills must be free.
 */
public class RocketSectionItem extends BlockItem {
	public RocketSectionItem(Block block, Properties properties) {
		super(block, properties);
	}

	public RocketSectionBlock<?> section() {
		return (RocketSectionBlock<?>) getBlock();
	}

	/** Its lowest north-west corner, placed at {@code at}: square on a section under it, or centred. */
	public BlockPos origin(Level level, BlockPos at) {
		BlockPos below = at.below();
		BlockState under = level.getBlockState(below);
		RocketSectionBlock<?> other = RocketSectionBlock.of(under);
		if (other != null) {
			BlockPos origin = other.origin(below, under);
			if (origin.getY() + other.kind.height == at.getY())
				return new BlockPos(origin.getX(), at.getY(), origin.getZ());
		}
		return at.offset(-1, 0, -1);
	}

	@Override
	public InteractionResult place(BlockPlaceContext context) {
		Level level = context.getLevel();
		if (!context.canPlace())
			return InteractionResult.FAIL;
		RocketSectionBlock<?> block = section();
		BlockPos origin = origin(level, context.getClickedPos());
		Direction facing = context.getHorizontalDirection().getOpposite();
		Player player = context.getPlayer();

		List<BlockPos> parts = RocketSection.parts(block.kind, origin);
		for (int part = 0; part < parts.size(); part++) {
			BlockPos at = parts.get(part);
			BlockState there = level.getBlockState(at);
			boolean free = level.isInWorldBounds(at) && there.canBeReplaced(context)
				&& level.isUnobstructed(block.partState(part, facing), at, player == null ? CollisionContext.empty()
					: CollisionContext.of(player));
			if (!free) {
				if (player != null && !level.isClientSide)
					player.displayClientMessage(Component.translatable("mcremix.rocket.no_room",
						at.getX() + " " + at.getY() + " " + at.getZ()).withStyle(ChatFormatting.GOLD), true);
				return InteractionResult.FAIL;
			}
		}
		if (!level.isClientSide) {
			ItemStack stack = context.getItemInHand();
			for (int part = 0; part < parts.size(); part++)
				level.setBlock(parts.get(part), block.placedState(block.partState(part, facing), stack),
					Block.UPDATE_ALL);
			BlockPos core = parts.get(block.kind.core());
			updateCustomBlockEntityTag(level, player, core, stack);
			BlockState placed = level.getBlockState(core);
			placed.getBlock().setPlacedBy(level, core, placed, player, stack);
			level.gameEvent(GameEvent.BLOCK_PLACE, core, GameEvent.Context.of(player, placed));
		}
		SoundType sound = block.defaultBlockState().getSoundType(level, origin, player);
		level.playSound(player, origin.offset(1, 0, 1), getPlaceSound(block.defaultBlockState(), level, origin, player),
			SoundSource.BLOCKS, (sound.getVolume() + 1) / 2f, sound.getPitch() * 0.8f);
		if (player == null || !player.getAbilities().instabuild)
			context.getItemInHand().shrink(1);
		return InteractionResult.sidedSuccess(level.isClientSide);
	}
}
