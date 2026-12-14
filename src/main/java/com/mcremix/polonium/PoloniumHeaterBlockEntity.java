package com.mcremix.polonium;

import java.util.List;
import java.util.Locale;

import com.mcremix.heat.HeatLevel;
import com.mcremix.radiation.Radiating;
import com.mcremix.radiation.Radioactivity;
import com.mcremix.registry.ModPile;
import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;
import com.simibubi.create.content.processing.basin.BasinBlockEntity;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A polonium heater at work (0.133.0, cards 125 to 127). Each polonium bead set into it adds a bead's worth of heat, up
 * to {@link #MOST}; polonium-210 halves every {@link #HALF_LIFE_DAYS} days into lead, so what it holds falls by itself,
 * by the world's clock, loaded or not, and it runs ever cooler: over two beads' worth it is Searing, over one Hot, over
 * half a bead Warm, and then cold (card 125). Four fresh beads keep it Searing for one half-life, Hot for the next and
 * Warm for the third. More beads go in as it fades, while there is room.
 * <p>
 * Whatever is set on it takes its heat as from a fire of that heat: a basin, a boiler, a kiln. Its casing stops nearly
 * all its polonium gives off: it radiates a hundredth of its beads' worth ({@link Radiating}). Broken, it keeps its
 * polonium (card 127).
 */
public class PoloniumHeaterBlockEntity extends SmartBlockEntity implements IHaveGoggleInformation, Radiating {
	/** Polonium-210's half-life, in days (card 126: real time, game days). */
	public static final double HALF_LIFE_DAYS = 138;
	public static final double TICKS_PER_DAY = 24000;
	public static final double HALF_LIFE = HALF_LIFE_DAYS * TICKS_PER_DAY;
	/** The most it holds, in fresh beads' worth. */
	public static final double MOST = 4;
	/** Beads' worth it must hold more than to be Searing, Hot and Warm. */
	public static final double SEARING = 2, HOT = 1, WARM = 0.5;
	/** What of its polonium's rays get through its casing, as a lead pig's. */
	public static final double CASING = 0.01;
	/** How often it looks at its heat: it falls a step in months, so every five seconds does. */
	private static final int CHECK_EVERY = 100;

	/** Beads' worth it held at {@link #since}, the game time it was last fed. */
	private double worth;
	private long since;
	private int checkIn;

	public PoloniumHeaterBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	@Override
	public void addBehaviours(List<BlockEntityBehaviour> behaviours) {}

	/** What {@code worth} beads fed in at {@code since} are worth at {@code now}. */
	public static double worthAt(double worth, long since, long now) {
		if (worth <= 0)
			return 0;
		return worth * Math.pow(0.5, Math.max(0, now - since) / HALF_LIFE);
	}

	/** How hot {@code worth} beads' worth keep it. */
	public static HeatLevel heatOf(double worth) {
		if (worth > SEARING)
			return HeatLevel.SEARING;
		if (worth > HOT)
			return HeatLevel.HOT;
		if (worth > WARM)
			return HeatLevel.WARM;
		return HeatLevel.COLD;
	}

	/** Beads' worth it holds now. */
	public double worth() {
		return level == null ? worth : worthAt(worth, since, level.getGameTime());
	}

	/** Days until it falls to the next heat down, or 0 once cold. */
	public double daysToNextStep() {
		double now = worth();
		double below = now > SEARING ? SEARING : now > HOT ? HOT : now > WARM ? WARM : 0;
		if (below <= 0)
			return 0;
		return HALF_LIFE_DAYS * Math.log(now / below) / Math.log(2);
	}

	public static boolean feeds(ItemStack stack) {
		return !stack.isEmpty() && stack.is(ModPile.POLONIUM_BEAD.get());
	}

	/** A polonium bead in hand goes in, if there is room for a bead's worth more. */
	public InteractionResult feed(Player player, ItemStack held) {
		if (!feeds(held))
			return InteractionResult.PASS;
		if (level == null || level.isClientSide)
			return InteractionResult.SUCCESS;
		double now = worth();
		if (now + 1 > MOST + 1e-6) {
			double days = HALF_LIFE_DAYS * Math.log(now / (MOST - 1)) / Math.log(2);
			player.displayClientMessage(Component.translatable("esoterra_core.polonium_heater.full",
				String.format(Locale.ROOT, "%.0f", Math.ceil(days))), true);
			return InteractionResult.SUCCESS;
		}
		setWorth(now + 1);
		if (!player.getAbilities().instabuild)
			held.shrink(1);
		level.playSound(null, worldPosition, SoundEvents.IRON_TRAPDOOR_CLOSE, SoundSource.BLOCKS, 0.6f, 1.2f);
		return InteractionResult.SUCCESS;
	}

	/** Sets what it holds now, fresh from this moment. */
	public void setWorth(double beads) {
		worth = Math.max(0, beads);
		since = level == null ? 0 : level.getGameTime();
		setChanged();
		updateHeat();
		sendData();
	}

	/** For tests: as if {@code ticks} more had passed since it was last fed. */
	public void age(long ticks) {
		since -= ticks;
		setChanged();
		updateHeat();
		sendData();
	}

	@Override
	public void tick() {
		super.tick();
		if (level == null || level.isClientSide || --checkIn > 0)
			return;
		checkIn = CHECK_EVERY;
		updateHeat();
	}

	/** Shows its heat in its block state, which is what everything set on it reads, and tells them when it falls. */
	private void updateHeat() {
		if (level == null || level.isClientSide)
			return;
		BlockState state = getBlockState();
		if (!state.hasProperty(PoloniumHeaterBlock.HEAT))
			return;
		HeatLevel heat = heatOf(worth());
		if (state.getValue(PoloniumHeaterBlock.HEAT) == heat)
			return;
		level.setBlock(worldPosition, state.setValue(PoloniumHeaterBlock.HEAT, heat), Block.UPDATE_ALL);
		// a mixer or press looks for a recipe again only when its basin's contents change, and a boiler rechecks its
		// heaters only when the block under it changes: both are told, as the kiln tells them
		if (level.getBlockEntity(worldPosition.above()) instanceof BasinBlockEntity basin)
			basin.notifyChangeOfContents();
		if (level.getBlockEntity(worldPosition.above()) instanceof FluidTankBlockEntity tank)
			tank.updateBoilerTemperature();
	}

	@Override
	public double radioactivity() {
		return worth() * beadActivity() * CASING;
	}

	/** What a polonium bead gives off at a block away. */
	public static double beadActivity() {
		return Radioactivity.of(new ItemStack(ModPile.POLONIUM_BEAD.get()));
	}

	@Override
	public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
		tooltip.add(line(getBlockState().getBlock().getName()));
		double now = worth();
		HeatLevel heat = heatOf(now);
		if (now <= 0.005) {
			tooltip.add(line(Component.translatable("esoterra_core.goggles.polonium_heater.empty")
				.withStyle(ChatFormatting.GOLD)));
			return true;
		}
		tooltip.add(line(Component.translatable("esoterra_core.goggles.polonium_heater.worth",
			String.format(Locale.ROOT, "%.2f", now), String.format(Locale.ROOT, "%.0f", MOST)).withStyle(ChatFormatting.GRAY)));
		if (heat == HeatLevel.COLD) {
			tooltip.add(line(Component.translatable("esoterra_core.goggles.polonium_heater.spent")
				.withStyle(ChatFormatting.DARK_GRAY)));
		} else {
			tooltip.add(line(heat.displayName()));
			tooltip.add(line(Component.translatable("esoterra_core.goggles.polonium_heater.next",
				heatOf(now > SEARING ? SEARING : now > HOT ? HOT : WARM).displayName(),
				String.format(Locale.ROOT, "%.0f", Math.ceil(daysToNextStep()))).withStyle(ChatFormatting.GRAY)));
		}
		tooltip.add(line(Component.translatable("esoterra_core.goggles.polonium_heater.halves",
			String.format(Locale.ROOT, "%.0f", HALF_LIFE_DAYS)).withStyle(ChatFormatting.DARK_GRAY)));
		return true;
	}

	private static Component line(Component text) {
		return Component.literal("    ").append(text);
	}

	@Override
	protected void write(CompoundTag tag, boolean clientPacket) {
		super.write(tag, clientPacket);
		// a spent or empty heater writes nothing, so its item, broken, stacks with fresh ones
		if (worth() <= 0.005)
			return;
		tag.putDouble("Worth", worth);
		tag.putLong("Since", since);
	}

	@Override
	protected void read(CompoundTag tag, boolean clientPacket) {
		super.read(tag, clientPacket);
		worth = tag.getDouble("Worth");
		since = tag.getLong("Since");
	}

	/** The beads' worth a heater item holds, as of when it was broken, by the world's clock {@code now}. */
	public static double worthOf(ItemStack stack, long now) {
		CompoundTag tag = stack.getTagElement("BlockEntityTag");
		if (tag == null)
			return 0;
		return worthAt(tag.getDouble("Worth"), tag.getLong("Since"), now);
	}

	/** The heat a placed heater would have from {@code worth}, for its item's tooltip and colour. */
	public static HeatLevel heatOfItem(ItemStack stack, Level level) {
		return heatOf(worthOf(stack, level == null ? 0 : level.getGameTime()));
	}
}
