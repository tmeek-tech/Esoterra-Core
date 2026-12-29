package com.mcremix.mixin;

import java.util.List;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;

import com.mcremix.energistics.SpatialBank;

import appeng.api.networking.IGrid;
import appeng.api.networking.IGridServiceProvider;
import appeng.blockentity.spatial.SpatialIOPortBlockEntity;
import appeng.me.service.SpatialPylonService;

/** Each tick, the Spatial IO Ports of a network save up for the room they are to fold away ({@link SpatialBank}). */
@Pseudo
@Mixin(value = SpatialPylonService.class, remap = false)
public abstract class SpatialPylonServiceMixin implements IGridServiceProvider {
	@Shadow @Final private IGrid myGrid;
	@Shadow private List<SpatialIOPortBlockEntity> ioPorts;

	@Override
	public void onServerEndTick() {
		SpatialBank.save(myGrid, ioPorts);
	}
}
