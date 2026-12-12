package com.mcremix.client;

import com.mcremix.McRemix;

import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Rolls the credits once the server says the player has held every element ({@link com.mcremix.element.FinaleNetwork}),
 * but not over anything on the screen: the last element often comes out of a chest, so they roll a second after it
 * closes, and after the world has loaded when it was earned on joining.
 */
@Mod.EventBusSubscriber(modid = McRemix.ID, value = Dist.CLIENT)
public final class FinaleClient {
	/** Ticks of nothing on screen before they roll. */
	private static final int SETTLE = 20;

	private static boolean pending;
	private static int clear;

	private FinaleClient() {}

	public static void roll() {
		pending = true;
		clear = 0;
	}

	@SubscribeEvent
	public static void onClientTick(TickEvent.ClientTickEvent event) {
		if (event.phase != TickEvent.Phase.END || !pending)
			return;
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || mc.level == null || mc.screen != null) {
			clear = 0;
			return;
		}
		if (++clear < SETTLE)
			return;
		pending = false;
		mc.setScreen(new FinaleScreen());
	}

	@SubscribeEvent
	public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
		pending = false;
	}
}
