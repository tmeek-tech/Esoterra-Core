package com.mcremix.decor;

import javax.annotation.Nullable;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * The colour an argon tube glows ({@link ArgonTubeBlock#COLOUR}). Argon on its own glows violet. A Chimney Spider Spine
 * from Exploration Remix, Taran's other mod, used on a tube lights its whole line in its spider's colour (Taran's ask,
 * 2026-11-30): the spine is the item {@link #SPINE}, and since Exploration Remix 0.29.1 it keeps its spider's colour as
 * the string tag {@link #TAG}, one of the names here. A spine from before that has no colour and does nothing to a tube.
 * Nothing here needs Exploration Remix loaded: without it there are no spines, and every tube glows violet.
 */
public enum TubeColour implements StringRepresentable {
	VIOLET("violet", MapColor.COLOR_PURPLE, 0xA860FF),
	MAGENTA("magenta", MapColor.COLOR_MAGENTA, 0xFF46CD),
	LIME("lime", MapColor.COLOR_LIGHT_GREEN, 0xB0FF46),
	LIGHT_BLUE("light_blue", MapColor.COLOR_LIGHT_BLUE, 0x7DAFFF);

	/** Exploration Remix's Chimney Spider Spine. */
	public static final ResourceLocation SPINE = new ResourceLocation("explorationremix", "chimney_lurker_fang");
	/** The spine's colour, one of these colours' names. */
	public static final String TAG = "explorationremix:neon";

	private final String name;
	/** Its colour on maps. */
	public final MapColor map;
	/** Its glow, as Exploration Remix colours its spiders and spines: the goggles' text, and the dust as it takes. */
	public final int rgb;

	TubeColour(String name, MapColor map, int rgb) {
		this.name = name;
		this.map = map;
		this.rgb = rgb;
	}

	@Override
	public String getSerializedName() {
		return name;
	}

	/** The words for it: "esoterra_core.argon_tube.colour." and its name. */
	public String translationKey() {
		return "esoterra_core.argon_tube.colour." + name;
	}

	@Nullable
	public static TubeColour byName(String name) {
		for (TubeColour c : values())
			if (c.name.equals(name))
				return c;
		return null;
	}

	/** The colour {@code stack} gives a tube, or null if it is not a coloured spine. */
	@Nullable
	public static TubeColour ofSpine(ItemStack stack) {
		return stack.isEmpty() ? null : ofSpine(ForgeRegistries.ITEMS.getKey(stack.getItem()), stack.getTag());
	}

	/** The colour an item {@code item} with the tag {@code tag} gives a tube, or null if it is not a coloured spine. */
	@Nullable
	public static TubeColour ofSpine(@Nullable ResourceLocation item, @Nullable CompoundTag tag) {
		if (!SPINE.equals(item) || tag == null || !tag.contains(TAG, Tag.TAG_STRING))
			return null;
		return byName(tag.getString(TAG));
	}
}
