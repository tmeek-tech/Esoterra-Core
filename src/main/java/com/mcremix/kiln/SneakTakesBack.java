package com.mcremix.kiln;

import com.mcremix.McRemix;

import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Sneaking on a Furnace or Steel Furnace takes things back out of it whatever is in hand (Taran, 2026-12-01: "Shift
 * right click should take items out of the furnace even if you have something in your hand"). The game gives a block a
 * sneaking click only when both hands are empty, so this gives it to the Furnace always. With nothing in it to take,
 * the item in hand is used as it would have been, so a block still goes down against an empty Furnace
 * ({@link KilnBlock#use}).
 */
@Mod.EventBusSubscriber(modid = McRemix.ID)
public class SneakTakesBack {
	@SubscribeEvent
	public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
		if (event.getEntity().isSecondaryUseActive()
			&& event.getLevel().getBlockState(event.getPos()).getBlock() instanceof KilnBlock)
			event.setUseBlock(Event.Result.ALLOW);
	}
}
