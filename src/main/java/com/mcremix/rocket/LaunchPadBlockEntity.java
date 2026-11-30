package com.mcremix.rocket;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.templates.FluidTank;

/**
 * A launch pad's fuel lines (0.47.0): every part takes kerosene, liquid oxygen and (0.54.0) liquid hydrogen from pipes
 * and passes them up to the tanks of the rocket standing on the pad, the lowest tank of each first, whatever stage it
 * is in. It holds nothing itself, and gives nothing
 * back.
 */
public class LaunchPadBlockEntity extends RocketPartBlockEntity {
	/** Its lines, in order: kerosene, liquid oxygen, liquid hydrogen. */
	static final List<RocketSection.Kind> LINES = List.of(RocketSection.Kind.KEROSENE_TANK,
		RocketSection.Kind.OXYGEN_TANK, RocketSection.Kind.HYDROGEN_TANK);

	private final IFluidHandler lines = new IFluidHandler() {
		@Override
		public int getTanks() {
			return LINES.size();
		}

		@Override
		public FluidStack getFluidInTank(int tank) {
			FluidStack total = FluidStack.EMPTY;
			for (FluidTank held : tanks(LINES.get(tank))) {
				FluidStack fluid = held.getFluid();
				if (fluid.isEmpty())
					continue;
				if (total.isEmpty())
					total = fluid.copy();
				else if (total.isFluidEqual(fluid))
					total.grow(fluid.getAmount());
			}
			return total;
		}

		@Override
		public int getTankCapacity(int tank) {
			return tanks(LINES.get(tank)).size() * RocketPlan.TANK_CAPACITY;
		}

		@Override
		public boolean isFluidValid(int tank, FluidStack stack) {
			return RocketSurvey.holds(LINES.get(tank), stack);
		}

		@Override
		public int fill(FluidStack resource, FluidAction action) {
			RocketSection.Kind kind = LINES.stream().filter(k -> RocketSurvey.holds(k, resource)).findFirst()
				.orElse(null);
			if (kind == null)
				return 0;
			int filled = 0;
			for (FluidTank tank : tanks(kind)) {
				if (filled >= resource.getAmount())
					break;
				FluidStack rest = resource.copy();
				rest.setAmount(resource.getAmount() - filled);
				filled += tank.fill(rest, action);
			}
			return filled;
		}

		@Override
		public FluidStack drain(FluidStack resource, FluidAction action) {
			return FluidStack.EMPTY;
		}

		@Override
		public FluidStack drain(int maxDrain, FluidAction action) {
			return FluidStack.EMPTY;
		}
	};
	private LazyOptional<IFluidHandler> handler = LazyOptional.of(() -> lines);

	public LaunchPadBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	/** The tanks of this kind of the rocket on the pad, bottom first. */
	List<FluidTank> tanks(RocketSection.Kind kind) {
		List<FluidTank> list = new ArrayList<>();
		if (level == null)
			return list;
		for (RocketStack.Section section : RocketStack.of(level, worldPosition).of(kind)) {
			BlockEntity be = level.getBlockEntity(section.core());
			if (be instanceof RocketTankBlockEntity tank && !tank.isRemoved() && tank.tank() != null)
				list.add(tank.tank());
		}
		return list;
	}

	@Override
	public <T> LazyOptional<T> getCapability(Capability<T> cap, @Nullable Direction side) {
		if (cap == ForgeCapabilities.FLUID_HANDLER && side != Direction.UP)
			return handler.cast();
		return super.getCapability(cap, side);
	}

	@Override
	public void invalidateCaps() {
		super.invalidateCaps();
		handler.invalidate();
	}

	@Override
	public void reviveCaps() {
		super.reviveCaps();
		handler = LazyOptional.of(() -> lines);
	}
}
