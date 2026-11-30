package com.mcremix.rocket;

import java.util.ArrayList;
import java.util.List;

import com.mcremix.assembly.Blueprint;
import com.mcremix.registry.ModBlocks;
import com.mcremix.registry.ModRocket;
import com.simibubi.create.AllBlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The sections a rocket is stacked from (0.47.0, Taran's card: "Sections stacked as a multiblock"): each three blocks
 * across and placed whole. A rocket is an engine on a launch pad, its fuel and liquid oxygen tanks above it, any
 * cargo holds above those and the nose on top, where its crew sits. Since 0.54.0 it can be built in stages, each an
 * engine and its tanks with a decoupler on top, the next stage standing on that.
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
	 * What the launch pad is built from (0.70.0, Taran: "For the rest of them, launch pad included, make them form when
	 * you place the right blocks down"): a ring of steel casing round andesite bars, its grate. It is the same all round,
	 * so it faces its builder, its flame trench running toward them. The other sections are still set down whole.
	 */
	public static final Blueprint PAD = Blueprint.builder("launch_pad")
		.layer("SSS/SBS/SSS")
		.where('S', () -> ModBlocks.STEEL_CASING.get())
		.where('B', () -> AllBlocks.ANDESITE_BARS.get())
		.geometry((part, facing) -> offset(part))
		.formed(new Blueprint.Formed() {
			@Override
			public BlockState state(int part, Direction facing) {
				return ModRocket.LAUNCH_PAD.get().partState(part, facing);
			}

			@Override
			public int part(BlockState state) {
				return state.getBlock() instanceof LaunchPadBlock pad ? pad.part(state) : -1;
			}

			@Override
			public Direction facing(BlockState state) {
				return ModRocket.LAUNCH_PAD.get().facing(state);
			}
		})
		.heart(Kind.PAD.core())
		.icon(() -> ModRocket.LAUNCH_PAD_ITEM.get())
		.build();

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
