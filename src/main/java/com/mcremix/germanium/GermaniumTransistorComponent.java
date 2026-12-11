package com.mcremix.germanium;

import org.jetbrains.annotations.NotNull;
import org.patryk3211.powergrid.circuits.circuitboard.ComponentCircuitBuilder;
import org.patryk3211.powergrid.circuits.components.BJTComponent;
import org.patryk3211.powergrid.circuits.components.MirrorableComponent;
import org.patryk3211.powergrid.circuits.components.properties.ComponentProperty;
import org.patryk3211.powergrid.circuits.schematic.ComponentFootprint;
import org.patryk3211.powergrid.circuits.schematic.PlacedComponent;
import org.patryk3211.powergrid.circuits.thermal.ThermalBuilder;
import org.patryk3211.powergrid.electricity.sim.special.BJTWire;

import com.google.common.collect.ImmutableCollection;

import net.minecraft.network.chat.Component;

/**
 * A germanium alloy-junction transistor on a Power Grid circuit board (0.125.0, cards 44 and 45): the 1950s transistor,
 * before silicon's. It is Power Grid's BJT with germanium's numbers.
 * <ul>
 * <li>It switches on at about 0.3 V across base and emitter, where Power Grid's silicon BJT wants about 0.6 V: its
 * {@link #SATURATION_CURRENT} is tens of thousands of times silicon's, as germanium's narrower band gap gives it.</li>
 * <li>It burns out at {@value #BURNS_OUT_AT} C, where Power Grid's silicon parts last to 175 C: in a temperate place
 * it sheds about 13 W before it gets there and in a desert about 10, against silicon's 30, so its boards want a fan
 * sooner. The heat is Power Grid's own circuit heat: a board's ambient follows the biome.</li>
 * </ul>
 * Its legs are where Power Grid's BJT's are, collector, base and emitter, NPN or PNP, so a schematic drawn for one
 * takes the other.
 */
public class GermaniumTransistorComponent extends MirrorableComponent {
	/** The diode equation's saturation current, in amps: 0.21 V across base and emitter for a milliamp, 0.33 V for 100. */
	public static final double SATURATION_CURRENT = 2e-7;
	/** Its lead and contact resistance in ohms, as Power Grid's BJT's. */
	public static final double SERIES_RESISTANCE = .1;
	/** What it sheds at a given heat (Power Grid's way of giving a part's cooling), and where it burns out. */
	public static final float RATED_POWER = 10f, RATED_AT = 75f, BURNS_OUT_AT = 90f;
	/** How much heat it takes to warm it a degree, as Power Grid's BJT. */
	public static final float THERMAL_MASS = .01f;

	private final boolean pnp;

	public GermaniumTransistorComponent(ComponentFootprint footprint, boolean pnp) {
		super(footprint);
		this.pnp = pnp;
	}

	/** Its pads, as Power Grid's NPN BJT's: collector and emitter along its flat side, base between them behind. */
	public static ComponentFootprint npnFootprint() {
		return new ComponentFootprint.Builder(3, 2)
			.addPad(0, 0, 0, pad("bjt_npn", 0), pad("bjt_npn", 0, true))
			.addPad(2, 0, 2, pad("bjt_npn", 2), pad("bjt_npn", 2, true))
			.addPad(1, 1, 1, pad("bjt_npn", 1), pad("bjt_npn", 1, true))
			.withItem().withOutline().build();
	}

	/** Its pads, as Power Grid's PNP BJT's: emitter and collector swapped. */
	public static ComponentFootprint pnpFootprint() {
		return new ComponentFootprint.Builder(3, 2)
			.addPad(2, 0, 0, pad("bjt_pnp", 0), pad("bjt_pnp", 0, true))
			.addPad(0, 0, 2, pad("bjt_pnp", 2), pad("bjt_pnp", 2, true))
			.addPad(1, 1, 1, pad("bjt_pnp", 1), pad("bjt_pnp", 1, true))
			.withItem().withOutline().build();
	}

	/** Power Grid's own names for a BJT's legs: Collector, Base and Emitter, C, B and E. */
	private static Component pad(String bjt, int index) {
		return pad(bjt, index, false);
	}

	private static Component pad(String bjt, int index, boolean brief) {
		return Component.translatable("component.powergrid." + bjt + "." + index + (brief ? ".short" : ""));
	}

	public boolean pnp() {
		return pnp;
	}

	@Override
	protected void addProperties(ImmutableCollection.Builder<ComponentProperty<?>> properties) {
		super.addProperties(properties);
		properties.add(BJTComponent.GAIN, power(RATED_POWER));
	}

	@Override
	public void bake(@NotNull PlacedComponent placed, @NotNull ComponentCircuitBuilder builder,
		@NotNull ThermalBuilder.IEmitter thermals) {
		BJTWire wire = new BJTWire(builder.terminalNode(0), builder.terminalNode(1), builder.terminalNode(2),
			SATURATION_CURRENT, placed.get(BJTComponent.GAIN), SERIES_RESISTANCE, pnp);
		builder.add(wire);
		placed.add(wire);
		thermals.builder().addHeatSource(wire).setThermalMass(THERMAL_MASS).setMaxPower(RATED_POWER, RATED_AT)
			.setOverheatTemperature(BURNS_OUT_AT);
	}
}
