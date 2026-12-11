package com.mcremix.blastfurnace;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Predicate;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

import com.mcremix.client.HotBlastStoveEffects;
import com.mcremix.electrolysis.Gases;
import com.mcremix.fluids.Chemical;
import com.mcremix.moon.Moon;
import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.content.kinetics.fan.EncasedFanBlockEntity;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;

import net.createmod.catnip.data.Iterate;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;
import net.minecraftforge.fluids.capability.templates.FluidTank;

/**
 * A hot blast stove (0.53.0): every block of it has one of these, and the core in its plinth keeps everything and does
 * the work.
 * <ul>
 * <li><b>Burning</b>: gas piped into its plinth (a blast furnace's own top gas, or hydrogen, fuel gas or ethylene) burns
 * once it is lit, up to {@link #BURN_RATE} mB a tick, and heats its checker bricks, the richer gases faster, up to
 * {@link #HOTTEST} °C. They lose heat as anything hot does, faster the hotter they are. Out of gas, the flame goes out;
 * gas coming again lights off bricks still over {@link #SELF_LIGHTING} °C, and below that it has to be lit again. A
 * shovel puts it out for good.</li>
 * <li><b>Blowing</b>: air goes into its plinth from encased fans blowing in at its sides or piped in. While its bricks
 * are over {@link #BLOWS_FROM} °C it blows that air through them, up to {@link #BLOW_RATE} mB a tick, and every mB comes
 * out as hot blast and takes {@link #COOLING} °C from them; pipes draw it off at the plinth. Cooler than that, it keeps
 * its air.</li>
 * </ul>
 * So a stove on top gas warms up in about half a minute and burns a mB of it for every four of hot blast, a quarter of
 * what the furnace it blows gives off.
 */
public class HotBlastStoveBlockEntity extends SmartBlockEntity implements IHaveGoggleInformation {
	/** mB of air, of gas and of hot blast it holds. */
	public static final int AIR_HOLDS = 2000, GAS_HOLDS = 1000, HOT_BLAST_HOLDS = 2000;
	/** The most gas it burns a tick, and the most air it blows. */
	public static final int BURN_RATE = 8, BLOW_RATE = 32;
	/** °C: the air about it, the hottest its bricks get, the least they blow hot at and the least that relights it. */
	public static final float ROOM = 20, HOTTEST = 1300, BLOWS_FROM = 900, SELF_LIGHTING = 600;
	/** °C each mB of blast takes from its bricks. */
	public static final float COOLING = 0.05f;
	/** The share of their heat over the air's its bricks lose a tick. */
	public static final float LOSS = 0.0002f;
	/** RPM of an encased fan for every mB a tick of air it blows in, as the blast furnace takes it. */
	public static final float AIR_PER_RPM = BlastFurnaceBlockEntity.AIR_PER_RPM;

	/** What burns in it, and the °C each mB gives its bricks. */
	public enum Gas {
		BLAST_FURNACE_GAS(Chemical.BLAST_FURNACE_GAS, 0.2f), HYDROGEN(Chemical.HYDROGEN, 0.4f),
		FUEL_GAS(Chemical.FUEL_GAS, 0.6f), ETHYLENE(Chemical.ETHYLENE, 0.6f),
		// (0.126.0) methane, fuel gas with its hydrogen taken out by a palladium membrane: richer than fuel gas
		METHANE(Chemical.METHANE, 0.7f);

		public final Chemical chemical;
		public final float heat;

		Gas(Chemical chemical, float heat) {
			this.chemical = chemical;
			this.heat = heat;
		}

		@Nullable
		public static Gas of(FluidStack stack) {
			if (stack.isEmpty())
				return null;
			for (Gas gas : values())
				if (stack.getFluid().isSame(gas.chemical.fluid()))
					return gas;
			return null;
		}
	}

	private final FluidTank air = tank(AIR_HOLDS, stack -> stack.getFluid().isSame(Chemical.AIR.fluid()));
	private final FluidTank gas = tank(GAS_HOLDS, stack -> Gas.of(stack) != null);
	private final FluidTank hotBlast = tank(HOT_BLAST_HOLDS, stack -> stack.getFluid().isSame(Chemical.HOT_BLAST.fluid()));

	/** How hot its checker bricks are, in °C. */
	private float bricks = ROOM;
	private boolean lit;
	/** Its flame went out for want of gas, so gas coming again lights off the bricks if they are hot enough. */
	private boolean starved;
	/** Air the fans have blown in, short of a whole mB. */
	private float airOwed;
	/** mB of gas it burnt, and of hot blast it blew, last tick; the client is told. */
	private int burnt, blown;
	private int syncIn, lastSignal;
	private boolean syncQueued;

	private final LazyOptional<IFluidHandler> plinth = LazyOptional.of(Plinth::new);

	public HotBlastStoveBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	@Override
	public void addBehaviours(List<BlockEntityBehaviour> behaviours) {}

	private FluidTank tank(int capacity, Predicate<FluidStack> valid) {
		return new FluidTank(capacity, valid) {
			@Override
			protected void onContentsChanged() {
				setChanged();
				syncQueued = true;
			}
		};
	}

	// ------------------------------------------------------------------------------------------------ where it is

	public boolean isCore() {
		BlockState state = getBlockState();
		return state.getBlock() instanceof HotBlastStoveBlock && HotBlastStoveBlock.isCore(state);
	}

	@Nullable
	public HotBlastStoveBlockEntity core() {
		if (isCore())
			return this;
		BlockState state = getBlockState();
		if (level == null || !(state.getBlock() instanceof HotBlastStoveBlock))
			return null;
		return level.getBlockEntity(HotBlastStoveBlock.corePos(worldPosition, state)) instanceof HotBlastStoveBlockEntity
			core && core.isCore() ? core : null;
	}

	public BlockPos origin() {
		return HotBlastStoveBlock.origin(worldPosition, getBlockState());
	}

	public Direction facing() {
		return HotBlastStoveBlock.facing(getBlockState());
	}

	public Vec3 world(double[] point) {
		return HotBlastStove.world(origin(), facing(), point);
	}

	// ------------------------------------------------------------------------------------------------ what it holds

	public boolean isLit() {
		return lit;
	}

	public float bricks() {
		return bricks;
	}

	/** Whether it burnt gas last tick. */
	public boolean burning() {
		return burnt > 0;
	}

	/** mB of hot blast it blew last tick. */
	public int blown() {
		return blown;
	}

	public FluidStack air() {
		return air.getFluid();
	}

	public FluidStack gas() {
		return gas.getFluid();
	}

	public FluidStack hotBlast() {
		return hotBlast.getFluid();
	}

	/** What a comparator against it reads: how hot its bricks are, 15 at their hottest. */
	public int signal() {
		return Math.max(0, Math.min(15, Math.round(15 * (bricks - ROOM) / (HOTTEST - ROOM))));
	}

	// ------------------------------------------------------------------------------------------------ working

	@Override
	public void tick() {
		super.tick();
		if (level == null || !isCore())
			return;
		if (level.isClientSide) {
			DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> HotBlastStoveEffects.tick(this));
			return;
		}
		int wasBurnt = burnt, wasBlown = blown;
		float wasBricks = bricks;
		takeFans();
		burn();
		// bricks lose heat to the air about them, the hotter the faster
		bricks -= (bricks - ROOM) * LOSS;
		blow();
		if ((wasBurnt > 0) != (burnt > 0) || wasBlown != blown)
			syncQueued = true;
		int reading = signal();
		if (reading != lastSignal) {
			lastSignal = reading;
			for (BlockPos part : HotBlastStove.parts(origin(), facing()))
				level.updateNeighbourForOutputSignal(part, getBlockState().getBlock());
		}
		// its tanks and its flame say so themselves when they change
		if (bricks != wasBricks)
			setChanged();
		if (--syncIn <= 0 && (syncQueued || level.getGameTime() % 40 == 0)) {
			syncIn = 10;
			syncQueued = false;
			sendData();
		}
	}

	/** Encased fans against its plinth's sides, blowing in, fill its air. */
	private void takeFans() {
		List<BlockPos> parts = HotBlastStove.parts(origin(), facing());
		float fans = 0;
		for (int part = 0; part < 4; part++)
			for (Direction side : Iterate.horizontalDirections) {
				BlockPos next = parts.get(part).relative(side);
				if (!parts.contains(next) && level.getBlockEntity(next) instanceof EncasedFanBlockEntity fan
					&& fan.getAirFlowDirection() == side.getOpposite())
					fans += Math.abs(fan.getSpeed()) / AIR_PER_RPM;
			}
		if (fans <= 0)
			return;
		airOwed += fans;
		int whole = (int) airOwed;
		airOwed -= whole;
		if (whole > 0)
			air.fill(Chemical.AIR.stack(whole), FluidAction.EXECUTE);
	}

	/** Lit, it burns what gas it has, as much as keeps its bricks from going over their hottest. */
	private void burn() {
		burnt = 0;
		Gas fuel = Gas.of(gas.getFluid());
		if (!lit) {
			// hot bricks light gas coming again after the flame went out for want of it
			if (starved && fuel != null && bricks >= SELF_LIGHTING && !Moon.isAirless(level))
				setLit(true);
			return;
		}
		if (Moon.isAirless(level)) {
			goOut(false);
			return;
		}
		if (fuel == null) {
			goOut(true);
			return;
		}
		int wanted = (int) Math.ceil((HOTTEST - bricks) / fuel.heat);
		int amount = Math.min(BURN_RATE, Math.min(wanted, gas.getFluidAmount()));
		if (amount <= 0)
			return;
		gas.drain(amount, FluidAction.EXECUTE);
		bricks = Math.min(HOTTEST, bricks + amount * fuel.heat);
		burnt = amount;
	}

	/** Hot enough, it blows its air through its bricks as hot blast, for pipes to draw off. */
	private void blow() {
		blown = 0;
		if (bricks < BLOWS_FROM || air.isEmpty())
			return;
		int amount = Math.min(BLOW_RATE, Math.min(air.getFluidAmount(), hotBlast.getSpace()));
		if (amount <= 0)
			return;
		air.drain(amount, FluidAction.EXECUTE);
		hotBlast.fill(Chemical.HOT_BLAST.stack(amount), FluidAction.EXECUTE);
		bricks -= amount * COOLING;
		blown = amount;
	}

	// ------------------------------------------------------------------------------------------------ lighting

	/** Lights it, if it can be; otherwise says why not. */
	@Nullable
	public Component light() {
		if (level == null || level.isClientSide)
			return null;
		if (Moon.isAirless(level))
			return Component.translatable("esoterra_core.blast_furnace.no_air");
		if (Gas.of(gas.getFluid()) == null)
			return Component.translatable("esoterra_core.hot_blast_stove.no_gas");
		setLit(true);
		level.playSound(null, worldPosition, SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 0.8f, 0.9f);
		return null;
	}

	/** A shovel puts it out, and it stays out until lit again, however hot its bricks. */
	public void douse() {
		if (!lit)
			return;
		starved = false;
		setLit(false);
		level.playSound(null, worldPosition, SoundEvents.GENERIC_EXTINGUISH_FIRE, SoundSource.BLOCKS, 1, 0.9f);
		puff();
	}

	/** Its flame has gone out, for want of gas or of air. */
	private void goOut(boolean forWantOfGas) {
		starved = forWantOfGas;
		setLit(false);
		level.playSound(null, worldPosition, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.5f, 0.9f);
		puff();
	}

	private void puff() {
		if (level instanceof ServerLevel server) {
			Vec3 at = world(HotBlastStove.BURNER);
			server.sendParticles(ParticleTypes.SMOKE, at.x, at.y, at.z, 6, 0.1, 0.1, 0.1, 0.01);
		}
	}

	private void setLit(boolean on) {
		lit = on;
		if (on)
			starved = false;
		syncQueued = true;
		setChanged();
		List<BlockPos> parts = HotBlastStove.parts(origin(), facing());
		for (int part = 0; part < 4; part++) {
			BlockState state = level.getBlockState(parts.get(part));
			if (state.getBlock() instanceof HotBlastStoveBlock && state.getValue(HotBlastStoveBlock.LIT) != on)
				level.setBlock(parts.get(part), state.setValue(HotBlastStoveBlock.LIT, on), Block.UPDATE_CLIENTS);
		}
	}

	/** Broken, the gas and hot blast it held go off into the air, as gas let out of a pipe does. */
	@Override
	public void destroy() {
		super.destroy();
		if (!isCore() || !(level instanceof ServerLevel server))
			return;
		List<FluidStack> held = new ArrayList<>();
		for (FluidTank tank : new FluidTank[] { gas, hotBlast })
			if (!tank.isEmpty())
				held.add(tank.getFluid().copy());
		if (!held.isEmpty())
			Gases.escape(server, Vec3.atCenterOf(worldPosition), held);
	}

	/** Drawn over the whole stove, for its smoke and flame. */
	@Override
	protected AABB createRenderBoundingBox() {
		BlockPos origin = origin();
		return new AABB(origin.offset(-1, 0, -1), origin.offset(3, HotBlastStove.HEIGHT + 1, 3));
	}

	// ------------------------------------------------------------------------------------------------ capabilities

	/** Its plinth's sides take air and gas piped in and give up its hot blast; the rest of it offers nothing. */
	@Nonnull
	@Override
	public <T> LazyOptional<T> getCapability(@Nonnull Capability<T> cap, @Nullable Direction side) {
		if (cap == ForgeCapabilities.FLUID_HANDLER && (side == null || side.getAxis().isHorizontal())
			&& getBlockState().getBlock() instanceof HotBlastStoveBlock
			&& HotBlastStove.base(HotBlastStoveBlock.part(getBlockState()))) {
			HotBlastStoveBlockEntity core = core();
			if (core != null && !core.isRemoved())
				return core.plinth.cast();
		}
		return super.getCapability(cap, side);
	}

	@Override
	public void invalidate() {
		super.invalidate();
		plinth.invalidate();
	}

	/** Its plinth: air and gas go in, each to its own tank; hot blast comes out. */
	private class Plinth implements IFluidHandler {
		@Override
		public int getTanks() {
			return 3;
		}

		private FluidTank tank(int index) {
			return index == 0 ? air : index == 1 ? gas : hotBlast;
		}

		@Nonnull
		@Override
		public FluidStack getFluidInTank(int tank) {
			return tank(tank).getFluid();
		}

		@Override
		public int getTankCapacity(int tank) {
			return tank(tank).getCapacity();
		}

		@Override
		public boolean isFluidValid(int tank, @Nonnull FluidStack stack) {
			return tank < 2 && tank(tank).isFluidValid(stack);
		}

		@Override
		public int fill(FluidStack resource, FluidAction action) {
			if (air.isFluidValid(resource))
				return air.fill(resource, action);
			if (gas.isFluidValid(resource))
				return gas.fill(resource, action);
			return 0;
		}

		@Nonnull
		@Override
		public FluidStack drain(FluidStack resource, FluidAction action) {
			return hotBlast.drain(resource, action);
		}

		@Nonnull
		@Override
		public FluidStack drain(int maxDrain, FluidAction action) {
			return hotBlast.drain(maxDrain, action);
		}
	}

	// ------------------------------------------------------------------------------------------------ saving

	@Override
	protected void write(CompoundTag tag, boolean clientPacket) {
		super.write(tag, clientPacket);
		if (!isCore())
			return;
		tag.put("Air", air.writeToNBT(new CompoundTag()));
		tag.put("Gas", gas.writeToNBT(new CompoundTag()));
		tag.put("HotBlast", hotBlast.writeToNBT(new CompoundTag()));
		tag.putFloat("Bricks", bricks);
		tag.putBoolean("Lit", lit);
		if (!clientPacket) {
			tag.putBoolean("Starved", starved);
			tag.putFloat("AirOwed", airOwed);
		} else {
			tag.putInt("Burnt", burnt);
			tag.putInt("Blown", blown);
		}
	}

	@Override
	protected void read(CompoundTag tag, boolean clientPacket) {
		super.read(tag, clientPacket);
		if (!tag.contains("Bricks"))
			return;
		air.readFromNBT(tag.getCompound("Air"));
		gas.readFromNBT(tag.getCompound("Gas"));
		hotBlast.readFromNBT(tag.getCompound("HotBlast"));
		bricks = tag.getFloat("Bricks");
		lit = tag.getBoolean("Lit");
		if (!clientPacket) {
			starved = tag.getBoolean("Starved");
			airOwed = tag.getFloat("AirOwed");
		} else {
			burnt = tag.getInt("Burnt");
			blown = tag.getInt("Blown");
		}
	}

	// ------------------------------------------------------------------------------------------------ goggles

	@Override
	public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
		HotBlastStoveBlockEntity core = core();
		if (core == null)
			return false;
		tooltip.add(line(Component.translatable("block.esoterra_core.hot_blast_stove")));
		tooltip.add(line(Component.translatable("esoterra_core.goggles.hot_blast_stove.bricks", Math.round(core.bricks))
			.withStyle(ChatFormatting.GRAY)));
		Gas fuel = Gas.of(core.gas.getFluid());
		if (core.burning() && fuel != null)
			tooltip.add(line(Component.translatable("esoterra_core.goggles.hot_blast_stove.burning",
				core.gas.getFluid().getDisplayName(), core.burnt).withStyle(ChatFormatting.GOLD)));
		else
			tooltip.add(line(Component.translatable(core.lit ? "esoterra_core.goggles.hot_blast_stove.hottest"
				: fuel == null ? "esoterra_core.goggles.hot_blast_stove.no_gas" : "esoterra_core.goggles.hot_blast_stove.unlit")
				.withStyle(ChatFormatting.DARK_GRAY)));
		if (core.blown > 0)
			tooltip.add(line(Component.translatable("esoterra_core.goggles.hot_blast_stove.blowing", core.blown)
				.withStyle(ChatFormatting.GRAY)));
		else if (core.bricks < BLOWS_FROM)
			tooltip.add(line(Component.translatable("esoterra_core.goggles.hot_blast_stove.too_cool", Math.round(BLOWS_FROM))
				.withStyle(ChatFormatting.DARK_GRAY)));
		tooltip.add(line(Component.translatable("esoterra_core.goggles.hot_blast_stove.holds", core.air.getFluidAmount(),
			core.gas.getFluidAmount(), core.hotBlast.getFluidAmount()).withStyle(ChatFormatting.GRAY)));
		return true;
	}

	private static Component line(Component text) {
		return Component.literal("    ").append(text);
	}

	/** For JEI and Ponder: the gases that burn in it. */
	public static List<Fluid> gases() {
		return Arrays.stream(Gas.values()).map(g -> g.chemical.fluid()).toList();
	}
}
