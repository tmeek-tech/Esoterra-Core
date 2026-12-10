package com.mcremix.earths;

import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;

import javax.annotation.Nullable;

import com.mcremix.McRemix;
import com.mcremix.fluids.FluidPartMaterial;
import com.mcremix.kinetics.TieredKinetic;
import com.mcremix.kinetics.Weathering;
import com.mcremix.kinetics.WeatheringMetalBlock;
import com.mcremix.machines.MachineBody;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Sacrificial anodes (0.122.0; design/periodic-table.md's uses table, card 29's pick): a bar of magnesium or zinc bolted
 * to iron or steel corrodes in its place, as the anodes on a ship's hull, a buried pipeline or a water heater's tank
 * do. Iron and steel joined to the block an anode is bolted to, through iron and steel, out to the anode's reach (16
 * blocks for magnesium, 8 for zinc), doesn't rust: where it would have rusted a step, the anode takes the step and is
 * eaten a little ({@link Weathering#randomTick}). What it covers is iron or steel that rusts, and what joins it is any
 * iron or steel ({@link #conducts}). An anode already eaten through, or bolted to stone, covers nothing; rust already
 * there stays.
 */
public final class SacrificialAnodes {
	/** Iron and steel that joins an anode to what it covers though it never rusts itself, such as a block of iron. */
	public static final TagKey<Block> IRON_AND_STEEL = TagKey.create(Registries.BLOCK, McRemix.asResource("iron_and_steel"));

	/** Every anode in each world, by where it stands. */
	private static final Map<ServerLevel, Map<BlockPos, SacrificialAnodeBlockEntity>> ANODES = new WeakHashMap<>();

	private SacrificialAnodes() {
	}

	static void add(ServerLevel level, SacrificialAnodeBlockEntity anode) {
		ANODES.computeIfAbsent(level, l -> new HashMap<>()).put(anode.getBlockPos(), anode);
	}

	static void remove(ServerLevel level, SacrificialAnodeBlockEntity anode) {
		Map<BlockPos, SacrificialAnodeBlockEntity> here = ANODES.get(level);
		if (here != null && here.get(anode.getBlockPos()) == anode)
			here.remove(anode.getBlockPos());
	}

	/**
	 * The anode that keeps the iron at {@code pos} from rusting, or null if none does; where several do, one of them at
	 * random, so they wear together.
	 */
	@Nullable
	public static SacrificialAnodeBlockEntity covering(ServerLevel level, BlockPos pos, RandomSource random) {
		Map<BlockPos, SacrificialAnodeBlockEntity> here = ANODES.get(level);
		if (here == null || here.isEmpty())
			return null;
		SacrificialAnodeBlockEntity chosen = null;
		int seen = 0;
		for (SacrificialAnodeBlockEntity anode : here.values()) {
			if (anode.isRemoved() || !anode.covers(pos))
				continue;
			if (random.nextInt(++seen) == 0)
				chosen = anode;
		}
		return chosen;
	}

	/**
	 * Iron or steel, which carries an anode's protection on: this mod's iron and steel parts, machines, pipes, pumps and
	 * tanks and its steel blocks, waxed or not; Immersive Weathering's iron, which rusts in stages; and anything in
	 * {@code esoterra_core:iron_and_steel}, such as vanilla's blocks of iron, iron bars and iron doors.
	 */
	public static boolean conducts(BlockState state) {
		Block block = state.getBlock();
		if (block instanceof TieredKinetic part)
			return part.variant().material().rusts();
		if (block instanceof MachineBody machine)
			return machine.material().rusts();
		if (block instanceof FluidPartMaterial.Part part)
			return part.material().rusts();
		if (block instanceof WeatheringMetalBlock)
			return true;
		if (state.is(IRON_AND_STEEL))
			return true;
		Enum<?> stage = Weathering.stage(block);
		return stage != null && Weathering.isIron(block, stage);
	}
}
