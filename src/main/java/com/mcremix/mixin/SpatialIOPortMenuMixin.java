package com.mcremix.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import com.mcremix.energistics.SpatialBank;

import appeng.api.networking.energy.IEnergyService;
import appeng.blockentity.spatial.SpatialIOPortBlockEntity;
import appeng.menu.AEBaseMenu;
import appeng.menu.implementations.SpatialIOPortMenu;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.MenuType;

/**
 * The port's screen shows the power it has saved, out of what the room before it takes, where it showed the network's
 * ({@link SpatialBank}).
 */
@Pseudo
@Mixin(SpatialIOPortMenu.class)
public abstract class SpatialIOPortMenuMixin extends AEBaseMenu {
	private SpatialIOPortMenuMixin(MenuType<?> type, int id, Inventory inventory, Object host) {
		super(type, id, inventory, host);
	}

	@Redirect(method = "broadcastChanges", at = @At(value = "INVOKE", remap = false,
		target = "Lappeng/api/networking/energy/IEnergyService;getStoredPower()D"), require = 0)
	private double esoterra_core$banked(IEnergyService network) {
		return getBlockEntity() instanceof SpatialIOPortBlockEntity port ? SpatialBank.of(port) : network.getStoredPower();
	}

	@Redirect(method = "broadcastChanges", at = @At(value = "INVOKE", remap = false,
		target = "Lappeng/api/networking/energy/IEnergyService;getMaxStoredPower()D"), require = 0)
	private double esoterra_core$price(IEnergyService network) {
		return getBlockEntity() instanceof SpatialIOPortBlockEntity port && port.getMainNode().getGrid() != null
			? port.getMainNode().getGrid().getSpatialService().requiredPower() : network.getMaxStoredPower();
	}
}
