package com.mcremix.client;

import com.mcremix.McRemix;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Climbing in a rocket, the sky darkens toward black above about y 350 and the stars come out, day or night, until
 * at the edge of space there is no blue left (the design, "The trip"). Only so high does it show: nothing else climbs
 * there.
 */
@Mod.EventBusSubscriber(modid = McRemix.ID, value = Dist.CLIENT)
public class HighSky {
	/** Where the blue starts to go, and how far up it takes to go black. */
	private static final double FROM = 350, OVER = 500;

	/** How far toward black the sky is at this height, from 0 to 1: only over Earth. */
	public static float darkness(ClientLevel level, double y) {
		if (level == null || level.dimension() != Level.OVERWORLD || y <= FROM)
			return 0;
		return (float) Math.min(1, (y - FROM) / OVER);
	}

	/** How far toward black the sky is where the camera is. */
	public static float darkness(ClientLevel level) {
		return darkness(level, Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().y);
	}

	@SubscribeEvent
	public static void fog(ViewportEvent.ComputeFogColor event) {
		float dark = darkness(Minecraft.getInstance().level, event.getCamera().getPosition().y);
		if (dark <= 0)
			return;
		event.setRed(event.getRed() * (1 - dark));
		event.setGreen(event.getGreen() * (1 - dark));
		event.setBlue(event.getBlue() * (1 - dark));
	}
}
