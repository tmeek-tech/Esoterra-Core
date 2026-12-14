package com.mcremix.kiln;

import java.util.Arrays;
import java.util.List;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

import com.mcremix.moon.Moon;
import com.mcremix.electrolysis.Gases;
import com.mcremix.fluids.Chemical;
import com.mcremix.fluids.Spills;
import com.mcremix.fluids.SulfurDioxideCloud;
import com.mcremix.heat.HeatLevel;
import com.mcremix.registry.ModRecipes;
import com.simibubi.create.content.fluids.FluidFX;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;
import net.minecraftforge.fluids.capability.templates.FluidTank;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;

/**
 * The Steel Furnace: a Furnace cased in steel, which fires what a Furnace fires and works fluids too. A fluid one of
 * its recipes takes, piped or poured in at its front, sides or top, waits in its feed tank and is worked a batch at a
 * time, at the recipe's heat or hotter, into the fluids it gives, held for pipes to draw off. Some jobs run over a
 * catalyst lying in the chamber, as ethanol runs over alumina, which wears away slowly, and some take a second fluid
 * with the first, as naphtha is cracked with steam, which waits in a tank of its own. Where two jobs take the same
 * fluid, the catalyst lying in the chamber picks: naphtha over alumina is reformed into gasoline (0.55.0), and with no
 * alumina there is cracked. Some lay a solid down in the tray as they go, as trichlorosilane and hydrogen lay down
 * polysilicon (0.40.0). See {@link SteelFurnaceRecipe}.
 * <p>
 * Its fire is fuel piped in from underneath and nothing else (Taran, 2026-10-22): it takes no solid fuel, it is sealed
 * so no heat comes up through it, and bellows do nothing for it. Once lit, it burns the fuel as it comes, whether or
 * not it has work, and how hot depends on how much comes a tick, reckoned over the last second, and on the fuel
 * ({@link SteelFurnaceFuels}); fuel that comes faster than burns at its ceiling is lost. A second after its fuel stops
 * coming, it goes out. Fuel piped into it unlit escapes out of its front: a gas into the air, and a liquid pooling
 * inside until a bucket's worth pours out as a fluid block, backing up the pipe when there is nowhere for it to go.
 * Sour gas burns dirty: the sulfur dioxide it gives off puffs out of the chimney once a second, as a choking cloud that
 * kills plants ({@link SulfurDioxideCloud}).
 * <p>
 * Oxygen (stage 4) piped into its front, sides or top goes to its fire, as much as its fuel needs: with
 * {@link #FUEL_PER_OXYGEN} mB of fuel for every mB of oxygen, reckoned over the last second as the fuel is, every mB of
 * fuel burns twice as hot and its ceiling is a level higher. Short of oxygen, the fire burns as it would without, and
 * unlit, oxygen piped in escapes out of the front. A job that takes oxygen as its second fluid, the ammonia burner,
 * fills its tank first.
 * <p>
 * Hot blast (0.142.0) piped into its front, sides or top goes to its fire too, as much as its fuel needs:
 * {@link #HOT_BLAST_PER_FUEL} mB for every mB of fuel, reckoned as oxygen is, lifts its fuel's ceiling a level, as
 * Siemens's regenerators lifted the open hearth's, but gives no more heat for each mB of fuel; with oxygen it adds
 * nothing. Unlit, it takes none, so a stove's pipe backs up.
 */
public class SteelFurnaceBlockEntity extends KilnBlockEntity {
	public static final int FEED_CAPACITY = 4000, PRODUCT_CAPACITY = 4000;
	/** Ticks over which it reckons the flow of fuel piped in, and for which it stays lit with none coming. */
	public static final int FLOW_WINDOW = 20;
	/** mB of fuel a mB of oxygen piped in enriches. */
	public static final int FUEL_PER_OXYGEN = 2;
	/** mB of hot blast a mB of fuel takes to burn a level hotter (0.142.0). */
	public static final int HOT_BLAST_PER_FUEL = 4;
	/** Liquid fuel piped in unlit pools inside until there is a bucket's worth to pour out of the front. */
	public static final int POOL_CAPACITY = 1000;
	/** The most fuel counted in a tick, so the sums cannot overflow however much a pipe pushes in to be lost. */
	private static final int MOST_COUNTED = 1_000_000;

	/** What its fluid job is doing, for the goggles. */
	public enum Job {
		IDLE, WORKING, TOO_COLD, WAITING, NO_CATALYST, FULL
	}

	protected final FluidTank feed = new FluidTank(FEED_CAPACITY,
		stack -> SteelFurnaceRecipe.find(level, stack).isPresent()) {
		@Override
		protected void onContentsChanged() {
			contentsChanged();
		}
	};
	/** The second fluid its recipe takes, if it takes one, kept apart ({@link #takesCoFeed}). */
	protected final FluidTank coFeed = new FluidTank(FEED_CAPACITY, this::takesCoFeed) {
		@Override
		protected void onContentsChanged() {
			contentsChanged();
		}
	};
	protected final FluidTank[] products = { product(), product() };
	private final LazyOptional<IFluidHandler> steelPipes = LazyOptional.of(SteelPipes::new);
	private final LazyOptional<IFluidHandler> burner = LazyOptional.of(Burner::new);
	private final LazyOptional<IItemHandler> sideItems = LazyOptional.of(SideItems::new);

	/** The fuel last piped in while it was lit, which it burns no hotter than the ceiling of. */
	@Nullable
	private SteelFurnaceFuels.Fuel burning;
	/** mB of fuel piped in while lit each of the last ticks, this one included, by game time, and the heat it gave. */
	private final int[] arrived = new int[FLOW_WINDOW + 1];
	private final int[] heatArrived = new int[FLOW_WINDOW + 1];
	/** Ticks its fire has gone short of oxygen where there is no air (the moon). */
	private int starved;
	/** mB of oxygen piped in for its fire each of the last ticks, by game time. */
	private final int[] oxygenArrived = new int[FLOW_WINDOW + 1];
	/** Whether its fire had oxygen enough, over the last second, to burn twice as hot. */
	private boolean enriched;
	/** mB of hot blast piped in for its fire each of the last ticks, by game time (0.142.0). */
	private final int[] hotBlastArrived = new int[FLOW_WINDOW + 1];
	/** Whether its fire had hot blast enough, over the last second, to burn a level hotter. */
	private boolean preheated;
	private long arrivedTo = Long.MIN_VALUE / 2;
	/** mB a tick piped in while lit over the last second, as of its last tick, and the heat a tick it gave. */
	private float flow, heatFlow;
	/** When fuel last came in, lit or not. Not kept: a furnace just loaded gives its pumps a second to start again. */
	private long lastFuel = Long.MIN_VALUE / 2;
	private boolean fuelClockStarted;
	/**
	 * Halves of a mB of sulfur dioxide owed since it last went up the chimney: a mB of sour gas burnt gives one, a mB of
	 * hydrogen sulfide two ({@link SteelFurnaceFuels.Fuel#sulfurUnits}).
	 */
	private int sourBurnt;

	/** Liquid fuel piped in while it is out, pooled inside until a bucket's worth pours out of the front. */
	private final FluidTank pool = new FluidTank(POOL_CAPACITY) {
		@Override
		protected void onContentsChanged() {
			setChanged();
		}
	};
	/** Gas fuel piped in while it is out, let go out of the front once a second. */
	private FluidStack vented = FluidStack.EMPTY;
	/** The fuel escaping out of its front, for the particles and goggles; null once none has come for half a second. */
	@Nullable
	private SteelFurnaceFuels.Fuel escaping;
	private long lastEscaped = Long.MIN_VALUE / 2;
	/** The pooled fuel has nowhere to go: its front is walled off, or the puddle has spread as far as it will. */
	private boolean blocked;

	/** The recipes that take what is in the feed tank first, as found for {@link #recipeFor}. */
	private List<SteelFurnaceRecipe> recipes = List.of();
	@Nullable
	private Fluid recipeFor;
	protected Job job = Job.IDLE;
	protected int jobProgress, jobRequired;
	/** How much fluid has run over the catalyst since an item of it last wore away, in mB. */
	protected int catalystWear;

	public SteelFurnaceBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	// ---------------------------------------------------------------- fire

	/**
	 * Its fire is only the fuel piped in from underneath: lit, as hot as the fuel burns at the flow it comes at. It goes
	 * out a second after the fuel stops coming.
	 */
	@Override
	protected Heat tickFire() {
		long now = level.getGameTime();
		if (!fuelClockStarted) {
			fuelClockStarted = true;
			lastFuel = Math.max(lastFuel, now);
		}
		catchUp();
		float mb = 0, heatIn = 0;
		for (int t = 1; t <= FLOW_WINDOW; t++) {
			mb += arrived[slot(arrivedTo - t)];
			heatIn += heatArrived[slot(arrivedTo - t)];
		}
		float oxygen = 0, hotBlast = 0;
		for (int t = 1; t <= FLOW_WINDOW; t++) {
			oxygen += oxygenArrived[slot(arrivedTo - t)];
			hotBlast += hotBlastArrived[slot(arrivedTo - t)];
		}
		// a twentieth short still counts, so a mB rounded away, or fuel coming a tick late, never puts it out
		boolean rich = mb > 0 && oxygen * FUEL_PER_OXYGEN >= mb * (1 - 1f / FLOW_WINDOW) - 1e-3f;
		boolean warm = mb > 0 && hotBlast >= mb * HOT_BLAST_PER_FUEL * (1 - 1f / FLOW_WINDOW) - 1e-3f;
		if (rich != enriched || warm != preheated) {
			enriched = rich;
			preheated = warm;
			queueSync();
		}
		mb /= FLOW_WINDOW;
		heatIn /= FLOW_WINDOW;
		if (Math.round(mb * 10) != Math.round(flow * 10) || Math.round(heatIn * 10) != Math.round(heatFlow * 10))
			queueSync();
		flow = mb;
		heatFlow = heatIn;
		if (isLit() && now - lastFuel > FLOW_WINDOW)
			goOut();
		// on the moon there is no air: it burns only on the oxygen piped in, and goes out a little after that stops
		starved = isLit() && Moon.isAirless(level) && !rich ? starved + 1 : 0;
		if (starved > FLOW_WINDOW * 2)
			goOut();
		tickEscaping(now);
		if (sourBurnt >= SteelFurnaceFuels.SULFUR_PER_SOUR_GAS && now % 20 == 0)
			puffSulfur();
		HeatLevel fire = isLit() && burning != null ? SteelFurnaceFuels.heatAt(heatBurnt(), ceiling()) : HeatLevel.COLD;
		return new Heat(fire, fire, false);
	}

	/** The heat a tick its fire gives: twice the fuel's with oxygen enough. */
	private float heatBurnt() {
		return enriched ? heatFlow * 2 : heatFlow;
	}

	/** The hottest its fuel burns: a level higher with oxygen or hot blast enough, the two never adding up. */
	private HeatLevel ceiling() {
		if (burning == null)
			return HeatLevel.COLD;
		return enriched || preheated ? burning.ceiling().hotter() : burning.ceiling();
	}

	/** Whether its fire has oxygen enough to burn twice as hot. */
	public boolean enriched() {
		return isLit() && enriched;
	}

	/** Whether its fire has hot blast enough to burn a level hotter (0.142.0). */
	public boolean preheated() {
		return isLit() && preheated;
	}

	/**
	 * Hot blast piped in at its front, sides or top (0.142.0): lit, it takes only what its fuel needs,
	 * {@link #HOT_BLAST_PER_FUEL} mB for every mB of fuel over the last second; unlit, none.
	 */
	private int takeHotBlast(FluidStack resource, FluidAction action) {
		if (resource.isEmpty() || !isLit())
			return 0;
		catchUp();
		long fuel = 0, blast = 0;
		for (int t = 0; t < FLOW_WINDOW; t++) {
			fuel += arrived[slot(arrivedTo - t)];
			blast += hotBlastArrived[slot(arrivedTo - t)];
		}
		// hot blast can come before this tick's fuel: until that fuel is in, the tick before the window stands in for it
		if (arrived[slot(arrivedTo)] == 0)
			fuel += arrived[slot(arrivedTo - FLOW_WINDOW)];
		int wanted = (int) Math.max(0, Math.min(resource.getAmount(), fuel * HOT_BLAST_PER_FUEL - blast));
		if (wanted > 0 && action.execute())
			hotBlastArrived[slot(arrivedTo)] += wanted;
		return wanted;
	}

	private static boolean hotBlast(FluidStack stack) {
		return !stack.isEmpty() && stack.getFluid().isSame(Chemical.HOT_BLAST.fluid());
	}

	/**
	 * Oxygen piped in at its front, sides or top: lit, it takes only what its fuel needs, a mB for every
	 * {@link #FUEL_PER_OXYGEN} of fuel over the last second, to its fire; unlit, it escapes out of the front.
	 */
	private int takeOxygen(FluidStack resource, FluidAction action) {
		if (resource.isEmpty())
			return 0;
		if (!isLit()) {
			if (action.execute()) {
				if (!vented.isEmpty() && !vented.isFluidEqual(resource))
					letGasGo();
				if (vented.isEmpty())
					vented = resource.copy();
				else
					vented.setAmount((int) Math.min((long) vented.getAmount() + resource.getAmount(), MOST_COUNTED));
			}
			return resource.getAmount();
		}
		catchUp();
		long fuel = 0, oxygen = 0;
		for (int t = 0; t < FLOW_WINDOW; t++) {
			fuel += arrived[slot(arrivedTo - t)];
			oxygen += oxygenArrived[slot(arrivedTo - t)];
		}
		// oxygen can come before this tick's fuel: until that fuel is in, the tick before the window stands in for it
		if (arrived[slot(arrivedTo)] == 0)
			fuel += arrived[slot(arrivedTo - FLOW_WINDOW)];
		int wanted = (int) Math.max(0, Math.min(resource.getAmount(), (fuel + FUEL_PER_OXYGEN - 1) / FUEL_PER_OXYGEN - oxygen));
		if (wanted > 0 && action.execute()) {
			int now = slot(arrivedTo);
			oxygenArrived[now] += wanted;
		}
		return wanted;
	}

	private static boolean oxygen(FluidStack stack) {
		return !stack.isEmpty() && stack.getFluid().isSame(Chemical.OXYGEN.fluid());
	}

	@Override
	protected boolean burnsSolidFuel() {
		return false;
	}

	@Override
	protected boolean sealed() {
		return true;
	}

	/** Its fire burns as hot as its fuel does, Blazing with oxygen: the Furnace's cap at Hot is not its. */
	@Override
	public HeatLevel fireCap() {
		return HeatLevel.BLAZING;
	}

	/** Its own Coal Coke would boil a boiler on it. */
	@Override
	protected String heatHint() {
		return "hint";
	}

	/** Sealed: air blown at it does nothing. */
	@Override
	public boolean takesAir() {
		return false;
	}

	@Override
	public void blow(long gameTime) {}

	@Override
	public void puff() {}

	private static int slot(long tick) {
		return (int) Math.floorMod(tick, FLOW_WINDOW + 1);
	}

	/** Brings the record of fuel piped in up to this tick: every tick since the last one starts with none. */
	private void catchUp() {
		long now = level == null ? 0 : level.getGameTime();
		if (now <= arrivedTo)
			return;
		for (long t = Math.max(arrivedTo + 1, now - FLOW_WINDOW); t <= now; t++) {
			arrived[slot(t)] = 0;
			heatArrived[slot(t)] = 0;
			oxygenArrived[slot(t)] = 0;
			hotBlastArrived[slot(t)] = 0;
		}
		arrivedTo = now;
	}

	/** Takes in fuel piped in from underneath: burnt if it is lit, and escaping out of the front if not. */
	private int takeFuel(SteelFurnaceFuels.Fuel fuel, FluidStack resource, FluidAction action) {
		int taken = isLit() ? resource.getAmount() : escape(fuel, resource, action);
		if (taken <= 0 || action.simulate())
			return taken;
		lastFuel = level.getGameTime();
		if (!isLit())
			return taken;
		catchUp();
		int now = slot(arrivedTo);
		arrived[now] = (int) Math.min((long) arrived[now] + taken, MOST_COUNTED);
		heatArrived[now] = (int) Math.min((long) heatArrived[now] + (long) taken * fuel.heatPerMb(), MOST_COUNTED);
		if (fuel.sour())
			sourBurnt = (int) Math.min((long) sourBurnt + (long) taken * fuel.sulfurUnits(), MOST_COUNTED);
		if (burning != fuel) {
			burning = fuel;
			queueSync();
		}
		return taken;
	}

	/** The sulfur dioxide from the sour gas burnt this last second goes up the chimney and sinks round the furnace. */
	private void puffSulfur() {
		int sulfur = sourBurnt / SteelFurnaceFuels.SULFUR_PER_SOUR_GAS;
		sourBurnt -= sulfur * SteelFurnaceFuels.SULFUR_PER_SOUR_GAS;
		if (level instanceof ServerLevel server) {
			Vec3 front = Vec3.atLowerCornerOf(getBlockState().getValue(KilnBlock.FACING).getNormal());
			SulfurDioxideCloud.release(server, chimney(Vec3.atCenterOf(worldPosition), front), sulfur);
		}
	}

	/** Halves of a mB of sulfur dioxide owed since it last went up the chimney: a mB of sour gas burnt gives one. */
	public int sourBurnt() {
		return sourBurnt;
	}

	// ---------------------------------------------------------------- unlit: fuel escaping

	/**
	 * Fuel piped in while it is out escapes out of the front (Taran, 2026-10-22): a gas into the air, let go once a
	 * second, and a liquid pooling inside until a bucket's worth pours out as a fluid block. While a full pool has
	 * nowhere to go, it takes no more liquid and the pipe backs up.
	 */
	private int escape(SteelFurnaceFuels.Fuel fuel, FluidStack resource, FluidAction action) {
		int taken;
		if (fuel.gas()) {
			taken = resource.getAmount();
			if (action.execute()) {
				if (!vented.isEmpty() && !vented.isFluidEqual(resource))
					letGasGo();
				if (vented.isEmpty())
					vented = new FluidStack(resource, taken);
				else
					vented.setAmount((int) Math.min((long) vented.getAmount() + taken, MOST_COUNTED));
			}
		} else {
			// a puddle of another fuel inside soaks away when a different one comes
			if (!pool.isEmpty() && !pool.getFluid().isFluidEqual(resource)) {
				if (action.simulate())
					return Math.min(resource.getAmount(), POOL_CAPACITY);
				pool.setFluid(FluidStack.EMPTY);
			}
			taken = pool.fill(resource, action);
			if (action.execute() && pool.getFluidAmount() >= POOL_CAPACITY)
				spill();
		}
		if (taken > 0 && action.execute()) {
			if (escaping != fuel) {
				escaping = fuel;
				queueSync();
			}
			lastEscaped = level.getGameTime();
		}
		return taken;
	}

	/** Lets the gas go once a second, tries again to pour out a full pool, and stops showing fuel that has stopped. */
	private void tickEscaping(long now) {
		if (!vented.isEmpty() && now % 20 == 0)
			letGasGo();
		if (pool.getFluidAmount() >= POOL_CAPACITY && now % 10 == 0)
			spill();
		if (escaping != null && now - lastEscaped > 10) {
			escaping = null;
			queueSync();
		}
	}

	private void letGasGo() {
		if (level instanceof ServerLevel server)
			Gases.escape(server, mouth(), List.of(vented));
		vented = FluidStack.EMPTY;
	}

	/** A bucket's worth of the pooled fuel pours out of the front, if there is room there or in the puddle it makes. */
	private void spill() {
		BlockPos front = worldPosition.relative(getBlockState().getValue(KilnBlock.FACING));
		FluidStack bucket = new FluidStack(pool.getFluid(), POOL_CAPACITY);
		int out = Spills.spill(level, Spills.pourSpots(level, front, bucket.getFluid()), bucket);
		if (out > 0) {
			pool.drain(out, FluidAction.EXECUTE);
			level.playSound(null, front, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 0.6f, 0.9f);
		}
		if (blocked != (out == 0)) {
			blocked = out == 0;
			queueSync();
		}
	}

	/** The middle of its front opening, where escaping fuel comes out. */
	private Vec3 mouth() {
		Vec3 front = Vec3.atLowerCornerOf(getBlockState().getValue(KilnBlock.FACING).getNormal());
		return Vec3.atCenterOf(worldPosition).add(front.scale(0.6)).add(0, -0.3, 0);
	}

	@Nullable
	public SteelFurnaceFuels.Fuel escaping() {
		return escaping;
	}

	public FluidStack pooled() {
		return pool.getFluid();
	}

	public boolean isBlocked() {
		return blocked;
	}

	// ---------------------------------------------------------------- lighting

	/** It catches only on fuel: fuel piped in within the last second, or fuel pooled inside. */
	@Override
	protected boolean hasAir() {
		return true;
	}

	@Override
	protected boolean hasFuelToLight() {
		return level != null && (level.getGameTime() - lastFuel <= FLOW_WINDOW || !pool.isEmpty());
	}

	/** Lit, whatever pooled inside or was waiting to escape goes up at once in a flare out of the front. */
	@Override
	public boolean light() {
		if (!super.light())
			return false;
		lastFuel = Math.max(lastFuel, level.getGameTime());
		if (!pool.isEmpty() || !vented.isEmpty()) {
			pool.setFluid(FluidStack.EMPTY);
			vented = FluidStack.EMPTY;
			level.playSound(null, worldPosition, SoundEvents.BLAZE_SHOOT, SoundSource.BLOCKS, 0.6f, 0.7f);
			if (level instanceof ServerLevel server) {
				Vec3 at = mouth();
				server.sendParticles(ParticleTypes.FLAME, at.x, at.y, at.z, 12, 0.2, 0.15, 0.2, 0.04);
			}
		}
		if (escaping != null) {
			escaping = null;
			queueSync();
		}
		return true;
	}

	@Override
	protected void goOut() {
		burning = null;
		super.goOut();
	}

	/** Lit or put out, it starts reckoning its fuel afresh. */
	@Override
	protected void setLit(boolean value) {
		if (value != isLit()) {
			Arrays.fill(arrived, 0);
			Arrays.fill(heatArrived, 0);
			Arrays.fill(oxygenArrived, 0);
			Arrays.fill(hotBlastArrived, 0);
			enriched = preheated = false;
			flow = heatFlow = 0;
			if (!value)
				burning = null;
		}
		super.setLit(value);
	}

	/** Fed faster than it burns at its fuel's ceiling: the rest is lost, and the chimney smokes black. */
	public boolean isRich() {
		return isLit() && burning != null && heatBurnt() > SteelFurnaceFuels.heatNeeded(ceiling());
	}

	/**
	 * A Furnace just cased in steel keeps all it held but its solid fuel, which it cannot burn: that pops out, and the
	 * fire goes out with it.
	 */
	void cased() {
		ItemStack fuel = firebox.getStackInSlot(0);
		if (!fuel.isEmpty()) {
			firebox.setStackInSlot(0, ItemStack.EMPTY);
			Block.popResourceFromFace(level, worldPosition, getBlockState().getValue(KilnBlock.FACING), fuel);
		}
		burnTime = burnTimeTotal = 0;
		fuelHeat = HeatLevel.COLD;
		setLit(false);
	}

	@Nullable
	public SteelFurnaceFuels.Fuel burning() {
		return burning;
	}

	public float flow() {
		return flow;
	}

	private FluidTank product() {
		return new FluidTank(PRODUCT_CAPACITY) {
			@Override
			protected void onContentsChanged() {
				contentsChanged();
			}
		};
	}

	@Nullable
	private SteelFurnaceRecipe recipe() {
		FluidStack fluid = feed.getFluid();
		if (fluid.isEmpty())
			return null;
		if (recipeFor != fluid.getFluid()) {
			recipeFor = fluid.getFluid();
			recipes = SteelFurnaceRecipe.findAll(level, fluid);
		}
		// the catalyst lying in the chamber picks between recipes that take the same fluid (0.55.0)
		return recipes.size() == 1 ? recipes.get(0) : SteelFurnaceRecipe.pick(recipes, c -> catalystSlot(c) >= 0);
	}

	/** A catalyst lies in the chamber with the things being fired, though it never fires itself. */
	@Override
	public boolean canFire(ItemStack stack) {
		return super.canFire(stack) || isCatalyst(stack);
	}

	public boolean isCatalyst(ItemStack stack) {
		if (level == null || stack.isEmpty())
			return false;
		for (SteelFurnaceRecipe r : level.getRecipeManager().getAllRecipesFor(ModRecipes.STEEL_FURNACE_TYPE.get()))
			if (r.catalyst() != null && r.catalyst().test(stack))
				return true;
		return false;
	}

	/** The chamber slot holding what {@code catalyst} asks for, or -1. */
	private int catalystSlot(Ingredient catalyst) {
		for (int i = 0; i < CHAMBER_SLOTS; i++)
			if (catalyst.test(chamber.getStackInSlot(i)))
				return i;
		return -1;
	}

	@Override
	protected void tickFluids(double speed) {
		SteelFurnaceRecipe r = recipe();
		Job before = job;
		if (r == null) {
			job = Job.IDLE;
			jobProgress = 0;
		} else if (feed.getFluidAmount() < r.feed().getRequiredAmount() || !coFeedReady(r)) {
			job = Job.WAITING;
		} else if (r.catalyst() != null && catalystSlot(r.catalyst()) < 0) {
			job = Job.NO_CATALYST;
		} else if (!heat.isAtLeast(r.heat())) {
			job = Job.TOO_COLD;
			jobProgress = Math.max(0, jobProgress - 2);
		} else if (!put(r.products(), true) || !layDown(r, true)) {
			job = Job.FULL;
		} else {
			job = Job.WORKING;
			jobRequired = r.timeAt(heat, speed);
			if (++jobProgress >= jobRequired) {
				jobProgress = 0;
				int amount = r.feed().getRequiredAmount();
				feed.drain(amount, IFluidHandler.FluidAction.EXECUTE);
				if (r.coFeed() != null)
					coFeed.drain(r.coFeed().getRequiredAmount(), IFluidHandler.FluidAction.EXECUTE);
				put(r.products(), false);
				// a third fluid goes to the byproduct tank, burning off at the chimney if there is no room (0.71.0)
				if (!r.givenOff().isEmpty())
					giveOff(r.givenOff());
				layDown(r, false);
				if (r.catalyst() != null)
					wear(r, amount);
				level.playSound(null, worldPosition, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.15f, 0.6f);
			}
		}
		if (before != job)
			contentsChanged();
	}

	/** Whether the second fluid {@code r} takes, if any, is waiting in its tank, enough of it for a batch. */
	private boolean coFeedReady(SteelFurnaceRecipe r) {
		return r.coFeed() == null
			|| r.coFeed().test(coFeed.getFluid()) && coFeed.getFluidAmount() >= r.coFeed().getRequiredAmount();
	}

	/**
	 * Whether the second feed tank holds what the feed's recipe does not take, left from before: pipes may draw it off.
	 * While the feed tank is empty it is waiting for its feed, and stays.
	 */
	private boolean staleCoFeed() {
		if (coFeed.isEmpty() || feed.isEmpty())
			return false;
		SteelFurnaceRecipe r = recipe();
		return r == null || r.coFeed() == null || !r.coFeed().test(coFeed.getFluid());
	}

	/**
	 * The second feed tank takes, while the feed tank holds something, what its recipe takes second, even a fluid another
	 * recipe takes first: methanol is formaldehyde's feed and dimethylaniline's second fluid (0.46.1; it was refused, so
	 * no dimethylaniline could be made). While the feed tank is empty, a fluid some recipe takes second and none first,
	 * or one a recipe takes second whose catalyst lies in the chamber, when the catalyst of the recipe that takes it first
	 * does not (methanol with alumina there), to wait for the fluid its recipe takes first. Since 0.126.0, also one a
	 * recipe takes second over nothing, when what the recipes that take it first run over doesn't lie in the chamber:
	 * hydrogen waits for trichlorosilane, unless a rhodium salt or iridium oxide lies there for it to run over.
	 */
	private boolean takesCoFeed(FluidStack stack) {
		SteelFurnaceRecipe r = recipe();
		if (r != null)
			return r.coFeed() != null && r.coFeed().test(stack);
		if (!SteelFurnaceRecipe.anyCoFeed(level, stack))
			return false;
		List<SteelFurnaceRecipe> taking = SteelFurnaceRecipe.findAll(level, stack);
		SteelFurnaceRecipe first = taking.isEmpty() ? null
			: SteelFurnaceRecipe.pick(taking, c -> catalystSlot(c) >= 0);
		return first == null
			|| !catalystIn(first) && (takenSecondOverCatalystIn(stack) || takenSecondOverNothing(stack));
	}

	/** Whether a recipe that runs over nothing takes {@code stack} as its second fluid: hydrogen, for polysilicon. */
	private boolean takenSecondOverNothing(FluidStack stack) {
		for (SteelFurnaceRecipe r : level.getRecipeManager().getAllRecipesFor(ModRecipes.STEEL_FURNACE_TYPE.get()))
			if (r.coFeed() != null && r.coFeed().test(stack) && r.catalyst() == null)
				return true;
		return false;
	}

	/** Whether what {@code r} runs over lies in the chamber, or it runs over nothing. */
	private boolean catalystIn(SteelFurnaceRecipe r) {
		return r.catalyst() == null || catalystSlot(r.catalyst()) >= 0;
	}

	/** Whether a recipe that runs over something in the chamber takes {@code stack} as its second fluid. */
	private boolean takenSecondOverCatalystIn(FluidStack stack) {
		for (SteelFurnaceRecipe r : level.getRecipeManager().getAllRecipesFor(ModRecipes.STEEL_FURNACE_TYPE.get()))
			if (r.coFeed() != null && r.coFeed().test(stack) && r.catalyst() != null && catalystSlot(r.catalyst()) >= 0)
				return true;
		return false;
	}

	/**
	 * What a batch lays down goes into the tray, where fired things go, for a hopper or hand to take out: polysilicon
	 * out of trichlorosilane and hydrogen (0.40.0). With {@code simulate}, only says whether it fits; a batch that lays
	 * nothing down always fits.
	 */
	private boolean layDown(SteelFurnaceRecipe r, boolean simulate) {
		ItemStack deposit = r.deposit();
		return deposit.isEmpty() || ItemHandlerHelper.insertItemStacked(tray, deposit, simulate).isEmpty();
	}

	/** Fluid run over the catalyst wears it: an item of it crumbles away for every so much. */
	private void wear(SteelFurnaceRecipe r, int amount) {
		catalystWear += amount;
		if (catalystWear < r.catalystLasts())
			return;
		catalystWear -= r.catalystLasts();
		int slot = catalystSlot(r.catalyst());
		if (slot < 0)
			return;
		ItemStack left = chamber.getStackInSlot(slot).copy();
		left.shrink(1);
		chamber.setStackInSlot(slot, left);
		level.playSound(null, worldPosition, SoundEvents.GRAVEL_BREAK, SoundSource.BLOCKS, 0.5f, 1.2f);
	}

	/**
	 * Puts each fluid given into the product tank already holding it or else an empty one; with {@code simulate}, only
	 * says whether they would all fit.
	 */
	private boolean put(List<FluidStack> given, boolean simulate) {
		FluidStack[] held = { products[0].getFluid().copy(), products[1].getFluid().copy() };
		int[] into = new int[given.size()];
		for (int i = 0; i < given.size(); i++) {
			FluidStack out = given.get(i);
			int chosen = -1;
			for (int t = 0; t < held.length && chosen < 0; t++)
				if (held[t].isFluidEqual(out) && held[t].getAmount() + out.getAmount() <= PRODUCT_CAPACITY)
					chosen = t;
			for (int t = 0; t < held.length && chosen < 0; t++)
				if (held[t].isEmpty())
					chosen = t;
			if (chosen < 0)
				return false;
			if (held[chosen].isEmpty())
				held[chosen] = out.copy();
			else
				held[chosen].grow(out.getAmount());
			into[i] = chosen;
		}
		if (!simulate)
			for (int i = 0; i < given.size(); i++)
				products[into[i]].fill(given.get(i).copy(), IFluidHandler.FluidAction.EXECUTE);
		return true;
	}

	@Override
	public boolean isWorking() {
		return super.isWorking() || job == Job.WORKING;
	}

	public Job job() {
		return job;
	}

	public FluidStack feed() {
		return feed.getFluid();
	}

	public FluidStack coFeed() {
		return coFeed.getFluid();
	}

	public FluidStack product(int tank) {
		return products[tank].getFluid();
	}

	// ---------------------------------------------------------------- goggles

	/**
	 * What it burns and how fast, and how much faster it would burn hotter; unlit, what is escaping out of its front.
	 */
	@Override
	protected void addFuelTooltip(List<Component> tooltip) {
		if (!isLit()) {
			if (escaping != null) {
				boolean gas = escaping.gas();
				String key = gas ? "venting" : blocked ? "backing_up" : "spilling";
				tooltip.add(Component.literal("    ").append(Component.translatable("esoterra_core.goggles.steel_furnace." + key,
					escaping.stack(1).getDisplayName()).withStyle(ChatFormatting.GOLD)));
			} else if (!pool.isEmpty()) {
				tooltip.add(Component.literal("    ").append(Component.translatable("esoterra_core.goggles.steel_furnace.pooled",
					pool.getFluid().getDisplayName(), pool.getFluidAmount()).withStyle(ChatFormatting.GRAY)));
			} else {
				tooltip.add(Component.literal("    ").append(Component.translatable("esoterra_core.goggles.steel_furnace.no_fuel")
					.withStyle(ChatFormatting.DARK_GRAY)));
				return;
			}
			tooltip.add(Component.literal("    ")
				.append(Component.translatable("esoterra_core.goggles.furnace.unlit").withStyle(ChatFormatting.GOLD)));
			return;
		}
		if (burning == null) {
			tooltip.add(Component.literal("    ").append(Component.translatable("esoterra_core.goggles.steel_furnace.no_fuel")
				.withStyle(ChatFormatting.DARK_GRAY)));
			return;
		}
		HeatLevel at = SteelFurnaceFuels.heatAt(heatBurnt(), ceiling());
		tooltip.add(Component.literal("    ").append(Component.translatable("esoterra_core.goggles.steel_furnace.burning",
			burning.stack(1).getDisplayName(), mb(flow), at.displayName()).withStyle(ChatFormatting.GRAY)));
		if (enriched())
			tooltip.add(Component.literal("    ").append(Component.translatable("esoterra_core.goggles.steel_furnace.oxygen",
				ceiling().displayName()).withStyle(ChatFormatting.AQUA)));
		else if (preheated())
			tooltip.add(Component.literal("    ").append(Component.translatable("esoterra_core.goggles.steel_furnace.hot_blast",
				ceiling().displayName()).withStyle(ChatFormatting.GOLD)));
		if (isRich()) {
			tooltip.add(Component.literal("    ").append(Component.translatable("esoterra_core.goggles.steel_furnace.rich",
				burning.maxFlow()).withStyle(ChatFormatting.GOLD)));
			return;
		}
		for (HeatLevel next : HeatLevel.values())
			if (next.ordinal() > at.ordinal() && burning.flowFor(next) > 0) {
				tooltip.add(Component.literal("    ").append(Component.translatable("esoterra_core.goggles.steel_furnace.hotter",
					burning.flowFor(next), next.displayName()).withStyle(ChatFormatting.DARK_GRAY)));
				return;
			}
		tooltip.add(Component.literal("    ").append(Component.translatable("esoterra_core.goggles.steel_furnace.ceiling",
			burning.stack(1).getDisplayName()).withStyle(ChatFormatting.DARK_GRAY)));
	}

	// ---------------------------------------------------------------- effects

	/** Escaping fuel spills or wafts out of the front; fed too fast, the chimney smokes black. */
	@Override
	protected void tickParticles() {
		super.tickParticles();
		RandomSource r = level.random;
		Vec3 front = Vec3.atLowerCornerOf(getBlockState().getValue(KilnBlock.FACING).getNormal());
		if (escaping != null && r.nextInt(2) == 0) {
			Vec3 at = mouth().add((r.nextDouble() - .5) * .4, (r.nextDouble() - .5) * .1, (r.nextDouble() - .5) * .4);
			boolean gas = escaping.gas();
			ParticleOptions particle = gas ? ParticleTypes.CLOUD : FluidFX.getFluidParticle(escaping.stack(1000));
			double out = gas ? 0.03 : 0.08;
			level.addParticle(particle, at.x, at.y, at.z, front.x * out, gas ? 0.01 : 0, front.z * out);
		}
		if (isRich() && r.nextInt(3) == 0) {
			Vec3 chimney = chimney(Vec3.atCenterOf(worldPosition), front);
			level.addParticle(ParticleTypes.LARGE_SMOKE, chimney.x + (r.nextDouble() - .5) * .15, chimney.y,
				chimney.z + (r.nextDouble() - .5) * .15, 0, 0.06, 0);
		}
	}

	/** A flow in mB a tick, to a tenth, without a needless ".0". */
	private static String mb(float flow) {
		float tenths = Math.round(flow * 10) / 10f;
		return tenths == (int) tenths ? Integer.toString((int) tenths) : Float.toString(tenths);
	}

	@Override
	protected Component slotStatus(int slot) {
		ItemStack stack = chamber.getStackInSlot(slot);
		if (getSlotState(slot) == SlotState.IDLE && isCatalyst(stack))
			return Component.translatable("esoterra_core.goggles.steel_furnace.catalyst").withStyle(ChatFormatting.AQUA);
		return super.slotStatus(slot);
	}

	@Override
	public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
		super.addToGoggleTooltip(tooltip, isPlayerSneaking);
		FluidStack fed = feed.getFluid();
		if (fed.isEmpty())
			return true;
		SteelFurnaceRecipe r = recipe();
		Component status = switch (job) {
			case WORKING -> Component.literal(
				(int) (100 * Math.min(1, jobProgress / (float) Math.max(1, jobRequired))) + "%")
				.withStyle(ChatFormatting.GREEN);
			case TOO_COLD -> Component.translatable("esoterra_core.goggles.needs_heat", r.heat().displayName())
				.withStyle(ChatFormatting.RED);
			// every catalyst that would do, ethanol's two among them (0.71.0)
			case NO_CATALYST -> Component.translatable("esoterra_core.goggles.steel_furnace.no_catalyst",
				SteelFurnaceRecipe.catalystNames(recipes)).withStyle(ChatFormatting.RED);
			case FULL -> Component.translatable("esoterra_core.goggles.steel_furnace.full").withStyle(ChatFormatting.GOLD);
			case WAITING -> feed.getFluidAmount() >= r.feed().getRequiredAmount() && r.coFeed() != null
				? Component.translatable("esoterra_core.goggles.steel_furnace.waiting_for", r.coFeed().getRequiredAmount(),
					r.coFeed().getMatchingFluidStacks().get(0).getDisplayName()).withStyle(ChatFormatting.GRAY)
				: Component.translatable("esoterra_core.goggles.steel_furnace.waiting", r.feed().getRequiredAmount())
					.withStyle(ChatFormatting.GRAY);
			case IDLE -> Component.empty();
		};
		tooltip.add(Component.literal("     ").append(fed.getDisplayName().copy().withStyle(ChatFormatting.WHITE))
			.append(Component.literal(" " + fed.getAmount() + " mB  ").withStyle(ChatFormatting.GRAY))
			.append(status));
		if (!coFeed.isEmpty())
			tooltip.add(Component.literal("     ").append(coFeed.getFluid().getDisplayName().copy()
				.withStyle(ChatFormatting.WHITE)).append(Component.literal(" " + coFeed.getFluidAmount() + " mB")
				.withStyle(ChatFormatting.GRAY)));
		if (r != null && r.catalyst() != null && catalystWear > 0)
			tooltip.add(Component.literal("     ").append(Component.translatable("esoterra_core.goggles.steel_furnace.wear",
				r.catalyst().getItems()[0].getHoverName(), 100 * catalystWear / r.catalystLasts()))
				.withStyle(ChatFormatting.DARK_GRAY));
		for (FluidTank tank : products)
			if (!tank.isEmpty())
				tooltip.add(Component.literal("    ").append(Component.translatable("esoterra_core.goggles.byproduct",
					tank.getFluid().getDisplayName(), tank.getFluidAmount(), PRODUCT_CAPACITY)
					.withStyle(ChatFormatting.GRAY)));
		return true;
	}

	// ---------------------------------------------------------------- persistence & caps

	@Override
	protected void write(CompoundTag tag, boolean clientPacket) {
		super.write(tag, clientPacket);
		tag.put("Feed", feed.writeToNBT(new CompoundTag()));
		tag.put("CoFeed", coFeed.writeToNBT(new CompoundTag()));
		tag.putInt("SourBurnt", sourBurnt);
		for (int i = 0; i < products.length; i++)
			tag.put("Product" + i, products[i].writeToNBT(new CompoundTag()));
		tag.putInt("Job", job.ordinal());
		tag.putInt("JobProgress", jobProgress);
		tag.putInt("JobRequired", jobRequired);
		tag.putInt("CatalystWear", catalystWear);
		if (burning != null)
			tag.putInt("Burning", SteelFurnaceFuels.FUELS.indexOf(burning));
		tag.putFloat("Flow", flow);
		tag.putFloat("HeatFlow", heatFlow);
		tag.putBoolean("Enriched", enriched);
		tag.putBoolean("Preheated", preheated);
		tag.put("Pool", pool.writeToNBT(new CompoundTag()));
		if (escaping != null)
			tag.putInt("Escaping", SteelFurnaceFuels.FUELS.indexOf(escaping));
		tag.putBoolean("Blocked", blocked);
	}

	@Override
	protected void read(CompoundTag tag, boolean clientPacket) {
		super.read(tag, clientPacket);
		feed.readFromNBT(tag.getCompound("Feed"));
		coFeed.readFromNBT(tag.getCompound("CoFeed"));
		sourBurnt = tag.getInt("SourBurnt");
		for (int i = 0; i < products.length; i++)
			products[i].readFromNBT(tag.getCompound("Product" + i));
		job = Job.values()[Math.min(tag.getInt("Job"), Job.values().length - 1)];
		jobProgress = tag.getInt("JobProgress");
		jobRequired = tag.getInt("JobRequired");
		catalystWear = tag.getInt("CatalystWear");
		recipeFor = null;
		burning = fuel(tag, "Burning");
		flow = tag.getFloat("Flow");
		heatFlow = tag.getFloat("HeatFlow");
		enriched = tag.getBoolean("Enriched");
		preheated = tag.getBoolean("Preheated");
		pool.readFromNBT(tag.getCompound("Pool"));
		escaping = fuel(tag, "Escaping");
		blocked = tag.getBoolean("Blocked");
	}

	@Nullable
	private static SteelFurnaceFuels.Fuel fuel(CompoundTag tag, String key) {
		int index = tag.contains(key) ? tag.getInt(key) : -1;
		return index >= 0 && index < SteelFurnaceFuels.FUELS.size() ? SteelFurnaceFuels.FUELS.get(index) : null;
	}

	@Nonnull
	@Override
	public <T> LazyOptional<T> getCapability(@Nonnull Capability<T> cap, @Nullable Direction side) {
		if (cap == ForgeCapabilities.FLUID_HANDLER)
			return side == Direction.DOWN ? burner.cast() : steelPipes.cast();
		// with no firebox to feed, its sides take things to fire and give what is done, since a fuel pipe has its bottom
		if (cap == ForgeCapabilities.ITEM_HANDLER && side != null && side.getAxis().isHorizontal())
			return sideItems.cast();
		return super.getCapability(cap, side);
	}

	@Override
	public void invalidateCaps() {
		super.invalidateCaps();
		steelPipes.invalidate();
		burner.invalidate();
		sideItems.invalidate();
	}

	/**
	 * Fuel piped in from underneath: burnt as it comes while it is lit, however much comes, and escaping out of the
	 * front while it is not ({@link #takeFuel}).
	 */
	private class Burner implements IFluidHandler {
		@Override
		public int getTanks() {
			return 1;
		}

		@Nonnull
		@Override
		public FluidStack getFluidInTank(int tank) {
			return FluidStack.EMPTY;
		}

		@Override
		public int getTankCapacity(int tank) {
			return POOL_CAPACITY;
		}

		@Override
		public boolean isFluidValid(int tank, @Nonnull FluidStack stack) {
			return SteelFurnaceFuels.of(stack) != null;
		}

		@Override
		public int fill(FluidStack resource, FluidAction action) {
			SteelFurnaceFuels.Fuel fuel = SteelFurnaceFuels.of(resource);
			if (fuel == null || level == null || level.isClientSide)
				return 0;
			return takeFuel(fuel, resource, action);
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

	/** Its sides: things to fire go into the chamber, and what is done comes out of the tray. */
	private class SideItems implements IItemHandler {
		@Override
		public int getSlots() {
			return CHAMBER_SLOTS + tray.getSlots();
		}

		@Nonnull
		@Override
		public ItemStack getStackInSlot(int slot) {
			return slot < CHAMBER_SLOTS ? chamber.getStackInSlot(slot) : tray.getStackInSlot(slot - CHAMBER_SLOTS);
		}

		@Nonnull
		@Override
		public ItemStack insertItem(int slot, @Nonnull ItemStack stack, boolean simulate) {
			return slot < CHAMBER_SLOTS ? chamber.insertItem(slot, stack, simulate) : stack;
		}

		@Nonnull
		@Override
		public ItemStack extractItem(int slot, int amount, boolean simulate) {
			return slot < CHAMBER_SLOTS ? ItemStack.EMPTY : tray.extractItem(slot - CHAMBER_SLOTS, amount, simulate);
		}

		@Override
		public int getSlotLimit(int slot) {
			return slot < CHAMBER_SLOTS ? chamber.getSlotLimit(slot) : tray.getSlotLimit(slot - CHAMBER_SLOTS);
		}

		@Override
		public boolean isItemValid(int slot, @Nonnull ItemStack stack) {
			return slot < CHAMBER_SLOTS && chamber.isItemValid(slot, stack);
		}
	}

	/**
	 * At its front, sides and top, pipes and buckets pour in fluids for its jobs, and draw off what the jobs give and
	 * what firing gives off. Fuel goes in underneath ({@link Burner}).
	 */
	private class SteelPipes implements IFluidHandler {
		private FluidTank tank(int index) {
			return switch (index) {
				case 0 -> feed;
				case 1 -> coFeed;
				case 2 -> products[0];
				case 3 -> products[1];
				default -> byproducts;
			};
		}

		@Override
		public int getTanks() {
			return 5;
		}

		@Nonnull
		@Override
		public FluidStack getFluidInTank(int index) {
			return tank(index).getFluid();
		}

		@Override
		public int getTankCapacity(int index) {
			return tank(index).getCapacity();
		}

		@Override
		public boolean isFluidValid(int index, @Nonnull FluidStack stack) {
			return index == 0 ? feed.isFluidValid(stack) : index == 1 && coFeed.isFluidValid(stack);
		}

		/**
		 * What a recipe takes first goes into the feed tank, and what one takes second into the second feed tank; what
		 * the job in hand, or the catalyst in the chamber, takes second goes there though another recipe takes it first
		 * ({@link SteelFurnaceBlockEntity#takesCoFeed}). Oxygen goes to the fire, but for what the job in hand takes
		 * second, and hot blast goes only to the fire (0.142.0).
		 */
		@Override
		public int fill(FluidStack resource, FluidAction action) {
			if (hotBlast(resource))
				return takeHotBlast(resource, action);
			if (oxygen(resource)) {
				int job = !feed.isEmpty() && coFeed.isFluidValid(resource) ? coFeed.fill(resource, action) : 0;
				return job + takeOxygen(new FluidStack(resource, resource.getAmount() - job), action);
			}
			if (!feed.getFluid().isFluidEqual(resource) && coFeed.isFluidValid(resource))
				return coFeed.fill(resource, action);
			return feed.isFluidValid(resource) ? feed.fill(resource, action) : coFeed.fill(resource, action);
		}

		@Nonnull
		@Override
		public FluidStack drain(FluidStack resource, FluidAction action) {
			for (FluidTank tank : new FluidTank[] { products[0], products[1], byproducts })
				if (tank.getFluid().isFluidEqual(resource))
					return tank.drain(resource, action);
			return staleCoFeed() && coFeed.getFluid().isFluidEqual(resource) ? coFeed.drain(resource, action)
				: FluidStack.EMPTY;
		}

		@Nonnull
		@Override
		public FluidStack drain(int maxDrain, FluidAction action) {
			for (FluidTank tank : new FluidTank[] { products[0], products[1], byproducts })
				if (!tank.isEmpty())
					return tank.drain(maxDrain, action);
			return staleCoFeed() ? coFeed.drain(maxDrain, action) : FluidStack.EMPTY;
		}
	}
}
