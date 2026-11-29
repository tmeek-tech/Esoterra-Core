package com.mcremix.rocket;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mcremix.McRemix;
import com.mojang.datafixers.util.Pair;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.tags.TagKey;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * What a rocket weighs, in kilograms. Blocks weigh what the {@code rocket_mass} data says, by block or block tag
 * ({@code {"blocks": {"minecraft:stone": 2600, "#minecraft:logs": 600}}}), and anything it doesn't name is guessed from
 * its sound, which says roughly what it is made of, and its shape, so a slab weighs half its block. Fluids weigh their
 * density (a bucket of liquid oxygen 1.14 t, of kerosene 0.8 t; gases nothing to speak of), every item
 * {@link #ITEM} kilograms, and every rider {@link #RIDER}.
 */
public final class RocketMass extends SimpleJsonResourceReloadListener {
	public static final RocketMass INSTANCE = new RocketMass();
	public static final double ITEM = 10;
	public static final double RIDER = 100;

	private volatile Map<Block, Double> blocks = Map.of();
	private volatile List<Pair<TagKey<Block>, Double>> tags = List.of();
	private final Map<BlockState, Double> cache = new ConcurrentHashMap<>();

	private RocketMass() {
		super(new Gson(), "rocket_mass");
	}

	@Override
	protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager manager, ProfilerFiller profiler) {
		Map<Block, Double> blocks = new HashMap<>();
		List<Pair<TagKey<Block>, Double>> tags = new ArrayList<>();
		files.entrySet().stream().sorted(Map.Entry.comparingByKey()).forEach(file -> {
			try {
				JsonObject values = GsonHelper.getAsJsonObject(GsonHelper.convertToJsonObject(file.getValue(), "rocket mass"),
					"blocks");
				for (Map.Entry<String, JsonElement> entry : values.entrySet()) {
					String key = entry.getKey();
					double kg = entry.getValue().getAsDouble();
					if (key.startsWith("#")) {
						tags.add(Pair.of(TagKey.create(Registries.BLOCK, new ResourceLocation(key.substring(1))), kg));
						continue;
					}
					ResourceLocation id = ResourceLocation.tryParse(key);
					if (id != null && ForgeRegistries.BLOCKS.containsKey(id))
						blocks.put(ForgeRegistries.BLOCKS.getValue(id), kg);
				}
			} catch (RuntimeException e) {
				McRemix.LOGGER.error("Couldn't read rocket masses in {}", file.getKey(), e);
			}
		});
		this.blocks = blocks;
		this.tags = tags;
		cache.clear();
	}

	/** One block's kilograms. */
	public static double of(BlockState state) {
		return INSTANCE.cache.computeIfAbsent(state, INSTANCE::lookUp);
	}

	private double lookUp(BlockState state) {
		Double kg = blocks.get(state.getBlock());
		if (kg != null)
			return kg;
		for (Pair<TagKey<Block>, Double> tag : tags)
			if (state.is(tag.getFirst()))
				return tag.getSecond();
		return guess(state);
	}

	/** A full block of what it sounds like, times how much of a block its shape fills. */
	static double guess(BlockState state) {
		return density(state.getSoundType()) * fill(state);
	}

	/** Kilograms in a full block of what makes this sound: stone, wood, metal machinery and so on. */
	static double density(SoundType sound) {
		if (sound == SoundType.WOOD || sound == SoundType.NETHER_WOOD || sound == SoundType.CHERRY_WOOD
			|| sound == SoundType.BAMBOO_WOOD || sound == SoundType.BAMBOO || sound == SoundType.SCAFFOLDING
			|| sound == SoundType.LADDER)
			return 600;
		if (sound == SoundType.METAL || sound == SoundType.COPPER || sound == SoundType.NETHERITE_BLOCK
			|| sound == SoundType.ANVIL || sound == SoundType.CHAIN || sound == SoundType.LANTERN)
			// most metal blocks on a rocket are machines and casings, mostly air inside
			return 1000;
		if (sound == SoundType.GLASS)
			return 2500;
		if (sound == SoundType.WOOL || sound == SoundType.MOSS || sound == SoundType.MOSS_CARPET)
			return 150;
		if (sound == SoundType.SAND || sound == SoundType.SUSPICIOUS_SAND)
			return 1600;
		if (sound == SoundType.GRAVEL || sound == SoundType.SUSPICIOUS_GRAVEL || sound == SoundType.ROOTED_DIRT
			|| sound == SoundType.MUD || sound == SoundType.PACKED_MUD || sound == SoundType.GRASS)
			return 1500;
		if (sound == SoundType.SNOW || sound == SoundType.POWDER_SNOW)
			return 300;
		if (sound == SoundType.SLIME_BLOCK || sound == SoundType.HONEY_BLOCK || sound == SoundType.CORAL_BLOCK)
			return 1100;
		if (sound == SoundType.BONE_BLOCK)
			return 1900;
		return 2600;
	}

	/** How much of a block its collision shape fills, or a little of its outline for a block you walk through. */
	static double fill(BlockState state) {
		try {
			double solid = volume(state.getCollisionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO));
			double outline = volume(state.getShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO));
			return Math.max(0.02, Math.max(solid, outline * 0.1));
		} catch (RuntimeException e) {
			return 1;
		}
	}

	private static double volume(VoxelShape shape) {
		double total = 0;
		for (AABB box : shape.toAabbs())
			total += box.getXsize() * box.getYsize() * box.getZsize();
		return Math.min(1, total);
	}

	/** A fluid's kilograms: its density, in kg per cubic metre, is kilograms a bucket. */
	public static double of(FluidStack stack) {
		if (stack.isEmpty())
			return 0;
		return stack.getAmount() * perMb(stack.getFluid());
	}

	public static double perMb(Fluid fluid) {
		return Math.max(0, fluid.getFluidType().getDensity()) / 1000.0;
	}
}
