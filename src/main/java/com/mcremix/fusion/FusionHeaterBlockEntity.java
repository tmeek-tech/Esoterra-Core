package com.mcremix.fusion;

import java.util.List;

import javax.annotation.Nullable;

import com.mcremix.fluids.Chemical;
import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;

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
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;
import net.minecraftforge.fluids.capability.templates.FluidTank;

/**
 * A fusion heater at work (0.54.0). Helium-3 piped into any side but its top waits in its tank. Under a boiler with an
 * engine or whistle to drive it burns a mB of it every {@link #TICKS_PER_MB} ticks and gives the boiler {@link #HEAT},
 * as much as two superheated blaze burners; under nothing, or a boiler with nothing on it, it waits and burns none.
 */
public class FusionHeaterBlockEntity extends SmartBlockEntity implements IHaveGoggleInformation {
	public static final int CAPACITY = 1000;
	/** How long a mB of helium-3 burns: a bucket lasts nearly 17 minutes. */
	public static final int TICKS_PER_MB = 20;
	/** What it gives a boiler while it burns: twice a superheated blaze burner. */
	public static final float HEAT = 4;
	private static final int SYNC_EVERY = 10;

	private final FluidTank fuel = new FluidTank(CAPACITY, FusionHeaterBlockEntity::takes) {
		@Override
		protected void onContentsChanged() {
			setChanged();
			syncQueued = true;
		}
	};
	private final LazyOptional<FluidTank> pipes = LazyOptional.of(() -> fuel);
	/** Ticks left of the mB burning now. */
	private int burning;
	private boolean syncQueued;

	public FusionHeaterBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	public static boolean takes(FluidStack stack) {
		return Chemical.of(stack.getFluid()) == Chemical.HELIUM_3;
	}

	@Override
	public void addBehaviours(List<BlockEntityBehaviour> behaviours) {}

	public FluidTank fuel() {
		return fuel;
	}

	public boolean lit() {
		return getBlockState().getValue(FusionHeaterBlock.LIT);
	}

	@Override
	public void tick() {
		super.tick();
		if (level == null || level.isClientSide)
			return;
		boolean lit = false;
		if (activeBoilerAbove() != null) {
			if (burning <= 0 && !fuel.isEmpty()) {
				fuel.drain(1, FluidAction.EXECUTE);
				burning = TICKS_PER_MB;
			}
			if (burning > 0) {
				burning--;
				lit = true;
			}
		}
		BlockState state = getBlockState();
		if (state.getValue(FusionHeaterBlock.LIT) != lit) {
			level.setBlockAndUpdate(worldPosition, state.setValue(FusionHeaterBlock.LIT, lit));
			// a boiler only rechecks its heaters when the block under it changes: told outright, as the kiln does
			if (level.getBlockEntity(worldPosition.above()) instanceof FluidTankBlockEntity tank)
				tank.updateBoilerTemperature();
		}
		if (syncQueued && level.getGameTime() % SYNC_EVERY == 0) {
			syncQueued = false;
			sendData();
		}
	}

	/** The boiler on top, if it has an engine or whistle to drive. */
	@Nullable
	public FluidTankBlockEntity activeBoilerAbove() {
		if (level == null || !(level.getBlockEntity(worldPosition.above()) instanceof FluidTankBlockEntity tank))
			return null;
		FluidTankBlockEntity controller = tank.getControllerBE();
		return controller != null && controller.boiler.isActive() ? controller : null;
	}

	/** How many minutes what is in it lasts, burning. */
	public double minutesLeft() {
		return (fuel.getFluidAmount() * (double) TICKS_PER_MB + burning) / 1200.0;
	}

	@Override
	public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
		tooltip.add(line(getBlockState().getBlock().getName()));
		tooltip.add(line(Component.translatable("esoterra_core.goggles.fusion_heater.fuel", fuel.getFluidAmount(), CAPACITY)
			.withStyle(ChatFormatting.GRAY)));
		if (lit())
			tooltip.add(line(Component.translatable("esoterra_core.goggles.fusion_heater.burning",
				String.format("%.0f", Math.ceil(minutesLeft()))).withStyle(ChatFormatting.GREEN)));
		else
			tooltip.add(line(Component.translatable(fuel.isEmpty() && burning <= 0
				? "esoterra_core.goggles.fusion_heater.no_fuel" : "esoterra_core.goggles.fusion_heater.no_boiler")
				.withStyle(ChatFormatting.GOLD)));
		return true;
	}

	private static Component line(Component text) {
		return Component.literal("    ").append(text);
	}

	@Override
	protected void write(CompoundTag tag, boolean clientPacket) {
		super.write(tag, clientPacket);
		tag.put("Fuel", fuel.writeToNBT(new CompoundTag()));
		tag.putInt("Burning", burning);
	}

	@Override
	protected void read(CompoundTag tag, boolean clientPacket) {
		super.read(tag, clientPacket);
		fuel.readFromNBT(tag.getCompound("Fuel"));
		burning = tag.getInt("Burning");
	}

	@Override
	public <T> LazyOptional<T> getCapability(Capability<T> cap, @Nullable Direction side) {
		if (cap == ForgeCapabilities.FLUID_HANDLER && side != Direction.UP)
			return pipes.cast();
		return super.getCapability(cap, side);
	}

	@Override
	public void invalidate() {
		super.invalidate();
		pipes.invalidate();
	}
}
