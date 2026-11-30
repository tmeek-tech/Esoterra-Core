package com.mcremix.rocket;

import java.util.HashMap;
import java.util.Map;

import javax.annotation.Nullable;

import com.mcremix.registry.ModRocket;
import com.simibubi.create.api.contraption.ContraptionType;
import com.simibubi.create.content.contraptions.AssemblyException;
import com.simibubi.create.content.contraptions.TranslatingContraption;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate.StructureBlockInfo;
import net.minecraft.world.phys.AABB;

/**
 * A rocket as a contraption (0.47.0): the sections of its stack, without its pad, anchored at the lowest north-west
 * corner of its engine. What its tanks and hold hold goes with their blocks, and its nose's seats are its seats.
 * <p>
 * In stages (0.54.0) it loses its lowest blocks in flight, as each spent stage drops away ({@link #dropBelow}), and
 * its engines light and glow in turn ({@link #restate}); both sides make the same changes, the client from what the
 * rocket syncs, so it is redrawn once a change rather than once a block.
 */
public class RocketContraption extends TranslatingContraption {
	@Override
	public boolean assemble(Level level, BlockPos pos) throws AssemblyException {
		return assemble(level, RocketStack.of(level, pos));
	}

	public boolean assemble(Level level, RocketStack stack) throws AssemblyException {
		RocketStack.Section bottom = stack.bottom();
		if (bottom == null)
			return false;
		anchor = bottom.origin();
		bounds = new AABB(BlockPos.ZERO);
		for (RocketStack.Section section : stack.sections)
			for (BlockPos part : section.parts())
				if (level.getBlockState(part).getBlock() instanceof RocketSectionBlock)
					addBlock(level, part, capture(level, part));
		RocketStack.Section nose = stack.nose();
		if (nose != null)
			for (BlockPos seat : RocketSection.seats(nose.facing()))
				getSeats().add(toLocalPos(nose.origin().offset(seat)));
		startMoving(level);
		return !blocks.isEmpty();
	}

	/**
	 * A spent stage on its own: these blocks, taken from a rocket, moved down by {@code down} so the stage's foot is
	 * at its anchor, {@code anchor} in the world.
	 */
	public static RocketContraption spent(Map<BlockPos, StructureBlockInfo> taken, int down, BlockPos anchor) {
		RocketContraption stage = new RocketContraption();
		stage.anchor = anchor;
		AABB box = null;
		for (StructureBlockInfo info : taken.values()) {
			BlockPos at = info.pos().below(down);
			stage.blocks.put(at, new StructureBlockInfo(at, info.state(), info.nbt()));
			AABB cell = new AABB(at);
			box = box == null ? cell : box.minmax(cell);
		}
		stage.bounds = box == null ? new AABB(BlockPos.ZERO) : box;
		return stage;
	}

	/** Takes away every block lower than local height {@code y}, as a stage drops away: what it took. */
	public Map<BlockPos, StructureBlockInfo> dropBelow(int y) {
		Map<BlockPos, StructureBlockInfo> taken = new HashMap<>();
		blocks.entrySet().removeIf(entry -> {
			if (entry.getKey().getY() >= y)
				return false;
			taken.put(entry.getKey(), entry.getValue());
			return true;
		});
		if (taken.isEmpty())
			return taken;
		updateTags.keySet().removeIf(pos -> pos.getY() < y);
		isLegacy.keySet().removeIf(pos -> pos.getY() < y);
		if (bounds != null && bounds.minY < y)
			bounds = new AABB(bounds.minX, y, bounds.minZ, bounds.maxX, Math.max(bounds.maxY, y + 1), bounds.maxZ);
		changed();
		return taken;
	}

	/** A block's state changed where it stands, keeping what it holds: whether it did. */
	public boolean restate(BlockPos local, BlockState state) {
		StructureBlockInfo info = blocks.get(local);
		if (info == null || info.state() == state)
			return false;
		blocks.put(local, new StructureBlockInfo(info.pos(), state, info.nbt()));
		return true;
	}

	/** Redrawn (on the client) and its shape found again, once a batch of changes is made. */
	public void changed() {
		invalidateColliders();
		resetClientContraption();
	}

	/** The core of the lowest engine left: the one that burns. */
	@Nullable
	public BlockPos lowestEngine() {
		BlockPos lowest = null;
		for (StructureBlockInfo info : blocks.values())
			if (info.state().getBlock() instanceof RocketEngineBlock engine && engine.isCore(info.state())
				&& (lowest == null || info.pos().getY() < lowest.getY()))
				lowest = info.pos();
		return lowest;
	}

	@Override
	public boolean canBeStabilized(Direction facing, BlockPos localPos) {
		return false;
	}

	@Override
	public ContraptionType getType() {
		return ModRocket.CONTRAPTION.get();
	}
}
