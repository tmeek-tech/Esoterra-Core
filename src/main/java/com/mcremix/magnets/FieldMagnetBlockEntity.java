package com.mcremix.magnets;

import java.util.List;

import org.patryk3211.powergrid.config.ResistanceValues;
import org.patryk3211.powergrid.electricity.base.ThermalBehaviour;
import org.patryk3211.powergrid.kinetics.generator.inductionrotor.CommutatorBlockEntity;
import org.patryk3211.powergrid.kinetics.generator.inductionrotor.InductionRotorBlock;
import org.patryk3211.powergrid.kinetics.generator.inductionrotor.InductionRotorBlockEntity;
import org.patryk3211.powergrid.kinetics.generator.rotor.RotorBehaviour;

import com.mcremix.platinum.Thermocouples;
import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A field magnet's state ({@link FieldMagnetBlock}): what it has left of its magnetization, and its temperature, kept by
 * Power Grid's own thermal behaviour, so fans, heat sinks and water coolers cool it as they cool any device.
 * <p>
 * Each tick its field is its kind's ({@link MagnetKind#field}) times what it has left of its magnetization times the
 * share a magnet that warm keeps ({@link MagnetKind#warmShare}); hotter than its kind's limit, it loses magnetization
 * for good ({@link MagnetKind#lastingShare}). Its rotor's current heats it: an eighth of the copper loss of the rotor
 * it faces, as four magnets round a rotor take half its heat between them. So does anything hot beside it, read as a
 * Thermocouple reads it, by how much hotter that is.
 */
public class FieldMagnetBlockEntity extends SmartBlockEntity implements IHaveGoggleInformation {
	/** How much heat it takes to warm it a degree (joules), and how much it sheds a second for each degree over the air. */
	public static final float THERMAL_MASS = 40f, SHEDS = 2f;
	/** The share of its rotor's copper loss ({@code I^2 R}) that warms it. */
	public static final float ROTOR_HEAT = 1f / 8f;
	/** Watts it takes in for each degree a block beside it is hotter than it. */
	public static final float TOUCH = 0.5f;
	/** Ticks between its looks at the blocks beside it and its rotor. */
	public static final int LOOK_TICKS = 10;

	private final FieldValue field = new FieldValue();
	private ThermalBehaviour thermal;
	/** What it has left of its magnetization, 0 to 1. */
	private float magnetization = 1f;
	/** The heat it takes in each second from its rotor and what is beside it, as last looked. */
	private float heatIn;
	private int lookIn;
	/** Its temperature as last sent to players, for the goggles. */
	private float sentCelsius = MagnetKind.ROOM;

	public FieldMagnetBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	@Override
	public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
		thermal = ThermalBehaviour.always(this, THERMAL_MASS, SHEDS, Float.MAX_VALUE).behaviourFlags(0);
		behaviours.add(thermal);
	}

	public MagnetKind kind() {
		return getBlockState().getBlock() instanceof FieldMagnetBlock block ? block.kind : MagnetKind.NEODYMIUM;
	}

	/** Its field as a Power Grid rotor reads it. */
	public FieldValue field() {
		return field;
	}

	public float magnetization() {
		return magnetization;
	}

	public void setMagnetization(float magnetization) {
		this.magnetization = Math.max(0f, Math.min(1f, magnetization));
		updateField();
		setChanged();
		sendData();
	}

	/** Its temperature in degrees Celsius: the air's until it has warmed up. */
	public float temperature() {
		float celsius = thermal == null ? Float.NaN : thermal.getTemperature();
		return Float.isNaN(celsius) || celsius < -273f ? MagnetKind.ROOM : celsius;
	}

	/** Sets its temperature, as a test or a Ponder scene does. */
	public void setTemperature(float celsius) {
		if (thermal != null)
			thermal.setTemperature(celsius);
	}

	@Override
	public void initialize() {
		super.initialize();
		lookIn = 1 + Math.floorMod(worldPosition.asLong(), LOOK_TICKS);
		updateField();
	}

	@Override
	public void tick() {
		super.tick();
		if (level == null)
			return;
		if (!level.isClientSide) {
			if (--lookIn <= 0) {
				lookIn = LOOK_TICKS;
				heatIn = rotorHeat() + touchHeat();
				if (Math.abs(temperature() - sentCelsius) >= 1f) {
					sentCelsius = temperature();
					sendData();
				}
			}
			if (heatIn > 0 && thermal != null)
				thermal.applyTickPower(heatIn);
			float celsius = temperature();
			float lasting = kind().lastingShare(celsius);
			if (lasting < magnetization - 0.0005f) {
				magnetization = lasting;
				setChanged();
				sendData();
			}
		}
		updateField();
	}

	private void updateField() {
		MagnetKind kind = kind();
		field.set(kind.field * magnetization * kind.warmShare(temperature()));
	}

	/**
	 * The rotor it faces: the one beside it, or a large rotor's middle two blocks off, its shaft across the magnet's
	 * face.
	 */
	private InductionRotorBlockEntity rotor() {
		Direction facing = getBlockState().getValue(FieldMagnetBlock.FACING);
		for (int reach = 1; reach <= 2; reach++) {
			BlockPos centre = worldPosition.relative(facing, reach);
			for (Direction.Axis along : Direction.Axis.values()) {
				if (along == facing.getAxis())
					continue;
				for (int step = -1; step <= 1; step++) {
					if (reach == 1 && step != 0)
						continue;
					BlockPos at = centre.relative(along, step);
					BlockEntity be = level.getBlockEntity(at);
					if (be instanceof InductionRotorBlockEntity rotor
						&& be.getBlockState().getValue(InductionRotorBlock.AXIS) != facing.getAxis())
						return rotor;
				}
			}
		}
		return null;
	}

	/** The heat its rotor's current puts into it: its share of {@code I^2 R} of the rotor it faces. */
	private float rotorHeat() {
		InductionRotorBlockEntity rotor = rotor();
		if (rotor == null)
			return 0f;
		RotorBehaviour behaviour = BlockEntityBehaviour.get(rotor, RotorBehaviour.TYPE);
		if (behaviour == null)
			return 0f;
		float[] current = { 0f };
		behaviour.getControllerOrThis().forEachSegment(segment -> {
			if (segment.blockEntity instanceof CommutatorBlockEntity commutator)
				current[0] = Math.max(current[0], Math.abs(commutator.getCurrent()));
		});
		float resistance;
		try {
			resistance = ResistanceValues.get(rotor.getBlockState().getBlock());
		} catch (IllegalArgumentException e) {
			resistance = 0.5f;
		}
		return current[0] * current[0] * resistance * ROTOR_HEAT;
	}

	/** The heat it takes from the blocks beside it that are hotter than it, but its rotor's side. */
	private float touchHeat() {
		float own = temperature();
		Direction facing = getBlockState().getValue(FieldMagnetBlock.FACING);
		float heat = 0f;
		for (Direction side : Direction.values()) {
			if (side == facing)
				continue;
			float there = Thermocouples.read(level, worldPosition.relative(side), side.getOpposite());
			if (there > own)
				heat += (there - own) * TOUCH;
		}
		return heat;
	}

	@Override
	protected void write(CompoundTag tag, boolean clientPacket) {
		super.write(tag, clientPacket);
		tag.putFloat(FieldMagnetBlock.MAGNETIZATION, magnetization);
	}

	@Override
	protected void read(CompoundTag tag, boolean clientPacket) {
		super.read(tag, clientPacket);
		magnetization = tag.contains(FieldMagnetBlock.MAGNETIZATION) ? tag.getFloat(FieldMagnetBlock.MAGNETIZATION) : 1f;
	}

	@Override
	public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
		MagnetKind kind = kind();
		float celsius = temperature();
		tooltip.add(line(getBlockState().getBlock().getName()));
		tooltip.add(line(Component.translatable("esoterra_core.goggles.field_magnet.field",
			String.format("%.1f", field.get()), String.format("%.1f", kind.field)).withStyle(ChatFormatting.GRAY)));
		tooltip.add(line(Component.translatable("esoterra_core.goggles.field_magnet.magnetized",
			Math.round(magnetization * 100)).withStyle(magnetization < 0.995f ? ChatFormatting.RED : ChatFormatting.GRAY)));
		tooltip.add(line(Component.translatable("esoterra_core.goggles.field_magnet.temperature", Math.round(celsius),
			Math.round(kind.limit)).withStyle(celsius > kind.limit ? ChatFormatting.RED
				: celsius > kind.limit - 20 ? ChatFormatting.GOLD : ChatFormatting.GRAY)));
		if (rotor() == null)
			tooltip.add(line(Component.translatable("esoterra_core.goggles.field_magnet.no_rotor")
				.withStyle(ChatFormatting.DARK_GRAY)));
		return true;
	}

	private static Component line(Component text) {
		return Component.literal("    ").append(text);
	}
}
