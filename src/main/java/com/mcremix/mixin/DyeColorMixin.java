package com.mcremix.mixin;

import java.util.Arrays;
import java.util.function.IntFunction;
import java.util.stream.Collectors;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.mcremix.colour.EnumValues;
import com.mcremix.colour.NewColour;

import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import net.minecraft.util.ByIdMap;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.DyeColor;

/**
 * Adds the eight coal tar colours to vanilla's list of dye colours, after its sixteen (ids 16 to 23), as soon as the
 * list is made, so that everything built from the list afterwards (vanilla's bed and shulker box textures, sheep fleece
 * colours, Create's dyed seats, valve handles, toolboxes and the rest) has them as it has vanilla's. Each constant is
 * named as its colour is (MALACHITE_GREEN is malachite_green), as Create names some of its models by the constant.
 */
@Mixin(DyeColor.class)
public abstract class DyeColorMixin {
	@Shadow @Final @Mutable private static IntFunction<DyeColor> BY_ID;
	@Shadow @Final @Mutable private static Int2ObjectOpenHashMap<DyeColor> BY_FIREWORK_COLOR;
	@Shadow @Final @Mutable public static StringRepresentable.EnumCodec<DyeColor> CODEC;

	@Inject(method = "<clinit>", at = @At("RETURN"))
	private static void esoterra_core$addColours(CallbackInfo ci) {
		DyeColor[] old = DyeColor.values();
		NewColour[] added = NewColour.values();
		DyeColor[] all = Arrays.copyOf(old, old.length + added.length);
		for (int i = 0; i < added.length; i++) {
			NewColour c = added[i];
			all[old.length + i] = DyeColorAccessor.esoterra_core$create(c.name(), old.length + i,
				old.length + i, c.id, c.diffuse, c.mapColor, c.firework, c.text);
		}
		EnumValues.set(DyeColor.class, all);
		BY_ID = ByIdMap.continuous(DyeColor::getId, all, ByIdMap.OutOfBoundsStrategy.ZERO);
		BY_FIREWORK_COLOR = new Int2ObjectOpenHashMap<>(Arrays.stream(all)
			.collect(Collectors.toMap(DyeColor::getFireworkColor, c -> c)));
		CODEC = StringRepresentable.fromEnum(DyeColor::values);
	}
}
