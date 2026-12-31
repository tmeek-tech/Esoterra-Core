package com.mcremix.ores;

import com.mcremix.registry.ModOres;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.registries.ForgeRegistries;

/** The ores that are rocks of their own, so a body of one takes the place of the ground it lies in, whatever that is. */
enum OwnRock {
	/** Laterite, under the soil: it takes the place of dirt, sand, gravel and rock, never the grass over it. */
	BAUXITE {
		@Override
		BlockState place(BlockState old) {
			Host host = Rocks.host(old);
			if ((host != null && host != Host.KIMBERLITE && host != Host.ROCK_SALT) || old.is(Blocks.COARSE_DIRT)
				|| old.is(Blocks.ROOTED_DIRT) || old.is(Blocks.SAND) || old.is(Blocks.RED_SAND))
				return ModOres.BAUXITE_ORE.getDefaultState();
			return null;
		}
	},
	/** Halite beds, in rock: never in soft ground. Since 0.169.0 red sylvite lies in them. */
	ROCK_SALT {
		@Override
		BlockState place(BlockState old) {
			return hard(old) ? ModOres.ROCK_SALT.getDefaultState() : null;
		}
	},
	/**
	 * Marble, limestone baked by the heat of the rock round it: vanilla's calcite, the mineral marble is made of. Its
	 * lenses hold lapis lazuli, and take the place of whatever hard rock they lie in.
	 */
	MARBLE {
		@Override
		BlockState place(BlockState old) {
			return hard(old) ? Blocks.CALCITE.defaultBlockState() : null;
		}
	},
	/** Kimberlite, risen from far down in a pipe through everything over it: what diamonds come up in. */
	KIMBERLITE {
		@Override
		BlockState place(BlockState old) {
			return hard(old) ? ModOres.KIMBERLITE.getDefaultState() : null;
		}
	},
	/**
	 * Pegmatite (0.128.0), the last of a granite's melt, set in steep dikes through whatever hard rock it forced its
	 * way into, its crystals grown huge in the water the melt still held.
	 */
	PEGMATITE {
		@Override
		BlockState place(BlockState old) {
			return hard(old) ? ModOres.PEGMATITE.getDefaultState() : null;
		}
	},
	/** Red sandstone (0.169.0), an old desert's sand set hard, barite grown in its pores into roses. */
	RED_SANDSTONE {
		@Override
		BlockState place(BlockState old) {
			return hard(old) ? Blocks.RED_SANDSTONE.defaultBlockState() : null;
		}
	},
	/**
	 * Limestone (0.169.0), Create's, round a hollow that celestine lines. It closes the hollow off from whatever lies round
	 * it, so it takes the place of soft ground as well as rock, and of water and lava, and leaves only a cave's air.
	 */
	LIMESTONE {
		@Override
		BlockState place(BlockState old) {
			return soft(old) || hard(old) || old.is(Blocks.WATER) || old.is(Blocks.LAVA) ? block(Host.LIMESTONE) : null;
		}
	},
	/** Granite (0.169.0), the top of a melt that rose and set under the rock, cracked through as it cooled. */
	GRANITE {
		@Override
		BlockState place(BlockState old) {
			return hard(old) ? Blocks.GRANITE.defaultBlockState() : null;
		}
	},
	/** Tuff (0.169.0), the ash that fell back down an old volcano's throat and set hard there. */
	TUFF {
		@Override
		BlockState place(BlockState old) {
			return hard(old) ? Blocks.TUFF.defaultBlockState() : null;
		}
	},
	/** Clay (0.169.0), the mud of a desert lake that dried up: it lies in the desert's sand as well as in its rock. */
	CLAY {
		@Override
		BlockState place(BlockState old) {
			return hard(old) || old.is(Blocks.SAND) || old.is(Blocks.RED_SAND) ? Blocks.CLAY.defaultBlockState() : null;
		}
	};

	/** What this rock makes of a block in its body, or null to leave it. */
	abstract BlockState place(BlockState old);

	/**
	 * Whether a block is hard rock a body of its own rock takes the place of: any rock an ore sits in but soft ground;
	 * never kimberlite, whose pipes are drawn first and cut through everything else, as the youngest rock does; never
	 * calcite or smooth basalt, a geode's shell (the overworld's only smooth basalt), so a pipe, lens or bed through a
	 * geode leaves it whole rather than its amethyst bare in the new rock; and never rock salt, whose beds stay whole.
	 */
	static boolean hard(BlockState old) {
		Host host = Rocks.host(old);
		return host != null && !host.soft && host != Host.KIMBERLITE && host != Host.CALCITE && host != Host.SMOOTH_BASALT
			&& host != Host.ROCK_SALT;
	}

	/** Whether a block is soft ground an ore sits in: sand, gravel, clay, dirt or mud. */
	static boolean soft(BlockState old) {
		Host host = Rocks.host(old);
		return host != null && host.soft;
	}

	/** Another mod's rock, by its name ({@link Host#block}): Create's limestone. */
	private static BlockState block(Host host) {
		Block block = ForgeRegistries.BLOCKS.getValue(host.block);
		return block == null ? Blocks.STONE.defaultBlockState() : block.defaultBlockState();
	}
}
