package com.mcremix.assembly;

import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import com.mcremix.McRemix;
import com.mcremix.registry.ModAssembly;

import it.unimi.dsi.fastutil.longs.LongLinkedOpenHashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.util.BlockSnapshot;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Multiblocks built a block at a time (0.63.0): a block set down by hand near a multiblock's core has the core look,
 * at the end of that tick, whether it is now complete, so the last block in forms it at once; cores also look for
 * themselves once a second ({@link SectionCoreBlockEntity}), for blocks set down any other way. And the guard that
 * keeps a multiblock coming apart from coming apart again for each block it turns back.
 */
@Mod.EventBusSubscriber(modid = McRemix.ID)
public final class Assembly {
	private static final Map<ServerLevel, LongLinkedOpenHashSet> QUEUE = new WeakHashMap<>();
	/** Set while a multiblock comes apart, so its blocks don't each take the rest apart again. */
	private static final ThreadLocal<Boolean> BUSY = ThreadLocal.withInitial(() -> false);
	/** How far from a block set down a core of any multiblock could be, from its blueprints: min and max x, y, z. */
	private static int[] reach;

	private Assembly() {}

	public static boolean busy() {
		return BUSY.get();
	}

	static void busy(boolean busy) {
		BUSY.set(busy);
	}

	/** Has the core at {@code pos} look at the end of this tick whether its multiblock is complete. */
	public static void queue(LevelAccessor level, BlockPos pos) {
		if (level instanceof ServerLevel server)
			QUEUE.computeIfAbsent(server, l -> new LongLinkedOpenHashSet()).add(pos.asLong());
	}

	/** A block was set down at {@code pos}: every core it could be part of the multiblock of looks. */
	public static void placed(LevelAccessor level, BlockPos pos) {
		if (!(level instanceof ServerLevel server))
			return;
		int[] r = reach();
		BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
		for (int dx = -r[3]; dx <= -r[0]; dx++)
			for (int dy = -r[4]; dy <= -r[1]; dy++)
				for (int dz = -r[5]; dz <= -r[2]; dz++) {
					at.setWithOffset(pos, dx, dy, dz);
					if (server.isLoaded(at) && SectionCoreBlock.isCore(server.getBlockState(at)))
						queue(server, at);
				}
	}

	/** How far a block of any multiblock is from its core, every way it can face: {min x, y, z, max x, y, z}. */
	private static int[] reach() {
		if (reach != null)
			return reach;
		int[] r = { 0, 0, 0, 0, 0, 0 };
		for (Blueprint blueprint : ModAssembly.blueprints())
			for (Direction facing : Direction.Plane.HORIZONTAL) {
				BlockPos core = blueprint.offset(blueprint.core(), facing);
				for (int part = 0; part < blueprint.parts(); part++) {
					BlockPos d = blueprint.offset(part, facing).subtract(core);
					r[0] = Math.min(r[0], d.getX());
					r[1] = Math.min(r[1], d.getY());
					r[2] = Math.min(r[2], d.getZ());
					r[3] = Math.max(r[3], d.getX());
					r[4] = Math.max(r[4], d.getY());
					r[5] = Math.max(r[5], d.getZ());
				}
			}
		return reach = r;
	}

	@SubscribeEvent
	public static void onPlace(BlockEvent.EntityPlaceEvent event) {
		if (event instanceof BlockEvent.EntityMultiPlaceEvent multi) {
			List<BlockSnapshot> snapshots = multi.getReplacedBlockSnapshots();
			for (BlockSnapshot snapshot : snapshots)
				placed(event.getLevel(), snapshot.getPos());
			return;
		}
		placed(event.getLevel(), event.getPos());
	}

	@SubscribeEvent
	public static void onLevelTick(TickEvent.LevelTickEvent event) {
		if (event.phase != TickEvent.Phase.END || !(event.level instanceof ServerLevel level))
			return;
		LongLinkedOpenHashSet queue = QUEUE.get(level);
		if (queue == null || queue.isEmpty())
			return;
		long[] batch = queue.toLongArray();
		queue.clear();
		for (long packed : batch) {
			BlockPos pos = BlockPos.of(packed);
			if (!level.isLoaded(pos))
				continue;
			BlockState state = level.getBlockState(pos);
			if (state.getBlock() instanceof SectionCoreBlock core)
				core.blueprint().tryForm(level, pos);
		}
	}

	/** A multiblock just formed: a puff from each block that went into it. */
	static void formed(Level level, Blueprint blueprint, BlockPos origin, Direction facing) {
		if (!(level instanceof ServerLevel server))
			return;
		for (int part = 0; part < blueprint.parts(); part++) {
			if (blueprint.open(part))
				continue;
			BlockPos at = origin.offset(blueprint.offset(part, facing));
			server.sendParticles(ParticleTypes.CLOUD, at.getX() + .5, at.getY() + .5, at.getZ() + .5, 1, .3, .3, .3,
				.01);
		}
	}
}
