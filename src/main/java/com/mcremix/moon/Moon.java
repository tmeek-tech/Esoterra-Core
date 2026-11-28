package com.mcremix.moon;

import com.mcremix.McRemix;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.dimension.LevelStem;

/**
 * The moon (0.46.0): a dimension of its own, reached only by rocket. Everything on it falls at a sixth of Earth's
 * gravity, nothing breathes or burns, and water boils away (its dimension type is ultrawarm, as the Nether's is).
 */
public final class Moon {
	private Moon() {}

	public static final ResourceKey<Level> LEVEL = ResourceKey.create(Registries.DIMENSION, McRemix.asResource("moon"));
	/** The moon as one of the world's dimensions, as its save lists them. */
	public static final ResourceKey<LevelStem> STEM = ResourceKey.create(Registries.LEVEL_STEM, LEVEL.location());
	/** Running out of air where there is none to breathe. */
	public static final ResourceKey<DamageType> VACUUM = ResourceKey.create(Registries.DAMAGE_TYPE,
		McRemix.asResource("vacuum"));
	/** The moon's pull against Earth's: things fall six times slower. */
	public static final double GRAVITY = 1 / 6.0;
	/** Earth's and the moon's pull in metres a second a second, for the rocket's sums. */
	public static final double EARTH_G = 9.81, MOON_G = 1.62;

	/** Whether this is the moon. */
	public static boolean is(Level level) {
		return level != null && level.dimension() == LEVEL;
	}

	/** Whether there is no air here: nothing burns or breathes. */
	public static boolean isAirless(LevelReader level) {
		return level instanceof Level l && is(l);
	}

	public static DamageSource vacuum(Level level) {
		return new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(VACUUM));
	}
}
