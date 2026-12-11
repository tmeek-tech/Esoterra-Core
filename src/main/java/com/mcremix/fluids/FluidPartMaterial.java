package com.mcremix.fluids;

import java.util.Locale;

import javax.annotation.Nullable;

import com.mcremix.kinetics.KineticMaterial;

import net.minecraft.world.level.block.WeatheringCopper.WeatherState;
import net.minecraft.world.level.block.state.BlockState;

/**
 * What this mod's pipes, pumps and tanks are made of: brass, iron, steel, aluminium or nickel. Copper ones are Create's own.
 * How hot a fluid each can hold is data, in the {@code esoterra_core:fluid_ceiling/*} block tags; this decides what the part
 * looks like, how it fails when something too hot goes through it, and what else its metal does: brass pipes are thin
 * and slow a line to half; iron rusts and, rusted through, leaks ({@link Leaks}); steel rusts too, but never past its
 * first stage; aluminium melts beside anything Hot. Glass pipes went in 0.51.0 (Taran). Nickel (0.127.0, the element
 * goal's sixth stage, card 55's pick) is the one metal fluorine doesn't eat ({@link FluidHeat#attacks}): its pipes,
 * pumps and tanks hold it, and it never rusts. Its pumps' works are iron, so they keep to iron's speed; it has no
 * electric pump, and its tanks make no boiler.
 */
public enum FluidPartMaterial {
	BRASS,
	IRON,
	STEEL,
	ALUMINIUM,
	NICKEL;

	/** How a part gives way when it holds something too hot for it. */
	public enum Failure {
		/** Copper, brass, iron and steel glow, smoke and burst, dropping as an item, as an over-speed shaft does. */
		BURSTS,
		/** PVC softens, droops and drips, then splits; what is left is no use to anyone. */
		SAGS,
		/** Aluminium glows and drips, then melts, and runs down to set as rough aluminium where it lands. */
		MELTS
	}

	public final String id;

	FluidPartMaterial() {
		this.id = name().toLowerCase(Locale.ROOT);
	}

	/** {@code iron_fluid_pipe}. */
	public String pipeName() {
		return id + "_fluid_pipe";
	}

	/** {@code iron_windowed_fluid_pipe}: a straight length of the pipe with a window in it, as Create's glass pipe. */
	public String windowedPipeName() {
		return id + "_windowed_fluid_pipe";
	}

	public String pumpName() {
		return id + "_mechanical_pump";
	}

	/** {@code iron_electric_pump}: Power Grid's electric pump in this metal. */
	public String electricPumpName() {
		return id + "_electric_pump";
	}

	/**
	 * Power Grid's electric pump comes in every metal with a pump but brass (Taran, 0.26.0): the Brass Mechanical Pump
	 * sets its own flow instead.
	 */
	public boolean hasElectricPump() {
		return this != BRASS && this != NICKEL;
	}

	/** {@code iron_fluid_tank}: the block's name, and the start of its textures' names. */
	public String tankName() {
		return id + "_fluid_tank";
	}

	/**
	 * Every metal whose tanks make a boiler has a steam engine of its own, which goes on its tanks alone (Taran,
	 * 0.24.0): brass, iron and steel. Aluminium tanks make no boiler, so there is no aluminium engine.
	 */
	public boolean hasEngine() {
		return this == BRASS || this == IRON || this == STEEL;
	}

	/** {@code brass_steam_engine}. */
	public String engineName() {
		return id + "_steam_engine";
	}

	public Failure failure() {
		return switch (this) {
			case ALUMINIUM -> Failure.MELTS;
			default -> Failure.BURSTS;
		};
	}

	/**
	 * The kinetic material of the same metal, whose top speed its pumps keep to, mechanical or electric: 96 RPM for
	 * brass, 256 for iron, as for Create's copper pump, 512 for steel and aluminium. A nickel pump's works are iron.
	 */
	public KineticMaterial kinetic() {
		return this == NICKEL ? KineticMaterial.IRON : KineticMaterial.valueOf(name());
	}

	/**
	 * Iron rusts where it gets wet, as iron parts do, and rusted through it leaks. Steel rusts where iron does since
	 * 0.28.0, but only to its first stage ({@link #lastStage}), so it never leaks (Taran).
	 */
	public boolean rusts() {
		return this == IRON || this == STEEL;
	}

	/** The furthest it rusts: steel only to its first stage, as steel parts and machines ({@link KineticMaterial}). */
	public WeatherState lastStage() {
		return this == STEEL ? WeatherState.EXPOSED : WeatherState.OXIDIZED;
	}

	/**
	 * How many times slower fluid goes through a pipe of it than through copper: half in brass. A line goes at the
	 * pace of its slowest pipe.
	 */
	public int slowdown() {
		return this == BRASS ? 2 : 1;
	}

	/** Brass pipes are thinner: 6 pixels across to Create's 8. */
	public boolean thin() {
		return this == BRASS;
	}

	/** The material of one of this mod's fluid parts, or null for anything else (Create's are copper). */
	@Nullable
	public static FluidPartMaterial of(BlockState state) {
		return state.getBlock() instanceof Part part ? part.material() : null;
	}

	/**
	 * How whatever holds a fluid fails: its own way if it has one, its material's way, or bursting for Create's copper
	 * and anything else.
	 */
	public static Failure failureOf(BlockState state) {
		if (state.getBlock() instanceof Fails fails)
			return fails.failure();
		FluidPartMaterial material = of(state);
		return material == null ? Failure.BURSTS : material.failure();
	}

	/** One of this mod's pipes, pumps or tanks. */
	public interface Part {
		FluidPartMaterial material();
	}

	/** Something else that holds fluid and gives way in its own way, such as PVC. */
	public interface Fails {
		Failure failure();
	}
}
