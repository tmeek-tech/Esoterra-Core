package com.mcremix.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.mcremix.village.StructureRot;

import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructureStart;

/**
 * Once a structure's pieces have set their blocks in a chunk, the wood of one left long in the damp rots
 * ({@link StructureRot}: shipwrecks, mineshafts and strongholds, 0.92.0). Runs for {@code /place structure} too.
 */
@Mixin(StructureStart.class)
public abstract class StructureStartMixin {

	@Inject(method = "placeInChunk", at = @At("TAIL"))
	private void esoterra_core$rot(WorldGenLevel level, StructureManager structures, ChunkGenerator generator,
		RandomSource random, BoundingBox chunk, ChunkPos pos, CallbackInfo ci) {
		StructureStart start = (StructureStart) (Object) this;
		StructureRot.apply(level, start.getStructure(), start.getPieces(), chunk);
	}
}
