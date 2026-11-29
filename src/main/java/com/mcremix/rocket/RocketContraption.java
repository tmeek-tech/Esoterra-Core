package com.mcremix.rocket;

import com.mcremix.registry.ModRocket;
import com.simibubi.create.api.contraption.ContraptionType;
import com.simibubi.create.content.contraptions.AssemblyException;
import com.simibubi.create.content.contraptions.TranslatingContraption;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

/**
 * A rocket as a contraption: everything glued to its Flight Computer, which rides along too (unlike a bearing, it is
 * part of what moves). Its blocks are found with Create's own search, so super glue, chassis, seats and storage all work
 * as on any contraption. The same search, never removing anything, is how the Flight Computer sizes up the rocket for
 * its goggles and launch checks.
 */
public class RocketContraption extends TranslatingContraption {
	@Override
	public boolean assemble(Level level, BlockPos pos) throws AssemblyException {
		if (!searchMovedStructure(level, pos, null))
			return false;
		startMoving(level);
		return !blocks.isEmpty();
	}

	/** The Flight Computer goes with the rocket. */
	@Override
	protected boolean isAnchoringBlockAt(BlockPos pos) {
		return false;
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
