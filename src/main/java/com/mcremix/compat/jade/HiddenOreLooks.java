package com.mcremix.compat.jade;

import javax.annotation.Nullable;

import com.mcremix.client.uv.UvLampClient;
import com.mcremix.ores.HiddenOreBlock;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.phys.HitResult;
import snownee.jade.api.Accessor;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IWailaClientRegistration;

/**
 * Jade keeps a hidden ore's secret (0.158.0): it names scheelite and powellite as the rock they pass for, tool and all,
 * until a UV Lamp shines on them, or looking at a wall would find what the lamp is for.
 */
final class HiddenOreLooks {
	private HiddenOreLooks() {}

	static void register(IWailaClientRegistration registration) {
		registration.addRayTraceCallback((hit, accessor, original) -> passForRock(registration, hit, accessor));
	}

	@Nullable
	private static Accessor<?> passForRock(IWailaClientRegistration registration, HitResult hit,
		@Nullable Accessor<?> accessor) {
		if (!(accessor instanceof BlockAccessor block) || !(block.getBlock() instanceof HiddenOreBlock ore)
			|| block.getLevel() instanceof ClientLevel level && UvLampClient.showsGlow(level, block.getPosition()))
			return accessor;
		return registration.blockAccessor().from(block).blockState(ore.rock()).build();
	}
}
