package com.mcremix.mixin;

import java.util.Map;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.mcremix.energistics.CableColours;

import appeng.api.ids.AEPartIds;
import appeng.api.util.AEColor;
import net.minecraft.resources.ResourceLocation;

/**
 * Applied Energistics makes its cables from its colours themselves ({@link AEColorMixin}), but tells other mods their ids by
 * these lists, so the new ones are on them too.
 */
@Pseudo
@Mixin(value = AEPartIds.class, remap = false)
public abstract class AEPartIdsMixin {
	@Shadow @Final @Mutable public static Map<AEColor, ResourceLocation> CABLE_GLASS;
	@Shadow @Final @Mutable public static Map<AEColor, ResourceLocation> CABLE_COVERED;
	@Shadow @Final @Mutable public static Map<AEColor, ResourceLocation> CABLE_SMART;
	@Shadow @Final @Mutable public static Map<AEColor, ResourceLocation> CABLE_DENSE_COVERED;
	@Shadow @Final @Mutable public static Map<AEColor, ResourceLocation> CABLE_DENSE_SMART;

	@Inject(method = "<clinit>", at = @At("RETURN"), remap = false)
	private static void esoterra_core$addColours(CallbackInfo ci) {
		CABLE_GLASS = CableColours.with(CABLE_GLASS, "glass_cable");
		CABLE_COVERED = CableColours.with(CABLE_COVERED, "covered_cable");
		CABLE_SMART = CableColours.with(CABLE_SMART, "smart_cable");
		CABLE_DENSE_COVERED = CableColours.with(CABLE_DENSE_COVERED, "covered_dense_cable");
		CABLE_DENSE_SMART = CableColours.with(CABLE_DENSE_SMART, "smart_dense_cable");
	}
}
