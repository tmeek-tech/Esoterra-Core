package com.mcremix.blastfurnace;

import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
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
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;

/**
 * Sets a whole hot blast stove down (0.53.0): two blocks across, its middle on the corner of the block it was put on
 * nearest where it was put (put against a side, it stands out from that side), its burner towards whoever put it there.
 * Every block it fills must be free; if one isn't, nothing goes down and it says which.
 */
public class HotBlastStoveItem extends BlockItem {
	public HotBlastStoveItem(Block block, Properties properties) {
		super(block, properties);
	}

	public HotBlastStoveBlock stove() {
		return (HotBlastStoveBlock) getBlock();
	}

	/** The stove's lowest north-west corner, for one set down as {@code context} says. */
	static BlockPos origin(BlockPlaceContext context) {
		BlockPos at = context.getClickedPos();
		Vec3 hit = context.getClickLocation();
		Direction face = context.getClickedFace();
		return new BlockPos(corner(at.getX(), hit.x, face, Axis.X), at.getY(), corner(at.getZ(), hit.z, face, Axis.Z));
	}

	/**
	 * Where the stove starts along one axis: put against a side across that axis it stands out from that side; otherwise
	 * it takes in the block put at and whichever neighbour is nearer where it was put.
	 */
	private static int corner(int at, double hit, Direction face, Axis axis) {
		if (face.getAxis() == axis)
			return face.getAxisDirection() == Direction.AxisDirection.POSITIVE ? at : at - 1;
		return hit - at >= 0.5 ? at : at - 1;
	}

	@Override
	public InteractionResult place(BlockPlaceContext context) {
		Level level = context.getLevel();
		if (!context.canPlace())
			return InteractionResult.FAIL;
		HotBlastStoveBlock block = stove();
		BlockPos origin = origin(context);
		Direction facing = context.getHorizontalDirection().getOpposite();
		Player player = context.getPlayer();

		List<BlockPos> parts = HotBlastStove.parts(origin, facing);
		for (int part = 0; part < parts.size(); part++) {
			BlockPos pos = parts.get(part);
			boolean free = level.isInWorldBounds(pos) && level.getBlockState(pos).canBeReplaced(context)
				&& level.isUnobstructed(block.partState(part, facing), pos, player == null ? CollisionContext.empty()
					: CollisionContext.of(player));
			if (!free) {
				if (player != null && !level.isClientSide)
					player.displayClientMessage(Component.translatable("mcremix.blast_furnace.no_room",
						pos.getX() + " " + pos.getY() + " " + pos.getZ()).withStyle(ChatFormatting.GOLD), true);
				return InteractionResult.FAIL;
			}
		}
		BlockPos core = parts.get(HotBlastStove.CORE);
		if (!level.isClientSide) {
			block.build(level, origin, facing);
			ItemStack stack = context.getItemInHand();
			BlockState placed = level.getBlockState(core);
			placed.getBlock().setPlacedBy(level, core, placed, player, stack);
			if (player instanceof ServerPlayer serverPlayer)
				CriteriaTriggers.PLACED_BLOCK.trigger(serverPlayer, core, stack);
			level.gameEvent(GameEvent.BLOCK_PLACE, core, GameEvent.Context.of(player, placed));
		}
		BlockState shown = block.defaultBlockState();
		SoundType sound = shown.getSoundType(level, core, player);
		level.playSound(player, core, getPlaceSound(shown, level, core, player), SoundSource.BLOCKS,
			(sound.getVolume() + 1) / 2f, sound.getPitch() * 0.8f);
		if (player == null || !player.getAbilities().instabuild)
			context.getItemInHand().shrink(1);
		return InteractionResult.sidedSuccess(level.isClientSide);
	}
}
