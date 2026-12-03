package com.mcremix.oil;

import java.util.List;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

import com.mcremix.fluids.Chemical;
import com.mcremix.kiln.SteelFurnaceBlockEntity;
import com.mcremix.moon.Moon;
import com.simibubi.create.content.kinetics.base.GeneratingKineticBlockEntity;
import com.simibubi.create.content.kinetics.base.HorizontalKineticBlock;
import com.simibubi.create.foundation.fluid.SmartFluidTank;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;

/**
 * An engine that burns a fuel to turn its shaft: the diesel engine (0.33.0) and, since 0.55.0, the gasoline engine,
 * which share all but how they start, their speed and their strength. It holds {@link #TANK} mB of one fuel of its
 * kind ({@link EngineFuel}) and, running, burns {@link #BURN} mB of it a tick, turning its shaft at its own speed with
 * its own capacity a RPM, three quarters of it on its lesser fuel.
 * <ul>
 * <li>It stalls when it runs dry, and when what it drives is more than it can turn for {@link #STALL_TICKS}
 * ticks.</li>
 * <li>Where there is no air, on the moon, it burns only on oxygen piped in with its fuel (Taran, 0.46.1): a mB for
 * every {@link SteelFurnaceBlockEntity#FUEL_PER_OXYGEN} mB of fuel, as a Steel Furnace takes it, held in a tank of
 * {@link #OXYGEN_TANK} mB. Without it it won't start, and it stalls when the oxygen runs out.</li>
 * </ul>
 * How each starts is its own: {@link DieselEngineBlockEntity} is cranked, {@link GasolineEngineBlockEntity} switched
 * on by redstone.
 */
public abstract class FuelEngineBlockEntity extends GeneratingKineticBlockEntity {
	public static final int TANK = 1000, BURN = 1, STALL_TICKS = 20;
	/** mB of oxygen it holds to burn its fuel in where there is no air. */
	public static final int OXYGEN_TANK = 1000;

	/** Why it stopped, for the goggles. */
	public enum Stall {
		NONE, DRY, OVERLOADED, NO_OXYGEN
	}

	protected final SmartFluidTank tank = new SmartFluidTank(TANK, f -> fuelChanged()) {
		@Override
		public boolean isFluidValid(FluidStack stack) {
			return kind().power(stack) > 0;
		}
	};
	private final SmartFluidTank oxygen = new SmartFluidTank(OXYGEN_TANK, f -> fuelChanged()) {
		@Override
		public boolean isFluidValid(FluidStack stack) {
			return isOxygen(stack);
		}
	};
	private final LazyOptional<IFluidHandler> intake = LazyOptional.of(Intake::new);
	/** mB of fuel the oxygen it last drew will still burn, where there is no air. */
	private int oxygenFor;

	protected boolean running;
	/** The way it turns, running. */
	protected int direction = 1;
	/** The share of its full power the fuel it started on gives. */
	protected float power;
	/** Ticks what it drives has been too much for it, running. */
	private int straining;
	protected Stall stall = Stall.NONE;
	protected boolean syncQueued;

	protected FuelEngineBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	/** What it runs on. */
	public abstract EngineFuel kind();

	/** Its speed running, RPM. */
	public abstract int speed();

	/** Its capacity a RPM at its full power. */
	public abstract float suPerRpm();

	/** Its block's id, which its goggle lines are under: esoterra_core.goggles.{name}.*. */
	protected abstract String name();

	/** A server tick while it isn't running: whatever gets it started. */
	protected abstract void startingTick();

	/** Whether fuel and oxygen go in at {@code side} (null: from anywhere, as a bucket pours). */
	protected abstract boolean takesFuelFrom(@Nullable Direction side);

	/** A client tick while it runs: its sound and smoke. */
	protected abstract void effects();

	/** The goggle line saying how to start it, once it has fuel and air and isn't starting by itself. */
	protected abstract void startingGoggles(List<Component> tooltip);

	/** Called once it has stopped, for why. */
	protected void stopped(Stall why) {
	}

	private void fuelChanged() {
		setChanged();
		syncQueued = true;
	}

	public SmartFluidTank tank() {
		return tank;
	}

	public SmartFluidTank oxygen() {
		return oxygen;
	}

	private static boolean isOxygen(FluidStack stack) {
		return !stack.isEmpty() && stack.getFluid().isSame(Chemical.OXYGEN.fluid());
	}

	/** Whether there is no air here, on the moon, so it needs oxygen piped in. */
	public boolean airless() {
		return Moon.isAirless(level);
	}

	/** Whether it has something to burn its fuel in: the air, or where there is none, oxygen in it. */
	public boolean hasAir() {
		return !airless() || oxygenFor >= BURN || !oxygen.getFluid().isEmpty();
	}

	/** Whether the fuel in it is one it runs on. */
	protected boolean fuelled() {
		return kind().power(tank.getFluid()) > 0;
	}

	public boolean running() {
		return running;
	}

	public Stall stall() {
		return stall;
	}

	protected Direction facing() {
		return getBlockState().getValue(HorizontalKineticBlock.HORIZONTAL_FACING);
	}

	@Override
	public float getGeneratedSpeed() {
		return running ? speed() * direction : 0;
	}

	@Override
	public float calculateAddedStressCapacity() {
		float capacity = running ? suPerRpm() * power : 0;
		lastCapacityProvided = capacity;
		return capacity;
	}

	@Override
	public void tick() {
		super.tick();
		if (level.isClientSide) {
			if (running && getSpeed() != 0)
				effects();
			return;
		}
		if (running)
			run();
		else
			startingTick();
		if (syncQueued && level.getGameTime() % 10 == 0) {
			syncQueued = false;
			sendData();
		}
	}

	/** Burns its fuel, and stalls if it is out of it or of oxygen, or overloaded. Its power follows the fuel it burns. */
	protected void run() {
		if (tank.drain(BURN, IFluidHandler.FluidAction.SIMULATE).isEmpty()) {
			stop(Stall.DRY);
			return;
		}
		if (!breathe()) {
			stop(Stall.NO_OXYGEN);
			return;
		}
		FluidStack burnt = tank.drain(BURN, IFluidHandler.FluidAction.EXECUTE);
		float now = kind().power(burnt);
		if (now != power) {
			// run dry and given another fuel in the same tick, it never stopped
			power = now;
			updateGeneratedRotation();
			sendData();
		}
		if (isOverStressed()) {
			if (++straining >= STALL_TICKS)
				stop(Stall.OVERLOADED);
		} else
			straining = 0;
	}

	/**
	 * Where there is no air, draws the oxygen this tick's fuel burns in: a mB of it for every
	 * {@link SteelFurnaceBlockEntity#FUEL_PER_OXYGEN} mB of fuel. False if there is none left.
	 */
	private boolean breathe() {
		if (!airless())
			return true;
		if (oxygenFor < BURN) {
			if (oxygen.drain(1, IFluidHandler.FluidAction.EXECUTE).isEmpty())
				return false;
			oxygenFor += SteelFurnaceBlockEntity.FUEL_PER_OXYGEN;
		}
		oxygenFor -= BURN;
		return true;
	}

	/** Starts it running, turning {@code direction}, on the fuel in it. */
	protected void start(int direction) {
		running = true;
		this.direction = direction;
		power = kind().power(tank.getFluid());
		straining = 0;
		stall = Stall.NONE;
		updateGeneratedRotation();
		sendData();
	}

	protected void stop(Stall why) {
		running = false;
		stall = why;
		straining = 0;
		power = 0;
		stopped(why);
		updateGeneratedRotation();
		sendData();
	}

	// ---------------------------------------------------------------- goggles

	protected MutableComponent lang(String key, Object... args) {
		return Component.translatable("esoterra_core.goggles." + name() + "." + key, args);
	}

	protected static void line(List<Component> tooltip, MutableComponent text) {
		tooltip.add(Component.literal("    ").append(text));
	}

	@Override
	public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
		tooltip.add(Component.literal("    ").append(getBlockState().getBlock().getName()));
		FluidStack fuel = tank.getFluid();
		if (running) {
			String key = power < 1 ? "running_weaker" : "running";
			line(tooltip, lang(key, fuel.getDisplayName()).withStyle(ChatFormatting.GREEN));
		} else {
			if (stall != Stall.NONE)
				line(tooltip, lang(switch (stall) {
					case DRY -> "stalled_dry";
					case NO_OXYGEN -> "stalled_no_oxygen";
					default -> "stalled_overloaded";
				}).withStyle(ChatFormatting.RED));
			if (fuel.isEmpty())
				line(tooltip, lang("no_fuel").withStyle(ChatFormatting.GOLD));
			else if (!hasAir())
				line(tooltip, lang("no_air").withStyle(ChatFormatting.GOLD));
			else
				startingGoggles(tooltip);
		}
		if (!fuel.isEmpty())
			line(tooltip, lang("fuel", fuel.getDisplayName(), fuel.getAmount(), TANK, fuel.getAmount() / BURN / 20)
				.withStyle(ChatFormatting.GRAY));
		if (airless() || !oxygen.isEmpty())
			line(tooltip, lang("oxygen", oxygen.getFluidAmount(), OXYGEN_TANK,
				(oxygen.getFluidAmount() * SteelFurnaceBlockEntity.FUEL_PER_OXYGEN + oxygenFor) / BURN / 20)
				.withStyle(ChatFormatting.GRAY));
		super.addToGoggleTooltip(tooltip, isPlayerSneaking);
		return true;
	}

	// ---------------------------------------------------------------- saving and pipes

	@Override
	protected void write(CompoundTag tag, boolean clientPacket) {
		super.write(tag, clientPacket);
		tag.put("Tank", tank.writeToNBT(new CompoundTag()));
		tag.put("Oxygen", oxygen.writeToNBT(new CompoundTag()));
		tag.putInt("OxygenFor", oxygenFor);
		tag.putBoolean("Running", running);
		tag.putInt("Direction", direction);
		tag.putFloat("Power", power);
		tag.putInt("Straining", straining);
		tag.putInt("Stall", stall.ordinal());
	}

	@Override
	protected void read(CompoundTag tag, boolean clientPacket) {
		super.read(tag, clientPacket);
		tank.readFromNBT(tag.getCompound("Tank"));
		oxygen.readFromNBT(tag.getCompound("Oxygen"));
		oxygenFor = tag.getInt("OxygenFor");
		running = tag.getBoolean("Running");
		direction = tag.getInt("Direction") < 0 ? -1 : 1;
		power = tag.getFloat("Power");
		straining = tag.getInt("Straining");
		stall = Stall.values()[Math.min(Math.max(0, tag.getInt("Stall")), Stall.values().length - 1)];
	}

	/** Fuel goes in where its kind takes it, and on the moon oxygen with it; nothing comes out. */
	@Nonnull
	@Override
	public <T> LazyOptional<T> getCapability(@Nonnull Capability<T> cap, @Nullable Direction side) {
		if (cap == ForgeCapabilities.FLUID_HANDLER && takesFuelFrom(side))
			return intake.cast();
		return super.getCapability(cap, side);
	}

	@Override
	public void invalidateCaps() {
		super.invalidateCaps();
		intake.invalidate();
	}

	/** Its fuel tank, and the oxygen it takes only where there is no air to burn in. */
	private class Intake implements IFluidHandler {
		@Override
		public int getTanks() {
			return 2;
		}

		@Nonnull
		@Override
		public FluidStack getFluidInTank(int index) {
			return index == 1 ? oxygen.getFluid() : tank.getFluid();
		}

		@Override
		public int getTankCapacity(int index) {
			return index == 1 ? OXYGEN_TANK : TANK;
		}

		@Override
		public boolean isFluidValid(int index, @Nonnull FluidStack stack) {
			return index == 1 ? airless() && oxygen.isFluidValid(stack) : tank.isFluidValid(stack);
		}

		@Override
		public int fill(FluidStack resource, FluidAction action) {
			if (isOxygen(resource))
				return airless() ? oxygen.fill(resource, action) : 0;
			return tank.fill(resource, action);
		}

		@Nonnull
		@Override
		public FluidStack drain(FluidStack resource, FluidAction action) {
			return FluidStack.EMPTY;
		}

		@Nonnull
		@Override
		public FluidStack drain(int maxDrain, FluidAction action) {
			return FluidStack.EMPTY;
		}
	}
}
