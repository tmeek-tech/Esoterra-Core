package com.mcremix.accelerator;

import java.util.List;

import com.simibubi.create.api.behaviour.display.DisplaySource;
import com.simibubi.create.content.redstone.displayLink.DisplayLinkContext;
import com.simibubi.create.content.redstone.displayLink.target.DisplayTargetStats;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.MutableComponent;

/**
 * A cyclotron on a Display Link (0.135.0, card 152's pick): a link on any block of its magnet shows what it makes and
 * how far through the next atom it is, and when the next comes, or else how it stands ("Coils warm: pipe in liquid
 * helium"), a line each.
 */
public class CyclotronDisplaySource extends DisplaySource {
	@Override
	public List<MutableComponent> provideText(DisplayLinkContext context, DisplayTargetStats stats) {
		BlockPos heart = FormedBlock.heartPosOf(context.level(), context.getSourcePos());
		if (heart == null || !(context.level().getBlockEntity(heart) instanceof CyclotronBlockEntity cyclotron))
			return EMPTY;
		List<MutableComponent> lines = cyclotron.displayLines();
		return lines.size() > stats.maxRows() ? lines.subList(0, stats.maxRows()) : lines;
	}

	@Override
	public int getPassiveRefreshTicks() {
		return 40;
	}
}
