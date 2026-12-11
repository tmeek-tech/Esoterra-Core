package com.mcremix.mixin;

import org.patryk3211.powergrid.electricity.basinheater.BasinHeaterBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import com.mcremix.hardmetals.HeaterWire;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock;

/**
 * Power Grid's basin heater is wound of iron wire (its resistive coil), and plain iron wire scales and sags past a dull
 * red (0.127.0, card 52's pick, the heat ladder of real heating elements): however hard it is driven, it shows a basin
 * no more than kindled, so it heats but never superheats. A Tungsten Heater, in argon, superheats. This mod's own
 * heaters set their state by their own wire ({@link com.mcremix.hardmetals.ElementHeaterBlockEntity}), so only Power
 * Grid's own block entity is held back.
 */
@Mixin(value = BasinHeaterBlockEntity.class, remap = false)
public abstract class BasinHeaterBlockEntityMixin {
	@ModifyVariable(method = "setState", at = @At("HEAD"), argsOnly = true)
	private BlazeBurnerBlock.HeatLevel esoterra_core$ironStopsAtHot(BlazeBurnerBlock.HeatLevel state) {
		HeaterWire wire = HeaterWire.of((BasinHeaterBlockEntity) (Object) this);
		return wire == null || state.ordinal() <= wire.mostForBasins.ordinal() ? state : wire.mostForBasins;
	}
}
