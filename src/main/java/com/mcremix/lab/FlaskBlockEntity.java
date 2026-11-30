package com.mcremix.lab;

import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.templates.FluidTank;

/**
 * A hand flask standing in a lab bench ({@link FlaskBlock}): up to a bucket of one liquid, any amount of it, as the flask
 * held it. It works nothing: buckets, flasks and pipes fill it and take from it as they would a little tank, and it is
 * lab glass, holding only what a flask holds ({@link FlaskItem#takes}) and cracking as the rest of the glass does.
 */
public class FlaskBlockEntity extends BenchGlassBlockEntity {
	public FlaskBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state, 1, 0);
	}

	/** What it holds. */
	public FluidStack fluid() {
		return in[0].getFluid();
	}

	/** Fills it with what a flask set down held. */
	public void setFluid(FluidStack fluid) {
		in[0].setFluid(fluid.copy());
		changed();
	}

	@Override
	protected boolean accepts(FluidStack fluid) {
		return FlaskItem.takes(fluid);
	}

	@Override
	protected String work() {
		return "idle";
	}

	/** It makes nothing, so what pipes and buckets take is what went in. */
	@Override
	protected List<FluidTank> drains(@Nullable Direction side) {
		return List.of(in);
	}

	@Override
	public List<FluidTank> handTanks() {
		return List.of(in);
	}
}
