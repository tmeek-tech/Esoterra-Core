package com.mcremix.pockets;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import com.mcremix.McRemix;
import com.mcremix.registry.ModPockets;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Finding a crystal pocket (0.170.0). Rock broken within {@value #HEARD} blocks of one nobody has been in rings, higher
 * and louder the nearer it is, so somebody digging after a thread hears that there is a hollow ahead. The first to break
 * through its wall, or to get into it any other way, opens it: a chime, and a glint that runs from the hole across every
 * crystal to the far end, once in that pocket's life. Everyone who comes in has found it ({@link PocketFoundTrigger}). What
 * no player did, a drill's or a deployer's hole, opens nothing: the pocket waits for whoever looks in.
 */
@Mod.EventBusSubscriber(modid = McRemix.ID)
public final class PocketFinds {
	/** How far from a pocket's room rock still rings, in blocks. */
	static final int HEARD = 9;
	/** How often a player's place is looked at, and the fewest ticks between two rings, so that one blow rings once. */
	private static final int LOOK = 10, REST = 3;
	/** How many ticks a glint takes to go a block. */
	private static final double SLOW = 2.4;

	/** The glints still to come, of the pockets opened a moment ago. */
	private static final List<Wave> WAVES = new ArrayList<>();
	private static long rang = -REST;

	private PocketFinds() {}

	private record Glint(BlockPos pos, long tick) {}

	private record Wave(ServerLevel level, PocketKind kind, List<Glint> left) {}

	@SubscribeEvent(priority = EventPriority.LOWEST)
	public static void onBreak(BlockEvent.BreakEvent event) {
		if (event.getLevel() instanceof ServerLevel level && event.getPlayer() instanceof ServerPlayer player
			&& !(player instanceof FakePlayer))
			struck(level, event.getPos(), event.getState(), player);
	}

	/** A player breaks a block. */
	static void struck(ServerLevel level, BlockPos pos, BlockState state, ServerPlayer player) {
		near(level, pos, cavity -> struck(level, cavity, pos, state, player));
	}

	/** A player breaks a block near a pocket: the last one between them and it, or one that rings. */
	static void struck(ServerLevel level, PocketPieces.Cavity cavity, BlockPos pos, BlockState state, ServerPlayer player) {
		Opened opened = Opened.of(level);
		if (opened.has(cavity))
			return;
		if (cavity.out(pos) <= 1) {
			open(level, cavity, pos);
			PocketFoundTrigger.INSTANCE.trigger(player, cavity.kind);
			return;
		}
		double far = distance(cavity, pos);
		if (far > HEARD || !PocketPieces.ground(state) || level.getGameTime() - rang < REST && level.getGameTime() >= rang)
			return;
		rang = level.getGameTime();
		float close = (float) (1 - far / (HEARD + 1));
		level.playSound(null, pos, ModPockets.HOLLOW_RING.get(), SoundSource.BLOCKS, 0.3f + 0.9f * close, 0.75f + 0.6f * close);
	}

	@SubscribeEvent
	public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
		if (event.phase == TickEvent.Phase.END && event.player instanceof ServerPlayer player && player.tickCount % LOOK == 0
			&& !player.isSpectator() && !(player instanceof FakePlayer))
			look(player);
	}

	/** Whether a player is in a pocket: found by them, and opened if it is still shut. */
	static void look(ServerPlayer player) {
		BlockPos pos = BlockPos.containing(player.getEyePosition());
		near(player.serverLevel(), pos, cavity -> look(player, cavity, pos));
	}

	static void look(ServerPlayer player, PocketPieces.Cavity cavity, BlockPos pos) {
		if (cavity.out(pos) != 0)
			return;
		if (!Opened.of(player.serverLevel()).has(cavity))
			open(player.serverLevel(), cavity, pos);
		PocketFoundTrigger.INSTANCE.trigger(player, cavity.kind);
	}

	/** Opens a pocket at a block, once and for all: the chime, and the glint that runs through it. */
	static void open(ServerLevel level, PocketPieces.Cavity cavity, BlockPos hole) {
		Opened.of(level).add(cavity);
		level.playSound(null, hole, ModPockets.POCKET_FOUND.get(), SoundSource.BLOCKS, 1.6f, 1);
		List<Glint> glints = new ArrayList<>();
		Hollow hollow = cavity.hollow();
		for (int at : hollow.open) {
			if (!(cavity.lining().inside(at).getBlock() instanceof CrystalClusterBlock || at == cavity.lining().showpiece))
				continue;
			BlockPos pos = cavity.middle().offset(Hollow.offset(at));
			glints.add(new Glint(pos, level.getGameTime() + (long) (SLOW * Math.sqrt(pos.distSqr(hole)))));
		}
		WAVES.add(new Wave(level, cavity.kind, glints));
	}

	@SubscribeEvent
	public static void onLevelTick(TickEvent.LevelTickEvent event) {
		if (event.phase != TickEvent.Phase.END || WAVES.isEmpty() || !(event.level instanceof ServerLevel level))
			return;
		for (Iterator<Wave> waves = WAVES.iterator(); waves.hasNext();) {
			Wave wave = waves.next();
			if (wave.level != level)
				continue;
			wave.left.removeIf(glint -> {
				if (glint.tick > level.getGameTime())
					return false;
				if (level.isLoaded(glint.pos) && !level.isEmptyBlock(glint.pos))
					for (int n = 0; n < 2; n++)
						Glints.send(level, glint.pos, level.random, wave.kind.glint);
				return true;
			});
			if (wave.left.isEmpty())
				waves.remove();
		}
	}

	@SubscribeEvent
	public static void onServerStopped(ServerStoppedEvent event) {
		WAVES.clear();
		rest();
	}

	/** Lets the next blow ring, however soon after the last. */
	static void rest() {
		rang = -REST;
	}

	/** The pockets a block may be near: those whose pieces' boxes, the caves about them and all, hold it. */
	private static void near(ServerLevel level, BlockPos pos, Consumer<PocketPieces.Cavity> each) {
		StructureManager structures = level.structureManager();
		for (Map.Entry<Structure, LongSet> entry : structures.getAllStructuresAt(pos).entrySet())
			if (entry.getKey() instanceof PocketStructure)
				structures.fillStartsForStructure(entry.getKey(), entry.getValue(), start -> {
					for (StructurePiece piece : start.getPieces())
						if (piece instanceof PocketPieces.Cavity cavity && cavity.getBoundingBox().isInside(pos))
							each.accept(cavity);
				});
	}

	/** How far a block is from the nearest open block of a pocket's room. */
	private static double distance(PocketPieces.Cavity cavity, BlockPos pos) {
		int x = pos.getX() - cavity.middle().getX(), y = pos.getY() - cavity.middle().getY(), z = pos.getZ() - cavity.middle().getZ();
		double least = Double.MAX_VALUE;
		for (int at : cavity.hollow().open) {
			int dx = Hollow.x(at) - x, dy = Hollow.y(at) - y, dz = Hollow.z(at) - z;
			least = Math.min(least, dx * dx + dy * dy + dz * dz);
		}
		return Math.sqrt(least);
	}

	/** The pockets of a dimension somebody has been in, by the middle of each. */
	static final class Opened extends SavedData {
		private static final String NAME = "esoterra_core_pockets";

		private final LongSet pockets = new LongOpenHashSet();

		static Opened of(ServerLevel level) {
			return level.getDataStorage().computeIfAbsent(Opened::load, Opened::new, NAME);
		}

		private static Opened load(CompoundTag tag) {
			Opened opened = new Opened();
			for (long pocket : tag.getLongArray("Opened"))
				opened.pockets.add(pocket);
			return opened;
		}

		@Override
		public CompoundTag save(CompoundTag tag) {
			tag.putLongArray("Opened", pockets.toLongArray());
			return tag;
		}

		boolean has(PocketPieces.Cavity cavity) {
			return pockets.contains(cavity.middle().asLong());
		}

		void add(PocketPieces.Cavity cavity) {
			if (pockets.add(cavity.middle().asLong()))
				setDirty();
		}
	}
}
