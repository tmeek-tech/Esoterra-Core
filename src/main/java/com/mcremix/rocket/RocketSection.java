package com.mcremix.rocket;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

import com.mcremix.assembly.Blueprint;
import com.mcremix.registry.ModBlocks;
import com.mcremix.registry.ModRocket;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The sections a rocket is stacked from (0.47.0, Taran's card: "Sections stacked as a multiblock"): each three blocks
 * across, built block by block round its item since 0.63.0 ({@link #blueprint}). A rocket is an engine on a launch
 * pad, its fuel and liquid oxygen tanks above it, any cargo holds above those and the nose on top, where its crew sits.
 * Since 0.54.0 it can be built in stages, each an engine and its tanks with a decoupler on top, the next stage standing
 * on that.
 * <p>
 * A section's blocks are its parts, numbered {@code x + 3z + 9y} from its lowest north-west corner; its core is the
 * middle of its middle layer (the bottom one, for a section two tall), which draws the whole section and holds what
 * the section holds.
 */
public final class RocketSection {
	public enum Kind {
		PAD(1, 0, 0),
		ENGINE(2, 0, RocketPlan.ENGINE_MASS),
		KEROSENE_TANK(2, 0, RocketPlan.TANK_MASS),
		OXYGEN_TANK(2, 0, RocketPlan.TANK_MASS),
		/** Liquid hydrogen's, in its blankets (0.54.0). */
		HYDROGEN_TANK(2, 0, RocketPlan.HYDROGEN_TANK_MASS),
		/** The ring a spent stage drops away on, on top of that stage (0.54.0). */
		DECOUPLER(1, 0, RocketPlan.DECOUPLER_MASS),
		CARGO(2, 0, RocketPlan.CARGO_MASS),
		NOSE(5, 1, RocketPlan.NOSE_MASS);

		/**
		 * Blocks tall, the layer its core is in (a model reaches a block either side of the block it is drawn for, so
		 * a section three tall is drawn from its middle; the nose's tip, two blocks over that, from a part of its own),
		 * and what it weighs empty, in kilograms.
		 */
		public final int height, coreY;
		public final double mass;

		Kind(int height, int coreY, double mass) {
			this.height = height;
			this.coreY = coreY;
			this.mass = mass;
		}

		public int parts() {
			return 9 * height;
		}

		public int core() {
			return part(1, coreY, 1);
		}

		public boolean isTank() {
			return this == KEROSENE_TANK || this == OXYGEN_TANK || this == HYDROGEN_TANK;
		}
	}

	/**
	 * What each section is built from (0.63.0, Taran's card: "yes, every section"): its item at its core, wrapped in a
	 * hull that fills the rest of its three by three. Steel casing for the pad, the engine and the cargo hold; titanium
	 * plating for the kerosene tank, the decoupler and the nose, whose cone steps in to its tip; aluminium casing for the
	 * liquid oxygen tank, and white wool, blankets against the cold, for liquid hydrogen's.
	 */
	private static final Map<Kind, Blueprint> BLUEPRINTS = new EnumMap<>(Kind.class);

	static {
		String ring = "XXX/X@X/XXX", full = "XXX/XXX/XXX";
		Supplier<Block> steel = () -> ModBlocks.STEEL_CASING.get(), titanium = () -> ModBlocks.TITANIUM_PLATING.get();
		blueprint(Kind.PAD, steel, ring);
		blueprint(Kind.ENGINE, steel, ring, full);
		blueprint(Kind.KEROSENE_TANK, titanium, ring, full);
		blueprint(Kind.OXYGEN_TANK, () -> ModBlocks.ALUMINIUM_CASING.get(), ring, full);
		blueprint(Kind.HYDROGEN_TANK, () -> Blocks.WHITE_WOOL, ring, full);
		blueprint(Kind.DECOUPLER, titanium, ring);
		blueprint(Kind.CARGO, steel, ring, full);
		blueprint(Kind.NOSE, titanium, full, ring, full, ".X./XXX/.X.", ".../.X./...");
	}

	private static void blueprint(Kind kind, Supplier<Block> hull, String... layers) {
		Blueprint.Builder builder = Blueprint.builder(kind.name().toLowerCase(java.util.Locale.ROOT));
		for (String layer : layers)
			builder.layer(layer);
		Blueprint blueprint = builder.where('X', hull)
			.geometry((part, facing) -> offset(part))
			.formed(new Blueprint.Formed() {
				@Override
				public BlockState state(int part, Direction facing, BlockState core) {
					return RocketSectionBlock.of(kind).formedState(part, facing, core);
				}

				@Override
				public int part(BlockState state) {
					return state.getBlock() instanceof RocketSectionBlock<?> block && block.kind == kind
						? block.part(state) : -1;
				}

				@Override
				public Direction facing(BlockState state) {
					return ((RocketSectionBlock<?>) state.getBlock()).facing(state);
				}
			})
			.core(() -> ModRocket.core(kind).get())
			.snap((level, at) -> onto(kind, level, at))
			.build();
		if (blueprint.core() != kind.core() || blueprint.parts() != kind.parts())
			throw new IllegalStateException(kind + "'s blueprint doesn't fit it");
		BLUEPRINTS.put(kind, blueprint);
	}

	public static Blueprint blueprint(Kind kind) {
		return BLUEPRINTS.get(kind);
	}

	/**
	 * Where a section's core set down at {@code at} goes: on top of a built section, square on it, so a rocket stacks
	 * straight, as the item that set a whole section down did; anywhere else, where it was set.
	 */
	static BlockPos onto(Kind kind, BlockGetter level, BlockPos at) {
		BlockPos below = at.below();
		BlockState under = level.getBlockState(below);
		RocketSectionBlock<?> other = RocketSectionBlock.of(under);
		if (other == null)
			return at;
		BlockPos origin = other.origin(below, under);
		return origin.getY() + other.kind.height != at.getY() ? at
			: new BlockPos(origin.getX() + 1, at.getY() + kind.coreY, origin.getZ() + 1);
	}

	private RocketSection() {}

	public static int part(int x, int y, int z) {
		return x + 3 * z + 9 * y;
	}

	/** Where a part is from its section's lowest north-west corner. */
	public static BlockPos offset(int part) {
		return new BlockPos(part % 3, part / 9, part / 3 % 3);
	}

	/** Every part's place, for a section at {@code origin}, in part order. */
	public static List<BlockPos> parts(Kind kind, BlockPos origin) {
		List<BlockPos> list = new ArrayList<>(kind.parts());
		for (int part = 0; part < kind.parts(); part++)
			list.add(origin.offset(offset(part)));
		return list;
	}

	/**
	 * The nose's seats, side by side across it, facing the way its hatch does: from its lowest north-west corner. The
	 * first is the middle one.
	 */
	public static List<BlockPos> seats(Direction facing) {
		boolean alongX = facing.getAxis() == Direction.Axis.Z;
		List<BlockPos> list = new ArrayList<>(RocketPlan.NOSE_SEATS);
		list.add(new BlockPos(1, 0, 1));
		list.add(alongX ? new BlockPos(0, 0, 1) : new BlockPos(1, 0, 0));
		list.add(alongX ? new BlockPos(2, 0, 1) : new BlockPos(1, 0, 2));
		return list;
	}
}
