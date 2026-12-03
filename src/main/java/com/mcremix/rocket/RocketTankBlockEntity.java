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
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.templates.FluidTank;

/**
 * A tank section's fuel, held by its core and handed out by every part (0.47.0): kerosene in a kerosene tank, liquid
 * oxygen in an oxygen tank, liquid hydrogen in a hydrogen tank (0.54.0), nothing else in any.
 * <p>
 * Liquid hydrogen boils at 20 kelvin, and no blanket keeps it that cold for long: a hydrogen tank loses
 * {@link #BOIL_OFF} mB of it a second wherever it stands, on the pad or on the moon, venting it in white puffs. Pipes
 * into the pad keep a waiting rocket topped up.
 */
public class RocketTankBlockEntity extends RocketPartBlockEntity {
	/** mB of liquid hydrogen a hydrogen tank boils off a second: a full one is dry in 50 minutes. */
	public static final int BOIL_OFF = 4;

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
		return kind() == RocketSection.Kind.KEROSENE_TANK;
	}

	@Nullable
	public RocketSection.Kind kind() {
		return section() == null ? null : section().kind;
	}

	public boolean accepts(FluidStack stack) {
		RocketSection.Kind kind = kind();
		return kind != null && RocketSurvey.holds(kind, stack);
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
		if (level == null || !isCore())
			return;
		boolean hydrogen = kind() == RocketSection.Kind.HYDROGEN_TANK && !tank.isEmpty();
		if (level.isClientSide) {
			if (hydrogen)
				DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.mcremix.client.RocketClient.boilOff(this));
			return;
		}
		if (hydrogen && level.getGameTime() % 20 == 0)
			tank.drain(BOIL_OFF, IFluidHandler.FluidAction.EXECUTE);
		if (dirty && level.getGameTime() % 10 == 0) {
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
		tooltip.add(RocketSurvey.line(Component.translatable("esoterra_core.goggles.rocket.tank",
			RocketSurvey.whole(held.getAmount()), RocketSurvey.whole(RocketPlan.TANK_CAPACITY))
			.withStyle(ChatFormatting.GRAY)));
	}

	/** A hydrogen tank says how long it has before it boils dry, whatever the rest of the rocket says. */
	@Override
	protected void addPartNotes(List<Component> tooltip) {
		FluidStack held = fluid();
		if (kind() == RocketSection.Kind.HYDROGEN_TANK && !held.isEmpty())
			tooltip.add(RocketSurvey.line(Component.translatable("esoterra_core.goggles.rocket.boiling",
				String.format("%.0f", held.getAmount() / (BOIL_OFF * 60.0))).withStyle(ChatFormatting.DARK_GRAY)));
	}
}
