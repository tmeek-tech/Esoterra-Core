package com.mcremix.pockets;

import com.mcremix.registry.ModPockets;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The glint of a crystal as its faces catch the light (0.170.0, {@link ModPockets#CRYSTAL_GLINT}): a small star that opens
 * and closes. The colour goes in the particle's speed, as vanilla's potion swirls carry theirs.
 */
public final class Glints {
	private Glints() {}

	/** A glint somewhere on the outside of a box. Called on the client alone. */
	static void on(Level level, AABB box, RandomSource random, int colour) {
		if (!ModPockets.CRYSTAL_GLINT.isPresent())
			return;
		Vec3 at = side(box, random);
		level.addParticle(ModPockets.CRYSTAL_GLINT.get(), at.x, at.y, at.z, red(colour), green(colour), blue(colour));
	}

	/** A glint over a block, sent to everyone near. */
	static void send(ServerLevel level, BlockPos pos, RandomSource random, int colour) {
		Vec3 at = side(level.getBlockState(pos).getShape(level, pos).isEmpty() ? new AABB(pos)
			: level.getBlockState(pos).getShape(level, pos).bounds().move(pos), random);
		// none of them by count, so that the speed goes along as it is: the colour
		level.sendParticles(ModPockets.CRYSTAL_GLINT.get(), at.x, at.y, at.z, 0, red(colour), green(colour), blue(colour), 1);
	}

	/** A spot on one of a box's sides, or its top, a little out from it. */
	private static Vec3 side(AABB box, RandomSource random) {
		double x = box.minX + box.getXsize() * random.nextDouble(), y = box.minY + box.getYsize() * random.nextDouble(),
			z = box.minZ + box.getZsize() * random.nextDouble();
		return switch (Direction.getRandom(random)) {
			case DOWN, UP -> new Vec3(x, box.maxY + 0.05, z);
			case NORTH -> new Vec3(x, y, box.minZ - 0.05);
			case SOUTH -> new Vec3(x, y, box.maxZ + 0.05);
			case WEST -> new Vec3(box.minX - 0.05, y, z);
			case EAST -> new Vec3(box.maxX + 0.05, y, z);
		};
	}

	private static double red(int colour) {
		return (colour >> 16 & 255) / 255.0;
	}

	private static double green(int colour) {
		return (colour >> 8 & 255) / 255.0;
	}

	private static double blue(int colour) {
		return (colour & 255) / 255.0;
	}
}
