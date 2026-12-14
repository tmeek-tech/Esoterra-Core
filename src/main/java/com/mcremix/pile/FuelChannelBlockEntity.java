package com.mcremix.pile;

import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

import com.mcremix.radiation.Radioactivity;
import com.mcremix.registry.ModPile;
import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandler;

/**
 * A fuel channel at work (0.132.0). It holds one slug, target or source ({@link #load}) and how far it has got in the
 * pile ({@link #exposure}: kJ a slug has made, or kJ of neutrons a target has taken), which goes with it into the item
 * when it leaves. Funnels, chutes, hoppers and arms push into a line through its end faces ({@link FuelChannelBlock#push});
 * nothing draws out of it.
 * <p>
 * One channel leads each pile: the lowest, then furthest north, then west ({@link Pile#leader}). Every
 * {@link #TRACE_TICKS} ticks it traces the pile afresh, and it alone works the pile out ({@link PileCore}), telling every
 * channel how the pile stands, which each keeps, so whichever leads next carries on from there, and shows on the goggles.
 * The rest look in on their leader as often; one that finds it gone traces the pile itself and has its new leader take
 * over.
 */
public class FuelChannelBlockEntity extends SmartBlockEntity implements IHaveGoggleInformation {
	public static final int TRACE_TICKS = 40;

	private ItemStack load = ItemStack.EMPTY;
	private double exposure;
	/** Seconds its slug has been hotter than its can holds. */
	private int over;

	/** As its leader last measured it: the flux, what its slug made, kW, and how hot its slug is, C. */
	private float flux, made, can = 20;
	/** The pile as its leader last told it: kept so a new leader carries on, and shown on the goggles. */
	private double power, graphite = 20, decay;
	private int heat = -1;
	private float k;
	private int slugs, sizeX, sizeY, sizeZ;

	@Nullable
	private PileCore core;
	@Nullable
	private BlockPos leader;
	private int traceIn, ticks;
	private boolean syncQueued;

	private final Map<Direction, LazyOptional<IItemHandler>> ends = new EnumMap<>(Direction.class);
	private LazyOptional<IItemHandler> view = LazyOptional.of(View::new);

	public FuelChannelBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	@Override
	public void addBehaviours(List<BlockEntityBehaviour> behaviours) {}

	// ------------------------------------------------------------------------------------------------ what it holds

	public ItemStack load() {
		return load;
	}

	public double exposure() {
		return exposure;
	}

	/** How far its slug has burnt, 0 to 1; 0 for anything but a slug. */
	public double burnup() {
		return load.getItem() instanceof FuelSlugItem ? Math.min(1, exposure / PileModel.SLUG_ENERGY) : 0;
	}

	/** What leaves it: what it holds, carrying how far it got. */
	public ItemStack out() {
		if (load.isEmpty())
			return ItemStack.EMPTY;
		if (load.getItem() instanceof FuelSlugItem)
			return FuelSlugItem.withBurnup(load, burnup());
		if (load.getItem() instanceof TargetItem) {
			double share = IrradiatingRecipe.of(level, load).map(r -> exposure / r.kilojoules()).orElse(0.0);
			return TargetItem.withIrradiated(load, share);
		}
		return load.copy();
	}

	/** Puts one of {@code stack} in it, or empties it, taking how far it had got from the item. */
	public void put(ItemStack stack) {
		exposure = 0;
		if (stack.getItem() instanceof FuelSlugItem)
			exposure = FuelSlugItem.burnup(stack) * PileModel.SLUG_ENERGY;
		else if (stack.getItem() instanceof TargetItem)
			exposure = TargetItem.irradiated(stack) * IrradiatingRecipe.of(level, stack).map(IrradiatingRecipe::kilojoules)
				.orElse(0.0);
		load = stack.isEmpty() ? ItemStack.EMPTY : stack.copyWithCount(1);
		load.removeTagKey(FuelSlugItem.BURNUP);
		load.removeTagKey(TargetItem.IRRADIATED);
		if (load.hasTag() && load.getTag().isEmpty())
			load.setTag(null);
		over = 0;
		changed();
	}

	/** Takes what {@code other} holds, as a push moves it along. */
	void takeFrom(FuelChannelBlockEntity other) {
		load = other.load.copy();
		exposure = other.exposure;
		over = other.over;
		changed();
	}

	/** A second of its slug making {@code kw}: spent once it has made all it will. */
	void burn(double kw) {
		exposure += kw;
		if (exposure >= PileModel.SLUG_ENERGY) {
			load = new ItemStack(ModPile.SPENT_FUEL_SLUG.get());
			exposure = 0;
			changed();
		}
	}

	/** A second of its target taking {@code flux}: done once it has taken all it needs. */
	void irradiate(double flux, IrradiatingRecipe recipe) {
		exposure += flux;
		if (exposure >= recipe.kilojoules()) {
			load = recipe.result();
			exposure = 0;
			changed();
		}
	}

	/** Its can fails: the slug, or what is left of a spent one, burns. */
	void catchFire() {
		if (load.getItem() instanceof FuelSlugItem || load.is(ModPile.SPENT_FUEL_SLUG.get())) {
			load = new ItemStack(ModPile.BURNT_FUEL_SLUG.get());
			exposure = 0;
		}
		over = 0;
		changed();
		if (level != null)
			level.setBlock(worldPosition, getBlockState().setValue(FuelChannelBlock.BURNING, true), Block.UPDATE_CLIENTS);
	}

	/** Seconds over its can's limit, counting this one. */
	int overheated() {
		return ++over;
	}

	void cooled() {
		over = 0;
	}

	/**
	 * Its leader's measure of it this second: the flux, what its slug makes and how hot its can is, which also set how its
	 * bore glows and how its can glows (0.139.0, {@link FuelChannelBlock#GLOW} and {@link FuelChannelBlock#HEAT}). It
	 * also puts its nozzles right, for a pile built before they were (0.139.0).
	 */
	void measured(double flux, double made, double can) {
		if (Math.abs(this.made - made) > Math.max(0.5, 0.05 * this.made) || Math.abs(this.can - can) > 2
			|| Math.abs(this.flux - flux) > Math.max(0.5, 0.05 * this.flux))
			syncQueued = true;
		this.flux = (float) flux;
		this.made = (float) made;
		this.can = (float) can;
		BlockState state = getBlockState();
		if (level == null || level.isClientSide || !(state.getBlock() instanceof FuelChannelBlock))
			return;
		int glow = FuelChannelBlock.glow(flux, state.getValue(FuelChannelBlock.GLOW));
		int heat = FuelChannelBlock.heat(can, state.getValue(FuelChannelBlock.HEAT));
		BlockState now = FuelChannelBlock.nozzles(state, level, worldPosition).setValue(FuelChannelBlock.GLOW, glow)
			.setValue(FuelChannelBlock.HEAT, heat);
		if (now != state)
			level.setBlock(worldPosition, now, Block.UPDATE_CLIENTS);
	}

	/** How hot its slug is, C, as last measured. */
	public float canTemperature() {
		return can;
	}

	/** What a fresh slug would make here, kW: the flux, as last measured. */
	public float flux() {
		return flux;
	}

	/** kW its slug makes, as last measured. */
	public float made() {
		return made;
	}

	private void changed() {
		setChanged();
		syncQueued = true;
		if (level == null || level.isClientSide)
			return;
		BlockState state = getBlockState();
		FuelChannelBlock.Load look = PileLoads.kind(level, load).look();
		if (state.getBlock() instanceof FuelChannelBlock && state.getValue(FuelChannelBlock.LOAD) != look)
			level.setBlock(worldPosition, state.setValue(FuelChannelBlock.LOAD, look), Block.UPDATE_CLIENTS);
	}

	/**
	 * The dose a second it gives a block away (card 113): what it holds, and, in a running pile, the neutrons and gamma
	 * rays where it is, which a pile gives off by its power, and a fire's fission products.
	 */
	public double radioactivity() {
		double dose = Radioactivity.of(out()) + PileCore.DOSE_PER_KW * flux;
		if (getBlockState().getValue(FuelChannelBlock.BURNING))
			dose += PileCore.BURNING_DOSE;
		return dose;
	}

	// ------------------------------------------------------------------------------------------------ leading

	@Nullable
	public PileCore core() {
		return core;
	}

	@Override
	public void tick() {
		super.tick();
		if (level == null || level.isClientSide)
			return;
		if (traceIn == 0)
			traceIn = 1 + Math.floorMod(worldPosition.asLong() * 31, TRACE_TICKS);
		if (core != null) {
			core.tick();
			if (++ticks % 20 == 0)
				core.second((ServerLevel) level);
		}
		if (--traceIn <= 0) {
			traceIn = TRACE_TICKS;
			if (core != null)
				lead();
			else
				follow();
		}
		if (syncQueued && level.getGameTime() % 10 == 0) {
			syncQueued = false;
			sendData();
		}
	}

	/** As leader: traces the pile afresh, handing it over if another channel leads it now, and tells every channel. */
	private void lead() {
		Pile pile = Pile.trace(level, worldPosition);
		// part of it unloaded: it carries on as last traced whole, rather than as the part it can see
		if (!pile.loaded && core.pile().loaded)
			return;
		BlockPos first = pile.leader();
		if (!worldPosition.equals(first)) {
			PileCore was = core;
			stepDown();
			if (level.getBlockEntity(first) instanceof FuelChannelBlockEntity next)
				next.takeOver(pile, was);
			return;
		}
		core.retrace(pile);
		Piles.claim(level, pile, this);
		report(pile);
	}

	/** As one of the rest: if its leader is gone, or leads a pile without it, traces the pile and has its leader lead. */
	private void follow() {
		if (leader != null && level.isLoaded(leader) && level.getBlockEntity(leader) instanceof FuelChannelBlockEntity lead
			&& lead.core != null && lead.core.pile().contains(worldPosition))
			return;
		Pile pile = Pile.trace(level, worldPosition);
		if (level.getBlockEntity(pile.leader()) instanceof FuelChannelBlockEntity lead)
			lead.takeOver(pile, null);
	}

	/** Leads {@code pile}, carrying on from {@code from} if a leader hands it over, else from what it last heard. */
	void takeOver(Pile pile, @Nullable PileCore from) {
		if (core == null)
			core = from != null ? from : new PileCore(pile, power, graphite, decay, heat);
		core.retrace(pile);
		leader = worldPosition;
		Piles.claim(level, pile, this);
		report(pile);
	}

	private void stepDown() {
		core = null;
		if (level != null)
			Piles.release(level, this);
	}

	/** Tells every channel of {@code pile} who leads it and how it stands. */
	private void report(Pile pile) {
		for (BlockPos pos : pile.channels)
			if (level.getBlockEntity(pos) instanceof FuelChannelBlockEntity channel)
				channel.told(worldPosition, core, pile);
	}

	private void told(BlockPos leader, PileCore core, Pile pile) {
		this.leader = leader;
		if (Math.abs(power - core.power) > Math.max(0.5, 0.02 * power) || Math.abs(graphite - core.graphite) > 1
			|| heat != core.heat || Math.abs(k - core.k) > 1e-4 || slugs != core.slugs || sizeX != pile.sizeX()
			|| sizeY != pile.sizeY() || sizeZ != pile.sizeZ())
			syncQueued = true;
		power = core.power;
		graphite = core.graphite;
		decay = core.decay;
		heat = core.heat;
		k = (float) core.k;
		slugs = core.slugs;
		sizeX = pile.sizeX();
		sizeY = pile.sizeY();
		sizeZ = pile.sizeZ();
		setChanged();
	}

	@Override
	public void remove() {
		super.remove();
		if (core != null && level != null)
			Piles.release(level, this);
	}

	@Override
	public void onChunkUnloaded() {
		super.onChunkUnloaded();
		if (core != null && level != null)
			Piles.release(level, this);
	}

	/** Broken, it drops what it holds. */
	@Override
	public void destroy() {
		super.destroy();
		if (level != null && !level.isClientSide && !load.isEmpty())
			Containers.dropItemStack(level, worldPosition.getX() + 0.5, worldPosition.getY() + 0.5,
				worldPosition.getZ() + 0.5, out());
		if (core != null && level != null)
			Piles.release(level, this);
	}

	// ------------------------------------------------------------------------------------------------ goggles

	@Override
	public boolean addToGoggleTooltip(List<Component> tooltip, boolean sneaking) {
		tooltip.add(line(Component.translatable("esoterra_core.goggles.pile.title")));
		if (sizeX > 0) {
			tooltip.add(line(Component.translatable("esoterra_core.goggles.pile.size", sizeX, sizeY, sizeZ, slugs)
				.withStyle(ChatFormatting.GRAY)));
			// under a kilowatt a pile is shut down, or starting up if its neutrons are multiplying
			tooltip.add(line(power >= 1
				? Component.translatable("esoterra_core.goggles.pile.power", kilowatts(power)).withStyle(ChatFormatting.GOLD)
				: k > 1.0002 ? Component.translatable("esoterra_core.goggles.pile.starting").withStyle(ChatFormatting.GOLD)
				: Component.translatable("esoterra_core.goggles.pile.shut_down").withStyle(ChatFormatting.DARK_GRAY)));
			tooltip.add(line(Component.translatable("esoterra_core.goggles.pile.graphite", Math.round(graphite),
				Component.translatable("esoterra_core.goggles.pile.heat." + (heat + 1))).withStyle(ChatFormatting.GRAY)));
			String key = k > 1.0002 ? "rising" : k < 0.9998 && power >= 1 ? "falling" : "steady";
			MutableComponent multiplies = Component.translatable("esoterra_core.goggles.pile.k",
				String.format(Locale.ROOT, "%.4f", k));
			if (key.equals("rising"))
				multiplies.append(Component.translatable("esoterra_core.goggles.pile.doubling",
					seconds(PileModel.doubling(k))));
			tooltip.add(line(multiplies.withStyle(key.equals("rising") ? ChatFormatting.YELLOW : ChatFormatting.GRAY)));
		}
		tooltip.add(line(Component.translatable("esoterra_core.goggles.pile.channel")));
		if (load.isEmpty())
			tooltip.add(line(Component.translatable("esoterra_core.goggles.pile.empty").withStyle(ChatFormatting.DARK_GRAY)));
		else {
			MutableComponent what = load.getHoverName().copy().withStyle(ChatFormatting.WHITE);
			if (load.getItem() instanceof FuelSlugItem slug) {
				what.append(Component.translatable("esoterra_core.goggles.pile.burnt", Math.round(100 * burnup()))
					.withStyle(ChatFormatting.GRAY));
				tooltip.add(line(what));
				tooltip.add(line(Component.translatable("esoterra_core.goggles.pile.slug", kilowatts(made), Math.round(can),
					Math.round(slug.can().fails)).withStyle(can > slug.can().fails - 50 ? ChatFormatting.RED : ChatFormatting.GRAY)));
			} else {
				tooltip.add(line(what));
				IrradiatingRecipe recipe = IrradiatingRecipe.of(level, load).orElse(null);
				if (recipe != null) {
					tooltip.add(line(Component.translatable("esoterra_core.goggles.pile.irradiated",
						Math.round(100 * Math.min(1, exposure / recipe.kilojoules()))).withStyle(ChatFormatting.GRAY)));
					if (flux < recipe.minFlux())
						tooltip.add(line(Component.translatable("esoterra_core.goggles.pile.too_little", kilowatts(flux),
							kilowatts(recipe.minFlux())).withStyle(ChatFormatting.GOLD)));
				}
			}
		}
		if (getBlockState().getValue(FuelChannelBlock.BURNING))
			tooltip.add(line(Component.translatable("esoterra_core.goggles.pile.burning").withStyle(ChatFormatting.RED)));
		return true;
	}

	/** Power as people write it: kW, or MW past a thousand. */
	public static String kilowatts(double kw) {
		if (kw >= 1000)
			return String.format(Locale.ROOT, "%.2f MW", kw / 1000);
		return String.format(Locale.ROOT, kw >= 10 ? "%.0f kW" : "%.1f kW", kw);
	}

	private static String seconds(double s) {
		return s >= 600 ? Math.round(s / 60) + " min" : Math.round(s) + " s";
	}

	private static Component line(Component text) {
		return Component.literal("    ").append(text);
	}

	// ------------------------------------------------------------------------------------------------ saving

	@Override
	protected void write(CompoundTag tag, boolean clientPacket) {
		super.write(tag, clientPacket);
		if (!load.isEmpty())
			tag.put("Load", load.save(new CompoundTag()));
		tag.putDouble("Exposure", exposure);
		tag.putInt("Over", over);
		tag.putFloat("Flux", flux);
		tag.putFloat("Made", made);
		tag.putFloat("Can", can);
		tag.putDouble("Power", core != null ? core.power : power);
		tag.putDouble("Graphite", core != null ? core.graphite : graphite);
		tag.putDouble("Decay", core != null ? core.decay : decay);
		tag.putInt("Heat", core != null ? core.heat : heat);
		tag.putFloat("K", k);
		tag.putInt("Slugs", slugs);
		tag.putIntArray("Size", new int[] { sizeX, sizeY, sizeZ });
		if (clientPacket && leader != null)
			tag.put("Leader", NbtUtils.writeBlockPos(leader));
	}

	@Override
	protected void read(CompoundTag tag, boolean clientPacket) {
		super.read(tag, clientPacket);
		load = tag.contains("Load") ? ItemStack.of(tag.getCompound("Load")) : ItemStack.EMPTY;
		exposure = tag.getDouble("Exposure");
		over = tag.getInt("Over");
		flux = tag.getFloat("Flux");
		made = tag.getFloat("Made");
		can = tag.contains("Can") ? tag.getFloat("Can") : 20;
		power = tag.getDouble("Power");
		graphite = tag.contains("Graphite") ? tag.getDouble("Graphite") : 20;
		decay = tag.getDouble("Decay");
		heat = tag.contains("Heat") ? tag.getInt("Heat") : -1;
		k = tag.getFloat("K");
		slugs = tag.getInt("Slugs");
		int[] size = tag.getIntArray("Size");
		if (size.length == 3) {
			sizeX = size[0];
			sizeY = size[1];
			sizeZ = size[2];
		}
	}

	// ------------------------------------------------------------------------------------------------ pushed into

	@Override
	public <T> @Nonnull LazyOptional<T> getCapability(@Nonnull Capability<T> cap, @Nullable Direction side) {
		if (cap == ForgeCapabilities.ITEM_HANDLER) {
			if (side == null)
				return view.cast();
			if (side.getAxis() == getBlockState().getValue(FuelChannelBlock.AXIS))
				return ends.computeIfAbsent(side, s -> LazyOptional.of(() -> new End(s))).cast();
			return LazyOptional.empty();
		}
		return super.getCapability(cap, side);
	}

	@Override
	public void invalidateCaps() {
		super.invalidateCaps();
		ends.values().forEach(LazyOptional::invalidate);
		ends.clear();
		view.invalidate();
	}

	@Override
	public void reviveCaps() {
		super.reviveCaps();
		view = LazyOptional.of(View::new);
	}

	/** An end face: whatever is put in pushes the line along; nothing comes out. */
	private class End implements IItemHandler {
		private final Direction side;

		End(Direction side) {
			this.side = side;
		}

		@Override
		public int getSlots() {
			return 1;
		}

		@Override
		public @Nonnull ItemStack getStackInSlot(int slot) {
			return load;
		}

		@Override
		public @Nonnull ItemStack insertItem(int slot, @Nonnull ItemStack stack, boolean simulate) {
			if (stack.isEmpty() || level == null || level.isClientSide)
				return stack;
			FuelChannelBlock.Push push = FuelChannelBlock.push(level, worldPosition, side, stack, false, simulate);
			return push == FuelChannelBlock.Push.DONE ? stack.copyWithCount(stack.getCount() - 1) : stack;
		}

		@Override
		public @Nonnull ItemStack extractItem(int slot, int amount, boolean simulate) {
			return ItemStack.EMPTY;
		}

		@Override
		public int getSlotLimit(int slot) {
			return 1;
		}

		@Override
		public boolean isItemValid(int slot, @Nonnull ItemStack stack) {
			return PileLoads.fits(level, stack);
		}
	}

	/** Read only, as anything with no face to push through sees it. */
	private class View implements IItemHandler {
		@Override
		public int getSlots() {
			return 1;
		}

		@Override
		public @Nonnull ItemStack getStackInSlot(int slot) {
			return load;
		}

		@Override
		public @Nonnull ItemStack insertItem(int slot, @Nonnull ItemStack stack, boolean simulate) {
			return stack;
		}

		@Override
		public @Nonnull ItemStack extractItem(int slot, int amount, boolean simulate) {
			return ItemStack.EMPTY;
		}

		@Override
		public int getSlotLimit(int slot) {
			return 1;
		}

		@Override
		public boolean isItemValid(int slot, @Nonnull ItemStack stack) {
			return false;
		}
	}
}
