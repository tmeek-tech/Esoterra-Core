package com.mcremix.arcfurnace;

import java.util.List;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

import org.patryk3211.powergrid.electricity.base.ElectricBlockEntity;
import org.patryk3211.powergrid.electricity.base.IElectricEntity;
import org.patryk3211.powergrid.electricity.base.ThermalBehaviour;
import org.patryk3211.powergrid.electricity.sim.SwitchedWire;
import org.patryk3211.powergrid.electricity.sim.node.OwnedFloatingNode;

import com.mcremix.client.ArcFurnaceEffects;
import com.mcremix.cooling.CoolantTanks;
import com.mcremix.cooling.Coolants;
import com.mcremix.electrolysis.CarbonElectrodeItem;
import com.mcremix.fluids.Chemical;
import com.mcremix.mixin.ThermalBehaviourAccessor;
import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.templates.FluidTank;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;

/**
 * An Arc Furnace (0.49.0, a multiblock; one block from 0.19.0) strikes an arc from its three Carbon Electrodes down
 * through what lies in its vessel and melts it ({@link ArcFurnaceRecipe}): titanium sponge into ingots. Molten titanium
 * dissolves any other crucible, so the vessel's hearth is water-cooled copper and the titanium freezes against it.
 * <p>
 * As a circuit the arc is a heavy load across the transformer's two terminals, a quarter of an ohm, with no + or -, so
 * 20 volts across it drive 80 amps, 1.6 kW; the transformer shares it among the three electrodes. It only closes its
 * circuit while all three electrodes are in and there is something to melt with room for what it makes, and not while
 * it pours. Under {@link #MELTS_FROM} watts the arc is too weak to melt titanium and only warms the vessel. All its
 * power heats the vessel, which sheds only {@link #RATED_POWER} watts on its own and overheats, as any Power Grid
 * device does, unless its water jacket takes the rest: water, cold water or coolant piped into any side of it cools it
 * as one Water Cooler would (about 2.5 kW on water) and comes back out warm for pipes to draw off.
 * <p>
 * Each melt takes a set energy, so the more power, the faster it melts. The electrodes burn away by the energy through
 * them, all three alike, each lasting {@link #ELECTRODE_LIFE} joules, so it burns as much carbon an ingot as the
 * two-electrode furnace did; it stops when one is gone until a new one goes in, by hand, funnel or arm.
 * <p>
 * Once it has made a full load, or has nothing left to melt, it pours: it lifts its electrodes, tips forward on its
 * rockers and pours what it made out of its spout onto a depot, belt or into an inventory standing in front of it, under
 * the spout ({@link ArcFurnaceLayout#POUR_TARGET}). With nothing there it keeps them. Funnels and hoppers can take them
 * from any of its blocks too.
 * <p>
 * Argon (stage 4) piped into its sides waits in a tank of {@link #ARGON_CAPACITY} mB, a shield gas over the melt: each
 * one melted with {@link #ARGON_PER_MELT} mB of argon there gives half again what it makes, the half carried to the
 * next, so two sponges give three ingots. Without argon it melts as before.
 */
public class ArcFurnaceBlockEntity extends ElectricBlockEntity implements IHaveGoggleInformation {
	/** Ohms of the arc with the clamps the electrodes sit in. */
	public static final float ARC_RESISTANCE = 0.25f;
	/** Watts under which the arc only warms the vessel: too weak to melt titanium. */
	public static final float MELTS_FROM = 400;
	/** Watts the vessel sheds on its own, with nothing cooling it. */
	public static final float RATED_POWER = 150;
	static final float THERMAL_MASS = 60;
	public static final int ELECTRODES = 3;
	/**
	 * Joules each electrode passes before it has burnt away: fifteen sponges' worth. Three of them burn as much carbon
	 * a melt as the old furnace's two of 160 kJ.
	 */
	public static final float ELECTRODE_LIFE = 240_000;
	/** How many it holds still to melt, and how many it has made before it must pour them. */
	public static final int HOLDS = 16;
	public static final int ARGON_CAPACITY = 1000;
	/** mB of argon a melt takes to give half again. */
	public static final int ARGON_PER_MELT = 25;
	/** Less current than this counts as none. */
	static final double MIN_CURRENT = 0.05;

	/**
	 * A pour, in ticks: the electrodes rise, the vessel tips, it pours (what it made lands at {@link #POUR_LANDS}), tips
	 * back and the electrodes go down again.
	 */
	public static final int POUR_LIFT = 15, POUR_TIP = 15, POUR_FLOW = 30, POUR_TIP_BACK = 15, POUR_LOWER = 15;
	public static final int POUR_TIME = POUR_LIFT + POUR_TIP + POUR_FLOW + POUR_TIP_BACK + POUR_LOWER;
	public static final int POUR_LANDS = POUR_LIFT + POUR_TIP + 8;

	/** How far the electrodes are raised, in pixels, {@code t} ticks into a pour; none while it isn't pouring. */
	public static float lift(float t) {
		if (t < 0 || t >= POUR_TIME)
			return 0;
		if (t < POUR_LIFT)
			return ArcFurnaceLayout.ELECTRODE_LIFT * ease(t / POUR_LIFT);
		float lowering = POUR_TIME - POUR_LOWER;
		return t < lowering ? ArcFurnaceLayout.ELECTRODE_LIFT
			: ArcFurnaceLayout.ELECTRODE_LIFT * (1 - ease((t - lowering) / POUR_LOWER));
	}

	/** How far the vessel is tipped forward, in degrees, {@code t} ticks into a pour. */
	public static float tilt(float t) {
		float tipping = POUR_LIFT, tipped = tipping + POUR_TIP, back = tipped + POUR_FLOW, down = back + POUR_TIP_BACK;
		if (t < tipping || t >= down)
			return 0;
		if (t < tipped)
			return ArcFurnaceLayout.TILT * ease((t - tipping) / POUR_TIP);
		return t < back ? ArcFurnaceLayout.TILT : ArcFurnaceLayout.TILT * (1 - ease((t - back) / POUR_TIP_BACK));
	}

	/** Whether what it made is running out of the spout {@code t} ticks into a pour. */
	public static boolean flowing(float t) {
		return t >= POUR_LIFT + POUR_TIP && t < POUR_LIFT + POUR_TIP + POUR_FLOW;
	}

	private static float ease(float k) {
		k = Math.max(0, Math.min(1, k));
		return k * k * (3 - 2 * k);
	}

	public enum Status {
		WORKING, NO_ELECTRODES, NOTHING_TO_MELT, FULL, NO_CURRENT, TOO_WEAK, POURING
	}

	// set while the circuit is built, during construction, so it has no initial value here
	private SwitchedWire arc;

	private final ItemStack[] electrodes = { ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY };
	/** What is still to melt, and what it has made. */
	private ItemStack charge = ItemStack.EMPTY;
	private ItemStack made = ItemStack.EMPTY;
	/** How far through melting the next one it is, as a client is told. */
	private float shownProgress;
	private final LazyOptional<IItemHandler> slots = LazyOptional.of(Slots::new);
	/** Argon piped into its sides, a shield gas over the melt. */
	private final FluidTank argon = new FluidTank(ARGON_CAPACITY,
		stack -> stack.getFluid().isSame(Chemical.ARGON.fluid())) {
		@Override
		protected void onContentsChanged() {
			setChanged();
			fluidsChanged = true;
		}
	};
	/** The water jacket: what cools it piped in, and what it gives back warm. */
	private final CoolantTanks jacket = new CoolantTanks(ArcFurnaceBlockEntity::cools, () -> {
		setChanged();
		fluidsChanged = true;
	});
	/** What the jacket cools with already warmed this far towards the next whole millibucket. */
	private float warmed;
	private float ambient = Float.NaN;
	/** Whether its argon or jacket changed since it last told clients, so goggles show them while idle. */
	private boolean fluidsChanged;
	private final LazyOptional<IFluidHandler> fluids = LazyOptional.of(Fluids::new);
	/** Halves of what it makes owed by melts under argon, carried to the next. */
	private int halves;
	@Nullable
	private ArcFurnaceRecipe recipe;
	/** Joules put into what is melting now. */
	private double energy;
	private float amps, volts, watts;
	private Status status = Status.NO_ELECTRODES;
	private int syncIn;
	/** Ticks into a pour, or -1 while it isn't pouring. Clients count along from what the server tells them. */
	private int pour = -1;
	/** What a client is showing pouring out of the spout. */
	private ItemStack pouring = ItemStack.EMPTY;

	public ArcFurnaceBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	/** What the water jacket cools with: water, cold water or coolant. */
	public static boolean cools(FluidStack stack) {
		return Coolants.cooling(stack) != null && !stack.getFluid().isSame(Chemical.ARGON.fluid());
	}

	@Override
	public void buildCircuit(IElectricEntity.CircuitBuilder builder) {
		builder.setTerminalCount(2);
		arc = builder.connectSwitch(ARC_RESISTANCE, builder.terminalNode(0), builder.terminalNode(1), false);
	}

	@Nullable
	@Override
	public ThermalBehaviour specifyThermalBehaviour() {
		return ThermalBehaviour.forMaxPower(this, THERMAL_MASS, RATED_POWER);
	}

	// ------------------------------------------------------------------------------------------------ what it holds

	public ItemStack electrode(int i) {
		return electrodes[i];
	}

	public boolean hasElectrodes() {
		for (ItemStack electrode : electrodes)
			if (electrode.isEmpty())
				return false;
		return true;
	}

	public ItemStack charge() {
		return charge;
	}

	public ItemStack made() {
		return made;
	}

	public float amps() {
		return amps;
	}

	public float volts() {
		return volts;
	}

	public float watts() {
		return watts;
	}

	public Status status() {
		return status;
	}

	public FluidStack argon() {
		return argon.getFluid();
	}

	public CoolantTanks jacket() {
		return jacket;
	}

	/** Ticks into a pour, or -1 while it isn't pouring. */
	public int pour() {
		return pour;
	}

	/** What is pouring out of the spout, for a client to draw. */
	public ItemStack pouring() {
		return pouring;
	}

	@Nullable
	public ThermalBehaviour thermal() {
		return thermalBehaviour;
	}

	/** How far through melting the next one it is, from 0 to 1. */
	public float progress() {
		if (level != null && level.isClientSide)
			return shownProgress;
		return recipe == null ? 0 : (float) Math.min(1, energy / recipe.energy());
	}

	public Direction facing() {
		return ArcFurnaceBlock.facing(getBlockState());
	}

	/** The furnace's square's lowest north-west corner. */
	public BlockPos origin() {
		return ArcFurnaceBlock.origin(worldPosition, getBlockState());
	}

	/** Where something a local offset from the furnace's lowest north-west corner (as drawn facing north) is. */
	public BlockPos at(BlockPos local) {
		return origin().offset(ArcFurnaceLayout.turn(local, facing()));
	}

	/** Where a point {@code (x, y, z)} pixels across the furnace, as drawn facing north, is in the world. */
	public Vec3 world(double x, double y, double z) {
		return Vec3.atLowerCornerOf(origin()).add(ArcFurnaceLayout.turn(x, y, z, facing()));
	}

	/** The block in front of the furnace, under its spout, that it pours into. */
	public BlockPos pourTarget() {
		return at(ArcFurnaceLayout.POUR_TARGET);
	}

	// ------------------------------------------------------------------------------------------------ working

	@Override
	public void electricalTick() {
		if (level == null || level.isClientSide)
			return;
		Status was = status;
		boolean electrodes = hasElectrodes();
		ArcFurnaceRecipe found = ArcFurnaceRecipe.find(level, charge).orElse(null);
		// what it melts changed; not when it has only just loaded, which keeps how far it had got
		if (recipe != null && (found == null || !found.getId().equals(recipe.getId())))
			energy = 0;
		recipe = found;
		// room for a plain melt is enough: one whose half more wouldn't fit melts without argon
		boolean room = recipe != null && fits(recipe.result());
		boolean pouring = pour >= 0;
		boolean wanted = electrodes && room && !pouring;
		arc.setState(wanted);
		applyPower(arc);
		double current = wanted ? Math.abs(arc.current()) : 0;
		if (!Double.isFinite(current) || current < MIN_CURRENT)
			current = 0;
		double power = current == 0 ? 0 : Math.max(0, arc.power());
		amps = (float) current;
		watts = (float) power;
		OwnedFloatingNode a = electricBehaviour.getTerminal(0), b = electricBehaviour.getTerminal(1);
		volts = a == null || b == null ? 0 : (float) Math.abs(a.getVoltage() - b.getVoltage());
		status = pouring ? Status.POURING
			: !electrodes ? Status.NO_ELECTRODES
			: recipe == null ? Status.NOTHING_TO_MELT
			: !room ? Status.FULL
			: current == 0 ? Status.NO_CURRENT
			: power < MELTS_FROM ? Status.TOO_WEAK
			: Status.WORKING;
		if (current > 0)
			burn(power / 20);
		if (status == Status.WORKING) {
			energy += power / 20;
			if (energy >= recipe.energy()) {
				energy -= recipe.energy();
				melted();
			}
		}
		showState();
		if (status != was || (status == Status.WORKING || volts != 0 || fluidsChanged) && --syncIn <= 0) {
			syncIn = 10;
			fluidsChanged = false;
			sendData();
		}
	}

	@Override
	public void tick() {
		super.tick();
		if (level == null)
			return;
		if (level.isClientSide) {
			if (pour >= 0 && pour < POUR_TIME)
				pour++;
			DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ArcFurnaceEffects.tick(this));
			return;
		}
		coolJacket();
		if (pour >= 0) {
			pour++;
			if (pour == POUR_LIFT)
				level.playSound(null, worldPosition, SoundEvents.PISTON_EXTEND, SoundSource.BLOCKS, 0.5f, 0.6f);
			if (pour == POUR_LANDS)
				pourOut();
			if (pour >= POUR_TIME) {
				pour = -1;
				pouring = ItemStack.EMPTY;
				sendData();
			}
		} else if (shouldPour()) {
			pour = 0;
			pouring = made.copy();
			level.playSound(null, worldPosition, SoundEvents.PISTON_CONTRACT, SoundSource.BLOCKS, 0.5f, 0.6f);
			sendData();
		}
	}

	/**
	 * Whether to pour now: it has made something, has nothing left to melt or no room for the next, and something
	 * under its spout takes at least some of it.
	 */
	private boolean shouldPour() {
		if (made.isEmpty())
			return false;
		if (!charge.isEmpty() && (recipe == null || fits(recipe.result())))
			return false;
		IItemHandler target = target();
		return target != null && ItemHandlerHelper.insertItem(target, made.copy(), true).getCount() < made.getCount();
	}

	/** What stands under its spout to take what it pours, if anything does. */
	@Nullable
	private IItemHandler target() {
		BlockEntity be = level.getBlockEntity(pourTarget());
		if (be == null)
			return null;
		return be.getCapability(ForgeCapabilities.ITEM_HANDLER, Direction.UP).resolve().orElse(null);
	}

	/** What it made lands on what stands under the spout; what doesn't fit stays. */
	private void pourOut() {
		IItemHandler target = target();
		if (target == null || made.isEmpty())
			return;
		ItemStack rest = ItemHandlerHelper.insertItem(target, made.copy(), false);
		if (rest.getCount() == made.getCount())
			return;
		made = rest.isEmpty() ? ItemStack.EMPTY : rest;
		Vec3 at = Vec3.atCenterOf(pourTarget()).add(0, 0.5, 0);
		level.playSound(null, at.x, at.y, at.z, SoundEvents.LAVA_EXTINGUISH, SoundSource.BLOCKS, 0.6f, 1.2f);
		if (level instanceof ServerLevel server)
			server.sendParticles(net.minecraft.core.particles.ParticleTypes.LARGE_SMOKE, at.x, at.y, at.z, 6, 0.2,
				0.1, 0.2, 0.01);
		changed();
	}

	/** The jacket takes this tick's heat out of the vessel into what it cools with, as a Water Cooler does. */
	private void coolJacket() {
		ThermalBehaviour thermal = thermalBehaviour;
		if (thermal == null)
			return;
		Coolants.Cooling with = Coolants.cooling(jacket.feed.getFluid());
		if (with == null)
			return;
		if (Float.isNaN(ambient))
			ambient = ThermalBehaviour.getAmbientTemperature(level, worldPosition);
		float over = thermal.getTemperature() - ambient;
		if (thermal.getTemperature() <= ThermalBehaviour.ABSOLUTE_ZERO || over <= 0)
			return;
		FluidStack spent = with.spent().stack(1);
		float room = jacket.workable(spent) - warmed;
		if (room <= 0)
			return;
		double mass = ((ThermalBehaviourAccessor) thermal).esoterra_core$getThermalMass();
		// joules this tick: never more than would bring it down to the air's temperature, nor than its feed can take
		double joules = Math.min(Math.min(with.conductance() * over / 20.0, over * mass), room * with.joules());
		thermal.applyTickPower(-joules * 20);
		warmed += (float) (joules / with.joules());
		int whole = (int) warmed;
		if (whole > 0) {
			jacket.turn(whole, spent);
			warmed -= whole;
		}
	}

	/** What one melt makes, with the half more argon may owe it. */
	private ItemStack withArgon(ItemStack result) {
		int more = (halves + Math.max(1, result.getCount())) / 2;
		if (argon.getFluidAmount() < ARGON_PER_MELT || more == 0)
			return result;
		return result.copyWithCount(result.getCount() + more);
	}

	/** One has melted down: it freezes against the cold copper into what it makes, half again under argon. */
	private void melted() {
		ItemStack result = recipe.result();
		if (argon.getFluidAmount() >= ARGON_PER_MELT && fits(withArgon(result))) {
			argon.drain(ARGON_PER_MELT, IFluidHandler.FluidAction.EXECUTE);
			halves += Math.max(1, result.getCount());
			if (halves >= 2) {
				result = result.copyWithCount(result.getCount() + halves / 2);
				halves %= 2;
			}
		}
		charge.shrink(1);
		if (charge.isEmpty())
			charge = ItemStack.EMPTY;
		if (made.isEmpty())
			made = result;
		else
			made.grow(result.getCount());
		level.playSound(null, worldPosition, SoundEvents.LAVA_EXTINGUISH, SoundSource.BLOCKS, 0.4f, 1.4f);
		changed();
	}

	private boolean fits(ItemStack result) {
		if (made.isEmpty())
			return result.getCount() <= HOLDS;
		return ItemHandlerHelper.canItemStacksStack(made, result) && made.getCount() + result.getCount() <= HOLDS;
	}

	/** The electrodes burn away by the energy through them, all three alike. */
	private void burn(double joules) {
		boolean gone = false;
		for (int i = 0; i < ELECTRODES; i++) {
			ItemStack was = electrodes[i];
			electrodes[i] = wear(was, joules / ELECTRODE_LIFE);
			gone |= electrodes[i] != was;
		}
		if (gone)
			changed();
		else
			setChanged();
	}

	/** The electrode a little more worn, or nothing once it has burnt away. */
	private ItemStack wear(ItemStack electrode, double by) {
		if (electrode.isEmpty())
			return electrode;
		float worn = CarbonElectrodeItem.wear(electrode) + (float) by;
		if (worn < 1) {
			CarbonElectrodeItem.setWear(electrode, worn);
			return electrode;
		}
		if (level instanceof ServerLevel server) {
			Vec3 at = Vec3.atCenterOf(at(new BlockPos(1, 2, 1)));
			server.playSound(null, at.x, at.y, at.z, SoundEvents.BASALT_BREAK, SoundSource.BLOCKS, 0.8f, 0.7f);
			server.sendParticles(net.minecraft.core.particles.ParticleTypes.LARGE_SMOKE, at.x, at.y + 1, at.z, 6, 0.3,
				0.2, 0.3, 0.01);
		}
		return ItemStack.EMPTY;
	}

	// ------------------------------------------------------------------------------------------------ hands

	InteractionResult putIn(Player player, ItemStack held) {
		// one electrode a click, as much to melt as the vessel takes
		ItemStack offered = ArcFurnaceBlock.isElectrode(held) ? held.copyWithCount(1) : held.copy();
		Slots slots = new Slots();
		if (slots.insertItem(-1, offered, true).getCount() == offered.getCount())
			return InteractionResult.PASS;
		if (level.isClientSide)
			return InteractionResult.SUCCESS;
		ItemStack rest = slots.insertItem(-1, offered, false);
		if (!player.getAbilities().instabuild)
			held.shrink(offered.getCount() - rest.getCount());
		level.playSound(null, worldPosition, SoundEvents.DEEPSLATE_PLACE, SoundSource.BLOCKS, 0.8f, 1.2f);
		return InteractionResult.SUCCESS;
	}

	InteractionResult takeOut(Player player) {
		int slot = !made.isEmpty() ? 4 : !charge.isEmpty() ? 3 : -1;
		for (int i = ELECTRODES - 1; slot < 0 && i >= 0; i--)
			if (!electrodes[i].isEmpty())
				slot = i;
		if (slot < 0)
			return InteractionResult.PASS;
		if (level.isClientSide)
			return InteractionResult.SUCCESS;
		ItemStack out;
		if (slot == 4) {
			out = made;
			made = ItemStack.EMPTY;
		} else if (slot == 3) {
			out = charge;
			charge = ItemStack.EMPTY;
		} else {
			out = electrodes[slot];
			electrodes[slot] = ItemStack.EMPTY;
		}
		player.getInventory().placeItemBackInInventory(out);
		level.playSound(null, worldPosition, SoundEvents.DEEPSLATE_BREAK, SoundSource.BLOCKS, 0.8f, 1.2f);
		changed();
		return InteractionResult.SUCCESS;
	}

	// ------------------------------------------------------------------------------------------------ state

	/** Lights the transformer's lamp and the vessel's blocks while the arc burns. */
	private void showState() {
		boolean lit = status == Status.WORKING;
		setLit(worldPosition, lit);
		setLit(at(new BlockPos(1, 1, 1)), lit);
	}

	private void setLit(BlockPos pos, boolean lit) {
		BlockState state = level.getBlockState(pos);
		if (ArcFurnaceParts.isFurnace(state) && state.getValue(ArcFurnaceBlock.LIT) != lit)
			level.setBlock(pos, state.setValue(ArcFurnaceBlock.LIT, lit), Block.UPDATE_CLIENTS);
	}

	/** Shows what it holds now, and saves and sends it. */
	private void changed() {
		if (level != null && !level.isClientSide)
			showState();
		setChanged();
		sendData();
	}

	@Override
	public void destroy() {
		super.destroy();
		Vec3 at = Vec3.atCenterOf(at(new BlockPos(1, 1, 1)));
		for (ItemStack stack : new ItemStack[] { electrodes[0], electrodes[1], electrodes[2], charge, made })
			Containers.dropItemStack(level, at.x, at.y, at.z, stack);
	}

	/** Drawn over the whole furnace, the electrodes rising well above it as it pours. */
	@Override
	protected AABB createRenderBoundingBox() {
		BlockPos origin = origin();
		return new AABB(origin.offset(-1, 0, -1), origin.offset(4, 8, 4));
	}

	// ------------------------------------------------------------------------------------------------ capabilities

	/** What any block of the furnace offers: its slots from any side, its argon and jacket from the sides. */
	public <T> LazyOptional<T> furnaceCapability(Capability<T> cap, @Nullable Direction side) {
		if (cap == ForgeCapabilities.ITEM_HANDLER)
			return slots.cast();
		if (cap == ForgeCapabilities.FLUID_HANDLER && (side == null || side.getAxis().isHorizontal()))
			return fluids.cast();
		return LazyOptional.empty();
	}

	@Nonnull
	@Override
	public <T> LazyOptional<T> getCapability(@Nonnull Capability<T> cap, @Nullable Direction side) {
		LazyOptional<T> found = furnaceCapability(cap, side);
		return found.isPresent() ? found : super.getCapability(cap, side);
	}

	/** Its argon tank and water jacket as one handler, as a bucket or a pipe on any side reaches them. */
	public IFluidHandler fluids() {
		return new Fluids();
	}

	@Override
	public void invalidate() {
		super.invalidate();
		slots.invalidate();
		fluids.invalidate();
	}

	/**
	 * Its sides take argon into its argon tank and water, cold water or coolant into its jacket, and give back only what
	 * the jacket has warmed.
	 */
	private class Fluids implements IFluidHandler {
		@Override
		public int getTanks() {
			return 3;
		}

		@Nonnull
		@Override
		public FluidStack getFluidInTank(int tank) {
			return tank == 0 ? argon.getFluid() : jacket.getFluidInTank(tank - 1);
		}

		@Override
		public int getTankCapacity(int tank) {
			return tank == 0 ? ARGON_CAPACITY : jacket.getTankCapacity(tank - 1);
		}

		@Override
		public boolean isFluidValid(int tank, @Nonnull FluidStack stack) {
			return tank == 0 ? argon.isFluidValid(stack) : jacket.isFluidValid(tank - 1, stack);
		}

		@Override
		public int fill(FluidStack resource, FluidAction action) {
			if (argon.isFluidValid(resource))
				return argon.fill(resource, action);
			return jacket.fill(resource, action);
		}

		@Nonnull
		@Override
		public FluidStack drain(FluidStack resource, FluidAction action) {
			return jacket.drain(resource, action);
		}

		@Nonnull
		@Override
		public FluidStack drain(int maxDrain, FluidAction action) {
			return jacket.drain(maxDrain, action);
		}
	}

	/**
	 * Funnels, chutes and arms put Carbon Electrodes into an empty clamp, west first, and what it melts into the
	 * vessel; hoppers, funnels and arms take out only what it has made. The slots: the three clamps, the vessel, what it
	 * has made. Inserting at slot -1 puts a stack wherever it goes.
	 */
	private class Slots implements IItemHandler {
		@Override
		public int getSlots() {
			return ELECTRODES + 2;
		}

		@Nonnull
		@Override
		public ItemStack getStackInSlot(int slot) {
			if (slot >= 0 && slot < ELECTRODES)
				return electrodes[slot];
			return slot == ELECTRODES ? charge : slot == ELECTRODES + 1 ? made : ItemStack.EMPTY;
		}

		@Nonnull
		@Override
		public ItemStack insertItem(int slot, @Nonnull ItemStack stack, boolean simulate) {
			if (stack.isEmpty())
				return stack;
			if (slot < 0) {
				ItemStack rest = stack;
				for (int s = 0; s <= ELECTRODES && !rest.isEmpty(); s++)
					rest = insertItem(s, rest, simulate);
				return rest;
			}
			if (!isItemValid(slot, stack))
				return stack;
			if (slot < ELECTRODES) {
				if (!electrodes[slot].isEmpty())
					return stack;
				if (!simulate) {
					electrodes[slot] = stack.copyWithCount(1);
					changed();
				}
				return stack.copyWithCount(stack.getCount() - 1);
			}
			if (!charge.isEmpty() && !ItemHandlerHelper.canItemStacksStack(charge, stack))
				return stack;
			int room = HOLDS - charge.getCount();
			int taken = Math.min(room, stack.getCount());
			if (taken <= 0)
				return stack;
			if (!simulate) {
				if (charge.isEmpty())
					charge = stack.copyWithCount(taken);
				else
					charge.grow(taken);
				changed();
			}
			return stack.copyWithCount(stack.getCount() - taken);
		}

		@Nonnull
		@Override
		public ItemStack extractItem(int slot, int amount, boolean simulate) {
			if (slot != ELECTRODES + 1 || made.isEmpty() || amount <= 0)
				return ItemStack.EMPTY;
			ItemStack out = made.copyWithCount(Math.min(amount, made.getCount()));
			if (!simulate) {
				made.shrink(out.getCount());
				if (made.isEmpty())
					made = ItemStack.EMPTY;
				changed();
			}
			return out;
		}

		@Override
		public int getSlotLimit(int slot) {
			return slot < ELECTRODES ? 1 : HOLDS;
		}

		@Override
		public boolean isItemValid(int slot, @Nonnull ItemStack stack) {
			if (slot < ELECTRODES)
				return ArcFurnaceBlock.isElectrode(stack);
			return slot == ELECTRODES && !ArcFurnaceBlock.isElectrode(stack)
				&& ArcFurnaceRecipe.find(level, stack).isPresent();
		}
	}

	// ------------------------------------------------------------------------------------------------ saving

	@Override
	protected void write(CompoundTag tag, boolean clientPacket) {
		super.write(tag, clientPacket);
		ListTag list = new ListTag();
		for (ItemStack electrode : electrodes)
			list.add(electrode.save(new CompoundTag()));
		tag.put("Electrodes", list);
		tag.put("Charge", charge.save(new CompoundTag()));
		tag.put("Made", made.save(new CompoundTag()));
		tag.putDouble("Energy", energy);
		tag.put("Argon", argon.writeToNBT(new CompoundTag()));
		CompoundTag jacketTag = new CompoundTag();
		jacket.write(jacketTag);
		tag.put("Jacket", jacketTag);
		tag.putFloat("Warmed", warmed);
		tag.putInt("Halves", halves);
		tag.putInt("Pour", pour);
		if (!pouring.isEmpty())
			tag.put("Pouring", pouring.save(new CompoundTag()));
		if (clientPacket) {
			tag.putFloat("Amps", amps);
			tag.putFloat("Volts", volts);
			tag.putFloat("Watts", watts);
			tag.putFloat("Progress", progress());
			tag.putInt("Status", status.ordinal());
		}
	}

	@Override
	protected void read(CompoundTag tag, boolean clientPacket) {
		super.read(tag, clientPacket);
		ListTag list = tag.getList("Electrodes", Tag.TAG_COMPOUND);
		for (int i = 0; i < ELECTRODES; i++)
			electrodes[i] = i < list.size() ? ItemStack.of(list.getCompound(i)) : ItemStack.EMPTY;
		charge = ItemStack.of(tag.getCompound("Charge"));
		made = ItemStack.of(tag.getCompound("Made"));
		energy = tag.getDouble("Energy");
		argon.readFromNBT(tag.getCompound("Argon"));
		jacket.read(tag.getCompound("Jacket"));
		warmed = tag.getFloat("Warmed");
		halves = tag.getInt("Halves");
		int told = tag.contains("Pour") ? tag.getInt("Pour") : -1;
		// a client keeps counting a pour it has already started, so the server need only say when one starts and ends
		if (!clientPacket || told < 0 || pour < 0)
			pour = told;
		pouring = tag.contains("Pouring") ? ItemStack.of(tag.getCompound("Pouring")) : ItemStack.EMPTY;
		// a client is told its status; a Ponder scene sets it as it likes
		if (tag.contains("Status"))
			status = Status.values()[Math.floorMod(tag.getInt("Status"), Status.values().length)];
		if (clientPacket) {
			amps = tag.getFloat("Amps");
			volts = tag.getFloat("Volts");
			watts = tag.getFloat("Watts");
			shownProgress = tag.getFloat("Progress");
		}
	}

	// ------------------------------------------------------------------------------------------------ goggles

	@Override
	public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
		tooltip.add(line(Component.translatable("block.esoterra_core.arc_furnace")));
		MutableComponent clamps = Component.translatable("esoterra_core.goggles.arc_furnace.electrodes")
			.withStyle(ChatFormatting.GRAY);
		for (int i = 0; i < ELECTRODES; i++) {
			clamps.append(Component.literal(i == 0 ? " " : ", "));
			clamps.append(electrodes[i].isEmpty()
				? Component.translatable("esoterra_core.goggles.arc_furnace.no_electrode").withStyle(ChatFormatting.RED)
				: Component.literal(Math.round(100 * (1 - CarbonElectrodeItem.wear(electrodes[i]))) + "%")
					.withStyle(ChatFormatting.GRAY));
		}
		tooltip.add(line(clamps));
		tooltip.add(line(Component.translatable("esoterra_core.goggles.arc_furnace.reading", String.format("%.1f", volts),
			String.format("%.1f", amps), Math.round(watts)).withStyle(ChatFormatting.GRAY)));
		if (thermalBehaviour != null)
			tooltip.add(line(Component.translatable("esoterra_core.goggles.arc_furnace.temperature",
				Math.round(thermalBehaviour.getTemperature())).withStyle(ChatFormatting.GRAY)));
		if (!charge.isEmpty())
			tooltip.add(line(Component.translatable("esoterra_core.goggles.arc_furnace.melting", charge.getCount(),
				charge.getHoverName(), Math.round(100 * progress())).withStyle(ChatFormatting.GRAY)));
		if (!made.isEmpty())
			tooltip.add(line(Component.translatable("esoterra_core.goggles.arc_furnace.made", made.getCount(),
				made.getHoverName()).withStyle(ChatFormatting.GRAY)));
		if (!argon.isEmpty())
			tooltip.add(line(Component.translatable("esoterra_core.goggles.arc_furnace.argon", argon.getFluidAmount(),
				ARGON_CAPACITY).withStyle(ChatFormatting.AQUA)));
		if (jacket.feed.isEmpty() && jacket.output.isEmpty())
			tooltip.add(line(Component.translatable("esoterra_core.goggles.arc_furnace.jacket_dry")
				.withStyle(ChatFormatting.GOLD)));
		else
			jacket.addGoggleLines(tooltip);
		if (status != Status.WORKING)
			tooltip.add(line(Component.translatable("esoterra_core.goggles.arc_furnace." + status.name().toLowerCase(),
				Math.round(MELTS_FROM)).withStyle(ChatFormatting.DARK_GRAY)));
		return true;
	}

	private static Component line(Component text) {
		return Component.literal("    ").append(text);
	}
}
