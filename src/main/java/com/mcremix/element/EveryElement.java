package com.mcremix.element;

import com.mcremix.McRemix;

import net.minecraft.advancements.Advancement;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.ServerAdvancementManager;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.entity.player.AdvancementEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Every Element (0.134.0, the goal's end; card 1's answer, an Every Element quest needing all 118): once a player has
 * held every element, each element's own hidden advancement earned ({@link HoldsElementTrigger}), they earn
 * {@code esoterra_core:every_element}, which the quest book's last quest reads, and the credits roll on their screen
 * (card 141's pick; {@link FinaleNetwork}). It is checked whenever an element's advancement is earned, and on joining,
 * for a player who held the last one before this was in the game.
 */
@Mod.EventBusSubscriber(modid = McRemix.ID)
public final class EveryElement {
	public static final ResourceLocation ADVANCEMENT = McRemix.asResource("every_element");
	private static final String CRITERION = "every_element";
	private static final String ELEMENTS = "elements/";

	private EveryElement() {}

	@SubscribeEvent
	public static void onEarned(AdvancementEvent.AdvancementEarnEvent event) {
		ResourceLocation id = event.getAdvancement().getId();
		if (event.getEntity() instanceof ServerPlayer player && id.getNamespace().equals(McRemix.ID)
			&& id.getPath().startsWith(ELEMENTS))
			check(player);
	}

	@SubscribeEvent
	public static void onLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
		if (event.getEntity() instanceof ServerPlayer player)
			check(player);
	}

	/** How many of the 118 elements the player has held. */
	public static int held(ServerPlayer player) {
		ServerAdvancementManager advancements = player.server.getAdvancements();
		int held = 0;
		for (Element element : PeriodicTable.all()) {
			Advancement advancement = advancements.getAdvancement(McRemix.asResource(ELEMENTS + element.id()));
			if (advancement != null && player.getAdvancements().getOrStartProgress(advancement).isDone())
				held++;
		}
		return held;
	}

	/**
	 * Gives the player Every Element and rolls the credits for them, if they have held every element and haven't had it
	 * yet; whether it did.
	 */
	public static boolean check(ServerPlayer player) {
		Advancement every = player.server.getAdvancements().getAdvancement(ADVANCEMENT);
		if (every == null || player.getAdvancements().getOrStartProgress(every).isDone()
			|| held(player) < PeriodicTable.all().size())
			return false;
		player.getAdvancements().award(every, CRITERION);
		FinaleNetwork.roll(player);
		return true;
	}
}
