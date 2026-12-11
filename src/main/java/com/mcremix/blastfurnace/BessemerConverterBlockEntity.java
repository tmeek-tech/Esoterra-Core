package com.mcremix.blastfurnace;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

import com.mcremix.client.BessemerConverterEffects;
import com.mcremix.crucible.CrucibleBlockEntity;
import com.mcremix.crucible.MetalPour;
import com.mcremix.fluids.Chemical;
import com.mcremix.fluids.MoltenMetal;
import com.mcremix.fluids.Spills;
import com.mcremix.registry.ModFluids;
import com.mcremix.registry.ModRefinery;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.fan.EncasedFanBlockEntity;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.TickTask;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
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

/**
 * A Bessemer converter (0.53.0): it turns molten pig iron into molten steel by blowing air through it.
 * <ul>
 * <li><b>Filling</b>: upright, it takes molten pig iron from above, {@link #HOLDS} mB of it: a blast furnace's taphole,
 * a crucible's stream, a pipe or a bucket.</li>
 * <li><b>Blowing</b>: while it stands no more than {@link #BLOWS_BELOW}° from upright, air blows up through the metal:
 * oxygen piped into its wind box first, then air piped in, then encased fans blowing into it, up to {@link #BLOW_RATE}
 * mB a tick in all. The carbon burns out, and that keeps it molten: each ingot of pig iron takes {@link #AIR_PER_INGOT}
 * mB of air, or {@link #OXYGEN_PER_INGOT} of oxygen, to become an ingot of steel.</li>
 * <li><b>Pouring</b>: its shaft tips it as a crucible's does, and it pours what rises over its mouth onto what is in
 * front, its steel first: molds, a crucible, a tank, or the ground, where it spills ({@link MetalPour}).</li>
 * <li><b>Slag</b> (0.124.0, card 35's pick): the blast burns the vanadium the iron ore carried out of the metal and into
 * its slag, a {@link ModRefinery#VANADIUM_SLAG} for every {@link #SLAG_EVERY} mB blown, which floats on the steel and
 * is tipped out after it, over the lip into what is in front or onto the ground, or taken out by an empty hand.</li>
 * </ul>
 */
public class BessemerConverterBlockEntity extends KineticBlockEntity implements MetalPour.Spout {
	/** Eighteen ingots: a blast furnace's hearth, full. */
	public static final int HOLDS = 2 * MoltenMetal.BLOCK;
	/** mB a tick its stream runs at, as a crucible's does. */
	public static final int POUR_RATE = 15;
	/** The most blast a tick it takes, and the most it holds piped in, of air and of oxygen each. */
	public static final int BLOW_RATE = 32, WIND_HOLDS = 1000;
	/** mB of air, or of oxygen, an ingot of pig iron takes to become steel. */
	public static final int AIR_PER_INGOT = 250, OXYGEN_PER_INGOT = 50;
	/** Degrees from upright: it blows only stood nearer upright than the first, and fills only nearer than the second. */
	public static final float BLOWS_BELOW = 30, FILLS_BELOW = 10;
	/** RPM of an encased fan for every mB a tick of air it blows in, as the blast furnace takes it. */
	public static final float AIR_PER_RPM = BlastFurnaceBlockEntity.AIR_PER_RPM;
	/** mB of pig iron blown into steel for each vanadium slag it leaves: nine ingots' worth, a block's. */
	public static final int SLAG_EVERY = 9 * MoltenMetal.INGOT;
	/** Ticks between slags tipped out over the lip. */
	public static final int SLAG_TIPS_EVERY = 10;

	/** What it blows, for the flame at its mouth. */
	public enum Blast {
		NONE, AIR, OXYGEN
	}

	private int pig, steel;
	/** Pig iron the blast has turned to steel, short of a whole mB. */
	private float converted;
	/** Vanadium slags floating on what it holds, and mB blown since the last one formed. */
	private int slag, slagBlown;
	private final FluidTank air = tank(Chemical.AIR);
	private final FluidTank oxygen = tank(Chemical.OXYGEN);

	/** How far it is tipped, in degrees: 0 stands upright. */
	public float tilt;
	public float prevTilt;
	private boolean tilting;
	private Blast blast = Blast.NONE;
	/** mB of blast it took last tick. */
	private float blastRate;
	/** What is running over its mouth now, and the height in the world it falls to; seen by the client. */
	private FluidStack pouring = FluidStack.EMPTY;
	private float streamBottom;
	private final MetalPour.Spill spill = new MetalPour.Spill();
	private boolean syncQueued;
	private int lastSignal;

	private final LazyOptional<IFluidHandler> mouth = LazyOptional.of(Mouth::new);
	private final LazyOptional<IFluidHandler> windBox = LazyOptional.of(WindBox::new);

	public BessemerConverterBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	private FluidTank tank(Chemical chemical) {
		return new FluidTank(WIND_HOLDS, stack -> stack.getFluid().isSame(chemical.fluid())) {
			@Override
			protected void onContentsChanged() {
				setChanged();
			}
		};
	}

	public Direction facing() {
		return getBlockState().getValue(BessemerConverterBlock.FACING);
	}

	public Axis axis() {
		return facing().getClockWise().getAxis();
	}

	// ------------------------------------------------------------------------------------------------ what it holds

	public int pig() {
		return pig;
	}

	public int steel() {
		return steel;
	}

	public int stored() {
		return pig + steel;
	}

	/** Vanadium slags waiting to be tipped out. */
	public int slag() {
		return slag;
	}

	public Blast blast() {
		return blast;
	}

	public float blastRate() {
		return blastRate;
	}

	public FluidStack getPouring() {
		return pouring;
	}

	public float getStreamBottom() {
		return streamBottom;
	}

	/** What a comparator reads from it: nothing when empty, 1 to 15 as it fills. */
	public int signal() {
		return stored() == 0 ? 0 : 1 + Math.round(14f * stored() / HOLDS);
	}

	/** What shows in its mouth: its steel, or its pig iron if it has no steel yet. */
	public FluidStack shown() {
		return steel > 0 ? MoltenMetal.STEEL.stack(steel) : pig > 0 ? MoltenMetal.PIG_IRON.stack(pig) : FluidStack.EMPTY;
	}

	/** Takes in what fits of {@code fluid} if it is pig iron and it stands upright; returns how much. */
	public int fill(FluidStack fluid, FluidAction action) {
		if (MoltenMetal.of(fluid) != MoltenMetal.PIG_IRON || tilt >= FILLS_BELOW)
			return 0;
		int amount = Math.min(fluid.getAmount(), HOLDS - stored());
		if (amount > 0 && action.execute()) {
			pig += amount;
			changed();
		}
		return Math.max(0, amount);
	}

	private void changed() {
		setChanged();
		syncQueued = true;
	}

	// ------------------------------------------------------------------------------------------------ working

	/** Turning the shaft forwards tips the mouth down, as a crucible's lip. */
	private int forwardSign() {
		return switch (facing()) {
			case SOUTH, WEST -> 1;
			default -> -1;
		};
	}

	@Override
	public void tick() {
		super.tick();
		if (level == null)
			return;
		prevTilt = tilt;
		tilt = Mth.clamp(tilt + getSpeed() * forwardSign() * CrucibleBlockEntity.TILT_PER_RPM, 0,
			CrucibleBlockEntity.MAX_TILT);
		boolean wasTilting = tilting;
		tilting = tilt != prevTilt;
		if (level.isClientSide) {
			DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> BessemerConverterEffects.tick(this));
			return;
		}
		Blast was = blast;
		blow();
		pour();
		tipSlag();
		MetalPour.tendMolds(level, landing());
		if (was != blast || wasTilting && !tilting || tilting && level.getGameTime() % 20 == 0)
			syncQueued = true;
		int reading = signal();
		if (reading != lastSignal) {
			lastSignal = reading;
			level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
		}
		if (syncQueued && level.getGameTime() % 5 == 0) {
			syncQueued = false;
			sendData();
		}
	}

	/** Stood near enough upright, it blows what blast it has through its pig iron, oxygen first, and turns it to steel. */
	private void blow() {
		blast = Blast.NONE;
		blastRate = 0;
		if (tilt >= BLOWS_BELOW || pig <= 0)
			return;
		// mB of pig iron each mB of oxygen, or of air, turns to steel
		float oxygenTurns = (float) MoltenMetal.INGOT / OXYGEN_PER_INGOT;
		float airTurns = (float) MoltenMetal.INGOT / AIR_PER_INGOT;
		float need = pig - converted;
		int room = BLOW_RATE;
		int o2 = Math.min(Math.min(oxygen.getFluidAmount(), room), (int) Math.ceil(need / oxygenTurns));
		need -= o2 * oxygenTurns;
		room -= o2;
		int piped = Math.min(Math.min(air.getFluidAmount(), room), (int) Math.ceil(Math.max(0, need) / airTurns));
		need -= piped * airTurns;
		room -= piped;
		float blown = Math.min(Math.min(fans(), room), Math.max(0, need) / airTurns);
		if (o2 + piped + blown <= 0)
			return;
		if (o2 > 0)
			oxygen.drain(o2, FluidAction.EXECUTE);
		if (piped > 0)
			air.drain(piped, FluidAction.EXECUTE);
		blast = o2 > 0 ? Blast.OXYGEN : Blast.AIR;
		blastRate = o2 + piped + blown;
		converted += o2 * oxygenTurns + (piped + blown) * airTurns;
		int whole = Math.min(pig, (int) converted);
		converted -= whole;
		pig -= whole;
		steel += whole;
		slagBlown += whole;
		slag += slagBlown / SLAG_EVERY;
		slagBlown %= SLAG_EVERY;
		if (pig == 0) {
			// the carbon is gone and the flame drops: the blow is over
			converted = 0;
			level.playSound(null, worldPosition, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.7f, 0.6f);
		}
		changed();
	}

	/** mB a tick of air the encased fans against its wind box blow in. */
	private float fans() {
		Direction side = BessemerConverterBlock.windSide(getBlockState());
		return level.getBlockEntity(worldPosition.relative(side)) instanceof EncasedFanBlockEntity fan
			&& fan.getAirFlowDirection() == side.getOpposite() ? Math.abs(fan.getSpeed()) / AIR_PER_RPM : 0;
	}

	/** Tipped, it pours what rises over its mouth, its steel first, as a crucible pours. */
	private void pour() {
		int over = stored() - Mth.floor(HOLDS * CrucibleBlockEntity.retained(tilt));
		if (stored() == 0 || over <= 0) {
			stopPouring();
			return;
		}
		boolean ofSteel = steel > 0;
		int amount = Math.min(Math.min(over, POUR_RATE), ofSteel ? steel : pig);
		FluidStack poured = (ofSteel ? MoltenMetal.STEEL : MoltenMetal.PIG_IRON).stack(amount);
		if (ofSteel)
			steel -= amount;
		else
			pig -= amount;
		changed();

		BlockPos solid = landing();
		BlockPos air = solid == null ? lipColumn().below(MetalPour.MAX_FALL - 1) : solid.above();
		int left = amount - (solid == null ? 0 : MetalPour.catchAt(level, solid, poured, null));
		if (left > 0)
			spill.add(level, air, new FluidStack(poured, left), lipColumn().getY());

		float bottom = solid == null ? air.getY() : solid.getY() + (float) MetalPour.top(level, solid, facing());
		if (!poured.isFluidEqual(pouring) || bottom != streamBottom) {
			pouring = new FluidStack(poured, 1);
			streamBottom = bottom;
			sendData();
		}
	}

	/**
	 * Its slag floats on the metal, so it comes over the lip once the metal has all gone, tipped far enough to pour: one
	 * every {@link #SLAG_TIPS_EVERY} ticks, into what takes items under the lip (a depot, a chest, a belt) or, failing
	 * that, out onto the ground in front.
	 */
	private void tipSlag() {
		if (slag <= 0 || stored() > 0 || tilt < BLOWS_BELOW || level.getGameTime() % SLAG_TIPS_EVERY != 0)
			return;
		ItemStack tipped = ModRefinery.VANADIUM_SLAG.asStack();
		Vec3 lip = Vec3.atLowerCornerOf(worldPosition).add(lipPosition(tilt));
		BlockPos landing = landing();
		BlockEntity below = landing == null ? null : level.getBlockEntity(landing);
		// a chest, hopper or belt under the mouth takes it; what took the steel (a crucible, a mold, a tank) doesn't,
		// and it lands on top of that to be picked up
		IItemHandler into = below == null || below.getCapability(ForgeCapabilities.FLUID_HANDLER, Direction.UP).isPresent()
			? null : below.getCapability(ForgeCapabilities.ITEM_HANDLER, Direction.UP).resolve().orElse(null);
		if (into == null || !ItemHandlerHelper.insertItem(into, tipped, false).isEmpty()) {
			ItemEntity dropped = new ItemEntity(level, lip.x, lip.y - 0.2, lip.z, tipped);
			dropped.setDeltaMovement(facing().getStepX() * 0.05, 0, facing().getStepZ() * 0.05);
			level.addFreshEntity(dropped);
		}
		slag--;
		changed();
		level.playSound(null, lip.x, lip.y, lip.z, SoundEvents.LAVA_EXTINGUISH, SoundSource.BLOCKS, 0.4f, 1.3f);
		if (level instanceof ServerLevel server)
			server.sendParticles(ParticleTypes.LAVA, lip.x, lip.y, lip.z, 2, 0.05, 0.02, 0.05, 0);
	}

	private void stopPouring() {
		spill.flush(level, lipColumn().getY());
		if (pouring.isEmpty())
			return;
		pouring = FluidStack.EMPTY;
		sendData();
	}

	/** The column its stream falls down: in front of its mouth. */
	public BlockPos lipColumn() {
		return worldPosition.relative(facing());
	}

	@Nullable
	@Override
	public BlockPos pourColumn() {
		return lipColumn();
	}

	@Override
	public Direction pourFacing() {
		return facing();
	}

	@Nullable
	private BlockPos landing() {
		return MetalPour.landing(level, lipColumn());
	}

	/**
	 * Where the edge of its mouth is, tipped {@code tilt} degrees, from this block's corner: it swings forward and down
	 * about the trunnions, and the stream leaves it just in front of the block however far it is tipped.
	 */
	public Vec3 lipPosition(float tilt) {
		return mouthPoint(tilt, 5 / 16d, true);
	}

	/** The middle of its mouth, tipped {@code tilt} degrees, from this block's corner: where its flame stands. */
	public Vec3 mouthPosition(float tilt) {
		return mouthPoint(tilt, 2.5 / 16d, false);
	}

	private Vec3 mouthPoint(float tilt, double out, boolean inFront) {
		double up = .5, rad = Math.toRadians(tilt);
		double y = up * Math.cos(rad) - out * Math.sin(rad);
		double forward = up * Math.sin(rad) + out * Math.cos(rad);
		if (inFront)
			forward = Math.max(forward, .53);
		Direction facing = facing();
		return new Vec3(.5 + facing.getStepX() * forward, .5 + y, .5 + facing.getStepZ() * forward);
	}

	// ------------------------------------------------------------------------------------------------ hands

	/**
	 * A bucket of molten pig iron pours in while it stands upright; an empty bucket takes a bucket of what it holds. An
	 * empty hand takes out its vanadium slag once the metal has gone (0.124.0).
	 */
	public InteractionResult use(Player player, InteractionHand hand) {
		ItemStack held = player.getItemInHand(hand);
		if (held.isEmpty() && slag > 0 && stored() == 0) {
			if (!level.isClientSide) {
				ItemHandlerHelper.giveItemToPlayer(player, ModRefinery.VANADIUM_SLAG.asStack(slag));
				slag = 0;
				changed();
				level.playSound(null, worldPosition, SoundEvents.GRAVEL_BREAK, SoundSource.BLOCKS, 0.6f, 1.2f);
			}
			return InteractionResult.sidedSuccess(level.isClientSide);
		}
		if (held.is(Items.BUCKET)) {
			MoltenMetal metal = steel >= MoltenMetal.SOURCE ? MoltenMetal.STEEL
				: pig >= MoltenMetal.SOURCE ? MoltenMetal.PIG_IRON : null;
			if (metal == null)
				return InteractionResult.PASS;
			if (!level.isClientSide) {
				if (metal == MoltenMetal.STEEL)
					steel -= MoltenMetal.SOURCE;
				else
					pig -= MoltenMetal.SOURCE;
				changed();
				player.setItemInHand(hand, ItemHandlerHelper.copyStackWithSize(held, held.getCount() - 1));
				ItemHandlerHelper.giveItemToPlayer(player, ModFluids.molten(metal).bucket().asStack());
				level.playSound(null, worldPosition, SoundEvents.BUCKET_FILL_LAVA, SoundSource.BLOCKS, 1, 1);
			}
			return InteractionResult.sidedSuccess(level.isClientSide);
		}
		if (held.getItem() instanceof BucketItem bucket && MoltenMetal.of(bucket.getFluid()) != null) {
			// what it can't take stays in the bucket: passed on, the bucket would empty itself out on top
			FluidStack poured = new FluidStack(bucket.getFluid(), MoltenMetal.SOURCE);
			if (fill(poured, FluidAction.SIMULATE) < MoltenMetal.SOURCE)
				return InteractionResult.sidedSuccess(level.isClientSide);
			if (!level.isClientSide) {
				fill(poured, FluidAction.EXECUTE);
				if (!player.isCreative())
					player.setItemInHand(hand, new ItemStack(Items.BUCKET));
				level.playSound(null, worldPosition, SoundEvents.BUCKET_EMPTY_LAVA, SoundSource.BLOCKS, 1, 1);
			}
			return InteractionResult.sidedSuccess(level.isClientSide);
		}
		return InteractionResult.PASS;
	}

	/** Broken, what it held runs out where it stood and sets, and its slag drops. */
	void broken() {
		spill.flush(level, lipColumn().getY());
		if (slag > 0 && !level.isClientSide) {
			Block.popResource(level, worldPosition, ModRefinery.VANADIUM_SLAG.asStack(slag));
			slag = 0;
		}
		if (stored() == 0 || !(level instanceof ServerLevel server))
			return;
		List<FluidStack> held = new ArrayList<>();
		if (steel > 0)
			held.add(MoltenMetal.STEEL.stack(steel));
		if (pig > 0)
			held.add(MoltenMetal.PIG_IRON.stack(pig));
		pig = steel = 0;
		BlockPos at = worldPosition;
		// the block is mid-removal, so what it held sets there once it has gone
		server.getServer().tell(new TickTask(server.getServer().getTickCount(), () -> {
			for (FluidStack fluid : held)
				Spills.spill(server, List.of(at), fluid);
		}));
	}

	// ------------------------------------------------------------------------------------------------ goggles

	@Override
	public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
		boolean kinetic = super.addToGoggleTooltip(tooltip, isPlayerSneaking);
		if (kinetic)
			tooltip.add(Component.empty());
		tooltip.add(line(Component.translatable("block.esoterra_core.bessemer_converter")));
		tooltip.add(line(Component.translatable("esoterra_core.goggles.crucible.holds", stored(), HOLDS)
			.withStyle(ChatFormatting.GRAY)));
		if (pig > 0)
			tooltip.add(metal(MoltenMetal.PIG_IRON, pig));
		if (steel > 0)
			tooltip.add(metal(MoltenMetal.STEEL, steel));
		if (slag > 0)
			tooltip.add(line(Component.translatable("esoterra_core.goggles.bessemer_converter.slag", slag)
				.withStyle(ChatFormatting.GRAY)));
		if (blast != Blast.NONE)
			tooltip.add(line(Component.translatable(blast == Blast.OXYGEN ? "esoterra_core.goggles.bessemer_converter.oxygen"
				: "esoterra_core.goggles.bessemer_converter.air", Math.round(blastRate)).withStyle(ChatFormatting.GOLD)));
		else if (pig > 0)
			tooltip.add(line(Component.translatable(tilt >= BLOWS_BELOW ? "esoterra_core.goggles.bessemer_converter.tipped"
				: "esoterra_core.goggles.bessemer_converter.no_blast", Math.round(BLOWS_BELOW))
				.withStyle(ChatFormatting.DARK_GRAY)));
		if (tilt > 0)
			tooltip.add(line(Component.translatable(pouring.isEmpty() ? "esoterra_core.goggles.crucible.tipped"
				: "esoterra_core.goggles.crucible.pouring", Math.round(tilt)).withStyle(ChatFormatting.GRAY)));
		return true;
	}

	private static Component metal(MoltenMetal metal, int amount) {
		return Component.literal("     ").append(metal.stack(amount).getDisplayName().copy()
			.withStyle(ChatFormatting.GOLD)).append(Component.literal(" " + amount + " mB").withStyle(ChatFormatting.GRAY));
	}

	private static Component line(Component text) {
		return Component.literal("    ").append(text);
	}

	// ------------------------------------------------------------------------------------------------ capabilities

	/** Its mouth takes pig iron from above; its wind box takes air and oxygen at its side. */
	@Nonnull
	@Override
	public <T> LazyOptional<T> getCapability(@Nonnull Capability<T> cap, @Nullable Direction side) {
		if (cap == ForgeCapabilities.FLUID_HANDLER) {
			if (side == BessemerConverterBlock.windSide(getBlockState()))
				return windBox.cast();
			if (side == Direction.UP || side == null)
				return mouth.cast();
		}
		return super.getCapability(cap, side);
	}

	@Override
	public void invalidateCaps() {
		super.invalidateCaps();
		mouth.invalidate();
		windBox.invalidate();
	}

	/** Its mouth: pig iron goes in while it stands upright; nothing comes out but by tipping it. */
	private class Mouth implements IFluidHandler {
		@Override
		public int getTanks() {
			return 2;
		}

		@Nonnull
		@Override
		public FluidStack getFluidInTank(int tank) {
			int amount = tank == 0 ? pig : steel;
			return amount <= 0 ? FluidStack.EMPTY : (tank == 0 ? MoltenMetal.PIG_IRON : MoltenMetal.STEEL).stack(amount);
		}

		@Override
		public int getTankCapacity(int tank) {
			return HOLDS;
		}

		@Override
		public boolean isFluidValid(int tank, @Nonnull FluidStack stack) {
			return tank == 0 && MoltenMetal.of(stack) == MoltenMetal.PIG_IRON;
		}

		@Override
		public int fill(FluidStack resource, FluidAction action) {
			return BessemerConverterBlockEntity.this.fill(resource, action);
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

	/** Its wind box: air and oxygen piped in, each to its own tank. */
	private class WindBox implements IFluidHandler {
		@Override
		public int getTanks() {
			return 2;
		}

		@Nonnull
		@Override
		public FluidStack getFluidInTank(int tank) {
			return (tank == 0 ? air : oxygen).getFluid();
		}

		@Override
		public int getTankCapacity(int tank) {
			return WIND_HOLDS;
		}

		@Override
		public boolean isFluidValid(int tank, @Nonnull FluidStack stack) {
			return (tank == 0 ? air : oxygen).isFluidValid(stack);
		}

		@Override
		public int fill(FluidStack resource, FluidAction action) {
			return air.isFluidValid(resource) ? air.fill(resource, action) : oxygen.fill(resource, action);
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

	// ------------------------------------------------------------------------------------------------ saving

	@Override
	protected void write(CompoundTag tag, boolean clientPacket) {
		super.write(tag, clientPacket);
		tag.putInt("Pig", pig);
		tag.putInt("Steel", steel);
		tag.putInt("Slag", slag);
		tag.putFloat("Tilt", tilt);
		tag.putInt("Blast", blast.ordinal());
		tag.putFloat("BlastRate", blastRate);
		if (!pouring.isEmpty()) {
			tag.put("Pouring", pouring.writeToNBT(new CompoundTag()));
			tag.putFloat("StreamBottom", streamBottom);
		}
		if (!clientPacket) {
			tag.putFloat("Converted", converted);
			tag.putInt("SlagBlown", slagBlown);
			tag.put("Air", air.writeToNBT(new CompoundTag()));
			tag.put("Oxygen", oxygen.writeToNBT(new CompoundTag()));
			spill.write(tag);
		}
	}

	@Override
	protected void read(CompoundTag tag, boolean clientPacket) {
		super.read(tag, clientPacket);
		pig = tag.getInt("Pig");
		steel = tag.getInt("Steel");
		slag = tag.getInt("Slag");
		// the client tips it along with the shaft between updates, and only takes the server's angle if it is well out
		float synced = tag.getFloat("Tilt");
		if (!clientPacket || !tilting || Math.abs(synced - tilt) > 2)
			tilt = prevTilt = synced;
		blast = Blast.values()[Math.floorMod(tag.getInt("Blast"), Blast.values().length)];
		blastRate = tag.getFloat("BlastRate");
		pouring = tag.contains("Pouring") ? FluidStack.loadFluidStackFromNBT(tag.getCompound("Pouring"))
			: FluidStack.EMPTY;
		streamBottom = tag.getFloat("StreamBottom");
		if (!clientPacket) {
			converted = tag.getFloat("Converted");
			slagBlown = tag.getInt("SlagBlown");
			air.readFromNBT(tag.getCompound("Air"));
			oxygen.readFromNBT(tag.getCompound("Oxygen"));
			spill.read(tag);
		}
	}

	/** Drawn with its stream, which falls well below it. */
	@Override
	protected AABB createRenderBoundingBox() {
		return new AABB(worldPosition).inflate(1).expandTowards(0, -MetalPour.MAX_FALL, 0);
	}
}
