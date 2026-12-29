package com.mcremix.energistics;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;

import javax.annotation.Nullable;

import com.google.common.collect.ImmutableMap;
import com.mcremix.McRemix;
import com.mcremix.colour.NewColour;

import appeng.api.util.AEColor;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * This mod's sixteen colours as Applied Energistics has colours (0.166.0; {@code AEColorMixin} adds them to its list): each
 * by name and in three strengths, for the parts of a screen and the lights in a smart cable. tools/
 * gen_energistics_colours.py draws the cables from the same three. And what its Color Applicator makes of a block that comes
 * in every colour, vanilla's and this mod's alike ({@link #dyed}). Only loaded where that mod is.
 */
public final class CableColours {
	private CableColours() {}

	/** Its name as that mod's list has it: Forest Green. */
	public static String name(NewColour c) {
		return Arrays.stream(c.id.split("_")).map(word -> Character.toUpperCase(word.charAt(0)) + word.substring(1))
			.collect(Collectors.joining(" "));
	}

	/** The key of its name on a screen. */
	public static String key(NewColour c) {
		return "gui.ae2." + name(c).replace(" ", "");
	}

	/** The dye's own colour. */
	public static int dark(NewColour c) {
		return c.diffuse;
	}

	/** Halfway to how the dye shines: a screen's middle tone, and paint. */
	public static int medium(NewColour c) {
		return mix(c.diffuse, c.text, 0.5f);
	}

	/** Its palest: the lit part of a screen. */
	public static int pale(NewColour c) {
		return mix(c.text, 0xFFFFFF, 0.7f);
	}

	private static int mix(int a, int b, float share) {
		int out = 0;
		for (int shift = 0; shift <= 16; shift += 8) {
			int from = a >> shift & 255, to = b >> shift & 255;
			out |= Math.round(from + (to - from) * share) << shift;
		}
		return out;
	}

	/** That mod's ids for one of each colour, with the new colours' after them: {@code ae2:plum_paint_ball}. */
	public static Map<AEColor, ResourceLocation> with(Map<AEColor, ResourceLocation> ids, String what) {
		ImmutableMap.Builder<AEColor, ResourceLocation> all = ImmutableMap.builder();
		all.putAll(ids);
		for (AEColor colour : AEColor.VALID_COLORS)
			if (!ids.containsKey(colour))
				all.put(colour, Energistics.id(colour.registryPrefix + "_" + what));
		return all.build();
	}

	private static final class Kinds {
		/** What comes in every colour, and what it is with the colour washed out, if that is anything else. */
		static final Map<String, Block> ALL = new LinkedHashMap<>();
		static {
			ALL.put("stained_glass_pane", Blocks.GLASS_PANE);
			ALL.put("stained_glass", Blocks.GLASS);
			ALL.put("glazed_terracotta", null);
			ALL.put("terracotta", Blocks.TERRACOTTA);
			ALL.put("wall_banner", Blocks.WHITE_WALL_BANNER);
			ALL.put("banner", Blocks.WHITE_BANNER);
			ALL.put("wool", Blocks.WHITE_WOOL);
			ALL.put("carpet", Blocks.WHITE_CARPET);
			ALL.put("concrete", null);
		}
	}

	/**
	 * This block in another colour (null washes it), where either is one of this mod's, or null where that mod knows the
	 * answer itself: it keeps vanilla's sixteen of each kind in lists of its own, and would wash a pane it was to dye plum.
	 */
	@Nullable
	public static Block dyed(Block block, @Nullable DyeColor colour) {
		ResourceLocation id = ForgeRegistries.BLOCKS.getKey(block);
		if (id == null)
			return null;
		boolean ours = id.getNamespace().equals(McRemix.ID), toOurs = colour != null && NewColour.isNew(colour);
		if (!ours && !toOurs)
			return null;
		for (Map.Entry<String, Block> kind : Kinds.ALL.entrySet()) {
			if (block != kind.getValue() && !isOne(id, kind.getKey()))
				continue;
			if (colour == null)
				return kind.getValue() == null ? block : kind.getValue();
			String wanted = colour.getName() + "_" + kind.getKey();
			return ForgeRegistries.BLOCKS.getValue(toOurs ? McRemix.asResource(wanted) : new ResourceLocation(wanted));
		}
		return null;
	}

	/** Whether an id is one of vanilla's or this mod's sixteen of a kind. */
	private static boolean isOne(ResourceLocation id, String kind) {
		if (!id.getPath().endsWith("_" + kind))
			return false;
		DyeColor colour = DyeColor.byName(id.getPath().substring(0, id.getPath().length() - kind.length() - 1), null);
		return colour != null && id.getNamespace().equals(NewColour.isNew(colour) ? McRemix.ID : "minecraft");
	}
}
