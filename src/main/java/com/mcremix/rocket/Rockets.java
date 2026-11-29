package com.mcremix.rocket;

import com.mcremix.McRemix;

import net.minecraft.world.entity.Entity;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.event.entity.EntityMountEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** The rocket's rules outside the rocket: its mass table, and riders staying aboard while it flies. */
@Mod.EventBusSubscriber(modid = McRemix.ID)
public final class Rockets {
	private Rockets() {}

	@SubscribeEvent
	public static void reload(AddReloadListenerEvent event) {
		event.addListener(RocketMass.INSTANCE);
	}

	/**
	 * No getting off a rocket in flight, short of dying or leaving the game; riders crossing with it are let off for
	 * the moment it takes.
	 */
	@SubscribeEvent
	public static void dismount(EntityMountEvent event) {
		if (!event.isDismounting() || !(event.getEntityBeingMounted() instanceof RocketEntity rocket))
			return;
		Entity rider = event.getEntityMounting();
		if (rocket.isRemoved() || !rocket.flying() || rider == null || !rider.isAlive() || rider.isRemoved()
			|| RocketEntity.crossing(rider))
			return;
		event.setCanceled(true);
	}
}
