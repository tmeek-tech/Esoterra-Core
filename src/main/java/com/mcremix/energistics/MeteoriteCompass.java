package com.mcremix.energistics;

import appeng.server.services.compass.CompassService;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.ChunkAccess;

/**
 * Applied Energistics' Meteorite Compass points to the nearest chunk it was told holds a Mysterious Cube. That mod's own
 * meteorites tell it as they are made, and so do the moon's. Only loaded where that mod is.
 */
public final class MeteoriteCompass {
	private MeteoriteCompass() {}

	public static void cubeIn(ServerLevel level, ChunkAccess chunk) {
		CompassService.updateArea(level, chunk);
	}
}
