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
 * A launch pad's fuel lines (0.47.0): every part takes kerosene and liquid oxygen from pipes and passes them up to the
 * tanks of the rocket standing on the pad, the lowest tank of each first. It holds nothing itself, and gives nothing
 * back.
 */
public class LaunchPadBlockEntity extends RocketPartBlockEntity {
	private final IFluidHandler lines = new IFluidHandler() {
		@Override
		public int getTanks() {
			return 2;
		}

		@Override
		public FluidStack getFluidInTank(int tank) {
			FluidStack total = FluidStack.EMPTY;
			for (FluidTank held : tanks(tank == 0)) {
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
			return tanks(tank == 0).size() * RocketPlan.TANK_CAPACITY;
		}

		@Override
		public boolean isFluidValid(int tank, FluidStack stack) {
			return tank == 0 ? RocketSurvey.isKerosene(stack) : RocketSurvey.isOxygen(stack);
		}

		@Override
		public int fill(FluidStack resource, FluidAction action) {
			boolean kerosene = RocketSurvey.isKerosene(resource);
			if (!kerosene && !RocketSurvey.isOxygen(resource))
				return 0;
			int filled = 0;
			for (FluidTank tank : tanks(kerosene)) {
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

	/** The kerosene or liquid oxygen tanks of the rocket on the pad, bottom first. */
	List<FluidTank> tanks(boolean kerosene) {
		List<FluidTank> list = new ArrayList<>();
		if (level == null)
			return list;
		RocketSection.Kind kind = kerosene ? RocketSection.Kind.KEROSENE_TANK : RocketSection.Kind.OXYGEN_TANK;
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
