package com.mcremix.car;

import java.util.IdentityHashMap;
import java.util.Map;

import com.mcremix.McRemix;
import com.mcremix.car.physics.Surface;

import net.minecraft.core.registries.Registries;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * What a block is to a tyre (0.48.0): first by the block tags esoterra_core:car_surfaces/&lt;surface&gt; (so a pack can sort
 * its own blocks), then by what the block is in the vanilla game, then by the sound it makes underfoot. Anything else is
 * road.
 */
public final class CarSurfaces {
	private static final Map<Surface, TagKey<Block>> TAGS = new IdentityHashMap<>();
	private static final Map<Block, Surface> CACHE = new IdentityHashMap<>();

	static {
		for (Surface surface : Surface.ALL)
			TAGS.put(surface, TagKey.create(Registries.BLOCK, McRemix.asResource("car_surfaces/" + surface.name())));
	}

	private CarSurfaces() {}

	public static TagKey<Block> tag(Surface surface) {
		return TAGS.get(surface);
	}

	/** Forgets what it worked out, as tags reload. */
	public static synchronized void clear() {
		CACHE.clear();
	}

	public static Surface of(BlockState state) {
		Block block = state.getBlock();
		Surface known;
		synchronized (CarSurfaces.class) {
			known = CACHE.get(block);
		}
		if (known != null)
			return known;
		Surface surface = work(state);
		synchronized (CarSurfaces.class) {
			CACHE.put(block, surface);
		}
		return surface;
	}

	private static Surface work(BlockState state) {
		for (Surface surface : Surface.ALL)
			if (state.is(TAGS.get(surface)))
				return surface;
		Block block = state.getBlock();
		if (block == Blocks.BLUE_ICE)
			return Surface.BLUE_ICE;
		if (block == Blocks.PACKED_ICE)
			return Surface.PACKED_ICE;
		if (state.is(BlockTags.ICE))
			return Surface.ICE;
		if (state.is(BlockTags.SNOW))
			return Surface.SNOW;
		if (block == Blocks.SOUL_SAND || block == Blocks.SOUL_SOIL)
			return Surface.SOUL_SAND;
		if (block == Blocks.MUD || block == Blocks.MUDDY_MANGROVE_ROOTS || block == Blocks.MANGROVE_ROOTS)
			return Surface.MUD;
		if (state.is(BlockTags.SAND))
			return Surface.SAND;
		if (block == Blocks.GRAVEL || block == Blocks.SUSPICIOUS_GRAVEL)
			return Surface.GRAVEL;
		if (block == Blocks.CLAY)
			return Surface.CLAY;
		if (block == Blocks.FARMLAND)
			return Surface.FARMLAND;
		if (block == Blocks.DIRT_PATH)
			return Surface.PATH;
		if (block == Blocks.HONEY_BLOCK)
			return Surface.HONEY;
		if (block == Blocks.SLIME_BLOCK)
			return Surface.SLIME;
		if (state.is(BlockTags.LEAVES))
			return Surface.LEAVES;
		if (state.is(BlockTags.WOOL) || state.is(BlockTags.WOOL_CARPETS))
			return Surface.WOOL;
		if (state.is(BlockTags.DIRT) || state.is(BlockTags.NYLIUM))
			return Surface.DIRT;
		SoundType sound = state.getSoundType();
		if (sound == SoundType.GRAVEL)
			return Surface.GRAVEL;
		if (sound == SoundType.SAND)
			return Surface.SAND;
		if (sound == SoundType.SNOW || sound == SoundType.POWDER_SNOW)
			return Surface.SNOW;
		if (sound == SoundType.GRASS || sound == SoundType.ROOTED_DIRT || sound == SoundType.MOSS)
			return Surface.DIRT;
		if (sound == SoundType.MUD || sound == SoundType.PACKED_MUD)
			return sound == SoundType.MUD ? Surface.MUD : Surface.DIRT;
		if (sound == SoundType.WOOD || sound == SoundType.NETHER_WOOD || sound == SoundType.BAMBOO_WOOD
			|| sound == SoundType.CHERRY_WOOD || state.is(BlockTags.PLANKS) || state.is(BlockTags.LOGS))
			return Surface.PLANKS;
		if (sound == SoundType.METAL || sound == SoundType.NETHERITE_BLOCK || sound == SoundType.COPPER
			|| sound == SoundType.ANVIL || sound == SoundType.CHAIN || sound == SoundType.LANTERN)
			return Surface.METAL;
		if (sound == SoundType.GLASS)
			return Surface.GLASS;
		if (sound == SoundType.WOOL)
			return Surface.WOOL;
		return Surface.ROAD;
	}
}
