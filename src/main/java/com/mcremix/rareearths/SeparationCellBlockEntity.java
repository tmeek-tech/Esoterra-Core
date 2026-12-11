package com.mcremix.rareearths;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

import com.mcremix.fluids.Chemical;
import com.simibubi.create.AllSoundEvents;
import com.simibubi.create.api.connectivity.ConnectivityHandler;
import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.content.kinetics.mixer.MechanicalMixerBlockEntity;
import com.simibubi.create.foundation.blockEntity.IMultiBlockEntityContainer;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.IFluidTank;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.templates.FluidTank;

/**
 * One cell of a separation bank (0.129.0, the element goal's eighth stage, card 71's pick). Cells set end to end along
 * their axis join as Create's tanks do ({@link ConnectivityHandler}), up to {@link #MAX_LENGTH} in a row, and the row
 * is a bank: its controller, the cell at its west or north end, keeps the liquor waiting to be parted (its feed,
 * {@link #FEED_PER_CELL} a cell) and runs the passes. Every cell keeps its own {@link #SOLVENT solvent}, the extractant
 * floating on the liquor, and its own outlet, where what the bank parts out at that cell gathers to be drained.
 * <p>
 * A pass runs when the feed holds a pass's worth of a liquor the bank can part ({@link SeparatingRecipe}), a Mechanical
 * Mixer turns over every cell (two blocks up, as over a basin), every cell holds at least {@link #SOLVENT_NEEDED} of
 * solvent, and every outlet the pass fills has room. Every mixer dips in at once, and when the slowest has stirred its
 * time the pass's liquor is gone from the feed and each result is in its outlet, counted from the end the liquor was put
 * in at: liquor goes in only at an end cell, and the bank remembers which end. A result whose outlet lies past the far
 * end goes on with the spent liquor and is lost. The solvent is kept and used again, all but a millibucket lost for each
 * {@link #LIQUOR_PER_SOLVENT_LOST} of liquor run (card 72's pick), so a bank is topped up now and then.
 * <p>
 * While a liquor is parted, every cell's lower layer shows the band of it that cell holds, the colours of the elements
 * in turn along the row, under the paler solvent; a cell's outlet shows by itself once the bank stops.
 */
public class SeparationCellBlockEntity extends SmartBlockEntity
	implements IMultiBlockEntityContainer.Fluid, IHaveGoggleInformation {
	/** The most cells in one bank. */
	public static final int MAX_LENGTH = 32;
	/** Liquor the feed holds for each cell of the bank, in millibuckets. */
	public static final int FEED_PER_CELL = 1000;
	/** Solvent one cell holds, in millibuckets. */
	public static final int SOLVENT = 250;
	/** The least solvent every cell must hold for the bank to run. */
	public static final int SOLVENT_NEEDED = 125;
	/** What one cell's outlet holds, in millibuckets. */
	public static final int OUTLET = 1000;
	/** Liquor run through the bank for each millibucket of solvent it loses (card 72's pick). */
	public static final int LIQUOR_PER_SOLVENT_LOST = 1000;
	/** Ticks between looks over an idle bank. */
	private static final int CHECK_EVERY = 10;

	/** What a bank is doing, as its goggles say. */
	public enum Status {
		IDLE, UNKNOWN, WAITING, NO_MIXERS, NO_SOLVENT, OUTLET_FULL, RUNNING
	}

	@Nullable
	protected BlockPos controller;
	@Nullable
	protected BlockPos lastKnownPos;
	/** True until it has looked for a bank to join: set fresh, so a bank placed from a structure forms too. */
	protected boolean updateConnectivity = true;
	protected int length = 1;

	// ------------------------------------------------------------------------------------------------ every cell's own

	private final FluidTank outlet = new FluidTank(OUTLET) {
		@Override
		protected void onContentsChanged() {
			changed();
		}
	};
	/** Solvent in this cell, in millibuckets: always the extractant. */
	private int solvent;
	/** The band of liquor this cell holds while the bank parts one, set by the controller; drawn under the solvent. */
	private FluidStack band = FluidStack.EMPTY;
	/** Whether the client is behind: sent at most every few ticks, as pipes fill a little every tick. */
	private boolean needsSync;
	private int syncIn;

	// ------------------------------------------------------------------------------------------------ the controller's

	private final FluidTank feed = new FluidTank(FEED_PER_CELL) {
		@Override
		protected void onContentsChanged() {
			changed();
		}
	};
	/** Whether the liquor goes in at the bank's east or south end: outlets are counted from that end. */
	private boolean liquorFromHigh;
	private int passTicks;
	private int passLength;
	@Nullable
	private ResourceLocation passRecipe;
	/** Liquor run since the bank last lost a millibucket of solvent. */
	private int liquorRun;
	private Status status = Status.IDLE;
	/** The cell, count or amount the status names. */
	private int statusArg;
	private int checkIn;

	private LazyOptional<IFluidHandler> port = LazyOptional.of(Port::new);

	public SeparationCellBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	@Override
	public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
	}

	private void changed() {
		setChanged();
		needsSync = true;
	}

	// ------------------------------------------------------------------------------------------------ joining

	public void updateConnectivity() {
		updateConnectivity = false;
		if (level == null || level.isClientSide || !isController())
			return;
		ConnectivityHandler.formMulti(this);
	}

	@Override
	public void tick() {
		super.tick();
		if (lastKnownPos == null)
			lastKnownPos = getBlockPos();
		else if (!lastKnownPos.equals(worldPosition)) {
			// carried by a contraption: it joins again where it lands
			removeController(true);
			lastKnownPos = worldPosition;
			return;
		}
		if (updateConnectivity)
			updateConnectivity();
		if (level == null || level.isClientSide)
			return;
		if (isController())
			bankTick();
		if (needsSync && ++syncIn >= 4) {
			syncIn = 0;
			needsSync = false;
			sendData();
		}
	}

	@Override
	public BlockPos getController() {
		return isController() ? worldPosition : controller;
	}

	@Override
	public boolean isController() {
		return controller == null || controller.equals(worldPosition);
	}

	@Nullable
	@SuppressWarnings("unchecked")
	@Override
	public SeparationCellBlockEntity getControllerBE() {
		if (isController())
			return this;
		if (level == null)
			return null;
		BlockEntity be = level.getBlockEntity(controller);
		return be instanceof SeparationCellBlockEntity cell ? cell : null;
	}

	@Override
	public void setController(BlockPos pos) {
		if (level == null || level.isClientSide && !isVirtual())
			return;
		if (pos.equals(controller))
			return;
		controller = pos;
		passTicks = 0;
		passRecipe = null;
		setChanged();
		sendData();
	}

	@Override
	public void removeController(boolean keepContents) {
		if (level == null || level.isClientSide)
			return;
		updateConnectivity = true;
		if (!keepContents)
			setTankSize(0, 1);
		controller = null;
		length = 1;
		passTicks = 0;
		passRecipe = null;
		band = FluidStack.EMPTY;
		setChanged();
		sendData();
	}

	@Override
	public BlockPos getLastKnownPos() {
		return lastKnownPos;
	}

	@Override
	public void preventConnectivityUpdate() {
		updateConnectivity = false;
	}

	@Override
	public void notifyMultiUpdated() {
		checkIn = 1;
		setChanged();
		sendData();
	}

	@Override
	public Direction.Axis getMainConnectionAxis() {
		BlockState state = getBlockState();
		return state.hasProperty(SeparationCellBlock.AXIS) ? state.getValue(SeparationCellBlock.AXIS) : Direction.Axis.X;
	}

	@Override
	public int getMaxLength(Direction.Axis longAxis, int width) {
		return longAxis == Direction.Axis.Y ? 1 : MAX_LENGTH;
	}

	@Override
	public int getMaxWidth() {
		return 1;
	}

	@Override
	public int getHeight() {
		return length;
	}

	@Override
	public void setHeight(int height) {
		this.length = height;
	}

	@Override
	public int getWidth() {
		return 1;
	}

	@Override
	public void setWidth(int width) {
	}

	// the feed, which Create's joining merges, splits and hands on as it does a tank's fluid

	@Override
	public boolean hasTank() {
		return true;
	}

	@Override
	public int getTankSize(int tank) {
		return FEED_PER_CELL;
	}

	@Override
	public void setTankSize(int tank, int blocks) {
		feed.setCapacity(Math.max(1, blocks) * FEED_PER_CELL);
		int over = feed.getFluidAmount() - feed.getCapacity();
		if (over > 0)
			feed.drain(over, IFluidHandler.FluidAction.EXECUTE);
	}

	@Override
	public IFluidTank getTank(int tank) {
		return feed;
	}

	@Override
	public FluidStack getFluid(int tank) {
		return feed.getFluid().copy();
	}

	// ------------------------------------------------------------------------------------------------ the bank

	/** The bank's length in cells (the controller's, as every cell is told it). */
	public int length() {
		return length;
	}

	/** The liquor waiting in the bank: the controller's feed. */
	public FluidStack feedFluid() {
		return feed.getFluid();
	}

	public int feedCapacity() {
		return feed.getCapacity();
	}

	public FluidStack outletFluid() {
		return outlet.getFluid();
	}

	public int solvent() {
		return solvent;
	}

	/** The band of liquor it holds while its bank parts one, or nothing. */
	public FluidStack band() {
		return band;
	}

	/**
	 * Sets what a Ponder scene shows the cell holding: its band of liquor, its solvent and what its outlet has
	 * gathered. A Ponder level is a client's, where no bank ever runs a pass, so the scene draws one itself.
	 */
	public void showInPonder(FluidStack band, int solvent, FluidStack outlet) {
		this.band = band.copy();
		this.solvent = solvent;
		this.outlet.setFluid(outlet.copy());
	}

	public Status status() {
		return status;
	}

	public int statusArg() {
		return statusArg;
	}

	/** Whether a pass is running: the client draws its mixers' dip, the server counts it down. */
	public boolean running() {
		return passTicks > 0;
	}

	/** The solvent cells are filled with: the extractant. */
	public static boolean isSolvent(FluidStack stack) {
		return !stack.isEmpty() && stack.getFluid().isSame(Chemical.EXTRACTANT.fluid());
	}

	/** Its place in its bank counted from the controller, from 0; -1 if it is not in the controller's row. */
	int offset() {
		SeparationCellBlockEntity c = getControllerBE();
		if (c == null)
			return -1;
		Direction along = Direction.get(Direction.AxisDirection.POSITIVE, c.getMainConnectionAxis());
		BlockPos d = worldPosition.subtract(c.worldPosition);
		int o = d.get(along.getAxis());
		return o < 0 || o >= c.length || !d.equals(BlockPos.ZERO.relative(along, o)) ? -1 : o;
	}

	/** Its cell number counted from 1 at the liquor end, or 0 if it is in no bank. */
	public int fromLiquorEnd() {
		SeparationCellBlockEntity c = getControllerBE();
		int o = offset();
		if (c == null || o < 0)
			return 0;
		return c.liquorFromHigh ? c.length - o : o + 1;
	}

	/** Whether it is at an end of its bank, where liquor goes in. */
	public boolean atEnd() {
		SeparationCellBlockEntity c = getControllerBE();
		int o = offset();
		return c != null && (o == 0 || o == c.length - 1);
	}

	/**
	 * The bank's cells from the controller along its axis, every one of them; an empty list if a cell's block entity is
	 * missing, as for a tick while a bank forms or a chunk loads.
	 */
	List<SeparationCellBlockEntity> cells() {
		List<SeparationCellBlockEntity> cells = new ArrayList<>(length);
		if (level == null)
			return cells;
		Direction along = Direction.get(Direction.AxisDirection.POSITIVE, getMainConnectionAxis());
		for (int i = 0; i < length; i++) {
			BlockPos at = worldPosition.relative(along, i);
			if (!level.isLoaded(at) || !(level.getBlockEntity(at) instanceof SeparationCellBlockEntity cell)
				|| cell != this && !worldPosition.equals(cell.controller))
				return List.of();
			cells.add(cell);
		}
		return cells;
	}

	/** Cell {@code n} counted from 1 at the liquor end, of the bank's cells as {@link #cells} lists them. */
	private SeparationCellBlockEntity cell(List<SeparationCellBlockEntity> cells, int n) {
		return cells.get(liquorFromHigh ? cells.size() - n : n - 1);
	}

	/** The Mechanical Mixer turning over it, two blocks up as over a basin, if one turns there. */
	@Nullable
	MechanicalMixerBlockEntity mixer() {
		if (level == null)
			return null;
		BlockEntity be = level.getBlockEntity(worldPosition.above(2));
		return be instanceof MechanicalMixerBlockEntity mixer && mixer.getSpeed() != 0
			&& mixer.isSpeedRequirementFulfilled() ? mixer : null;
	}

	/** The recipe the bank's liquor is parted by, if any. */
	public Optional<SeparatingRecipe> recipe() {
		SeparationCellBlockEntity c = getControllerBE();
		return c == null ? Optional.empty() : SeparatingRecipe.of(level, c.feed.getFluid());
	}

	private void bankTick() {
		if (passTicks > 0) {
			if (--passTicks == 0)
				finishPass();
			return;
		}
		if (--checkIn > 0)
			return;
		checkIn = CHECK_EVERY;
		check();
	}

	/**
	 * Looks the bank over, says what it lacks, and starts a pass if it lacks nothing. A bank that can't run settles: its
	 * bands go, and each cell shows what its outlet holds (a full one, say, which stops it).
	 */
	private void check() {
		List<SeparationCellBlockEntity> cells = cells();
		if (cells.isEmpty())
			return;
		SeparatingRecipe recipe = SeparatingRecipe.of(level, feed.getFluid()).orElse(null);
		if (recipe == null) {
			stall(feed.isEmpty() ? Status.IDLE : Status.UNKNOWN, 0, cells);
			return;
		}
		if (feed.getFluidAmount() < recipe.amount()) {
			stall(Status.WAITING, recipe.amount(), cells);
			return;
		}
		int missing = 0;
		float slowest = Float.MAX_VALUE;
		for (SeparationCellBlockEntity cell : cells) {
			MechanicalMixerBlockEntity mixer = cell.mixer();
			if (mixer == null)
				missing++;
			else
				slowest = Math.min(slowest, Math.abs(mixer.getSpeed()));
		}
		if (missing > 0) {
			stall(Status.NO_MIXERS, missing, cells);
			return;
		}
		for (int n = 1; n <= cells.size(); n++)
			if (cell(cells, n).solvent < SOLVENT_NEEDED) {
				stall(Status.NO_SOLVENT, n, cells);
				return;
			}
		for (int i = 0; i < recipe.results(); i++) {
			int n = recipe.outlet(i);
			if (n > cells.size())
				break;
			FluidStack out = recipe.result(i);
			if (cell(cells, n).outlet.fill(out, IFluidHandler.FluidAction.SIMULATE) < out.getAmount()) {
				stall(Status.OUTLET_FULL, n, cells);
				return;
			}
		}
		passRecipe = recipe.getId();
		passLength = passTicks = passTime(slowest);
		for (SeparationCellBlockEntity cell : cells) {
			MechanicalMixerBlockEntity mixer = cell.mixer();
			if (mixer != null) {
				mixer.startProcessingBasin();
				mixer.sendData();
			}
		}
		setBands(recipe, cells);
		setStatus(Status.RUNNING, 0);
		AllSoundEvents.MIXING.playOnServer(level, cells.get(cells.size() / 2).worldPosition, .5f, 1);
		sendData();
	}

	/**
	 * Ticks a pass takes with the slowest mixer at {@code rpm}: as long as a Mechanical Mixer takes over a basin of a
	 * recipe of ordinary length, its whisk's dip and rise and its stirring between.
	 */
	public static int passTime(float rpm) {
		int stir = Mth.clamp(Mth.log2((int) (512 / Math.max(rpm, 1))) * 15 + 1, 1, 512);
		return 40 + stir;
	}

	/** The pass's end: its liquor taken from the feed, each result into its outlet, a little solvent lost. */
	private void finishPass() {
		ResourceLocation id = passRecipe;
		passRecipe = null;
		checkIn = 1;
		if (id == null || level == null)
			return;
		SeparatingRecipe recipe = level.getRecipeManager().byKey(id).filter(SeparatingRecipe.class::isInstance)
			.map(SeparatingRecipe.class::cast).orElse(null);
		if (recipe == null || !recipe.takes(feed.getFluid()) || feed.getFluidAmount() < recipe.amount())
			return;
		List<SeparationCellBlockEntity> cells = cells();
		if (cells.isEmpty())
			return;
		feed.drain(recipe.amount(), IFluidHandler.FluidAction.EXECUTE);
		for (int i = 0; i < recipe.results(); i++) {
			int n = recipe.outlet(i);
			if (n > cells.size())
				break;
			cell(cells, n).outlet.fill(recipe.result(i), IFluidHandler.FluidAction.EXECUTE);
		}
		liquorRun += recipe.amount();
		while (liquorRun >= LIQUOR_PER_SOLVENT_LOST) {
			liquorRun -= LIQUOR_PER_SOLVENT_LOST;
			SeparationCellBlockEntity fullest = cells.get(0);
			for (SeparationCellBlockEntity cell : cells)
				if (cell.solvent > fullest.solvent)
					fullest = cell;
			if (fullest.solvent > 0) {
				fullest.solvent--;
				fullest.changed();
			}
		}
		changed();
	}

	private void stall(Status status, int arg, List<SeparationCellBlockEntity> cells) {
		setStatus(status, arg);
		setBands(null, cells);
	}

	private void setStatus(Status status, int arg) {
		if (this.status == status && statusArg == arg)
			return;
		this.status = status;
		this.statusArg = arg;
		changed();
	}

	/**
	 * Sets every cell's band from {@code recipe}: the cells up to the first outlet hold the first result, those after it
	 * up to the second the second, and so on, the cells past the last outlet the spent liquor; none without a recipe.
	 */
	private void setBands(@Nullable SeparatingRecipe recipe, List<SeparationCellBlockEntity> cells) {
		for (int n = 1; n <= cells.size(); n++) {
			FluidStack band = FluidStack.EMPTY;
			if (recipe != null) {
				band = new FluidStack(Fluids.WATER, 1);
				for (int i = 0; i < recipe.results(); i++)
					if (n <= recipe.outlet(i)) {
						band = recipe.result(i);
						break;
					}
			}
			SeparationCellBlockEntity cell = cell(cells, n);
			if (!cell.band.isFluidEqual(band) || cell.band.isEmpty() != band.isEmpty()) {
				cell.band = band;
				cell.changed();
			}
		}
	}

	/**
	 * Takes up to {@code amount} of solvent poured into any cell of the bank and shares it out as water finds its level:
	 * the emptiest cells first, until all are level, then all alike. Returns how much it took.
	 */
	int fillSolvent(int amount, IFluidHandler.FluidAction action) {
		List<SeparationCellBlockEntity> cells = cells();
		int room = 0;
		for (SeparationCellBlockEntity cell : cells)
			room += SOLVENT - cell.solvent;
		int fill = Math.min(amount, room);
		if (fill <= 0 || action.simulate())
			return Math.max(0, fill);
		// the highest level every cell can be brought up to with what is poured in
		int low = 0, high = SOLVENT;
		while (low < high) {
			int mid = (low + high + 1) / 2;
			if (needed(cells, mid) <= fill)
				low = mid;
			else
				high = mid - 1;
		}
		int rest = fill - needed(cells, low);
		for (SeparationCellBlockEntity cell : cells) {
			int to = Math.max(cell.solvent, low);
			if (to == low && low < SOLVENT && rest > 0) {
				to++;
				rest--;
			}
			if (to != cell.solvent) {
				cell.solvent = to;
				cell.changed();
			}
		}
		return fill;
	}

	private static int needed(List<SeparationCellBlockEntity> cells, int level) {
		int needed = 0;
		for (SeparationCellBlockEntity cell : cells)
			needed += Math.max(0, level - cell.solvent);
		return needed;
	}

	/** Takes liquor poured into this cell, if it is at an end of its bank, into the bank's feed. */
	private int fillLiquor(FluidStack resource, IFluidHandler.FluidAction action) {
		SeparationCellBlockEntity c = getControllerBE();
		if (c == null || level == null || !atEnd() || SeparatingRecipe.of(level, resource).isEmpty())
			return 0;
		int filled = c.feed.fill(resource, action);
		if (filled > 0 && action.execute() && c.length > 1) {
			boolean high = offset() == c.length - 1;
			if (c.liquorFromHigh != high) {
				c.liquorFromHigh = high;
				c.checkIn = 1;
				c.changed();
			}
		}
		return filled;
	}

	// ------------------------------------------------------------------------------------------------ pipes

	@Nonnull
	@Override
	public <T> LazyOptional<T> getCapability(@Nonnull Capability<T> cap, @Nullable Direction side) {
		if (cap == ForgeCapabilities.FLUID_HANDLER) {
			// Create's joining drops a bank's old handler as it splits: a fresh one stands in
			if (!port.isPresent())
				port = LazyOptional.of(Port::new);
			return port.cast();
		}
		return super.getCapability(cap, side);
	}

	@Override
	public void invalidateCaps() {
		super.invalidateCaps();
		port.invalidate();
	}

	/**
	 * What a pipe, pump or bucket works with on any side of a cell: its outlet, drained; solvent, poured in anywhere
	 * and shared out over the bank; and liquor, poured in at either end.
	 */
	private class Port implements IFluidHandler {
		@Override
		public int getTanks() {
			return 3;
		}

		@Nonnull
		@Override
		public FluidStack getFluidInTank(int tank) {
			return switch (tank) {
				case 0 -> outlet.getFluid();
				case 1 -> solvent > 0 ? Chemical.EXTRACTANT.stack(solvent) : FluidStack.EMPTY;
				default -> {
					SeparationCellBlockEntity c = getControllerBE();
					yield c == null ? FluidStack.EMPTY : c.feed.getFluid();
				}
			};
		}

		@Override
		public int getTankCapacity(int tank) {
			return switch (tank) {
				case 0 -> OUTLET;
				case 1 -> SOLVENT;
				default -> {
					SeparationCellBlockEntity c = getControllerBE();
					yield c == null ? 0 : c.feed.getCapacity();
				}
			};
		}

		@Override
		public boolean isFluidValid(int tank, @Nonnull FluidStack stack) {
			return tank == 1 ? isSolvent(stack) : tank == 2 && SeparatingRecipe.of(level, stack).isPresent();
		}

		@Override
		public int fill(FluidStack resource, FluidAction action) {
			if (resource.isEmpty())
				return 0;
			if (isSolvent(resource)) {
				SeparationCellBlockEntity c = getControllerBE();
				return c == null ? 0 : c.fillSolvent(resource.getAmount(), action);
			}
			return fillLiquor(resource, action);
		}

		@Nonnull
		@Override
		public FluidStack drain(FluidStack resource, FluidAction action) {
			return outlet.drain(resource, action);
		}

		@Nonnull
		@Override
		public FluidStack drain(int maxDrain, FluidAction action) {
			return outlet.drain(maxDrain, action);
		}
	}

	// ------------------------------------------------------------------------------------------------ saving

	@Override
	protected void write(CompoundTag tag, boolean clientPacket) {
		if (updateConnectivity)
			tag.putBoolean("Uninitialized", true);
		if (lastKnownPos != null)
			tag.put("LastKnownPos", NbtUtils.writeBlockPos(lastKnownPos));
		if (!isController())
			tag.put("Controller", NbtUtils.writeBlockPos(controller));
		tag.putInt("Length", length);
		tag.put("Feed", feed.writeToNBT(new CompoundTag()));
		tag.putInt("FeedCapacity", feed.getCapacity());
		tag.put("Outlet", outlet.writeToNBT(new CompoundTag()));
		tag.putInt("Solvent", solvent);
		if (!band.isEmpty())
			tag.putString("Band", BuiltInRegistries.FLUID.getKey(band.getFluid()).toString());
		if (liquorFromHigh)
			tag.putBoolean("LiquorFromHigh", true);
		tag.putInt("Pass", passTicks);
		tag.putInt("PassLength", passLength);
		if (passRecipe != null)
			tag.putString("PassRecipe", passRecipe.toString());
		tag.putInt("LiquorRun", liquorRun);
		tag.putString("Status", status.name());
		tag.putInt("StatusArg", statusArg);
		super.write(tag, clientPacket);
	}

	@Override
	protected void read(CompoundTag tag, boolean clientPacket) {
		super.read(tag, clientPacket);
		updateConnectivity = tag.contains("Uninitialized");
		controller = null;
		lastKnownPos = null;
		if (tag.contains("LastKnownPos"))
			lastKnownPos = NbtUtils.readBlockPos(tag.getCompound("LastKnownPos"));
		if (tag.contains("Controller"))
			controller = NbtUtils.readBlockPos(tag.getCompound("Controller"));
		length = Mth.clamp(tag.getInt("Length"), 1, MAX_LENGTH);
		feed.setCapacity(Math.max(FEED_PER_CELL, tag.getInt("FeedCapacity")));
		feed.readFromNBT(tag.getCompound("Feed"));
		outlet.readFromNBT(tag.getCompound("Outlet"));
		solvent = Mth.clamp(tag.getInt("Solvent"), 0, SOLVENT);
		band = FluidStack.EMPTY;
		if (tag.contains("Band")) {
			net.minecraft.world.level.material.Fluid fluid = BuiltInRegistries.FLUID.get(new ResourceLocation(tag.getString("Band")));
			if (fluid != Fluids.EMPTY)
				band = new FluidStack(fluid, 1);
		}
		liquorFromHigh = tag.getBoolean("LiquorFromHigh");
		passTicks = tag.getInt("Pass");
		passLength = tag.getInt("PassLength");
		passRecipe = tag.contains("PassRecipe") ? ResourceLocation.tryParse(tag.getString("PassRecipe")) : null;
		liquorRun = tag.getInt("LiquorRun");
		try {
			status = Status.valueOf(tag.getString("Status"));
		} catch (IllegalArgumentException e) {
			status = Status.IDLE;
		}
		statusArg = tag.getInt("StatusArg");
	}

	// ------------------------------------------------------------------------------------------------ goggles

	@Override
	public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
		SeparationCellBlockEntity c = getControllerBE();
		if (c == null)
			return false;
		tooltip.add(line(c.length == 1 ? lang("alone") : lang("bank", c.length)).withStyle(ChatFormatting.GRAY));
		FluidStack liquor = c.feed.getFluid();
		tooltip.add(line(switch (c.status) {
			case IDLE -> lang("idle").withStyle(ChatFormatting.GRAY);
			case UNKNOWN -> lang("unknown", liquor.getDisplayName()).withStyle(ChatFormatting.RED);
			case WAITING -> lang("waiting", c.statusArg).withStyle(ChatFormatting.GOLD);
			case NO_MIXERS -> (c.statusArg == 1 ? lang("no_mixer") : lang("no_mixers", c.statusArg))
				.withStyle(ChatFormatting.RED);
			case NO_SOLVENT -> lang("no_solvent", c.statusArg).withStyle(ChatFormatting.RED);
			case OUTLET_FULL -> lang("outlet_full", c.statusArg).withStyle(ChatFormatting.GOLD);
			case RUNNING -> lang("running", liquor.getDisplayName()).withStyle(ChatFormatting.GREEN);
		}));
		if (!liquor.isEmpty())
			tooltip.add(line(lang("liquor", liquor.getAmount(), c.feed.getCapacity(), liquor.getDisplayName())
				.withStyle(ChatFormatting.GRAY)));
		int n = fromLiquorEnd();
		if (n > 0 && c.length > 1)
			tooltip.add(line(lang("cell", n).withStyle(ChatFormatting.GRAY)));
		tooltip.add(line(lang("solvent", solvent, SOLVENT).withStyle(ChatFormatting.GRAY)));
		Optional<SeparatingRecipe> recipe = SeparatingRecipe.of(level, liquor);
		if (recipe.isPresent())
			for (int i = 0; i < recipe.get().results(); i++)
				if (recipe.get().outlet(i) == n)
					tooltip.add(line(lang("outlet_for", recipe.get().result(i).getDisplayName())
						.withStyle(ChatFormatting.AQUA)));
		if (!outlet.isEmpty())
			tooltip.add(line(lang("outlet", outlet.getFluidAmount(), OUTLET, outlet.getFluid().getDisplayName())
				.withStyle(ChatFormatting.GRAY)));
		if (recipe.isPresent() && recipe.get().cells() > c.length) {
			MutableComponent lost = Component.empty();
			List<FluidStack> lostResults = recipe.get().lost(c.length);
			for (int i = 0; i < lostResults.size(); i++)
				lost.append(i == 0 ? Component.empty() : Component.literal(", ")).append(lostResults.get(i).getDisplayName());
			tooltip.add(line(lang("lost", lost).withStyle(ChatFormatting.GOLD)));
			tooltip.add(line(lang("lost_cells", recipe.get().cells()).withStyle(ChatFormatting.GRAY)));
		}
		return true;
	}

	private static MutableComponent line(Component text) {
		return Component.literal("    ").append(text);
	}

	private static MutableComponent lang(String key, Object... args) {
		return Component.translatable("esoterra_core.goggles.separation_cell." + key, args);
	}
}
