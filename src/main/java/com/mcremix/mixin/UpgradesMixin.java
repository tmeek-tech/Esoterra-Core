package com.mcremix.mixin;

import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.mcremix.energistics.Retired;

import appeng.api.upgrades.Upgrades;
import net.minecraft.world.level.ItemLike;

/** An upgrade card's tooltip lists what takes it: not what is gone ({@link Retired}), an inscriber or a fluid cell. */
@Pseudo
@Mixin(value = Upgrades.class, remap = false)
public abstract class UpgradesMixin {
	@Inject(method = "add(Lnet/minecraft/world/level/ItemLike;Lnet/minecraft/world/level/ItemLike;ILjava/lang/String;)V",
		at = @At("HEAD"), cancellable = true, remap = false, require = 0)
	private static void esoterra_core$notWhatIsGone(ItemLike card, ItemLike upgradable, int most, @Nullable String group,
		CallbackInfo ci) {
		if (Retired.is(upgradable))
			ci.cancel();
	}
}
