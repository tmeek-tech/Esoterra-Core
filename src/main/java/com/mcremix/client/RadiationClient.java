package com.mcremix.client;

import javax.annotation.Nullable;

import com.mcremix.McRemix;
import com.mcremix.moon.Moon;
import com.mcremix.registry.ModUranium;
import com.mcremix.uranium.CounterClicks;
import com.mcremix.uranium.CounterDial;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Radiation on the client (0.131.0). The server tells it once a second the dose a second where its player stands and
 * how much has built up in them ({@link com.mcremix.radiation.RadiationNetwork}).
 *
 * <p>What has built up clouds their sight ({@link RadiationOverlay}), eased over the second between readings.
 *
 * <p>A Radiation Counter in the hotbar or the off hand clicks at random, as a real one does, faster the more radiation
 * there is where its player stands, and its needle swings to match, in the hotbar and in hand (card 94). Placed, it
 * clicks by the reading its block shows ({@link com.mcremix.uranium.RadiationCounterBlockEntity}).
 */
@Mod.EventBusSubscriber(modid = McRemix.ID, value = Dist.CLIENT)
public final class RadiationClient {
	/** Ticks after the last reading that it still counts: past that the counter has heard nothing. */
	private static final int STALE = 100;

	private static float rate;
	private static int age = STALE;
	/** Where the needle stands now, swinging toward where it should be. */
	private static float needle;
	/** How much has built up, 0 to 1: as the server last said, and as shown now and the tick before. */
	private static float builtUp, shown, shownBefore;

	private RadiationClient() {}

	public static void read(float dose, float built) {
		rate = dose;
		builtUp = Mth.clamp(built, 0, 1);
		age = 0;
	}

	/** How much has built up, 0 to 1, as the haze shows it this frame. */
	public static float shown(float partialTick) {
		return Mth.lerp(partialTick, shownBefore, shown);
	}

	/** The needle, as the counter's item models pick a drawing by it. */
	public static void setup() {
		Item counter = ModUranium.RADIATION_COUNTER.get().asItem();
		ItemProperties.register(counter, McRemix.asResource("reading"), RadiationClient::needleFor);
	}

	private static float needleFor(ItemStack stack, @Nullable ClientLevel level, @Nullable LivingEntity entity, int seed) {
		return entity instanceof LocalPlayer ? needle : 0;
	}

	/** Clicks a second for the local player now. */
	public static double clicks(Level level) {
		return CounterDial.clicks(age < STALE ? rate : 0, Moon.is(level));
	}

	@SubscribeEvent
	public static void onClientTick(TickEvent.ClientTickEvent event) {
		if (event.phase != TickEvent.Phase.END)
			return;
		Minecraft mc = Minecraft.getInstance();
		LocalPlayer player = mc.player;
		if (player == null || mc.level == null || mc.isPaused())
			return;
		age++;
		// the haze thickens and thins smoothly over the second between readings
		shownBefore = shown;
		shown += (builtUp - shown) * 0.12f;
		if (Math.abs(builtUp - shown) < 0.0005f)
			shown = builtUp;
		RadiationOverlay.tick(player.getRandom(), shown);

		double clicks = clicks(mc.level);
		float target = (float) CounterDial.needle(clicks);
		// the needle swings over in about half a second, and trembles a little with the clicks
		needle += (target - needle) * 0.25f;
		if (target > 0.02f)
			needle += (player.getRandom().nextFloat() - 0.5f) * 0.01f;
		needle = Mth.clamp(needle, 0, 1);
		if (holdsCounter(player.getInventory()))
			CounterClicks.click(mc.level, player.position().add(0, 1, 0), clicks, 0.45f, player.getRandom());
	}

	/** Forgets it all on leaving a world, so the next starts clear. */
	@SubscribeEvent
	public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
		rate = 0;
		age = STALE;
		needle = 0;
		builtUp = shown = shownBefore = 0;
		RadiationOverlay.clear();
	}

	/** A counter in the hotbar or the off hand. */
	private static boolean holdsCounter(Inventory inventory) {
		Item counter = ModUranium.RADIATION_COUNTER.get().asItem();
		for (int slot = 0; slot < Inventory.getSelectionSize(); slot++)
			if (inventory.getItem(slot).is(counter))
				return true;
		return inventory.offhand.get(0).is(counter);
	}

}
