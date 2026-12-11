package com.mcremix.pegmatites;

import java.util.List;
import java.util.function.DoubleSupplier;

import org.patryk3211.powergrid.collections.ModdedConfigs;
import org.patryk3211.powergrid.config.ThermalValues;
import org.patryk3211.powergrid.electricity.battery.BatteryBlock;
import org.patryk3211.powergrid.electricity.battery.MultiBlockBatteryEntity;
import org.patryk3211.powergrid.electricity.battery.SimpleBatterySpec;

import com.mcremix.registry.ModPegmatites;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;

/**
 * The lithium battery (0.128.0; card 6's table, cards 64 to 68's picks): lithium cobalt oxide on aluminium, coke on
 * copper and polyethylene between, wound and soaked in electrolyte, as a phone's battery is made; six cells to a block,
 * two strings of three, as a 12-volt pack is wired. It is Power Grid's Battery in every other way: blocks join into one
 * up to three across and five high, it takes a Device Connector, Display Links and the Threshold Switch read it, and it
 * keeps its charge as an item.
 * <ul>
 * <li>It holds {@link #TIMES_POWER_GRIDS eight} times what Power Grid's Battery does, twice the sodium-sulfur battery,
 * at any heat, and comes {@link #SHIPPED 30%} charged, the most a lithium battery may hold to fly as cargo on its
 * own.</li>
 * <li>Its voltage holds nearly flat from a tenth to nine tenths, as a lithium cell's does, and its resistance is the
 * lowest of the batteries ({@link #voltage}, {@link #resistance}).</li>
 * <li>Charged past full, the charge turns to heat; hot enough, it runs away and burns: see
 * {@link LithiumBatteryBlockEntity}. Nothing in it stops a charge: let a Threshold Switch on it stop the generator
 * through a Clutch.</li>
 * </ul>
 */
public class LithiumBatteryBlock extends BatteryBlock {
	/** What a block of it holds, against Power Grid's Battery (card 64): 960 Wh. */
	public static final float TIMES_POWER_GRIDS = 8f;
	/** How full it comes: lithium cells are shipped part charged, as a full one is the more dangerous. */
	public static final float SHIPPED = .3f;
	/**
	 * How much heat a block sheds at Power Grid's batteries' 175 °C, in watts, and how much heat it takes to warm it a
	 * degree. It is heavy for its size, so it warms and cools slowly: charged past full at a kilowatt, a block runs away
	 * in about eight seconds.
	 */
	public static final double RATED_POWER = 120, THERMAL_MASS = 60;

	public static final SimpleBatterySpec SPEC = new SimpleBatterySpec(LithiumBatteryBlock::joules,
		() -> SHIPPED * joules(), LithiumBatteryBlock::voltage, LithiumBatteryBlock::resistance);

	public LithiumBatteryBlock(Properties properties) {
		super(properties);
		spec = SPEC;
	}

	/** A block's charge in joules, full, kept in step with Power Grid's own Battery's setting. */
	private static Float joules() {
		return TIMES_POWER_GRIDS * ModdedConfigs.server().electricity.acidBatteryCapacity.getF() * 3600f;
	}

	/**
	 * Three cells' worth: 12.6 V full (4.2 V a cell), falling quickly to 11.8 V at nine tenths, then slowly, as a
	 * lithium cell's does, to 10.8 V at a tenth, and quickly again to 9 V empty. Power Grid's Battery runs 11.5 to
	 * 12.7 V, so either serves the same circuit.
	 */
	public static Float voltage(Float charge) {
		float c = Math.max(0f, Math.min(1f, charge));
		if (c < .1f)
			return 9f + 18f * c;
		if (c < .9f)
			return 10.8f + 1.25f * (c - .1f);
		return 11.8f + 8f * (c - .9f);
	}

	/** A fiftieth of an ohm, the lowest of the batteries, climbing steeply in the last tenth to a few ohms empty. */
	public static Float resistance(Float charge) {
		float c = Math.max(0f, Math.min(1f, charge));
		return .02f + (float) Math.min(10, Math.exp(-50 * c + 1));
	}

	@Override
	public BlockEntityType<? extends MultiBlockBatteryEntity> getBlockEntityType() {
		return ModPegmatites.LITHIUM_BATTERY_BE.get();
	}

	/** Broken while it runs away, what is left is its burnt shell, not a battery. */
	@Override
	public List<ItemStack> getDrops(BlockState state, LootParams.Builder builder) {
		if (builder.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof LithiumBatteryBlockEntity battery
			&& battery.isRunningAway())
			return List.of(new ItemStack(ModPegmatites.BURNT_LITHIUM_BATTERY.get()));
		return super.getDrops(state, builder);
	}

	/** Its heat settings, as the sodium-sulfur battery gives its own. */
	public static void registerThermals() {
		ThermalValues.register(new ThermalValues.Provider() {
			@Override
			public DoubleSupplier getPower(Block block) {
				return block instanceof LithiumBatteryBlock ? () -> RATED_POWER : null;
			}

			@Override
			public DoubleSupplier getMass(Block block) {
				return block instanceof LithiumBatteryBlock ? () -> THERMAL_MASS : null;
			}
		});
	}
}
