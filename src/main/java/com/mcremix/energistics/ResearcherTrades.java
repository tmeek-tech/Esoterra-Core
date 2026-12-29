package com.mcremix.energistics;

import java.util.Set;

import com.mcremix.McRemix;

import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.npc.VillagerTrades;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraftforge.event.village.VillagerTradesEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Applied Energistics' villager, the Fluix Researcher, takes a Charger for a job, and one cured in Esoterra would sell
 * certus quartz, sky stone and all four presses before anyone had flown. What only a meteorite holds is for whoever went
 * and got it: the Researcher no longer sells it, nor asks for the silicon nothing makes any more, and still buys and sells
 * the rest.
 */
@Mod.EventBusSubscriber(modid = McRemix.ID)
public final class ResearcherTrades {
	public static final String PROFESSION = "fluix_researcher";
	/** What comes from a meteorite, or is made of what does. */
	private static final Set<String> FROM_METEORITES = Set.of("certus_quartz_crystal", "sky_stone_block", "fluix_crystal",
		"calculation_processor_press", "engineering_processor_press", "logic_processor_press", "silicon_press");

	private ResearcherTrades() {}

	@SubscribeEvent
	public static void onTrades(VillagerTradesEvent event) {
		if (Energistics.id(PROFESSION).equals(ForgeRegistries.VILLAGER_PROFESSIONS.getKey(event.getType())))
			event.getTrades().values().forEach(level -> level.removeIf(ResearcherTrades::isOver));
	}

	private static boolean isOver(VillagerTrades.ItemListing listing) {
		MerchantOffer offer;
		try {
			offer = listing.getOffer(null, RandomSource.create(0)); // its own don't look at who is selling
		} catch (RuntimeException e) {
			return false; // another mod's might
		}
		return offer != null && (FROM_METEORITES.contains(theirs(offer.getResult()))
			|| theirs(offer.getBaseCostA()).equals("silicon"));
	}

	/** An item's name if it is that mod's, or nothing. */
	private static String theirs(ItemStack stack) {
		var id = ForgeRegistries.ITEMS.getKey(stack.getItem());
		return id != null && id.getNamespace().equals(Energistics.ID) ? id.getPath() : "";
	}
}
