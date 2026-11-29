package com.mcremix.fluids;

import com.mcremix.McRemix;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.level.ChunkWatchEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Coloured water ({@link WaterTints}) spreads as the world ticks, and a player who comes near some is told of it. */
@Mod.EventBusSubscriber(modid = McRemix.ID)
public final class StreamEvents {
	private StreamEvents() {}

	@SubscribeEvent
	public static void onLevelTick(TickEvent.LevelTickEvent event) {
		if (event.phase == TickEvent.Phase.END && event.level instanceof ServerLevel level)
			WaterTints.tick(level);
	}

	@SubscribeEvent
	public static void onChunkWatch(ChunkWatchEvent.Watch event) {
		WaterTints tints = WaterTints.existing(event.getLevel());
		ChunkPos pos = event.getPos();
		if (tints != null && tints.has(pos.x, pos.z))
			TintNetwork.sendTo(event.getPlayer(), tints.chunk(pos.x, pos.z, event.getLevel().getMinBuildHeight()));
	}
}
