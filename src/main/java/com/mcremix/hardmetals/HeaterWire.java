package com.mcremix.hardmetals;

import javax.annotation.Nullable;

import org.patryk3211.powergrid.electricity.basinheater.BasinHeaterBlock;
import org.patryk3211.powergrid.electricity.basinheater.BasinHeaterBlockEntity;
import org.patryk3211.powergrid.electricity.heater.HeaterBlock;

import com.mcremix.heat.HeatLevel;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock;

import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * What an electric basin heater's element is wound of (0.127.0, the element goal's sixth stage, card 52's pick), which
 * sets how hot a heat it can give: the heat ladder of real heating elements.
 * <ul>
 * <li>Iron, as Power Grid winds its resistive coil: plain iron wire scales and sags past a dull red, so it gives no
 * more than {@link HeatLevel#HOT} however hard it is driven, and never superheats a basin. Power Grid's own basin
 * heater.</li>
 * <li>Nichrome, four parts nickel to one of chromium, holds a bright orange glow in plain air for years, as a toaster's
 * wire does: up to {@link HeatLevel#SEARING}. It melts past 1,400 °C.</li>
 * <li>Tungsten goes white hot, {@link HeatLevel#BLAZING}, and superheats a basin, but burns away in air: it has to sit
 * in argon ({@link ElementHeaterBlockEntity}). It melts at 3,422 °C, hotter than any other metal.</li>
 * </ul>
 */
public enum HeaterWire {
	IRON(HeatLevel.HOT, BlazeBurnerBlock.HeatLevel.KINDLED, 1600),
	NICHROME(HeatLevel.SEARING, BlazeBurnerBlock.HeatLevel.KINDLED, 1400),
	TUNGSTEN(HeatLevel.BLAZING, BlazeBurnerBlock.HeatLevel.SEETHING, 3400);

	/** The hottest it heats this mod's devices, read from its real temperature. */
	public final HeatLevel most;
	/** The hottest a basin over it gets, as Create reads it: kindled is heated, seething superheated. */
	public final BlazeBurnerBlock.HeatLevel mostForBasins;
	/** Degrees Celsius it burns out past, as Power Grid parts do when overheated. */
	public final float meltsAt;

	HeaterWire(HeatLevel most, BlazeBurnerBlock.HeatLevel mostForBasins, float meltsAt) {
		this.most = most;
		this.mostForBasins = mostForBasins;
		this.meltsAt = meltsAt;
	}

	/**
	 * The element a heater block is wound of: Power Grid's basin heater's and heating coil's are iron, its resistive
	 * coil. Null for anything else.
	 */
	@Nullable
	public static HeaterWire of(BlockState state) {
		if (state.getBlock() instanceof ElementHeaterBlock heater)
			return heater.wire;
		if (state.getBlock() instanceof BasinHeaterBlock || state.getBlock() instanceof HeaterBlock)
			return IRON;
		return null;
	}

	/** The wire of Power Grid's own basin heater block entity, iron; this mod's heaters keep their own. */
	@Nullable
	public static HeaterWire of(BlockEntity be) {
		return be.getClass() == BasinHeaterBlockEntity.class ? IRON : null;
	}

	/** The state Create sees on a heater of this wire running at {@code celsius}, as Power Grid's thresholds go. */
	public BlazeBurnerBlock.HeatLevel basinState(float celsius) {
		BlazeBurnerBlock.HeatLevel state = celsius < 300 ? BlazeBurnerBlock.HeatLevel.NONE
			: celsius < 600 ? BlazeBurnerBlock.HeatLevel.FADING
			: celsius < 1200 ? BlazeBurnerBlock.HeatLevel.KINDLED
			: BlazeBurnerBlock.HeatLevel.SEETHING;
		return state.ordinal() > mostForBasins.ordinal() ? mostForBasins : state;
	}

	/** The heat it gives at {@code heat} read from its temperature, kept to its most. */
	public HeatLevel cap(HeatLevel heat) {
		return heat.isAtLeast(most) ? most : heat;
	}
}
