package com.mcremix.rocket;

import com.mcremix.registry.ModRocket;
import com.simibubi.create.api.contraption.ContraptionType;
import com.simibubi.create.content.contraptions.AssemblyException;
import com.simibubi.create.content.contraptions.TranslatingContraption;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

/**
 * A rocket as a contraption (0.47.0): the sections of its stack, without its pad, anchored at the lowest north-west
 * corner of its engine. What its tanks and hold hold goes with their blocks, and its nose's seats are its seats.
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

	@Override
	public boolean canBeStabilized(Direction facing, BlockPos localPos) {
		return false;
	}

	@Override
	public ContraptionType getType() {
		return ModRocket.CONTRAPTION.get();
	}
}
