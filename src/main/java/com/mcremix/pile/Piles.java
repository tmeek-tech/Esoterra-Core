package com.mcremix.pile;

import java.util.Map;
import java.util.WeakHashMap;

import javax.annotation.Nullable;

import com.simibubi.create.api.boiler.BoilerHeater;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Which running pile each block of graphite or channel belongs to (0.132.0), as their leaders last traced them, for
 * what asks a block of a pile about the pile: Create's boilers (card 106's pick: a boiler on its top heated 1 a block
 * once its graphite is Warm, 200 C, and 2 once it is Hot, 400 C), thermocouples, and the goggles.
 */
public final class Piles {
	private static final Map<LevelAccessor, Long2ObjectOpenHashMap<FuelChannelBlockEntity>> LEADERS = new WeakHashMap<>();

	private Piles() {}

	/** {@code leader} leads {@code pile} now: each of its blocks is told so, and none it led before. */
	static synchronized void claim(Level level, Pile pile, FuelChannelBlockEntity leader) {
		Long2ObjectOpenHashMap<FuelChannelBlockEntity> map = LEADERS.computeIfAbsent(level, l -> new Long2ObjectOpenHashMap<>());
		map.values().removeIf(be -> be == leader);
		for (long pos : pile.blocks)
			map.put(pos, leader);
	}

	/** {@code leader} leads nothing any more. */
	static synchronized void release(Level level, FuelChannelBlockEntity leader) {
		Long2ObjectOpenHashMap<FuelChannelBlockEntity> map = LEADERS.get(level);
		if (map != null)
			map.values().removeIf(be -> be == leader);
	}

	/** The running pile the block at {@code pos} belongs to, if any. */
	@Nullable
	public static synchronized PileCore at(Level level, BlockPos pos) {
		Long2ObjectOpenHashMap<FuelChannelBlockEntity> map = LEADERS.get(level);
		FuelChannelBlockEntity leader = map == null ? null : map.get(pos.asLong());
		if (leader == null || leader.isRemoved())
			return null;
		PileCore core = leader.core();
		return core != null && core.pile().contains(pos) ? core : null;
	}

	/** What a boiler gets from a block of graphite or a channel: the pile's heat, or none outside one. */
	public static float boilerHeat(Level level, BlockPos pos, BlockState state) {
		PileCore core = at(level, pos);
		return core == null || core.heat < 0 ? BoilerHeater.NO_HEAT : core.heat;
	}

	/**
	 * What a thermocouple on a block of a pile reads, C: a channel's slug, as hot as it is, or the graphite; NaN for a
	 * block of no running pile.
	 */
	public static float celsius(Level level, BlockPos pos) {
		PileCore core = at(level, pos);
		if (core == null)
			return Float.NaN;
		if (level.getBlockEntity(pos) instanceof FuelChannelBlockEntity channel)
			return (float) Math.max(core.graphite, channel.canTemperature());
		return (float) core.graphite;
	}
}
