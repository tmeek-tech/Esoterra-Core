package com.mcremix.column;

import java.util.List;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

import com.mcremix.cooling.CoolantTanks;
import com.mcremix.cooling.Coolants;
import com.mcremix.electrolysis.Gases;
import com.mcremix.fluids.Chemical;
import com.mcremix.fluids.FluidHeat;
import com.mcremix.fluids.Patina;
import com.mcremix.fluids.SolventVapourCloud;
import com.mcremix.fluids.WarmCuts;
import com.mcremix.lab.CoilCondenserBlockEntity;
import com.mcremix.registry.ModOldMetals;
import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.WeatheringCopper;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.templates.FluidTank;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;

/**
 * A steel condenser (the distillation design, stage 2): a shell of copper tubes, upright against a column or lying on
 * its side anywhere else ({@link SteelCondenserBlock}), its two ends the process side and its other four sides the
 * water jacket, which takes water, cold water or coolant and gives back warm water or hot coolant, every
 * {@link CoilCondenserBlockEntity#VAPOUR_PER_MB} mB of what it condenses or cools warming a mB, as the glass coil
 * condenser does. It condenses or cools {@link #RATE} mB a tick with water, twice that with cold water and three times
 * with coolant. One block, two jobs:
 * <ul>
 * <li>Beside a steel column's bottom section it is that column's condenser ({@link #column}): the column's top cut comes
 * over the vapour line into it and out of either end, cold. It holds {@link #CAPACITY} mB of it; full, it holds the
 * column up. Vapour past what it can condense, or with nothing to cool it, escapes there as a flammable vapour
 * ({@link SolventVapourCloud}). A gas that comes over with it, sour gas off crude oil, never condenses: it waits in a
 * gas tank of its own, {@link #CAPACITY} mB, for the same pipes to draw off, and what has no room escapes there as
 * itself ({@link Gases#escape}), never holding the column up.</li>
 * <li>Anywhere else it is inline: a warm cut piped into either end ({@link WarmCuts}) comes out of either end as its
 * plain form, so a cut drawn hot from a column can go on into a PVC pipe. Hot compressed air and nitrogen off a
 * Pressurizer chill into compressed air and nitrogen the same way, but only with coolant in the jacket. Since 0.121.0
 * roasting cinnabar's mercury vapour cools into liquid mercury the same way, and roasting arsenopyrite's arsenic fumes
 * settle out on its tubes as white arsenic, a powder, which a hand or a funnel takes ({@link #dust}). It takes nothing
 * else, pitch least of all, which would set solid in its tubes.</li>
 * </ul>
 * Its jacket takes no liquid nitrogen: steel cracks in that cold ({@link FluidHeat#tooCold}).
 */
public class SteelCondenserBlockEntity extends SmartBlockEntity implements IHaveGoggleInformation {
	public static final int CAPACITY = 1000;
	/** mB it condenses or cools a tick with water: cold water twice as much, coolant three times. */
	public static final int RATE = 10;
	/** mB of arsenic fumes that settle out as a white arsenic (0.121.0), as roasting an arsenopyrite gives off. */
	public static final int FUMES_PER_WHITE_ARSENIC = 100;
	/** How much white arsenic it holds before it takes no more fumes: a stack. */
	public static final int WHITE_ARSENIC_HELD = 64;

	private final CoolantTanks cooling = new CoolantTanks(SteelCondenserBlockEntity::jacketTakes, this::changed);
	/** Warm cuts piped in to cool, inline, or arsenic fumes to settle out ({@link #takesInline}). */
	private final FluidTank input = new FluidTank(CAPACITY, SteelCondenserBlockEntity::takesInline) {
		@Override
		protected void onContentsChanged() {
			changed();
		}
	};
	/** What it condensed or cooled, for pipes on its ends to draw. */
	private final FluidTank product = new FluidTank(CAPACITY) {
		@Override
		protected void onContentsChanged() {
			changed();
		}
	};
	/** Gas that came over from its column with the top cut, which never condenses, for pipes on its ends to draw. */
	private final FluidTank gas = new FluidTank(CAPACITY, Chemical::isGas) {
		@Override
		protected void onContentsChanged() {
			changed();
		}
	};
	/**
	 * White arsenic settled out of arsenic fumes inline (0.121.0), for a hand or a funnel to take: a stack at most,
	 * and full, it takes no more fumes.
	 */
	private final ItemStackHandler dust = new ItemStackHandler(1) {
		@Override
		protected void onContentsChanged(int slot) {
			changed();
		}
	};
	/** mB of arsenic fumes settled towards the next white arsenic. */
	private int settled;
	private final LazyOptional<IItemHandler> dustOut = LazyOptional.of(DustOut::new);
	/** Gas it had no room for, let loose every {@link Column#VENT_EVERY} ticks. */
	private FluidStack gasPending = FluidStack.EMPTY;
	/** mB of gas let loose, or to be, since it last let gas go, for the goggles. */
	private int gasLost;
	private final LazyOptional<IFluidHandler> jacket = LazyOptional.of(() -> cooling);
	private final LazyOptional<IFluidHandler> ends = LazyOptional.of(Ends::new);

	/** Water warmed towards the next whole mB. */
	private float owed;
	/** The tick {@link #used} is counted in, and how much it has condensed or cooled in it. */
	private long usedAt = -1;
	private int used;
	/** Vapour it could not take, let loose every {@link Column#VENT_EVERY} ticks. */
	private int ventPending;
	/** mB that escaped in the last {@link Column#VENT_EVERY} ticks, for the goggles. */
	private int vented;
	/** mB of gas that escaped in the last {@link Column#VENT_EVERY} ticks, its outlet full, for the goggles. */
	private int gasVented;
	private long lastWorked = -100;
	private boolean syncQueued;

	public SteelCondenserBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	@Override
	public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
	}

	private void changed() {
		setChanged();
		syncQueued = true;
	}

	public CoolantTanks cooling() {
		return cooling;
	}

	/** What its jacket takes: what the glass coil condenser does, but no liquid nitrogen, which would crack its steel. */
	public static boolean jacketTakes(FluidStack stack) {
		return CoilCondenserBlockEntity.takes(stack) && !FluidHeat.cryogenic(stack);
	}

	/**
	 * Whether it takes {@code stack} into its ends, inline: a warm cut, a squeezed gas or mercury vapour to cool
	 * ({@link WarmCuts}), or arsenic fumes, which settle out as white arsenic.
	 */
	public static boolean takesInline(FluidStack stack) {
		return WarmCuts.coolable(stack) || fumes(stack);
	}

	/** Whether {@code stack} is arsenic fumes, which settle out of it as white arsenic powder. */
	public static boolean fumes(FluidStack stack) {
		return !stack.isEmpty() && Chemical.of(stack.getFluid()) == Chemical.ARSENIC_FUMES;
	}

	/** The white arsenic it has settled out, for a hand or a funnel to take. */
	public ItemStackHandler dust() {
		return dust;
	}

	/** Whether what it cools with now chills what is piped in: a squeezed gas needs coolant ({@link WarmCuts}). */
	public boolean coldEnough() {
		if (input.isEmpty() || !WarmCuts.coolantOnly(input.getFluid().getFluid()))
			return true;
		return Coolants.cooling(cooling.feed.getFluid()) == Coolants.COOLANT;
	}

	public FluidTank input() {
		return input;
	}

	public FluidTank product() {
		return product;
	}

	public FluidTank gas() {
		return gas;
	}

	/** Its axis: what goes along it to its ends is the process side. */
	public Direction.Axis axis() {
		return getBlockState().getValue(SteelCondenserBlock.AXIS);
	}

	// ------------------------------------------------------------------------------------------------ its column

	/**
	 * The controller of the column whose bottom section it stands beside, looking north, east, south and west in turn;
	 * null if it stands beside none.
	 */
	@Nullable
	public BlockPos columnBase() {
		Direction side = towardColumn();
		if (side == null || !(level.getBlockEntity(worldPosition.relative(side)) instanceof ColumnSectionBlockEntity s))
			return null;
		ColumnSectionBlockEntity c = s.getControllerBE();
		return c == null ? null : c.getBlockPos();
	}

	/** The side the column it stands beside is on, the first of north, east, south and west with one; or null. */
	@Nullable
	public Direction towardColumn() {
		if (level == null)
			return null;
		for (Direction side : Direction.Plane.HORIZONTAL)
			if (level.getBlockEntity(worldPosition.relative(side)) instanceof ColumnSectionBlockEntity section
				&& !section.airColumn()) {
				ColumnSectionBlockEntity c = section.getControllerBE();
				if (c != null && c.getBlockPos().getY() == worldPosition.getY())
					return side;
			}
		return null;
	}

	/** The column it is the condenser of, which may have another beside it; null if inline. */
	@Nullable
	public ColumnSectionBlockEntity column() {
		BlockPos base = columnBase();
		if (base != null && level.getBlockEntity(base) instanceof ColumnSectionBlockEntity c
			&& worldPosition.equals(c.column().condenserPos()))
			return c;
		return null;
	}

	// ------------------------------------------------------------------------------------------------ its vapour line

	/**
	 * Where its vapour line runs ({@link VapourLine#run}), and whether it is sure of it. While its column forms again it
	 * can't tell at all ({@link #UNKNOWN}); once formed, the column has yet to look for its condenser, and until it has,
	 * the run is where it would be if this one serves.
	 */
	public record Run(List<VapourLine.Piece> pieces, boolean sure) {
		static final Run NONE = new Run(List.of(), true);
		static final Run UNKNOWN = new Run(List.of(), false);

		/** Whether it can't tell where its line runs at all, and so it may run anywhere over it. */
		public boolean unknown() {
			return !sure && pieces.isEmpty();
		}
	}

	/** The run its line was last laid along, and whether it was laid rusted ({@link VapourLine#lay}); kept unsaved. */
	List<VapourLine.Piece> laid = List.of();
	boolean laidRusted;

	/** Where its vapour line runs now: up the side of the column it serves and over into its top; nowhere if inline. */
	public Run lineRun() {
		Direction toward = towardColumn();
		if (toward == null || !(level.getBlockEntity(worldPosition.relative(toward)) instanceof ColumnSectionBlockEntity s))
			return Run.NONE;
		ColumnSectionBlockEntity c = s.getControllerBE();
		if (c == null || c.forming())
			return Run.UNKNOWN;
		BlockPos serving = c.column().condenserPos();
		if (serving != null && !serving.equals(worldPosition))
			return Run.NONE;
		return new Run(VapourLine.run(worldPosition, toward, c.getHeight()), serving != null);
	}

	/** Whether a condenser in {@code state} has rusted, and its vapour line with it. */
	public static boolean rusted(BlockState state) {
		return state.hasProperty(Patina.PROPERTY)
			&& state.getValue(Patina.PROPERTY).stage() != WeatheringCopper.WeatherState.UNAFFECTED;
	}

	// ------------------------------------------------------------------------------------------------ condensing

	/** How much faster than plain water what it cools with works: cold water twice, coolant three times; 0 if dry. */
	public float speed() {
		Coolants.Cooling with = Coolants.cooling(cooling.feed.getFluid());
		return with == null ? 0 : with.conductance() / Coolants.WATER.conductance();
	}

	/** mB it can condense or cool a tick with what it cools with now. */
	public int rate() {
		Coolants.Cooling with = Coolants.cooling(cooling.feed.getFluid());
		return with == null ? 0 : rateWith(with);
	}

	/** mB it condenses or cools a tick with {@code with} in its jacket. */
	public static int rateWith(Coolants.Cooling with) {
		return Math.round(RATE * with.conductance() / Coolants.WATER.conductance());
	}

	/** What is left of this tick's rate. */
	private int budget() {
		long now = level == null ? 0 : level.getGameTime();
		if (now != usedAt) {
			usedAt = now;
			used = 0;
		}
		return Math.max(0, rate() - used);
	}

	/** How many mB its water can take the heat of now, with room for the warm water it gives back. */
	private int coolable() {
		Coolants.Cooling with = Coolants.cooling(cooling.feed.getFluid());
		if (with == null)
			return 0;
		int room = cooling.workable(with.spent().stack(1));
		return Math.max(0, (int) ((room - owed) * CoilCondenserBlockEntity.VAPOUR_PER_MB + 1e-4));
	}

	private void spend(int mb) {
		Coolants.Cooling with = Coolants.cooling(cooling.feed.getFluid());
		used += mb;
		owed += mb / (float) CoilCondenserBlockEntity.VAPOUR_PER_MB;
		int whole = (int) owed;
		if (whole > 0 && with != null) {
			cooling.turn(whole, with.spent().stack(1));
			owed -= whole;
		}
		if (level != null)
			lastWorked = level.getGameTime();
	}

	/** How much more of {@code stack} it has room to give out. */
	public int productRoom(FluidStack stack) {
		if (stack.isEmpty() || !product.isEmpty() && !product.getFluid().isFluidEqual(stack))
			return 0;
		return product.getSpace();
	}

	/** How much of {@code vapour} it could still condense this tick, its rate, water and room allowing. */
	public int canTake(FluidStack vapour) {
		return vapour.isEmpty() ? 0 : Math.min(productRoom(vapour), Math.min(budget(), coolable()));
	}

	/** Condenses what it can of {@code vapour} this tick, its rate, water and room allowing; returns how much. */
	public int condense(FluidStack vapour) {
		int amount = Math.min(vapour.getAmount(), canTake(vapour));
		if (amount <= 0)
			return 0;
		product.fill(new FluidStack(vapour, amount), IFluidHandler.FluidAction.EXECUTE);
		spend(amount);
		return amount;
	}

	/**
	 * Gas come over from its column: it waits in the gas tank, and what has no room there escapes here as itself.
	 */
	public void takeGas(FluidStack stack) {
		int kept = gas.fill(stack, IFluidHandler.FluidAction.EXECUTE);
		int left = stack.getAmount() - kept;
		if (left <= 0)
			return;
		if (!gasPending.isEmpty() && !gasPending.isFluidEqual(stack))
			letGasGo();
		if (gasPending.isEmpty())
			gasPending = new FluidStack(stack, left);
		else
			gasPending.grow(left);
		gasLost += left;
	}

	private void letGasGo() {
		if (level instanceof ServerLevel server && !gasPending.isEmpty())
			Gases.escape(server, ventAt(), List.of(gasPending));
		gasPending = FluidStack.EMPTY;
	}

	/** {@code amount} mB of vapour it could not take: it escapes here. */
	public void vent(int amount) {
		if (amount > 0)
			ventPending += amount;
	}

	/** mB of vapour that escaped here in the last {@link Column#VENT_EVERY} ticks. */
	public int vented() {
		return vented;
	}

	/** mB of gas that escaped here in the last {@link Column#VENT_EVERY} ticks, its gas outlet full. */
	public int gasVented() {
		return gasVented;
	}

	/** Over its top, where what it cannot take escapes. */
	public Vec3 ventAt() {
		return Vec3.atCenterOf(worldPosition).add(0, 0.6, 0);
	}

	@Override
	public void tick() {
		super.tick();
		if (!(level instanceof ServerLevel server))
			return;
		VapourLine.lay(this, server);
		coolInline();
		if (level.getGameTime() % Column.VENT_EVERY == 0) {
			if (vented != ventPending || gasVented != gasLost)
				changed();
			vented = ventPending;
			gasVented = gasLost;
			if (ventPending > 0)
				SolventVapourCloud.release(server, ventAt(), ventPending);
			letGasGo();
			ventPending = gasLost = 0;
		}
		if (syncQueued && level.getGameTime() % 10 == 0) {
			syncQueued = false;
			sendData();
		}
	}

	/** A warm cut piped in cooled into its plain form, as fast as its rate and water allow. */
	private void coolInline() {
		if (input.isEmpty() || !coldEnough())
			return;
		if (fumes(input.getFluid())) {
			settleFumes();
			return;
		}
		FluidStack cooled = WarmCuts.cool(input.getFluid());
		int amount = Math.min(input.getFluidAmount(), Math.min(productRoom(cooled), Math.min(budget(), coolable())));
		if (amount <= 0)
			return;
		input.drain(amount, IFluidHandler.FluidAction.EXECUTE);
		product.fill(new FluidStack(cooled, amount), IFluidHandler.FluidAction.EXECUTE);
		spend(amount);
	}

	/**
	 * Arsenic fumes piped in settle on its cold tubes as white arsenic, a powder, one for every
	 * {@link #FUMES_PER_WHITE_ARSENIC} mB, as fast as its rate and water allow, until a stack of it waits to be taken.
	 */
	private void settleFumes() {
		ItemStack held = dust.getStackInSlot(0);
		int room = (WHITE_ARSENIC_HELD - held.getCount()) * FUMES_PER_WHITE_ARSENIC - settled;
		int amount = Math.min(input.getFluidAmount(), Math.min(room, Math.min(budget(), coolable())));
		if (amount <= 0)
			return;
		input.drain(amount, IFluidHandler.FluidAction.EXECUTE);
		spend(amount);
		settled += amount;
		int made = settled / FUMES_PER_WHITE_ARSENIC;
		if (made > 0) {
			settled -= made * FUMES_PER_WHITE_ARSENIC;
			dust.setStackInSlot(0, new ItemStack(ModOldMetals.WHITE_ARSENIC.get(), held.getCount() + made));
		}
		changed();
	}

	/** Takes out the white arsenic it settled, for a player's hand; empty if there is none. */
	public ItemStack takeDust() {
		ItemStack out = dust.getStackInSlot(0);
		dust.setStackInSlot(0, ItemStack.EMPTY);
		return out;
	}

	// ------------------------------------------------------------------------------------------------ pipes

	@Nonnull
	@Override
	public <T> LazyOptional<T> getCapability(@Nonnull Capability<T> cap, @Nullable Direction side) {
		if (cap == ForgeCapabilities.FLUID_HANDLER)
			return (side == null || side.getAxis() == axis() ? ends : jacket).cast();
		if (cap == ForgeCapabilities.ITEM_HANDLER)
			return dustOut.cast();
		return super.getCapability(cap, side);
	}

	@Override
	public void invalidateCaps() {
		super.invalidateCaps();
		jacket.invalidate();
		ends.invalidate();
		dustOut.invalidate();
	}

	/** The white arsenic it settled, for a funnel or hopper to take out; nothing goes in. */
	private class DustOut implements IItemHandler {
		@Override
		public int getSlots() {
			return 1;
		}

		@Nonnull
		@Override
		public ItemStack getStackInSlot(int slot) {
			return dust.getStackInSlot(slot);
		}

		@Nonnull
		@Override
		public ItemStack insertItem(int slot, @Nonnull ItemStack stack, boolean simulate) {
			return stack;
		}

		@Nonnull
		@Override
		public ItemStack extractItem(int slot, int amount, boolean simulate) {
			return dust.extractItem(slot, amount, simulate);
		}

		@Override
		public int getSlotLimit(int slot) {
			return WHITE_ARSENIC_HELD;
		}

		@Override
		public boolean isItemValid(int slot, @Nonnull ItemStack stack) {
			return false;
		}
	}

	/** Its ends: what it condensed or cooled out; a warm cut in, inline. */
	private class Ends implements IFluidHandler {
		@Override
		public int getTanks() {
			return 3;
		}

		@Nonnull
		@Override
		public FluidStack getFluidInTank(int tank) {
			return (tank == 0 ? input : tank == 1 ? product : gas).getFluid();
		}

		@Override
		public int getTankCapacity(int tank) {
			return CAPACITY;
		}

		@Override
		public boolean isFluidValid(int tank, @Nonnull FluidStack stack) {
			return tank == 0 && takesInline(stack) && column() == null;
		}

		@Override
		public int fill(FluidStack resource, FluidAction action) {
			if (!takesInline(resource) || column() != null)
				return 0;
			return input.fill(resource, action);
		}

		/** What it condensed or cooled, and the gas that came over with it, both drawn off at its ends. */
		@Nonnull
		@Override
		public FluidStack drain(FluidStack resource, FluidAction action) {
			return gas.getFluid().isFluidEqual(resource) ? gas.drain(resource, action) : product.drain(resource, action);
		}

		@Nonnull
		@Override
		public FluidStack drain(int maxDrain, FluidAction action) {
			// the liquid first: it holds the column up if it is not drawn, and the gas never does
			return product.isEmpty() ? gas.drain(maxDrain, action) : product.drain(maxDrain, action);
		}
	}

	@Override
	protected AABB createRenderBoundingBox() {
		// the vapour line, up the column's side and over into its top
		return new AABB(worldPosition).inflate(1, 0, 1).expandTowards(0, Column.MAX_HEIGHT + 1, 0);
	}

	// ------------------------------------------------------------------------------------------------ saving

	@Override
	protected void write(CompoundTag tag, boolean clientPacket) {
		super.write(tag, clientPacket);
		cooling.write(tag);
		tag.put("Input", input.writeToNBT(new CompoundTag()));
		tag.put("Product", product.writeToNBT(new CompoundTag()));
		tag.put("Gas", gas.writeToNBT(new CompoundTag()));
		tag.put("Dust", dust.serializeNBT());
		tag.putInt("Settled", settled);
		tag.put("GasPending", gasPending.writeToNBT(new CompoundTag()));
		tag.putInt("GasLost", gasLost);
		tag.putFloat("Owed", owed);
		tag.putInt("VentPending", ventPending);
		tag.putInt("Vented", vented);
		tag.putInt("GasVented", gasVented);
		tag.putLong("LastWorked", lastWorked);
	}

	@Override
	protected void read(CompoundTag tag, boolean clientPacket) {
		super.read(tag, clientPacket);
		cooling.read(tag);
		input.readFromNBT(tag.getCompound("Input"));
		product.readFromNBT(tag.getCompound("Product"));
		gas.readFromNBT(tag.getCompound("Gas"));
		dust.deserializeNBT(tag.getCompound("Dust"));
		settled = tag.getInt("Settled");
		gasPending = FluidStack.loadFluidStackFromNBT(tag.getCompound("GasPending"));
		gasLost = tag.getInt("GasLost");
		owed = tag.getFloat("Owed");
		ventPending = tag.getInt("VentPending");
		vented = tag.getInt("Vented");
		gasVented = tag.getInt("GasVented");
		lastWorked = tag.getLong("LastWorked");
	}

	// ------------------------------------------------------------------------------------------------ goggles

	private static MutableComponent lang(String key, Object... args) {
		return Component.translatable("esoterra_core.goggles.steel_condenser." + key, args);
	}

	@Override
	public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
		tooltip.add(Column.line(getBlockState().getBlock().getName()));
		boolean serving = column() != null;
		tooltip.add(Column.line(lang(serving ? "column" : "inline").withStyle(ChatFormatting.GRAY)));
		String state;
		if (speed() <= 0)
			state = "dry";
		else if (!coldEnough())
			state = "needs_coolant";
		else if (coolable() == 0)
			state = "warm_full";
		else if (product.getSpace() == 0)
			state = "full";
		else if (level != null && level.getGameTime() - lastWorked < 20)
			state = "working";
		else
			state = "ready";
		boolean fine = state.equals("working") || state.equals("ready");
		tooltip.add(Column.line(lang(state).withStyle(fine ? ChatFormatting.GREEN : ChatFormatting.GOLD)));
		if (speed() > 0)
			tooltip.add(Column.line(lang("rate", rate()).withStyle(ChatFormatting.GRAY)));
		if (vented > 0)
			tooltip.add(Column.line(lang("venting", vented).withStyle(ChatFormatting.RED)));
		if (gasVented > 0)
			tooltip.add(Column.line(lang("gas_venting", gasVented).withStyle(ChatFormatting.RED)));
		cooling.addGoggleLines(tooltip);
		for (FluidTank tank : new FluidTank[] { input, product, gas })
			if (!tank.isEmpty())
				tooltip.add(Column.line(lang("holding", tank.getFluid().getDisplayName(), tank.getFluidAmount(),
					tank.getCapacity()).withStyle(ChatFormatting.GRAY)));
		ItemStack white = dust.getStackInSlot(0);
		if (!white.isEmpty())
			tooltip.add(Column.line(lang("settled", white.getCount(), white.getHoverName())
				.withStyle(white.getCount() >= WHITE_ARSENIC_HELD ? ChatFormatting.GOLD : ChatFormatting.GRAY)));
		return true;
	}
}
