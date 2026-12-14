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
import com.mcremix.registry.ModItems;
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
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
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
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;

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
 * its air. Besides a blast furnace's bosh, a Beehive Oven's footing and a Steel Furnace take it (0.142.0), each fire a
 * level hotter for it.</li>
 * <li><b>Cracking</b> (0.142.0, the thermal black process, Brownlee and Uhlinger's patent of 1916): a redstone signal
 * into its plinth shuts its burner and its air. Shut, while its bricks are over {@link #CRACKS_FROM} °C, methane or fuel
 * gas in it passes through them in place of air, up to {@link #CRACK_RATE} mB a tick, and splits into hydrogen,
 * {@link #HYDROGEN_PER_GAS} mB for every mB, and carbon black, one for every {@link #GAS_PER_CARBON_BLACK} mB, each mB
 * taking {@link #CRACK_COOLING} °C from them. What it cracks comes out underneath, as it left the real ones: pipes draw
 * the hydrogen off the plinth's underside, and the carbon black comes out of the plinth to a hopper, chute or funnel, or
 * an empty hand. With the signal off, bricks still over {@link #SELF_LIGHTING} °C light its burner again, so a
 * comparator reading its bricks can work it on its own: heat, then crack, as the real ones were worked.</li>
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
	/** mB of hydrogen it holds, cracked out of its gas (0.142.0). */
	public static final int HYDROGEN_HOLDS = 4000;
	/**
	 * The most gas it cracks a tick; the mB of hydrogen each mB of it gives, as a volume of methane gives twice its volume
	 * of hydrogen; and the mB cracked for each Carbon Black.
	 */
	public static final int CRACK_RATE = 8, HYDROGEN_PER_GAS = 2, GAS_PER_CARBON_BLACK = 250;
	/** °C: the least its bricks crack gas at. */
	public static final float CRACKS_FROM = 900;
	/** °C each mB of gas cracked takes from its bricks: shut and cracking, they cool from their hottest in about 20 s. */
	public static final float CRACK_COOLING = 0.1f;

	/** What burns in it, the °C each mB gives its bricks, and whether shut it cracks into hydrogen and carbon black. */
	public enum Gas {
		BLAST_FURNACE_GAS(Chemical.BLAST_FURNACE_GAS, 0.2f, false), HYDROGEN(Chemical.HYDROGEN, 0.4f, false),
		FUEL_GAS(Chemical.FUEL_GAS, 0.6f, true), ETHYLENE(Chemical.ETHYLENE, 0.6f, false),
		// (0.126.0) methane, fuel gas with its hydrogen taken out by a palladium membrane: richer than fuel gas
		METHANE(Chemical.METHANE, 0.7f, true);

		public final Chemical chemical;
		public final float heat;
		/** Natural gas was what the thermal black process cracked (0.142.0): methane, and fuel gas, mostly methane. */
		public final boolean cracks;

		Gas(Chemical chemical, float heat, boolean cracks) {
			this.chemical = chemical;
			this.heat = heat;
			this.cracks = cracks;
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
	private final FluidTank hydrogen = tank(HYDROGEN_HOLDS, stack -> stack.getFluid().isSame(Chemical.HYDROGEN.fluid()));
	/** The carbon black it has cracked, waiting to be taken out (0.142.0). */
	private final ItemStackHandler carbonBlack = new ItemStackHandler(1) {
		@Override
		protected void onContentsChanged(int slot) {
			setChanged();
			syncQueued = true;
		}
	};

	/** How hot its checker bricks are, in °C. */
	private float bricks = ROOM;
	private boolean lit;
	/**
	 * Its flame went out for want of gas, or was shut off by redstone, so gas coming again, or the signal going off,
	 * lights off the bricks if they are hot enough.
	 */
	private boolean starved;
	/** A redstone signal into its plinth has shut its burner and its air (0.142.0): it cracks what gas it has. */
	private boolean shut;
	/** mB of gas cracked since its last Carbon Black. */
	private int crackedOwed;
	/** Air the fans have blown in, short of a whole mB. */
	private float airOwed;
	/** mB of gas it burnt, of hot blast it blew and of gas it cracked, last tick; the client is told. */
	private int burnt, blown, cracked;
	private int syncIn, lastSignal, scanIn;
	private boolean syncQueued;

	private final LazyOptional<IFluidHandler> plinth = LazyOptional.of(Plinth::new);
	private final LazyOptional<IFluidHandler> underneath = LazyOptional.of(Underneath::new);
	private final LazyOptional<IItemHandler> carbonOut = LazyOptional.of(CarbonBlackOut::new);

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

	public FluidStack hydrogen() {
		return hydrogen.getFluid();
	}

	public ItemStack carbonBlack() {
		return carbonBlack.getStackInSlot(0);
	}

	/** Whether a redstone signal has shut its burner and its air. */
	public boolean isShut() {
		return shut;
	}

	/** mB of gas it cracked last tick. */
	public int cracked() {
		return cracked;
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
		int wasBurnt = burnt, wasBlown = blown, wasCracked = cracked;
		float wasBricks = bricks;
		if (--scanIn <= 0) {
			scanIn = 10;
			updateShut();
		}
		takeFans();
		burn();
		// bricks lose heat to the air about them, the hotter the faster
		bricks -= (bricks - ROOM) * LOSS;
		blow();
		crack();
		if ((wasBurnt > 0) != (burnt > 0) || wasBlown != blown || wasCracked != cracked)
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
			// hot bricks light gas coming again after the flame went out for want of it, or was shut off
			if (starved && !shut && fuel != null && bricks >= SELF_LIGHTING && !Moon.isAirless(level))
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

	/** Hot enough, it blows its air through its bricks as hot blast, for pipes to draw off; shut, it blows none. */
	private void blow() {
		blown = 0;
		if (shut || bricks < BLOWS_FROM || air.isEmpty())
			return;
		int amount = Math.min(BLOW_RATE, Math.min(air.getFluidAmount(), hotBlast.getSpace()));
		if (amount <= 0)
			return;
		air.drain(amount, FluidAction.EXECUTE);
		hotBlast.fill(Chemical.HOT_BLAST.stack(amount), FluidAction.EXECUTE);
		bricks -= amount * COOLING;
		blown = amount;
	}

	/**
	 * Shut, with its bricks hot enough, it cracks the methane or fuel gas it has into hydrogen and carbon black, as much
	 * as its hydrogen tank has room for; with its carbon black's slot full, it stops.
	 */
	private void crack() {
		cracked = 0;
		Gas feed = Gas.of(gas.getFluid());
		if (!shut || feed == null || !feed.cracks || bricks < CRACKS_FROM)
			return;
		ItemStack held = carbonBlack.getStackInSlot(0);
		if (!held.isEmpty() && held.getCount() >= held.getMaxStackSize())
			return;
		int amount = Math.min(CRACK_RATE, Math.min(gas.getFluidAmount(), hydrogen.getSpace() / HYDROGEN_PER_GAS));
		if (amount <= 0)
			return;
		gas.drain(amount, FluidAction.EXECUTE);
		hydrogen.fill(Chemical.HYDROGEN.stack(amount * HYDROGEN_PER_GAS), FluidAction.EXECUTE);
		bricks -= amount * CRACK_COOLING;
		cracked = amount;
		crackedOwed += amount;
		if (crackedOwed >= GAS_PER_CARBON_BLACK) {
			crackedOwed -= GAS_PER_CARBON_BLACK;
			carbonBlack.insertItem(0, ModItems.CARBON_BLACK.asStack(), false);
		}
	}

	// ------------------------------------------------------------------------------------------------ redstone

	/** A redstone signal into any block of its plinth. */
	private boolean signalled() {
		List<BlockPos> parts = HotBlastStove.parts(origin(), facing());
		for (int part = 0; part < 4; part++)
			if (level.hasNeighborSignal(parts.get(part)))
				return true;
		return false;
	}

	/** Something by its plinth changed: it looks for a signal at once rather than in the next half second. */
	public void rescanSoon() {
		scanIn = 0;
	}

	/**
	 * A signal coming shuts its burner and its air: the flame goes out, to light again off its bricks once the signal
	 * goes, if they are still hot enough.
	 */
	private void updateShut() {
		boolean now = signalled();
		if (now == shut)
			return;
		shut = now;
		syncQueued = true;
		setChanged();
		if (shut && lit) {
			goOut(true);
			level.playSound(null, worldPosition, SoundEvents.IRON_TRAPDOOR_CLOSE, SoundSource.BLOCKS, 0.7f, 0.6f);
		} else if (!shut)
			level.playSound(null, worldPosition, SoundEvents.IRON_TRAPDOOR_OPEN, SoundSource.BLOCKS, 0.7f, 0.6f);
	}

	// ------------------------------------------------------------------------------------------------ lighting

	/** Lights it, if it can be; otherwise says why not. */
	@Nullable
	public Component light() {
		if (level == null || level.isClientSide)
			return null;
		if (Moon.isAirless(level))
			return Component.translatable("esoterra_core.blast_furnace.no_air");
		if (shut)
			return Component.translatable("esoterra_core.hot_blast_stove.shut");
		if (Gas.of(gas.getFluid()) == null)
			return Component.translatable("esoterra_core.hot_blast_stove.no_gas");
		setLit(true);
		level.playSound(null, worldPosition, SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 0.8f, 0.9f);
		return null;
	}

	/** A shovel puts it out, and it stays out until lit again, however hot its bricks, a signal going off or not. */
	public void douse() {
		if (!lit) {
			starved = false;
			return;
		}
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

	/**
	 * Broken, the gas, hot blast and hydrogen it held go off into the air, as gas let out of a pipe does, and its carbon
	 * black falls out.
	 */
	@Override
	public void destroy() {
		super.destroy();
		if (!isCore() || !(level instanceof ServerLevel server))
			return;
		List<FluidStack> held = new ArrayList<>();
		for (FluidTank tank : new FluidTank[] { gas, hotBlast, hydrogen })
			if (!tank.isEmpty())
				held.add(tank.getFluid().copy());
		if (!held.isEmpty())
			Gases.escape(server, Vec3.atCenterOf(worldPosition), held);
		ItemStack black = carbonBlack.getStackInSlot(0);
		if (!black.isEmpty()) {
			carbonBlack.setStackInSlot(0, ItemStack.EMPTY);
			Containers.dropItemStack(level, worldPosition.getX() + 0.5, worldPosition.getY() + 0.5,
				worldPosition.getZ() + 0.5, black);
		}
	}

	/** An empty hand takes out the carbon black it has cracked; empty if there is none. */
	public ItemStack takeCarbonBlack() {
		return carbonBlack.extractItem(0, 64, false);
	}

	/** Drawn over the whole stove, for its smoke and flame. */
	@Override
	protected AABB createRenderBoundingBox() {
		BlockPos origin = origin();
		return new AABB(origin.offset(-1, 0, -1), origin.offset(3, HotBlastStove.HEIGHT + 1, 3));
	}

	// ------------------------------------------------------------------------------------------------ capabilities

	/**
	 * Its plinth's sides take air and gas piped in and give up its hot blast; its underside gives up the hydrogen it
	 * cracks (0.142.0), never through the sides, so a hot blast pipe never fills with it; and the carbon black it cracks
	 * comes out of any face of its plinth. The rest of it offers nothing.
	 */
	@Nonnull
	@Override
	public <T> LazyOptional<T> getCapability(@Nonnull Capability<T> cap, @Nullable Direction side) {
		if ((cap == ForgeCapabilities.FLUID_HANDLER || cap == ForgeCapabilities.ITEM_HANDLER)
			&& getBlockState().getBlock() instanceof HotBlastStoveBlock
			&& HotBlastStove.base(HotBlastStoveBlock.part(getBlockState()))) {
			HotBlastStoveBlockEntity core = core();
			if (core != null && !core.isRemoved()) {
				if (cap == ForgeCapabilities.ITEM_HANDLER)
					return core.carbonOut.cast();
				if (side == Direction.DOWN)
					return core.underneath.cast();
				if (side == null || side.getAxis().isHorizontal())
					return core.plinth.cast();
			}
		}
		return super.getCapability(cap, side);
	}

	@Override
	public void invalidate() {
		super.invalidate();
		plinth.invalidate();
		underneath.invalidate();
		carbonOut.invalidate();
	}

	/** Its plinth's underside: the hydrogen it cracks comes out, and nothing goes in. */
	private class Underneath implements IFluidHandler {
		@Override
		public int getTanks() {
			return 1;
		}

		@Nonnull
		@Override
		public FluidStack getFluidInTank(int tank) {
			return hydrogen.getFluid();
		}

		@Override
		public int getTankCapacity(int tank) {
			return hydrogen.getCapacity();
		}

		@Override
		public boolean isFluidValid(int tank, @Nonnull FluidStack stack) {
			return false;
		}

		@Override
		public int fill(FluidStack resource, FluidAction action) {
			return 0;
		}

		@Nonnull
		@Override
		public FluidStack drain(FluidStack resource, FluidAction action) {
			return hydrogen.drain(resource, action);
		}

		@Nonnull
		@Override
		public FluidStack drain(int maxDrain, FluidAction action) {
			return hydrogen.drain(maxDrain, action);
		}
	}

	/** Its plinth as hoppers, chutes and funnels see it: carbon black comes out, nothing goes in. */
	private class CarbonBlackOut implements IItemHandler {
		@Override
		public int getSlots() {
			return 1;
		}

		@Nonnull
		@Override
		public ItemStack getStackInSlot(int slot) {
			return carbonBlack.getStackInSlot(0);
		}

		@Nonnull
		@Override
		public ItemStack insertItem(int slot, @Nonnull ItemStack stack, boolean simulate) {
			return stack;
		}

		@Nonnull
		@Override
		public ItemStack extractItem(int slot, int amount, boolean simulate) {
			return carbonBlack.extractItem(0, amount, simulate);
		}

		@Override
		public int getSlotLimit(int slot) {
			return 64;
		}

		@Override
		public boolean isItemValid(int slot, @Nonnull ItemStack stack) {
			return false;
		}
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
		tag.put("Hydrogen", hydrogen.writeToNBT(new CompoundTag()));
		tag.put("CarbonBlack", carbonBlack.serializeNBT());
		tag.putFloat("Bricks", bricks);
		tag.putBoolean("Lit", lit);
		tag.putBoolean("Shut", shut);
		if (!clientPacket) {
			tag.putBoolean("Starved", starved);
			tag.putFloat("AirOwed", airOwed);
			tag.putInt("CrackedOwed", crackedOwed);
		} else {
			tag.putInt("Burnt", burnt);
			tag.putInt("Blown", blown);
			tag.putInt("Cracked", cracked);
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
		hydrogen.readFromNBT(tag.getCompound("Hydrogen"));
		carbonBlack.deserializeNBT(tag.getCompound("CarbonBlack"));
		bricks = tag.getFloat("Bricks");
		lit = tag.getBoolean("Lit");
		shut = tag.getBoolean("Shut");
		if (!clientPacket) {
			starved = tag.getBoolean("Starved");
			airOwed = tag.getFloat("AirOwed");
			crackedOwed = tag.getInt("CrackedOwed");
		} else {
			burnt = tag.getInt("Burnt");
			blown = tag.getInt("Blown");
			cracked = tag.getInt("Cracked");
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
		if (core.shut)
			core.describeShut(tooltip, fuel);
		else {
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
				tooltip.add(line(Component.translatable("esoterra_core.goggles.hot_blast_stove.too_cool",
					Math.round(BLOWS_FROM)).withStyle(ChatFormatting.DARK_GRAY)));
		}
		tooltip.add(line(Component.translatable("esoterra_core.goggles.hot_blast_stove.holds", core.air.getFluidAmount(),
			core.gas.getFluidAmount(), core.hotBlast.getFluidAmount()).withStyle(ChatFormatting.GRAY)));
		if (core.shut || !core.hydrogen.isEmpty() || !core.carbonBlack.getStackInSlot(0).isEmpty())
			tooltip.add(line(Component.translatable("esoterra_core.goggles.hot_blast_stove.cracked",
				core.hydrogen.getFluidAmount(), core.carbonBlack.getStackInSlot(0).getCount())
				.withStyle(ChatFormatting.GRAY)));
		return true;
	}

	/** Shut by redstone: what it is cracking, or why it cracks nothing. */
	private void describeShut(List<Component> tooltip, @Nullable Gas fuel) {
		tooltip.add(line(Component.translatable("esoterra_core.goggles.hot_blast_stove.shut")
			.withStyle(ChatFormatting.GRAY)));
		ItemStack black = carbonBlack.getStackInSlot(0);
		String why;
		if (cracked > 0) {
			tooltip.add(line(Component.translatable("esoterra_core.goggles.hot_blast_stove.cracking",
				gas.getFluid().getDisplayName(), cracked).withStyle(ChatFormatting.GOLD)));
			return;
		} else if (fuel == null || !fuel.cracks)
			why = "esoterra_core.goggles.hot_blast_stove.cracks_only";
		else if (bricks < CRACKS_FROM) {
			tooltip.add(line(Component.translatable("esoterra_core.goggles.hot_blast_stove.cracks_from",
				Math.round(CRACKS_FROM)).withStyle(ChatFormatting.DARK_GRAY)));
			return;
		} else if (!black.isEmpty() && black.getCount() >= black.getMaxStackSize())
			why = "esoterra_core.goggles.hot_blast_stove.carbon_black_full";
		else
			why = "esoterra_core.goggles.hot_blast_stove.hydrogen_full";
		tooltip.add(line(Component.translatable(why).withStyle(ChatFormatting.DARK_GRAY)));
	}

	private static Component line(Component text) {
		return Component.literal("    ").append(text);
	}

	/** For JEI and Ponder: the gases that burn in it. */
	public static List<Fluid> gases() {
		return Arrays.stream(Gas.values()).map(g -> g.chemical.fluid()).toList();
	}
}
