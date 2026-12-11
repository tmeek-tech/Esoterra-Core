package com.mcremix.hardmetals;

import java.util.List;
import java.util.Optional;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

import org.patryk3211.powergrid.electricity.base.IElectricEntity;
import org.patryk3211.powergrid.electricity.base.ThermalBehaviour;
import org.patryk3211.powergrid.electricity.base.ElectricBlockEntity;
import org.patryk3211.powergrid.electricity.sim.SwitchedWire;

import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;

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
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandler;

/**
 * A {@link SinteringClampBlock Sintering Clamp} at work (0.127.0, card 56's pick). The bar in its jaws is the circuit:
 * with nothing clamped, no current passes; with a bar clamped, the clamp has the resistance Power Grid gives its basin
 * heater, so the same voltage that runs a heater runs it. While it draws at least its bar's
 * {@link SinteringRecipe#minPower() least power}, the bar takes the power as heat and sinters once it has taken its
 * {@link SinteringRecipe#energy() energy}: a pressed tungsten bar 120 kJ at 2 kW or more, a minute at a basin heater's
 * rated 2.6 kW; molybdenum, which melts a thousand degrees lower, half that at 1 kW. Below its least power a bar only
 * glows. The jaws are water-cooled copper and shed up to {@link #RATED_POWER} watts; past that they overheat as Power
 * Grid's parts do. The bar glows ({@link SinteringClampBlock#LIT}) while {@link #GLOW_POWER} or more runs through it.
 */
public class SinteringClampBlockEntity extends ElectricBlockEntity implements IHaveGoggleInformation {
	/** Watts the jaws shed, water-cooled, before they start to overheat. */
	public static final float RATED_POWER = 16000;
	/** How much heat they take before they warm a degree: heavy copper. */
	public static final float THERMAL_MASS = 6;
	/** Watts through a bar that make it glow. */
	public static final double GLOW_POWER = 500;

	// set while the circuit is built, during construction
	private SwitchedWire jaws;
	private ItemStack bar = ItemStack.EMPTY;
	/** Joules the clamped bar has taken towards sintering. */
	private double energy;
	/** Watts it drew last tick, kept for the goggles. */
	private float watts;
	private int syncIn;
	private final LazyOptional<IItemHandler> items = LazyOptional.of(Jaws::new);

	public SinteringClampBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	public ItemStack bar() {
		return bar;
	}

	public double energy() {
		return energy;
	}

	public float watts() {
		return watts;
	}

	/** The recipe the clamped bar sinters by: empty once it has, or with nothing clamped. */
	public Optional<SinteringRecipe> recipe() {
		return SinteringRecipe.of(level, bar);
	}

	/** Built while the block entity is made, before its bar is read: open until its first tick finds one clamped. */
	@Override
	public void buildCircuit(IElectricEntity.CircuitBuilder builder) {
		builder.setTerminalCount(2);
		jaws = builder.connectSwitch(resistance(), builder.terminalNode(0), builder.terminalNode(1),
			bar != null && !bar.isEmpty());
	}

	@Nullable
	@Override
	public ThermalBehaviour specifyThermalBehaviour() {
		return ThermalBehaviour.forMaxPower(this, THERMAL_MASS, RATED_POWER);
	}

	@Override
	public void electricalTick() {
		if (level == null || jaws == null)
			return;
		boolean clamped = !bar.isEmpty();
		if (jaws.getState() != clamped)
			jaws.setState(clamped);
		applyPower(jaws);
		// only the server works it and sets its look; a Ponder scene sets its look by hand
		if (level.isClientSide)
			return;
		double power = clamped ? jaws.power() : 0;
		watts = Double.isFinite(power) && power > 0 ? (float) power : 0;
		Optional<SinteringRecipe> recipe = recipe();
		boolean working = recipe.isPresent() && watts >= recipe.get().minPower();
		if (working) {
			energy += watts / 20.0;
			if (!level.isClientSide && level.getGameTime() % 10 == 0)
				sparks(2);
			if (energy >= recipe.get().energy())
				sinter(recipe.get());
		}
		showState();
		if (working || watts > 0) {
			if (--syncIn <= 0) {
				syncIn = 10;
				sendData();
			}
		}
	}

	/** The bar has taken its energy: its grains have welded into one. */
	private void sinter(SinteringRecipe recipe) {
		bar = recipe.result();
		energy = 0;
		if (!level.isClientSide) {
			sparks(10);
			level.playSound(null, worldPosition, SoundEvents.LAVA_EXTINGUISH, SoundSource.BLOCKS, 0.4f, 1.6f);
		}
		setChanged();
		sendData();
	}

	private void sparks(int count) {
		if (!(level instanceof ServerLevel server))
			return;
		Vec3 at = Vec3.atCenterOf(worldPosition).add(0, -0.05, 0);
		server.sendParticles(ParticleTypes.ELECTRIC_SPARK, at.x, at.y, at.z, count, 0.15, 0.04, 0.15, 0.05);
	}

	/** What its blockstate shows: what is clamped, and whether it glows. */
	private void showState() {
		BlockState state = getBlockState();
		SinteringClampBlock.Bar shown = bar.isEmpty() ? SinteringClampBlock.Bar.NONE
			: recipe().isPresent() ? SinteringClampBlock.Bar.PRESSED : SinteringClampBlock.Bar.SINTERED;
		boolean lit = !bar.isEmpty() && watts >= GLOW_POWER;
		if (!state.hasProperty(SinteringClampBlock.BAR) || state.getValue(SinteringClampBlock.BAR) == shown
			&& state.getValue(SinteringClampBlock.LIT) == lit)
			return;
		level.setBlockAndUpdate(worldPosition, state.setValue(SinteringClampBlock.BAR, shown)
			.setValue(SinteringClampBlock.LIT, lit));
	}

	/** A pressed bar from the hand into empty jaws. */
	public InteractionResult clamp(Player player, ItemStack held) {
		if (!bar.isEmpty() || SinteringRecipe.of(level, held).isEmpty())
			return InteractionResult.PASS;
		if (!level.isClientSide) {
			bar = held.copyWithCount(1);
			if (!player.getAbilities().instabuild)
				held.shrink(1);
			changed();
			level.playSound(null, worldPosition, SoundEvents.CHAIN_PLACE, SoundSource.BLOCKS, 0.8f, 0.8f);
		}
		return InteractionResult.sidedSuccess(level.isClientSide);
	}

	/** Whatever is clamped, into the hand, finished or not; a bar taken out part done starts again. */
	public InteractionResult takeOut(Player player) {
		if (bar.isEmpty())
			return InteractionResult.PASS;
		if (!level.isClientSide) {
			player.getInventory().placeItemBackInInventory(bar);
			bar = ItemStack.EMPTY;
			changed();
			level.playSound(null, worldPosition, SoundEvents.CHAIN_HIT, SoundSource.BLOCKS, 0.8f, 1.0f);
		}
		return InteractionResult.sidedSuccess(level.isClientSide);
	}

	private void changed() {
		energy = 0;
		if (jaws != null)
			jaws.setState(!bar.isEmpty());
		showState();
		setChanged();
		sendData();
	}

	@Override
	public void destroy() {
		super.destroy();
		if (level != null && !bar.isEmpty())
			Containers.dropItemStack(level, worldPosition.getX() + 0.5, worldPosition.getY() + 0.5,
				worldPosition.getZ() + 0.5, bar);
		bar = ItemStack.EMPTY;
	}

	@Override
	@Nonnull
	public <T> LazyOptional<T> getCapability(@Nonnull Capability<T> cap, @Nullable Direction side) {
		if (cap == ForgeCapabilities.ITEM_HANDLER)
			return items.cast();
		return super.getCapability(cap, side);
	}

	@Override
	public void invalidateCaps() {
		super.invalidateCaps();
		items.invalidate();
	}

	@Override
	protected void write(CompoundTag tag, boolean clientPacket) {
		super.write(tag, clientPacket);
		tag.put("Bar", bar.save(new CompoundTag()));
		tag.putDouble("Energy", energy);
		if (clientPacket)
			tag.putFloat("Watts", watts);
	}

	@Override
	protected void read(CompoundTag tag, boolean clientPacket) {
		super.read(tag, clientPacket);
		bar = ItemStack.of(tag.getCompound("Bar"));
		energy = tag.getDouble("Energy");
		if (clientPacket)
			watts = tag.getFloat("Watts");
	}

	@Override
	public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
		String key = "esoterra_core.goggles.sintering_clamp.";
		if (bar.isEmpty()) {
			tooltip.add(line(Component.translatable(key + "empty").withStyle(ChatFormatting.GRAY)));
			return true;
		}
		tooltip.add(line(Component.translatable(key + "bar", bar.getHoverName()).withStyle(ChatFormatting.GRAY)));
		Optional<SinteringRecipe> recipe = recipe();
		if (recipe.isEmpty()) {
			tooltip.add(line(Component.translatable(key + "done").withStyle(ChatFormatting.GREEN)));
			return true;
		}
		SinteringRecipe r = recipe.get();
		if (watts >= r.minPower())
			tooltip.add(line(Component.translatable(key + "progress", Math.round(100 * energy / r.energy()),
				kilowatts(watts)).withStyle(ChatFormatting.GOLD)));
		else
			tooltip.add(line(Component.translatable(key + "short", kilowatts(r.minPower()), kilowatts(watts))
				.withStyle(ChatFormatting.RED)));
		return true;
	}

	private static Component line(Component text) {
		return Component.literal("    ").append(text);
	}

	/** Watts as kilowatts to a tenth: "2.6". */
	public static String kilowatts(double watts) {
		return String.format(java.util.Locale.ROOT, "%.1f", watts / 1000);
	}

	/** One slot: a pressed bar goes into empty jaws from a funnel, chute or hopper, and only a sintered bar comes out. */
	private class Jaws implements IItemHandler {
		@Override
		public int getSlots() {
			return 1;
		}

		@Nonnull
		@Override
		public ItemStack getStackInSlot(int slot) {
			return bar;
		}

		@Nonnull
		@Override
		public ItemStack insertItem(int slot, @Nonnull ItemStack stack, boolean simulate) {
			if (!bar.isEmpty() || stack.isEmpty() || !isItemValid(slot, stack))
				return stack;
			if (!simulate) {
				bar = stack.copyWithCount(1);
				changed();
			}
			return stack.copyWithCount(stack.getCount() - 1);
		}

		@Nonnull
		@Override
		public ItemStack extractItem(int slot, int amount, boolean simulate) {
			if (bar.isEmpty() || amount <= 0 || recipe().isPresent())
				return ItemStack.EMPTY;
			ItemStack out = bar.copy();
			if (!simulate) {
				bar = ItemStack.EMPTY;
				changed();
			}
			return out;
		}

		@Override
		public int getSlotLimit(int slot) {
			return 1;
		}

		@Override
		public boolean isItemValid(int slot, @Nonnull ItemStack stack) {
			return SinteringRecipe.of(level, stack).isPresent();
		}
	}
}
