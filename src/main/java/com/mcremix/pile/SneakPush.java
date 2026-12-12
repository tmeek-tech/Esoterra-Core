package com.mcremix.pile;

import com.mcremix.McRemix;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Sneaking with something in hand skips a block's own use, so a forced push, the sneaking one that shoves a slug
 * through a full line of fresh ones (card 103), never reached the channel: at a line's end, with what a channel takes in
 * hand, the channel's use runs all the same (0.132.0).
 */
@Mod.EventBusSubscriber(modid = McRemix.ID)
public final class SneakPush {
	private SneakPush() {}

	@SubscribeEvent
	public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
		Direction side = event.getFace();
		if (side == null || !event.getEntity().isSecondaryUseActive() || event.getItemStack().isEmpty())
			return;
		Level level = event.getLevel();
		BlockPos pos = event.getPos();
		if (level.getBlockState(pos).getBlock() instanceof FuelChannelBlock && FuelChannelBlock.endsAt(level, pos, side)
			&& PileLoads.fits(level, event.getItemStack()))
			event.setUseBlock(Event.Result.ALLOW);
	}
}
