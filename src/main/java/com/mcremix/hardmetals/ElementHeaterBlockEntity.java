package com.mcremix.hardmetals;

import java.util.List;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

import org.patryk3211.powergrid.electricity.base.IElectricEntity;
import org.patryk3211.powergrid.electricity.base.ThermalBehaviour;
import org.patryk3211.powergrid.electricity.basinheater.BasinHeaterBlockEntity;
import org.patryk3211.powergrid.electricity.sim.SwitchedWire;

import com.mcremix.fluids.Chemical;
import com.mcremix.heat.HeatSources;
import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.templates.FluidTank;

/**
 * A Nichrome or Tungsten Heater at work (0.127.0; {@link ElementHeaterBlock}). It is Power Grid's basin heater with
 * its own element: it heats by the power through it exactly as Power Grid's does, and shows its heat to a basin above
 * as Power Grid's does, but up to its wire's most ({@link HeaterWire}), and melts only past its wire's melting point.
 * <p>
 * A tungsten element burns away in air once it is past red heat, as a light bulb's filament does when its glass
 * cracks, so a Tungsten Heater keeps argon round it, piped in at any side but its top: from {@link #BREATHES_AT}
 * upward it lets out {@link #ARGON_PER_SECOND} mB a second to keep the air off, and with none left it smokes for
 * {@link #BURN_TICKS} ticks and burns out ({@link ElementHeaterBlock#BURNT}). Cold, it needs none.
 */
public class ElementHeaterBlockEntity extends BasinHeaterBlockEntity implements IHaveGoggleInformation {
	/** Degrees Celsius from which tungsten burns in air, a dull red: the heater needs argon from here up. */
	public static final float BREATHES_AT = 400;
	/** mB of argon it lets out a second while hot. A bucket lasts a little over sixteen minutes. */
	public static final int ARGON_PER_SECOND = 1;
	/** Ticks it smokes, hot and out of argon, before its element burns through. */
	public static final int BURN_TICKS = 40;
	/** The argon it holds round its element: a bucket. */
	public static final int ARGON_CAPACITY = 1000;

	// set while the circuit is built, during construction, so it has no initial value here
	private SwitchedWire coil;
	private final FluidTank argon = new FluidTank(ARGON_CAPACITY,
		stack -> Chemical.of(stack.getFluid()) == Chemical.ARGON) {
		@Override
		protected void onContentsChanged() {
			setChanged();
			sendData();
		}
	};
	private final LazyOptional<FluidTank> argonCapability = LazyOptional.of(() -> argon);
	private int dryTicks, breathTicks;

	public ElementHeaterBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	public HeaterWire wire() {
		return wireOf(getBlockState());
	}

	private static HeaterWire wireOf(BlockState state) {
		return state.getBlock() instanceof ElementHeaterBlock heater ? heater.wire : HeaterWire.NICHROME;
	}

	public boolean burnt() {
		BlockState state = getBlockState();
		return state.hasProperty(ElementHeaterBlock.BURNT) && state.getValue(ElementHeaterBlock.BURNT);
	}

	public FluidTank argon() {
		return argon;
	}

	/** Its temperature in degrees Celsius. */
	public float celsius() {
		return thermalBehaviour == null ? ThermalBehaviour.STANDARD_TEMPERATURE : thermalBehaviour.getTemperature();
	}

	@Override
	public void buildCircuit(IElectricEntity.CircuitBuilder builder) {
		builder.setTerminalCount(2);
		coil = builder.connectSwitch(resistance(), builder.terminalNode(0), builder.terminalNode(1), !burnt());
	}

	/** Power Grid's basin heater's thermal mass and cooling, burning out past its own wire's melting point. */
	@Override
	public ThermalBehaviour specifyThermalBehaviour() {
		return ThermalBehaviour.always(this, 2, power() / 578f, wireOf(getBlockState()).meltsAt);
	}

	@Override
	public void electricalTick() {
		if (thermalBehaviour == null || coil == null)
			return;
		boolean burnt = burnt();
		if (coil.getState() == burnt)
			coil.setState(!burnt);
		if (!burnt)
			applyPower(coil);
		// only the server sets its look; a Ponder scene sets it by hand, so its heaters glow without a circuit
		if (level == null || level.isClientSide)
			return;
		float celsius = thermalBehaviour.getTemperature();
		// a burnt-out element gives no heat, as HeatSources reads it, however warm the block still is
		setState(burnt ? BlazeBurnerBlock.HeatLevel.NONE : wire().basinState(celsius));
		if (wire() == HeaterWire.TUNGSTEN && !burnt)
			keepArgon(celsius);
	}

	/** Lets argon out round a hot element, and burns it out once there's none left. */
	private void keepArgon(float celsius) {
		if (celsius < BREATHES_AT) {
			dryTicks = 0;
			return;
		}
		if (++breathTicks >= 20) {
			breathTicks = 0;
			argon.drain(ARGON_PER_SECOND, IFluidHandler.FluidAction.EXECUTE);
		}
		if (!argon.isEmpty()) {
			dryTicks = 0;
			return;
		}
		ServerLevel server = (ServerLevel) level;
		Vec3 at = Vec3.atCenterOf(worldPosition).add(0, 0.3, 0);
		if (++dryTicks % 8 == 1)
			server.sendParticles(ParticleTypes.SMOKE, at.x, at.y, at.z, 4, 0.25, 0.05, 0.25, 0.01);
		if (dryTicks < BURN_TICKS)
			return;
		dryTicks = 0;
		server.sendParticles(ParticleTypes.LARGE_SMOKE, at.x, at.y, at.z, 10, 0.25, 0.1, 0.25, 0.02);
		server.sendParticles(ParticleTypes.ELECTRIC_SPARK, at.x, at.y, at.z, 12, 0.3, 0.1, 0.3, 0.1);
		server.playSound(null, worldPosition, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.8f, 1.4f);
		level.setBlockAndUpdate(worldPosition, getBlockState().setValue(ElementHeaterBlock.BURNT, true));
	}

	/** A new filament wound in: it takes current again. */
	public void mend() {
		if (level == null || !burnt())
			return;
		level.setBlockAndUpdate(worldPosition, getBlockState().setValue(ElementHeaterBlock.BURNT, false));
		level.playSound(null, worldPosition, SoundEvents.CHAIN_PLACE, SoundSource.BLOCKS, 0.8f, 1.2f);
	}

	@Override
	public void setBlockState(BlockState state) {
		boolean was = burnt();
		super.setBlockState(state);
		if (coil != null && was != burnt())
			coil.setState(!burnt());
	}

	/** Argon goes in at any side but the top, where the basin stands; only a tungsten heater takes it. */
	@Override
	@Nonnull
	public <T> LazyOptional<T> getCapability(@Nonnull Capability<T> cap, @Nullable Direction side) {
		if (cap == ForgeCapabilities.FLUID_HANDLER && side != Direction.UP && wire() == HeaterWire.TUNGSTEN)
			return argonCapability.cast();
		return super.getCapability(cap, side);
	}

	@Override
	public void invalidateCaps() {
		super.invalidateCaps();
		argonCapability.invalidate();
	}

	@Override
	protected void write(CompoundTag tag, boolean clientPacket) {
		super.write(tag, clientPacket);
		tag.put("Argon", argon.writeToNBT(new CompoundTag()));
		tag.putInt("Dry", dryTicks);
	}

	@Override
	protected void read(CompoundTag tag, boolean clientPacket) {
		super.read(tag, clientPacket);
		argon.setFluid(FluidStack.loadFluidStackFromNBT(tag.getCompound("Argon")));
		dryTicks = tag.getInt("Dry");
	}

	@Override
	public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
		HeaterWire wire = wire();
		tooltip.add(Component.literal("    ").append(Component.translatable("esoterra_core.goggles.heater."
			+ wire.name().toLowerCase(java.util.Locale.ROOT))));
		tooltip.add(Component.literal("    ").append(Component.translatable("esoterra_core.goggles.heater.heat",
			HeatSources.heatAt(level, worldPosition).displayName(), Math.round(celsius()))
			.withStyle(ChatFormatting.GRAY)));
		if (wire == HeaterWire.TUNGSTEN) {
			if (burnt())
				tooltip.add(Component.literal("    ").append(Component.translatable("esoterra_core.goggles.heater.burnt")
					.withStyle(ChatFormatting.RED)));
			else
				tooltip.add(Component.literal("    ").append(Component.translatable("esoterra_core.goggles.heater.argon",
					argon.getFluidAmount(), ARGON_CAPACITY).withStyle(argon.isEmpty() && celsius() >= BREATHES_AT
						? ChatFormatting.RED : ChatFormatting.GRAY)));
		}
		return true;
	}
}
