package com.mcremix.mixin;

import java.util.Arrays;
import java.util.List;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.mcremix.colour.EnumValues;
import com.mcremix.colour.NewColour;
import com.mcremix.energistics.CableColours;

import appeng.api.util.AEColor;

/**
 * Adds this mod's sixteen colours to Applied Energistics' list of cable colours as soon as it is made (0.166.0; Taran,
 * 2026-12-29: "Also add cables and paint balls in every new color"), so that everything that mod makes one of for each
 * colour, it makes for these: its five kinds of cable, its screens' tints, its paint. They come after its own, the last of
 * which is no colour at all but fluix, so nothing it counts by place moves.
 */
@Pseudo
@Mixin(value = AEColor.class, remap = false)
public abstract class AEColorMixin {
	@Shadow @Final @Mutable public static List<AEColor> VALID_COLORS;

	@Inject(method = "<clinit>", at = @At("RETURN"), remap = false)
	private static void esoterra_core$addColours(CallbackInfo ci) {
		AEColor[] old = AEColor.values();
		NewColour[] added = NewColour.values();
		AEColor[] all = Arrays.copyOf(old, old.length + added.length);
		for (int i = 0; i < added.length; i++) {
			NewColour c = added[i];
			all[old.length + i] = AEColorAccessor.esoterra_core$create(c.name(), old.length + i, CableColours.name(c),
				CableColours.key(c), c.id, c.dye(), CableColours.dark(c), CableColours.medium(c), CableColours.pale(c), 0);
		}
		EnumValues.set(AEColor.class, all);
		VALID_COLORS = Arrays.stream(all).filter(c -> c.dye != null).toList();
	}
}
