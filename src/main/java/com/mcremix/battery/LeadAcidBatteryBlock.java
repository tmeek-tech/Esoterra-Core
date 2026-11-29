package com.mcremix.battery;

import java.util.function.DoubleSupplier;

import org.patryk3211.powergrid.collections.ModdedConfigs;
import org.patryk3211.powergrid.config.ThermalValues;
import org.patryk3211.powergrid.electricity.battery.BatteryBlock;
import org.patryk3211.powergrid.electricity.battery.MultiBlockBatteryEntity;
import org.patryk3211.powergrid.electricity.battery.SimpleBatterySpec;

import com.mcremix.registry.ModPowerGrid;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;

/**
 * The lead-acid battery (0.45.0, the lead-acid card's pick): lead plates pasted with litharge in sulfuric acid, as car
 * batteries are. It is Power Grid's Battery in every other way: blocks join into one up to three across and five high,
 * it takes a Device Connector, and it keeps its charge as an item.
 * <ul>
 * <li>It holds twice what Power Grid's Battery does, between Volta's pile and the sodium-sulfur battery, and works at
 * any heat.</li>
 * <li>It comes empty, as a flooded battery does before its first charge. Its voltage falls as it empties, as real ones
 * do, and its resistance is low until the last tenth ({@link #voltage}, {@link #resistance}).</li>
 * <li>Charged past full it gasses: see {@link LeadAcidBatteryBlockEntity}.</li>
 * </ul>
 */
public class LeadAcidBatteryBlock extends BatteryBlock {
	/** What a block of it holds, against Power Grid's Battery (the card). */
	public static final float TIMES_POWER_GRIDS = 2f;
	/** How much heat it can shed, in watts, and take before it warms a degree: lead is heavy. */
	public static final double RATED_POWER = 100, THERMAL_MASS = 4;

	public static final SimpleBatterySpec SPEC = new SimpleBatterySpec(LeadAcidBatteryBlock::joules, () -> 0f,
		LeadAcidBatteryBlock::voltage, LeadAcidBatteryBlock::resistance);

	public LeadAcidBatteryBlock(Properties properties) {
		super(properties);
		spec = SPEC;
	}

	/** A block's charge in joules, full, kept in step with Power Grid's own Battery's setting. */
	private static Float joules() {
		return TIMES_POWER_GRIDS * ModdedConfigs.server().electricity.acidBatteryCapacity.getF() * 3600f;
	}

	/**
	 * Six cells' worth: 12.7 V full, falling evenly to 11.9 V at a fifth, then faster, to 10.5 V empty. Power Grid's
	 * Battery runs 11.5 to 12.7 V, so either serves the same circuit.
	 */
	public static Float voltage(Float charge) {
		float c = Math.max(0f, Math.min(1f, charge));
		return c >= .2f ? 11.9f + .8f * (c - .2f) / .8f : 10.5f + 1.4f * c / .2f;
	}

	/**
	 * Lower than Power Grid's Battery's full, as a car battery's must be to turn a starter, climbing in the last tenth to
	 * about an ohm empty: enough to sag under a load near empty, not so much that a first charge from empty crawls.
	 */
	public static Float resistance(Float charge) {
		float c = Math.max(0f, Math.min(1f, charge));
		return .06f + (float) Math.exp(-30 * c);
	}

	@Override
	public BlockEntityType<? extends MultiBlockBatteryEntity> getBlockEntityType() {
		return ModPowerGrid.LEAD_ACID_BATTERY_BE.get();
	}

	/** Its heat settings, as the sodium-sulfur battery gives its own ({@link SodiumSulfurBatteryBlock#registerThermals}). */
	public static void registerThermals() {
		ThermalValues.register(new ThermalValues.Provider() {
			@Override
			public DoubleSupplier getPower(Block block) {
				return block instanceof LeadAcidBatteryBlock ? () -> RATED_POWER : null;
			}

			@Override
			public DoubleSupplier getMass(Block block) {
				return block instanceof LeadAcidBatteryBlock ? () -> THERMAL_MASS : null;
			}
		});
	}
}
