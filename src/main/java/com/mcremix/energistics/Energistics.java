package com.mcremix.energistics;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Applied Energistics 2, played alongside (0.165.0; Taran, 2026-12-29: "Can you add Applied Energistics to the modpack?
 * Add quests for it to the quest book, ponder scenes, and change recipes to fit Esoterra. Meteorites should be on the
 * moon only"). It stays optional: without it nothing here does anything, and nothing outside this package, its Ponder
 * scenes and its tests names a class of it.
 *
 * <p>With it, its meteorites lie in the moon's craters ({@link SkyStone}, {@link com.mcremix.moon.SkyStoneMeteorite}) and
 * nowhere else, so its crystals and photomasks wait for the rocket: its villager sells neither ({@link ResearcherTrades}),
 * and its compass finds the moon's ({@link MeteoriteCompass}). Its parts are made this mod's way (tools/
 * gen_energistics.py), the quest book has a chapter for it ({@link com.mcremix.compat.QuestBook}), and its machines have
 * Ponder scenes ({@link com.mcremix.ponder.EnergisticsPonderPlugin}).
 */
public final class Energistics {
	public static final String ID = "ae2";

	private Energistics() {}

	/** Whether this game has it. */
	public static boolean there() {
		return There.YES;
	}

	private static final class There {
		static final boolean YES = ModList.get().isLoaded(ID);
	}

	public static ResourceLocation id(String path) {
		return new ResourceLocation(ID, path);
	}

	/** A block of it by name. */
	public static Block block(String path) {
		Block block = ForgeRegistries.BLOCKS.getValue(id(path));
		if (block == null || !ForgeRegistries.BLOCKS.containsKey(id(path)))
			throw new IllegalStateException("Applied Energistics has no block " + path);
		return block;
	}
}
