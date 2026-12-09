package com.mcremix.heat;

/** A heated device that burns hotter while a bellows blows into it or into the fire beneath it. */
public interface BellowsTarget {

	/** Server: called every tick by each running bellows aimed at this device or at the heat source under it. */
	void blow(long gameTime);

	/** Client: a bellows just pushed a puff of air into this device, or into the fire under it. */
	default void puff() {}

	HeatLevel getHeat();

	/** Whether a bellows is making this device hotter right now. */
	boolean isBoostedByBellows();

	/** Whether air blown into it does anything at all; a sealed Steel Furnace takes none. */
	default boolean takesAir() {
		return true;
	}

	/**
	 * What a bellows' goggles say when it blows where air does nothing ({@link #takesAir()}): the last part of an
	 * {@code esoterra_core.goggles.bellows.} key.
	 */
	default String noAirKey() {
		return "sealed";
	}

	/** The hottest a bellows can fan it: Searing, or less for a fire that goes no hotter (the stone Furnace's, Hot). */
	default HeatLevel fanLimit() {
		return HeatLevel.SEARING;
	}

	/** Whether it has a fire for a bellows to fan: heat from an electric heater alone is none. */
	default boolean hasFire() {
		return getHeat() != HeatLevel.COLD;
	}
}
