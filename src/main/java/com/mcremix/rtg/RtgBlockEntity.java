package com.mcremix.rtg;

import java.util.List;
import java.util.Locale;

import org.patryk3211.powergrid.electricity.base.ElectricBlockEntity;
import org.patryk3211.powergrid.electricity.base.IElectricEntity;
import org.patryk3211.powergrid.electricity.sim.node.VoltageSourceCoupling;

import com.mcremix.radiation.Radiating;
import com.mcremix.radiation.Radioactivity;
import com.mcremix.registry.ModPileUses;
import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A Radioisotope Generator at work (0.133.0, cards 118 to 124): plutonium-238's heat run through lead telluride
 * thermocouples to its fins, the difference in heat across them making a voltage. To a circuit it is a battery that
 * never runs down: {@link #EMF} volts behind {@link #RESISTANCE} ohms, so it gives the most, {@link #MOST_WATTS}, at
 * half its voltage, as Curiosity's does at 28 volts.
 * <ul>
 * <li>Empty, it is an open circuit. Its heat source is set in by hand where it stands, as Apollo's crews fuelled theirs
 * on the moon (card 124), and a wrench takes it out again.</li>
 * <li>Its heat goes out through the fins on its four sides. A side against anything solid sheds none (card 120), so
 * each blocked side costs a quarter of its power: {@link #openFins()} of four, the voltage falling with the square
 * root of the share left open.</li>
 * <li>It gives off what its heat source does (card 121, {@link Radiating}): standing beside it fills the haze about a
 * third, two blocks off hardly at all.</li>
 * </ul>
 */
public class RtgBlockEntity extends ElectricBlockEntity implements IHaveGoggleInformation, Radiating {
	/** Volts with nothing drawn and all four fins open: twice Curiosity's 28. */
	public static final double EMF = 56;
	/** Ohms of the thermocouples between its terminals. */
	public static final float RESISTANCE = 6.3f;
	/** Ohms with no heat source in: at 56 V about five milliamps, next to nothing. */
	public static final float OPEN = 10000f;
	/** Its heat source's heat, watts: eight GPHS modules' worth, as in Curiosity's. */
	public static final double HEAT_WATTS = 2000;
	/** The most it can give, to a load that takes half its voltage: about 124 W. */
	public static final double MOST_WATTS = EMF * EMF / (4 * RESISTANCE);
	/** How often it looks at what stands against its fins. */
	private static final int CHECK_EVERY = 20;
	private static final int SYNC_EVERY = 10;
	static final Direction[] FINS = { Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST };

	// set while the circuit is built, during construction, so it has no initial value here
	private VoltageSourceCoupling source;
	private ItemStack heatSource = ItemStack.EMPTY;
	private int fins = 4, checkIn, syncIn;
	/** Synced for goggles: volts across its terminals and amps out of its + terminal. */
	private float volts, amps;

	public RtgBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	@Override
	public void buildCircuit(IElectricEntity.CircuitBuilder builder) {
		builder.setTerminalCount(2);
		source = builder.addInternalNode(VoltageSourceCoupling.class, builder.terminalNode(0), builder.terminalNode(1),
			OPEN);
	}

	/** Whether {@code stack} heats an RTG. */
	public static boolean fuels(ItemStack stack) {
		return !stack.isEmpty() && stack.is(ModPileUses.PLUTONIUM_238_HEAT_SOURCE.get());
	}

	public boolean loaded() {
		return !heatSource.isEmpty();
	}

	public ItemStack heatSource() {
		return heatSource;
	}

	/** Of its four finned sides, how many have nothing solid against them. */
	public int openFins() {
		return fins;
	}

	/** Its voltage with nothing drawn, now. */
	public double emf() {
		return loaded() ? EMF * Math.sqrt(fins / 4.0) : 0;
	}

	/** The most it can give now, to a load taking half its voltage. */
	public double mostWatts() {
		double emf = emf();
		return emf * emf / (4 * RESISTANCE);
	}

	/** Watts it is giving now. */
	public double watts() {
		return Math.max(0, volts * amps);
	}

	public float volts() {
		return volts;
	}

	public float amps() {
		return amps;
	}

	/** A heat source in hand goes into an empty generator. */
	public InteractionResult load(Player player, ItemStack held) {
		if (!fuels(held))
			return InteractionResult.PASS;
		if (loaded()) {
			if (level != null && !level.isClientSide)
				player.displayClientMessage(Component.translatable("esoterra_core.rtg.full"), true);
			return InteractionResult.SUCCESS;
		}
		if (level == null || level.isClientSide)
			return InteractionResult.SUCCESS;
		heatSource = held.copyWithCount(1);
		if (!player.getAbilities().instabuild)
			held.shrink(1);
		level.playSound(null, worldPosition, SoundEvents.IRON_TRAPDOOR_CLOSE, SoundSource.BLOCKS, 0.8f, 0.7f);
		changed();
		return InteractionResult.SUCCESS;
	}

	/** A wrench takes its heat source out, into the hand or else onto the ground. */
	public InteractionResult unload(Player player) {
		if (!loaded())
			return InteractionResult.PASS;
		if (level == null || level.isClientSide)
			return InteractionResult.SUCCESS;
		ItemStack out = heatSource;
		heatSource = ItemStack.EMPTY;
		if (player == null || !player.getInventory().add(out))
			Containers.dropItemStack(level, worldPosition.getX() + 0.5, worldPosition.getY() + 1, worldPosition.getZ() + 0.5,
				out);
		level.playSound(null, worldPosition, SoundEvents.IRON_TRAPDOOR_OPEN, SoundSource.BLOCKS, 0.8f, 0.7f);
		changed();
		return InteractionResult.SUCCESS;
	}

	/** For tests: as if a heat source had been set in, or taken out with nothing in hand. */
	public void setHeatSource(ItemStack stack) {
		heatSource = stack.copyWithCount(stack.isEmpty() ? 0 : 1);
		changed();
	}

	private void changed() {
		setChanged();
		if (level == null)
			return;
		BlockState state = getBlockState();
		if (state.hasProperty(RtgBlock.LOADED) && state.getValue(RtgBlock.LOADED) != loaded())
			level.setBlock(worldPosition, state.setValue(RtgBlock.LOADED, loaded()), Block.UPDATE_ALL);
		sendData();
	}

	@Override
	public void tick() {
		super.tick();
		if (level == null || level.isClientSide)
			return;
		if (--checkIn <= 0) {
			checkIn = CHECK_EVERY;
			int now = countOpenFins(level, worldPosition);
			if (now != fins) {
				fins = now;
				sendData();
			}
		}
	}

	/** Its four sides not against anything solid: air, the moon's vacuum, water, plants and wires leave a fin open. */
	public static int countOpenFins(Level level, BlockPos pos) {
		int open = 0;
		for (Direction side : FINS) {
			BlockPos next = pos.relative(side);
			if (!level.isLoaded(next) || level.getBlockState(next).getCollisionShape(level, next).isEmpty())
				open++;
		}
		return open;
	}

	@Override
	public void electricalTick() {
		if (level == null || level.isClientSide || source == null)
			return;
		boolean on = loaded() && fins > 0;
		source.setVoltage(on ? emf() : 0);
		source.setResistance(on ? RESISTANCE : OPEN);
		super.electricalTick();
		// Power Grid counts a source's current as what flows into its + terminal, as a battery charging: giving, it is less than nothing
		float newAmps = on ? (float) Math.max(0, -source.getCurrent()) : 0;
		float newVolts = on ? (float) Math.max(0, emf() - newAmps * RESISTANCE) : 0;
		if ((Math.abs(newVolts - volts) > 0.05f || Math.abs(newAmps - amps) > 1e-3f) && --syncIn <= 0) {
			syncIn = SYNC_EVERY;
			volts = newVolts;
			amps = newAmps;
			sendData();
		}
	}

	@Override
	public double radioactivity() {
		return Radioactivity.of(heatSource);
	}

	@Override
	public void destroy() {
		super.destroy();
		if (level != null && !heatSource.isEmpty())
			Containers.dropItemStack(level, worldPosition.getX() + 0.5, worldPosition.getY() + 0.5,
				worldPosition.getZ() + 0.5, heatSource);
		heatSource = ItemStack.EMPTY;
	}

	@Override
	public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
		tooltip.add(line(getBlockState().getBlock().getName()));
		if (!loaded()) {
			tooltip.add(line(Component.translatable("esoterra_core.goggles.rtg.empty").withStyle(ChatFormatting.GOLD)));
			return true;
		}
		tooltip.add(line(Component.translatable("esoterra_core.goggles.rtg.heat", watts(HEAT_WATTS))
			.withStyle(ChatFormatting.GRAY)));
		tooltip.add(line(Component.translatable("esoterra_core.goggles.rtg.fins", fins)
			.withStyle(fins == 4 ? ChatFormatting.GRAY : ChatFormatting.GOLD)));
		if (fins == 0) {
			tooltip.add(line(Component.translatable("esoterra_core.goggles.rtg.smothered").withStyle(ChatFormatting.RED)));
			return true;
		}
		tooltip.add(line(Component.translatable("esoterra_core.goggles.rtg.most", watts(mostWatts()),
			String.format(Locale.ROOT, "%.0f", emf() / 2)).withStyle(ChatFormatting.GRAY)));
		// nothing wired, or nothing on the wires taking power: no current, and its full voltage at its terminals
		if (amps < 0.01f)
			tooltip.add(line(Component.translatable("esoterra_core.goggles.rtg.idle",
				String.format(Locale.ROOT, "%.0f", volts)).withStyle(ChatFormatting.DARK_GRAY)));
		else
			tooltip.add(line(Component.translatable("esoterra_core.goggles.rtg.giving", watts(watts()),
				String.format(Locale.ROOT, "%.1f", volts)).withStyle(ChatFormatting.GOLD)));
		return true;
	}

	/** Watts as people write them: "124 W", or kilowatts past a thousand. */
	public static String watts(double w) {
		return w >= 1000 ? String.format(Locale.ROOT, "%.1f kW", w / 1000) : String.format(Locale.ROOT, "%.0f W", w);
	}

	private static Component line(Component text) {
		return Component.literal("    ").append(text);
	}

	@Override
	protected void write(CompoundTag tag, boolean clientPacket) {
		super.write(tag, clientPacket);
		if (!heatSource.isEmpty())
			tag.put("HeatSource", heatSource.save(new CompoundTag()));
		tag.putInt("Fins", fins);
		if (clientPacket) {
			tag.putFloat("Volts", volts);
			tag.putFloat("Amps", amps);
		}
	}

	@Override
	protected void read(CompoundTag tag, boolean clientPacket) {
		super.read(tag, clientPacket);
		heatSource = tag.contains("HeatSource") ? ItemStack.of(tag.getCompound("HeatSource")) : ItemStack.EMPTY;
		fins = tag.contains("Fins") ? tag.getInt("Fins") : 4;
		if (clientPacket) {
			volts = tag.getFloat("Volts");
			amps = tag.getFloat("Amps");
		}
	}
}
