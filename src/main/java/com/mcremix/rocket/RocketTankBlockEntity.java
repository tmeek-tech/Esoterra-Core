package com.mcremix.rocket;

import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.templates.FluidTank;

/**
 * A tank section's fuel, held by its core and handed out by every part (0.47.0): kerosene in a kerosene tank, liquid
 * oxygen in an oxygen tank, nothing else in either.
 */
public class RocketTankBlockEntity extends RocketPartBlockEntity {
	private final FluidTank tank = new FluidTank(RocketPlan.TANK_CAPACITY, this::accepts) {
		@Override
		protected void onContentsChanged() {
			changed();
		}
	};
	private LazyOptional<IFluidHandler> handler = LazyOptional.of(() -> tank);
	private boolean dirty;

	public RocketTankBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	public boolean holdsKerosene() {
		return section() != null && section().kind == RocketSection.Kind.KEROSENE_TANK;
	}

	public boolean accepts(FluidStack stack) {
		return holdsKerosene() ? RocketSurvey.isKerosene(stack) : RocketSurvey.isOxygen(stack);
	}

	/** What the section holds, from any part. */
	public FluidStack fluid() {
		RocketTankBlockEntity core = core(RocketTankBlockEntity.class);
		return core == null ? FluidStack.EMPTY : core.tank.getFluid();
	}

	/** The section's tank, held by its core. */
	@Nullable
	public FluidTank tank() {
		RocketTankBlockEntity core = core(RocketTankBlockEntity.class);
		return core == null ? null : core.tank;
	}

	private void changed() {
		setChanged();
		dirty = true;
	}

	@Override
	public void tick() {
		super.tick();
		if (dirty && level != null && !level.isClientSide && level.getGameTime() % 10 == 0) {
			dirty = false;
			sendData();
		}
	}

	@Override
	public <T> LazyOptional<T> getCapability(Capability<T> cap, @Nullable Direction side) {
		if (cap == ForgeCapabilities.FLUID_HANDLER) {
			if (isCore())
				return handler.cast();
			RocketTankBlockEntity core = core(RocketTankBlockEntity.class);
			if (core != null)
				return core.getCapability(cap, side);
		}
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
		handler = LazyOptional.of(() -> tank);
	}

	@Override
	protected void write(CompoundTag tag, boolean clientPacket) {
		super.write(tag, clientPacket);
		if (isCore())
			tag.put("Tank", tank.writeToNBT(new CompoundTag()));
	}

	@Override
	protected void read(CompoundTag tag, boolean clientPacket) {
		super.read(tag, clientPacket);
		if (tag.contains("Tank"))
			tank.readFromNBT(tag.getCompound("Tank"));
	}

	@Override
	protected void addSectionTooltip(List<Component> tooltip) {
		FluidStack held = fluid();
		tooltip.add(RocketSurvey.line(Component.translatable("mcremix.goggles.rocket.tank",
			RocketSurvey.whole(held.getAmount()), RocketSurvey.whole(RocketPlan.TANK_CAPACITY))
			.withStyle(ChatFormatting.GRAY)));
	}
}
