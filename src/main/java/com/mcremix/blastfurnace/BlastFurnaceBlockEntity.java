package com.mcremix.blastfurnace;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

import com.mcremix.blastfurnace.BlastFurnaceSection.Kind;
import com.mcremix.blastfurnace.BlastFurnaceStack.Furnace;
import com.mcremix.blastfurnace.BlastFurnaceStack.Problem;
import com.mcremix.blastfurnace.BlastFurnaceStack.Section;
import com.mcremix.client.BlastFurnaceEffects;
import com.mcremix.crucible.MetalPour;
import com.mcremix.electrolysis.Gases;
import com.mcremix.fluids.Chemical;
import com.mcremix.fluids.MoltenMetal;
import com.mcremix.fluids.Spills;
import com.mcremix.moon.Moon;
import com.mcremix.registry.ModItems;
import com.mcremix.registry.ModTags;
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
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.TickTask;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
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
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraftforge.items.ItemStackHandler;

/**
 * A blast furnace (0.53.0, Taran's yes of 2026-11-30): every block of its sections has one of these, and the hearth's
 * core keeps everything and does the work; the others hand on to it what is asked of them.
 * <ul>
 * <li><b>Charging</b>: ore, coke and flux go in at its top, from the hand, funnels, chutes, hoppers or arms
 * ({@link BlastFurnaceRecipe}, tags {@code esoterra_core:coke} and {@code esoterra_core:blast_furnace_flux}).</li>
 * <li><b>The blast</b>: an encased fan blowing into any side of its bosh gives it air, {@link #AIR_PER_RPM} RPM to the
 * mB a tick; air and hot blast piped into the bosh's sides go into its tanks. The blast sets the pace: every mB of it
 * burns a {@link #COKE_BLAST}th of a coke and gives a mB of top gas, and each ore takes {@code COKE_BLAST} over the ores
 * a coke smelts (two on one ring, half more for each ring past it, twice as many on hot blast), up to
 * {@link #MAX_ORE_PER_TICK} of an ore a tick. Without the blast it waits, alight.</li>
 * <li><b>Lighting</b>: it burns only once lit, with coke in it, and goes out when the coke runs out or a shovel puts it
 * out.</li>
 * <li><b>The hearth</b> gathers each ore's molten pig iron, {@link #IRON_HOLDS} mB at most, and a slag for every two
 * ores, as every two take a flux; without flux it waits, and full it stops.</li>
 * <li><b>The taphole</b> stays plugged until something stands under its runner that takes molten metal, then runs at
 * {@link #TAP_RATE} mB a tick as a crucible pours ({@link MetalPour}); a redstone signal on the hearth keeps it
 * plugged.</li>
 * <li><b>The slag notch</b> lets slag out onto a depot, belt or inventory under its trough on the hearth's left
 * ({@link BlastFurnaceSection#SLAG_TARGET}); with nothing there it stays, {@link #SLAG_HOLDS} at most. Funnels and hoppers
 * on the hearth take it too.</li>
 * <li><b>Top gas</b> gathers in a tank of {@link #GAS_HOLDS} mB that pipes at the middle of the top's sides draw from,
 * through the ducts that stand out to them; what nothing draws burns off at the hopper's mouth.</li>
 * </ul>
 */
public class BlastFurnaceBlockEntity extends SmartBlockEntity implements IHaveGoggleInformation, MetalPour.Spout {
	/** Eighteen ingots of pig iron. */
	public static final int IRON_HOLDS = 18 * MoltenMetal.INGOT;
	public static final int SLAG_HOLDS = 16;
	/** mB of air or of hot blast its bosh holds piped in, and of top gas its top. */
	public static final int BLAST_HOLDS = 1000, GAS_HOLDS = 1000;
	/** mB of blast a coke burns in, and of top gas it gives. */
	public static final int COKE_BLAST = 800;
	/** RPM of an encased fan for every mB a tick of air it blows in, as a Pressurizer takes it. */
	public static final float AIR_PER_RPM = 16;
	/** The fastest it smelts: two ores a second. */
	public static final float MAX_ORE_PER_TICK = 0.1f;
	/** Ores a flux serves, and slag each ore gives. */
	public static final int FLUX_ORES = 2;
	public static final float SLAG_PER_ORE = 0.5f;
	/** mB a tick the taphole runs at, as a crucible pours. */
	public static final int TAP_RATE = 15;
	/** The burden's slots: ores, fuel and flux, a stack each. */
	public static final int ORE_SLOTS = 4, FUEL_SLOTS = 2, FLUX_SLOTS = 2;
	static final int SLOTS = ORE_SLOTS + FUEL_SLOTS + FLUX_SLOTS;
	/** Ticks between slags let out of the notch. */
	static final int SLAG_EVERY = 10;

	/** What it is doing, or why not. */
	public enum Status {
		WORKING, INCOMPLETE, UNLIT, NOTHING_TO_SMELT, NO_FLUX, NO_BLAST, HEARTH_FULL, SLAG_FULL, OUT_OF_COKE, NO_AIR
	}

	// ------------------------------------------------------------------------------------------------ what it holds

	private final ItemStackHandler burden = new ItemStackHandler(SLOTS) {
		@Override
		protected void onContentsChanged(int slot) {
			setChanged();
			syncQueued = true;
		}
	};
	private final FluidTank iron = tank(IRON_HOLDS, MoltenMetal.PIG_IRON.fluid(), true);
	private final FluidTank air = tank(BLAST_HOLDS, Chemical.AIR.fluid(), false);
	private final FluidTank hotBlast = tank(BLAST_HOLDS, Chemical.HOT_BLAST.fluid(), false);
	private final FluidTank gas = tank(GAS_HOLDS, Chemical.BLAST_FURNACE_GAS.fluid(), true);
	private int slag;

	private boolean lit;
	/** mB of blast the coke now burning still lasts. */
	private float cokeLeft;
	/** Ores the flux already charged still serves. */
	private float fluxLeft;
	/** A slag owed, short of a whole one. */
	private float slagOwed;
	/** Top gas owed, short of a whole mB. */
	private float gasOwed;
	/** The ore smelting now, the pig iron it gives and how far through it is, in ores. */
	private ItemStack smelting = ItemStack.EMPTY;
	private int smeltingIron;
	private float progress;

	private Status status = Status.INCOMPLETE;
	private Problem problem = Problem.NO_BOSH;
	private int rings;
	/** mB of blast it took last tick: fans', piped air and hot blast; and of that, hot blast. */
	private float blastRate, hotRate;
	/** Ticks the hopper's mouth burns on for, since top gas last had nowhere to go. */
	private int flaring;
	/** What is running out of the taphole, as a client is told, and the height it falls to. */
	private FluidStack tapping = FluidStack.EMPTY;
	private float streamBottom;
	private boolean plugged;
	/** Whether it went out by itself, its coke burnt, since it was last lit. */
	private boolean wentOut;
	/** The blast a client was last told it took, so a change in it is sent on. */
	private float sentRate;
	private int scanIn, slagIn, syncIn;
	/** What comparators last read from it, so those on its hearth are told only when it changes. */
	private int lastSignal;
	private boolean syncQueued;
	@Nullable
	private Furnace furnace;

	private LazyOptional<IItemHandler> charging = LazyOptional.of(Charging::new);
	private LazyOptional<IItemHandler> slagOut = LazyOptional.of(SlagOut::new);
	private LazyOptional<IFluidHandler> blastIn = LazyOptional.of(BlastIn::new);
	private LazyOptional<IFluidHandler> gasOut = LazyOptional.of(GasOut::new);

	public BlastFurnaceBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	@Override
	public void addBehaviours(List<BlockEntityBehaviour> behaviours) {}

	private FluidTank tank(int capacity, net.minecraft.world.level.material.Fluid fluid, boolean shown) {
		return new FluidTank(capacity, stack -> stack.getFluid().isSame(fluid)) {
			@Override
			protected void onContentsChanged() {
				setChanged();
				if (shown)
					syncQueued = true;
			}
		};
	}

	// ------------------------------------------------------------------------------------------------ where it is

	@Nullable
	public BlastFurnaceSectionBlock block() {
		return BlastFurnaceSectionBlock.of(getBlockState());
	}

	public boolean isCore() {
		BlastFurnaceSectionBlock block = block();
		return block != null && block.isCore(getBlockState());
	}

	/** This block's own section. */
	@Nullable
	public Section section() {
		return level == null ? null : BlastFurnaceStack.sectionAt(level, worldPosition);
	}

	/** The hearth's core of the furnace the block at {@code pos} is part of, if it is part of one. */
	@Nullable
	public static BlastFurnaceBlockEntity coreOf(Level level, BlockPos pos) {
		Section hearth = BlastFurnaceStack.hearthUnder(level, pos);
		if (hearth == null)
			return null;
		Section own = BlastFurnaceStack.sectionAt(level, pos);
		if (own != null && own.kind() != Kind.HEARTH && BlastFurnaceStack.of(level, hearth).sectionOf(pos) == null)
			return null;
		return level.getBlockEntity(hearth.part(BlastFurnaceSection.CORE)) instanceof BlastFurnaceBlockEntity core
			&& core.isCore() ? core : null;
	}

	@Nullable
	public BlastFurnaceBlockEntity core() {
		if (isCore())
			return this;
		return level == null ? null : coreOf(level, worldPosition);
	}

	/** The core's own hearth. */
	public Section hearth() {
		BlastFurnaceSectionBlock block = block();
		Direction facing = block == null ? Direction.NORTH : block.facing(getBlockState());
		BlockPos origin = block == null ? worldPosition : block.origin(worldPosition, getBlockState());
		return new Section(Kind.HEARTH, origin, facing);
	}

	public Direction facing() {
		return hearth().facing();
	}

	/** The furnace as last read up from its hearth: its sections, and what keeps it from working, if anything. */
	public Furnace furnace() {
		if (furnace == null && level != null)
			furnace = BlastFurnaceStack.of(level, hearth());
		return furnace;
	}

	// ------------------------------------------------------------------------------------------------ what it holds

	public boolean isLit() {
		return lit;
	}

	public Status status() {
		return status;
	}

	public FluidStack iron() {
		return iron.getFluid();
	}

	public int slag() {
		return slag;
	}

	public FluidStack gas() {
		return gas.getFluid();
	}

	public FluidStack air() {
		return air.getFluid();
	}

	public FluidStack hotBlast() {
		return hotBlast.getFluid();
	}

	public ItemStack burden(int slot) {
		return burden.getStackInSlot(slot);
	}

	public ItemStack smelting() {
		return smelting;
	}

	public float cokeLeft() {
		return cokeLeft;
	}

	public float blastRate() {
		return blastRate;
	}

	public boolean flaring() {
		return flaring > 0;
	}

	/** What is running out of the taphole now, for a client to draw, and how far down it falls to. */
	public FluidStack tapping() {
		return tapping;
	}

	public float streamBottom() {
		return streamBottom;
	}

	/** How far through the ore smelting now it is, from 0 to 1. */
	public float progress() {
		return smelting.isEmpty() ? 0 : progress / BlastFurnaceRecipe.ores(smeltingIron);
	}

	/** Ores a coke smelts on cold blast with this many rings: two on one, half more for each ring past it. */
	public static float oresPerCoke(int rings) {
		return 2 + 0.5f * (Math.max(1, rings) - 1);
	}

	/** mB of cold blast an ore takes, with this many rings; hot blast takes half. */
	public static float blastPerOre(int rings) {
		return COKE_BLAST / oresPerCoke(rings);
	}

	/** What a comparator against the hearth reads: nothing when it holds no iron, 1 to 15 as it fills. */
	public int signal() {
		int held = iron.getFluidAmount();
		return held <= 0 ? 0 : 1 + held * 14 / IRON_HOLDS;
	}

	static boolean isOre(Level level, ItemStack stack) {
		return BlastFurnaceRecipe.find(level, stack).isPresent();
	}

	static boolean isFuel(ItemStack stack) {
		return stack.is(ModTags.Items.COKE);
	}

	static boolean isFlux(ItemStack stack) {
		return stack.is(ModTags.Items.BLAST_FURNACE_FLUX);
	}

	private int count(int from, int to) {
		int n = 0;
		for (int slot = from; slot < to; slot++)
			n += burden.getStackInSlot(slot).getCount();
		return n;
	}

	public int ores() {
		return count(0, ORE_SLOTS);
	}

	public int coke() {
		return count(ORE_SLOTS, ORE_SLOTS + FUEL_SLOTS);
	}

	public int flux() {
		return count(ORE_SLOTS + FUEL_SLOTS, SLOTS);
	}

	/** Takes {@code n} from the burden's slots between {@code from} and {@code to}; returns how many it took. */
	private int take(int from, int to, int n) {
		int taken = 0;
		for (int slot = from; slot < to && taken < n; slot++)
			taken += burden.extractItem(slot, n - taken, false).getCount();
		return taken;
	}

	// ------------------------------------------------------------------------------------------------ working

	@Override
	public void tick() {
		super.tick();
		if (level == null || !isCore())
			return;
		if (level.isClientSide) {
			if (--scanIn <= 0) {
				scanIn = 20;
				furnace = BlastFurnaceStack.of(level, hearth());
			}
			DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> BlastFurnaceEffects.tick(this));
			return;
		}
		if (--scanIn <= 0) {
			scanIn = 10;
			rescan();
		}
		Status was = status;
		boolean wasFlaring = flaring > 0;
		smelt();
		if (flaring > 0)
			flaring--;
		tap();
		letSlagOut();
		if (status != was || wasFlaring != flaring > 0 || Math.abs(blastRate - sentRate) >= 0.5f)
			syncQueued = true;
		int reading = signal();
		if (reading != lastSignal) {
			lastSignal = reading;
			for (BlockPos part : hearth().parts())
				level.updateNeighbourForOutputSignal(part, getBlockState().getBlock());
		}
		if (syncQueued && --syncIn <= 0) {
			syncIn = 10;
			syncQueued = false;
			sentRate = blastRate;
			sendData();
		}
	}

	/**
	 * Has it read itself up from its hearth again on its next tick: a section was set on or taken off, or a signal on
	 * its hearth changed.
	 */
	public void rescanSoon() {
		scanIn = 0;
	}

	/**
	 * Reads the furnace up from its hearth again, and whether a signal plugs its taphole. Built differently, it gives
	 * pipes, funnels and chutes new handles and tells those beside its top and bosh, so one on a section no longer joined
	 * to the hearth stops taking from it, and one on a section joined again finds it.
	 */
	private void rescan() {
		Furnace was = furnace;
		furnace = BlastFurnaceStack.of(level, hearth());
		plugged = signalled();
		if (was == null || was.equals(furnace))
			return;
		charging.invalidate();
		slagOut.invalidate();
		blastIn.invalidate();
		gasOut.invalidate();
		charging = LazyOptional.of(Charging::new);
		slagOut = LazyOptional.of(SlagOut::new);
		blastIn = LazyOptional.of(BlastIn::new);
		gasOut = LazyOptional.of(GasOut::new);
		for (Furnace f : new Furnace[] { was, furnace })
			for (Section section : new Section[] { f.bosh(), f.top() })
				if (section != null)
					for (BlockPos part : section.parts())
						level.updateNeighborsAt(part, level.getBlockState(part).getBlock());
	}

	private void smelt() {
		Furnace f = furnace();
		problem = f.problem();
		rings = f.rings().size();
		blastRate = hotRate = 0;
		if (!f.complete()) {
			if (lit)
				douse();
			status = Status.INCOMPLETE;
			return;
		}
		if (!lit) {
			// what put it out, until it is lit again: no air, or its coke burnt and none charged since
			status = Moon.isAirless(level) ? Status.NO_AIR
				: wentOut && cokeLeft <= 0 && coke() == 0 ? Status.OUT_OF_COKE : Status.UNLIT;
			return;
		}
		if (Moon.isAirless(level)) {
			goOut(Status.NO_AIR);
			return;
		}
		if (smelting.isEmpty() && !start())
			return;
		int ores = BlastFurnaceRecipe.ores(smeltingIron);
		if (iron.getSpace() < smeltingIron) {
			status = Status.HEARTH_FULL;
			return;
		}
		if (slag + (int) (slagOwed + ores * SLAG_PER_ORE) > SLAG_HOLDS) {
			status = Status.SLAG_FULL;
			return;
		}

		float perOre = blastPerOre(rings);
		// as much blast this tick as smelts up to the most an ore a tick, or what this ore still needs
		float room = Math.min(MAX_ORE_PER_TICK, ores - progress) * perOre;
		float fans = fans();
		if (fans <= 0 && air.isEmpty() && hotBlast.isEmpty()) {
			status = Status.NO_BLAST;
			return;
		}
		if (cokeLeft <= 0) {
			if (take(ORE_SLOTS, ORE_SLOTS + FUEL_SLOTS, 1) == 0) {
				goOut(Status.OUT_OF_COKE);
				return;
			}
			cokeLeft += COKE_BLAST;
		}
		// hot blast first, each mB of it smelting as two of cold; then piped air; then the fans'
		int hot = Math.min(hotBlast.getFluidAmount(), (int) Math.ceil(room / 2));
		room -= 2 * hot;
		int cold = Math.min(air.getFluidAmount(), (int) Math.ceil(Math.max(0, room)));
		room -= cold;
		float blown = Math.min(fans, Math.max(0, room));
		if (hot > 0)
			hotBlast.drain(hot, FluidAction.EXECUTE);
		if (cold > 0)
			air.drain(cold, FluidAction.EXECUTE);
		float blast = hot + cold + blown;
		blastRate = blast;
		hotRate = hot;
		status = Status.WORKING;
		cokeLeft -= blast;
		makeGas(blast);
		progress += (2 * hot + cold + blown) / perOre;
		setChanged();
		if (progress >= ores - 1e-4f)
			smelted(ores);
	}

	/**
	 * Takes the next ore from the burden to smelt, with the flux it will need; false if there is none, or not flux
	 * enough for it.
	 */
	private boolean start() {
		for (int slot = 0; slot < ORE_SLOTS; slot++) {
			ItemStack stack = burden.getStackInSlot(slot);
			BlastFurnaceRecipe recipe = BlastFurnaceRecipe.find(level, stack).orElse(null);
			if (recipe == null)
				continue;
			int ores = recipe.ores();
			int fluxNeeded = Math.max(0, (int) Math.ceil((ores - fluxLeft) / FLUX_ORES));
			if (flux() < fluxNeeded) {
				status = Status.NO_FLUX;
				return false;
			}
			take(ORE_SLOTS + FUEL_SLOTS, SLOTS, fluxNeeded);
			fluxLeft += fluxNeeded * FLUX_ORES;
			smelting = burden.extractItem(slot, 1, false);
			smeltingIron = recipe.result().getAmount();
			progress = 0;
			syncQueued = true;
			return true;
		}
		status = Status.NOTHING_TO_SMELT;
		return false;
	}

	/** The ore has run down into the hearth as pig iron, with its share of slag. */
	private void smelted(int ores) {
		iron.fill(MoltenMetal.PIG_IRON.stack(smeltingIron), FluidAction.EXECUTE);
		fluxLeft = Math.max(0, fluxLeft - ores);
		slagOwed += ores * SLAG_PER_ORE;
		int whole = (int) slagOwed;
		slag += whole;
		slagOwed -= whole;
		smelting = ItemStack.EMPTY;
		smeltingIron = 0;
		progress = 0;
		Vec3 at = Vec3.atCenterOf(worldPosition);
		level.playSound(null, at.x, at.y, at.z, SoundEvents.LAVA_POP, SoundSource.BLOCKS, 0.6f, 0.8f);
		syncQueued = true;
	}

	/** Every mB of blast gives a mB of top gas; what the tank has no room for burns off at the hopper's mouth. */
	private void makeGas(float blast) {
		gasOwed += blast;
		int whole = (int) gasOwed;
		if (whole <= 0)
			return;
		gasOwed -= whole;
		int kept = gas.fill(Chemical.BLAST_FURNACE_GAS.stack(whole), FluidAction.EXECUTE);
		if (kept < whole)
			flaring = 20;
	}

	/** mB a tick of air the encased fans against its bosh blow in. */
	private float fans() {
		Section bosh = furnace().bosh();
		if (bosh == null)
			return 0;
		float blown = 0;
		for (BlockPos part : bosh.parts())
			for (Direction side : Iterate.horizontalDirections) {
				BlockPos next = part.relative(side);
				if (!bosh.contains(next) && level.getBlockEntity(next) instanceof EncasedFanBlockEntity fan
					&& fan.getAirFlowDirection() == side.getOpposite())
					blown += Math.abs(fan.getSpeed()) / AIR_PER_RPM;
			}
		return blown;
	}

	/** Whether any block of its hearth has a redstone signal, which keeps the taphole plugged. */
	private boolean signalled() {
		for (BlockPos part : hearth().parts())
			if (level.hasNeighborSignal(part))
				return true;
		return false;
	}

	// ------------------------------------------------------------------------------------------------ lighting

	/** Lights it, if it can be; otherwise says why not. */
	@Nullable
	public Component light() {
		if (level == null || level.isClientSide)
			return null;
		rescan();
		Furnace f = furnace;
		if (!f.complete())
			return Component.translatable(f.problem().key());
		if (Moon.isAirless(level))
			return Component.translatable("esoterra_core.blast_furnace.no_air");
		if (cokeLeft <= 0 && coke() == 0)
			return Component.translatable("esoterra_core.blast_furnace.no_coke");
		setLit(true);
		level.playSound(null, worldPosition, SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 0.8f, 0.7f);
		return null;
	}

	/** A shovel puts the fire out, its coke still in, to be lit again. */
	public void douse() {
		if (!lit)
			return;
		setLit(false);
		level.playSound(null, worldPosition, SoundEvents.GENERIC_EXTINGUISH_FIRE, SoundSource.BLOCKS, 1, 0.8f);
		smoke();
	}

	/** Its coke has run out, or its air: it has to be lit again. */
	private void goOut(Status why) {
		setLit(false);
		wentOut = true;
		status = why;
		level.playSound(null, worldPosition, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.6f, 0.8f);
		smoke();
	}

	private void smoke() {
		Section top = furnace().top();
		if (top != null && level instanceof ServerLevel server) {
			Vec3 throat = top.world(24, 16, 24);
			server.sendParticles(ParticleTypes.LARGE_SMOKE, throat.x, throat.y, throat.z, 12, 0.4, 0.2, 0.4, 0.02);
		}
	}

	private void setLit(boolean on) {
		lit = on;
		if (on)
			wentOut = false;
		syncQueued = true;
		setChanged();
		Furnace f = furnace();
		for (Section section : new Section[] { f.hearth(), f.bosh() })
			if (section != null)
				for (BlockPos part : section.parts()) {
					BlockState state = level.getBlockState(part);
					if (state.getBlock() instanceof BlastFurnaceSectionBlock
						&& state.getValue(BlastFurnaceSectionBlock.LIT) != on)
						level.setBlock(part, state.setValue(BlastFurnaceSectionBlock.LIT, on), Block.UPDATE_CLIENTS);
				}
	}

	// ------------------------------------------------------------------------------------------------ the taphole

	/** The column the taphole's stream falls down: in front of the hearth's middle, under the runner's end. */
	@Nullable
	@Override
	public BlockPos pourColumn() {
		BlastFurnaceSectionBlock block = block();
		return block == null || block.kind != Kind.HEARTH ? null : hearth().at(BlastFurnaceSection.POUR_COLUMN);
	}

	@Override
	public Direction pourFacing() {
		BlastFurnaceSectionBlock block = block();
		return block == null ? Direction.NORTH : block.facing(getBlockState());
	}

	/** Where the stream leaves the runner, in the world. */
	public Vec3 lip() {
		return hearth().world(BlastFurnaceSection.LIP_X, BlastFurnaceSection.LIP_Y, BlastFurnaceSection.LIP_Z);
	}

	/**
	 * Runs what the hearth holds down onto whatever under the runner takes molten metal, and tends the molds it has
	 * filled there; with nothing to take it, or a redstone signal on the hearth, the taphole stays plugged.
	 */
	private void tap() {
		BlockPos column = hearth().at(BlastFurnaceSection.POUR_COLUMN);
		BlockPos landing = MetalPour.landing(level, column);
		MetalPour.tendMolds(level, landing);
		if (iron.isEmpty() || plugged || landing == null) {
			stopTapping();
			return;
		}
		double bottom = landing.getY() + MetalPour.top(level, landing, facing());
		if (bottom >= lip().y) {
			stopTapping();
			return;
		}
		FluidStack offered = new FluidStack(iron.getFluid(), Math.min(TAP_RATE, iron.getFluidAmount()));
		int taken = MetalPour.catchAt(level, landing, offered, null);
		if (taken <= 0) {
			stopTapping();
			return;
		}
		iron.drain(taken, FluidAction.EXECUTE);
		if (tapping.isEmpty() || streamBottom != (float) bottom) {
			tapping = new FluidStack(offered, 1);
			streamBottom = (float) bottom;
			sendData();
		}
	}

	private void stopTapping() {
		if (tapping.isEmpty())
			return;
		tapping = FluidStack.EMPTY;
		sendData();
	}

	/** The block beside the hearth's left side that slag runs out onto. */
	public BlockPos slagTarget() {
		return hearth().at(BlastFurnaceSection.SLAG_TARGET);
	}

	/** A slag at a time runs out of the notch onto what stands under its trough and takes it. */
	private void letSlagOut() {
		if (slag <= 0 || --slagIn > 0)
			return;
		slagIn = SLAG_EVERY;
		BlockEntity be = level.getBlockEntity(slagTarget());
		if (be == null)
			return;
		IItemHandler target = be.getCapability(ForgeCapabilities.ITEM_HANDLER, Direction.UP).resolve().orElse(null);
		if (target == null || !ItemHandlerHelper.insertItem(target, ModItems.SLAG.asStack(), false).isEmpty())
			return;
		slag--;
		setChanged();
		syncQueued = true;
		Vec3 notch = hearth().world(BlastFurnaceSection.NOTCH_X, BlastFurnaceSection.NOTCH_Y,
			BlastFurnaceSection.NOTCH_Z);
		level.playSound(null, notch.x, notch.y, notch.z, SoundEvents.LAVA_EXTINGUISH, SoundSource.BLOCKS, 0.4f, 1.3f);
		if (level instanceof ServerLevel server)
			server.sendParticles(ParticleTypes.LAVA, notch.x, notch.y, notch.z, 2, 0.05, 0.02, 0.05, 0);
	}

	// ------------------------------------------------------------------------------------------------ hands

	/** What it smelts, put in at its top from the hand: as much of the stack as it has room for. */
	InteractionResult charge(Player player, ItemStack held, BlockPos clicked) {
		Charging into = new Charging();
		ItemStack rest = into.insertItem(-1, held.copy(), true);
		if (rest.getCount() == held.getCount())
			return InteractionResult.PASS;
		if (level.isClientSide)
			return InteractionResult.SUCCESS;
		rest = into.insertItem(-1, held.copy(), false);
		if (!player.getAbilities().instabuild)
			held.setCount(rest.getCount());
		level.playSound(null, clicked, SoundEvents.GRAVEL_PLACE, SoundSource.BLOCKS, 0.8f, 0.8f);
		return InteractionResult.SUCCESS;
	}

	/** An empty hand on the hearth takes the slag out. */
	InteractionResult takeSlag(Player player) {
		if (slag <= 0)
			return InteractionResult.PASS;
		if (level.isClientSide)
			return InteractionResult.SUCCESS;
		player.getInventory().placeItemBackInInventory(ModItems.SLAG.asStack(slag));
		slag = 0;
		setChanged();
		syncQueued = true;
		level.playSound(null, worldPosition, SoundEvents.GRAVEL_BREAK, SoundSource.BLOCKS, 0.8f, 1.0f);
		return InteractionResult.SUCCESS;
	}

	/**
	 * Broken, it spills what it held: its burden, the ore it was on and its slag; its top gas goes off, and its iron runs
	 * out and sets. Since 0.63.0 the rest of the hearth turns back into its bricks and casings as it comes apart, so it
	 * all comes out of the breach, the first of its cells left open (its middle, if none is), and iron that doesn't fit
	 * there runs out round its foot.
	 */
	@Override
	public void destroy() {
		super.destroy();
		if (level == null || level.isClientSide || !isCore())
			return;
		List<BlockPos> cells = hearth().parts();
		BlockPos breach = worldPosition;
		for (BlockPos cell : cells)
			if (Spills.hasRoom(level, cell)) {
				breach = cell;
				break;
			}
		Vec3 at = Vec3.atCenterOf(breach);
		for (int slot = 0; slot < SLOTS; slot++)
			Containers.dropItemStack(level, at.x, at.y, at.z, burden.getStackInSlot(slot));
		Containers.dropItemStack(level, at.x, at.y, at.z, smelting);
		if (slag > 0)
			Containers.dropItemStack(level, at.x, at.y, at.z, ModItems.SLAG.asStack(slag));
		// its top gas goes off into the air, as gas let out of a pipe does
		if (!gas.isEmpty() && level instanceof ServerLevel server)
			Gases.escape(server, at, List.of(gas.getFluid().copy()));
		// the hearth is mid-removal, so its iron runs out once it has come apart
		if (!iron.isEmpty() && level instanceof ServerLevel server) {
			List<BlockPos> spots = new ArrayList<>(cells);
			for (BlockPos cell : cells.subList(0, BlastFurnaceSection.WIDTH * BlastFurnaceSection.WIDTH))
				for (Direction side : Iterate.horizontalDirections)
					if (!spots.contains(cell.relative(side)))
						spots.add(cell.relative(side));
			FluidStack spilt = iron.getFluid().copy();
			iron.setFluid(FluidStack.EMPTY);
			server.getServer().tell(new TickTask(server.getServer().getTickCount(),
				() -> Spills.spill(server, spots, spilt)));
		}
	}

	/** Drawn over its whole hearth, the stream falling well below it. */
	@Override
	protected AABB createRenderBoundingBox() {
		BlockPos origin = hearth().origin();
		return new AABB(origin.offset(-2, -MetalPour.MAX_FALL, -2), origin.offset(5, 4, 5));
	}

	// ------------------------------------------------------------------------------------------------ capabilities

	/**
	 * What a block of its sections offers, by which section it is: its top takes ore, coke and flux from any side and
	 * gives its top gas out of the middle of each side, where a duct stands out to a pipe (since 0.78.0; any side of
	 * any of its blocks before), {@code ducted} saying whether the side asked of is one; its bosh takes air and hot
	 * blast in at the sides; its hearth gives up its slag.
	 */
	public <T> LazyOptional<T> furnaceCapability(Capability<T> cap, @Nullable Direction side, Kind kind,
		boolean ducted) {
		if (cap == ForgeCapabilities.ITEM_HANDLER) {
			if (kind == Kind.TOP)
				return charging.cast();
			if (kind == Kind.HEARTH)
				return slagOut.cast();
		}
		if (cap == ForgeCapabilities.FLUID_HANDLER && (side == null || side.getAxis().isHorizontal())) {
			if (kind == Kind.BOSH)
				return blastIn.cast();
			if (kind == Kind.TOP && ducted)
				return gasOut.cast();
		}
		return LazyOptional.empty();
	}

	@Nonnull
	@Override
	public <T> LazyOptional<T> getCapability(@Nonnull Capability<T> cap, @Nullable Direction side) {
		BlastFurnaceSectionBlock block = block();
		BlastFurnaceBlockEntity core = block == null ? null : core();
		if (core != null && !core.isRemoved()) {
			LazyOptional<T> found = core.furnaceCapability(cap, side, block.kind,
				side == null || side == block.ductSide(getBlockState()));
			if (found.isPresent())
				return found;
		}
		return super.getCapability(cap, side);
	}

	@Override
	public void invalidate() {
		super.invalidate();
		charging.invalidate();
		slagOut.invalidate();
		blastIn.invalidate();
		gasOut.invalidate();
	}

	/**
	 * Its top's slots: funnels, chutes, hoppers and arms put its ores, coke and flux each in their own slots; nothing
	 * comes back out. Inserting at slot -1 puts a stack wherever it goes.
	 */
	private class Charging implements IItemHandler {
		@Override
		public int getSlots() {
			return SLOTS;
		}

		@Nonnull
		@Override
		public ItemStack getStackInSlot(int slot) {
			return burden.getStackInSlot(slot);
		}

		@Nonnull
		@Override
		public ItemStack insertItem(int slot, @Nonnull ItemStack stack, boolean simulate) {
			if (stack.isEmpty())
				return stack;
			if (slot < 0) {
				ItemStack rest = stack;
				for (int s = 0; s < SLOTS && !rest.isEmpty(); s++)
					rest = insertItem(s, rest, simulate);
				return rest;
			}
			if (!isItemValid(slot, stack))
				return stack;
			return burden.insertItem(slot, stack, simulate);
		}

		@Nonnull
		@Override
		public ItemStack extractItem(int slot, int amount, boolean simulate) {
			return ItemStack.EMPTY;
		}

		@Override
		public int getSlotLimit(int slot) {
			return 64;
		}

		@Override
		public boolean isItemValid(int slot, @Nonnull ItemStack stack) {
			if (slot < ORE_SLOTS)
				return isOre(level, stack);
			if (slot < ORE_SLOTS + FUEL_SLOTS)
				return isFuel(stack);
			return slot < SLOTS && isFlux(stack);
		}
	}

	/** Its hearth's slag, for funnels, hoppers and arms to take out. */
	private class SlagOut implements IItemHandler {
		@Override
		public int getSlots() {
			return 1;
		}

		@Nonnull
		@Override
		public ItemStack getStackInSlot(int slot) {
			return slag > 0 ? ModItems.SLAG.asStack(slag) : ItemStack.EMPTY;
		}

		@Nonnull
		@Override
		public ItemStack insertItem(int slot, @Nonnull ItemStack stack, boolean simulate) {
			return stack;
		}

		@Nonnull
		@Override
		public ItemStack extractItem(int slot, int amount, boolean simulate) {
			int n = Math.min(amount, slag);
			if (n <= 0)
				return ItemStack.EMPTY;
			if (!simulate) {
				slag -= n;
				setChanged();
				syncQueued = true;
			}
			return ModItems.SLAG.asStack(n);
		}

		@Override
		public int getSlotLimit(int slot) {
			return SLAG_HOLDS;
		}

		@Override
		public boolean isItemValid(int slot, @Nonnull ItemStack stack) {
			return false;
		}
	}

	/** Its bosh's sides: air and hot blast piped in, each to its own tank; nothing comes back out. */
	private class BlastIn implements IFluidHandler {
		@Override
		public int getTanks() {
			return 2;
		}

		@Nonnull
		@Override
		public FluidStack getFluidInTank(int tank) {
			return tank == 0 ? air.getFluid() : hotBlast.getFluid();
		}

		@Override
		public int getTankCapacity(int tank) {
			return BLAST_HOLDS;
		}

		@Override
		public boolean isFluidValid(int tank, @Nonnull FluidStack stack) {
			return tank == 0 ? air.isFluidValid(stack) : hotBlast.isFluidValid(stack);
		}

		@Override
		public int fill(FluidStack resource, FluidAction action) {
			if (air.isFluidValid(resource))
				return air.fill(resource, action);
			return hotBlast.fill(resource, action);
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

	/** Its top's sides: the top gas, for pipes to draw off. */
	private class GasOut implements IFluidHandler {
		@Override
		public int getTanks() {
			return 1;
		}

		@Nonnull
		@Override
		public FluidStack getFluidInTank(int tank) {
			return gas.getFluid();
		}

		@Override
		public int getTankCapacity(int tank) {
			return GAS_HOLDS;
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
			return gas.drain(resource, action);
		}

		@Nonnull
		@Override
		public FluidStack drain(int maxDrain, FluidAction action) {
			return gas.drain(maxDrain, action);
		}
	}

	// ------------------------------------------------------------------------------------------------ saving

	@Override
	protected void write(CompoundTag tag, boolean clientPacket) {
		super.write(tag, clientPacket);
		if (!isCore())
			return;
		tag.put("Burden", burden.serializeNBT());
		tag.put("Iron", iron.writeToNBT(new CompoundTag()));
		tag.put("Gas", gas.writeToNBT(new CompoundTag()));
		tag.putInt("Slag", slag);
		tag.putBoolean("Lit", lit);
		tag.put("Smelting", smelting.save(new CompoundTag()));
		tag.putInt("SmeltingIron", smeltingIron);
		tag.putFloat("Progress", progress);
		tag.putFloat("CokeLeft", cokeLeft);
		if (!clientPacket) {
			tag.put("Air", air.writeToNBT(new CompoundTag()));
			tag.put("HotBlast", hotBlast.writeToNBT(new CompoundTag()));
			tag.putFloat("FluxLeft", fluxLeft);
			tag.putFloat("SlagOwed", slagOwed);
			tag.putFloat("GasOwed", gasOwed);
		} else {
			tag.putInt("Status", status.ordinal());
			tag.putInt("Problem", problem.ordinal());
			tag.putFloat("Blast", blastRate);
			tag.putFloat("Hot", hotRate);
			tag.putBoolean("Flaring", flaring > 0);
			tag.putInt("AirHeld", air.getFluidAmount());
			tag.putInt("HotHeld", hotBlast.getFluidAmount());
			if (!tapping.isEmpty()) {
				tag.put("Tapping", tapping.writeToNBT(new CompoundTag()));
				tag.putFloat("StreamBottom", streamBottom);
			}
		}
	}

	@Override
	protected void read(CompoundTag tag, boolean clientPacket) {
		super.read(tag, clientPacket);
		if (!tag.contains("Burden"))
			return;
		burden.deserializeNBT(tag.getCompound("Burden"));
		iron.readFromNBT(tag.getCompound("Iron"));
		gas.readFromNBT(tag.getCompound("Gas"));
		slag = tag.getInt("Slag");
		lit = tag.getBoolean("Lit");
		smelting = ItemStack.of(tag.getCompound("Smelting"));
		smeltingIron = tag.getInt("SmeltingIron");
		progress = tag.getFloat("Progress");
		cokeLeft = tag.getFloat("CokeLeft");
		if (!clientPacket) {
			air.readFromNBT(tag.getCompound("Air"));
			hotBlast.readFromNBT(tag.getCompound("HotBlast"));
			fluxLeft = tag.getFloat("FluxLeft");
			slagOwed = tag.getFloat("SlagOwed");
			gasOwed = tag.getFloat("GasOwed");
		} else {
			status = Status.values()[Math.floorMod(tag.getInt("Status"), Status.values().length)];
			problem = Problem.values()[Math.floorMod(tag.getInt("Problem"), Problem.values().length)];
			blastRate = tag.getFloat("Blast");
			hotRate = tag.getFloat("Hot");
			flaring = tag.getBoolean("Flaring") ? 1 : 0;
			air.setFluid(tag.getInt("AirHeld") > 0 ? Chemical.AIR.stack(tag.getInt("AirHeld")) : FluidStack.EMPTY);
			hotBlast.setFluid(tag.getInt("HotHeld") > 0 ? Chemical.HOT_BLAST.stack(tag.getInt("HotHeld"))
				: FluidStack.EMPTY);
			tapping = tag.contains("Tapping") ? FluidStack.loadFluidStackFromNBT(tag.getCompound("Tapping"))
				: FluidStack.EMPTY;
			streamBottom = tag.getFloat("StreamBottom");
		}
	}

	// ------------------------------------------------------------------------------------------------ goggles

	@Override
	public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
		BlastFurnaceBlockEntity core = core();
		if (core == null) {
			tooltip.add(line(getBlockState().getBlock().getName()));
			tooltip.add(line(Component.translatable("esoterra_core.goggles.blast_furnace.no_hearth")
				.withStyle(ChatFormatting.GOLD)));
			return true;
		}
		return core.coreTooltip(tooltip);
	}

	private boolean coreTooltip(List<Component> tooltip) {
		tooltip.add(line(Component.translatable("esoterra_core.goggles.blast_furnace")));
		Furnace f = furnace();
		Problem shown = level != null && level.isClientSide ? problem : f.problem();
		if (shown != Problem.NONE) {
			tooltip.add(line(Component.translatable(shown.key()).withStyle(ChatFormatting.GOLD)));
			return true;
		}
		int rings = f.rings().size();
		tooltip.add(line(Component.translatable("esoterra_core.goggles.blast_furnace.rings", rings,
			decimal(oresPerCoke(rings)), decimal(2 * oresPerCoke(rings))).withStyle(ChatFormatting.GRAY)));
		MutableComponent burdenLine = Component.translatable("esoterra_core.goggles.blast_furnace.burden", ores(), coke(),
			flux());
		tooltip.add(line(burdenLine.withStyle(ChatFormatting.GRAY)));
		if (!smelting.isEmpty())
			tooltip.add(line(Component.translatable("esoterra_core.goggles.blast_furnace.smelting", smelting.getHoverName(),
				Math.round(100 * progress())).withStyle(ChatFormatting.GRAY)));
		if (blastRate > 0)
			tooltip.add(line(Component.translatable(hotRate > 0 ? "esoterra_core.goggles.blast_furnace.hot_blast"
				: "esoterra_core.goggles.blast_furnace.blast", decimal(blastRate)).withStyle(ChatFormatting.GRAY)));
		tooltip.add(line(Component.translatable("esoterra_core.goggles.blast_furnace.hearth", iron.getFluidAmount(),
			IRON_HOLDS, slag, SLAG_HOLDS).withStyle(ChatFormatting.GRAY)));
		tooltip.add(line(Component.translatable(flaring() ? "esoterra_core.goggles.blast_furnace.flaring"
			: "esoterra_core.goggles.blast_furnace.gas", gas.getFluidAmount(), GAS_HOLDS)
			.withStyle(flaring() ? ChatFormatting.GOLD : ChatFormatting.GRAY)));
		if (!tapping.isEmpty())
			tooltip.add(line(Component.translatable("esoterra_core.goggles.blast_furnace.tapping")
				.withStyle(ChatFormatting.GOLD)));
		if (status != Status.WORKING)
			tooltip.add(line(Component.translatable("esoterra_core.goggles.blast_furnace."
				+ status.name().toLowerCase(java.util.Locale.ROOT)).withStyle(ChatFormatting.DARK_GRAY)));
		return true;
	}

	private static String decimal(float value) {
		return value == Math.round(value) ? String.valueOf(Math.round(value)) : String.format("%.1f", value);
	}

	private static Component line(Component text) {
		return Component.literal("    ").append(text);
	}
}
