package com.mcremix.uranium;

import com.mcremix.fluids.RadonCloud;
import com.mcremix.pile.FalloutCloud;
import com.mcremix.moon.Moon;
import com.mcremix.radiation.Radiation;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * A placed Radiation Counter's works: once a second, on the server, it reads the dose a second where it stands, the
 * radon about it included ({@link Radiation#rateAt}, {@link RadonCloud#around}), and sets its block's reading; on a
 * client it clicks by that reading.
 */
public class RadiationCounterBlockEntity extends BlockEntity {
	/** The dose a second it last read. */
	private double rate;

	public RadiationCounterBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	public double rate() {
		return rate;
	}

	void serverTick() {
		if (!(level instanceof ServerLevel server) || (server.getGameTime() + worldPosition.asLong()) % 20 != 0)
			return;
		read(server);
	}

	/** Reads where it stands now, and shows it. */
	public void read(ServerLevel server) {
		Vec3 at = Vec3.atCenterOf(worldPosition);
		rate = Radiation.rateAt(server, at, null) + RadonCloud.around(server, at) + FalloutCloud.around(server, at);
		int reading = CounterDial.reading(CounterDial.clicks(rate, Moon.is(server)));
		BlockState state = getBlockState();
		if (state.hasProperty(RadiationCounterBlock.READING) && state.getValue(RadiationCounterBlock.READING) != reading)
			server.setBlock(worldPosition, state.setValue(RadiationCounterBlock.READING, reading), 3);
	}

	void clientTick() {
		BlockState state = getBlockState();
		if (level == null || !state.hasProperty(RadiationCounterBlock.READING))
			return;
		double clicks = CounterDial.clicksAt(state.getValue(RadiationCounterBlock.READING));
		CounterClicks.click(level, Vec3.atCenterOf(worldPosition), clicks, 0.35f, level.random);
	}
}
