package com.mcremix.moon;

import java.util.stream.Stream;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;

/**
 * The moon's two biomes, highlands and plains (maria), wherever {@link MoonTerrain} puts them. Biomes are filled in by
 * {@link MoonChunkGenerator} from the world's own terrain; this answers for places not generated yet, from the
 * world's seed, which the generator tells it as the world loads ({@link MoonRules#load}).
 */
public class MoonBiomeSource extends BiomeSource {
	public static final Codec<MoonBiomeSource> CODEC = RecordCodecBuilder.create(i -> i
		.group(Biome.CODEC.fieldOf("highlands").forGetter(s -> s.highlands),
			Biome.CODEC.fieldOf("plains").forGetter(s -> s.plains))
		.apply(i, i.stable(MoonBiomeSource::new)));

	private final Holder<Biome> highlands;
	private final Holder<Biome> plains;
	private volatile MoonTerrain terrain = new MoonTerrain(0);

	public MoonBiomeSource(Holder<Biome> highlands, Holder<Biome> plains) {
		this.highlands = highlands;
		this.plains = plains;
	}

	void setTerrain(MoonTerrain terrain) {
		this.terrain = terrain;
	}

	/** The biome at quart (x, z) of this terrain: plains where the ground is more plain than highland. */
	public Holder<Biome> biomeAt(MoonTerrain terrain, int quartX, int quartZ) {
		double x = QuartPos.toBlock(quartX) + 2, z = QuartPos.toBlock(quartZ) + 2;
		return terrain.plains(x, z) >= 0.5 ? plains : highlands;
	}

	@Override
	public Holder<Biome> getNoiseBiome(int x, int y, int z, Climate.Sampler sampler) {
		return biomeAt(terrain, x, z);
	}

	@Override
	protected Codec<? extends BiomeSource> codec() {
		return CODEC;
	}

	@Override
	protected Stream<Holder<Biome>> collectPossibleBiomes() {
		return Stream.of(highlands, plains);
	}
}
