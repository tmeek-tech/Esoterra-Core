package com.mcremix.pegmatites;

import java.util.ArrayList;
import java.util.List;

import org.patryk3211.powergrid.electricity.base.ThermalBehaviour;
import org.patryk3211.powergrid.electricity.battery.MultiBlockBatteryEntity;

import com.mcremix.registry.ModPegmatites;
import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/**
 * A lithium battery's heat (cards 65 and 66's picks). Everything a lithium cell does wrong, it does by getting hot.
 * <ul>
 * <li><b>Charged past full</b>, nothing in it stops the charge (card 66): what is pushed in past full turns to heat in
 * it, watt for watt. A Threshold Switch reads its charge, so one that stops the generator through a Clutch before it
 * fills cuts it (Power Grid's Contactor switches on a voltage, not on redstone); without one it hisses at
 * {@link #HISSES_AT}, and a kilowatt pushed in past full runs a block away in about eight seconds.</li>
 * <li><b>Heat from outside</b>: fire, lava, magma or a lit campfire against it adds {@link #FIRE_WATTS} a face, which
 * runs a block away in a minute and a half; drawing hard warms it too, as Power Grid's Battery warms.</li>
 * <li><b>Thermal runaway</b> at {@link #RUNAWAY_AT}: past it the cells heat themselves faster than anything can cool
 * them (card 65). It vents smoke for {@link #VENT_TICKS} ticks, then burns, flames out of its top and sides, setting
 * fire round it and alight anything close, for ten seconds and up to thirty more the fuller it was, its charge
 * burning with it, and pushing {@link #SPREAD_WATTS} into each lithium battery beside it, which may run away in turn.
 * Burnt out, every block of it is a {@link ModPegmatites#BURNT_LITHIUM_BATTERY burnt shell}, whose cobalt crushing
 * gets back.</li>
 * </ul>
 * Power Grid counts a battery's heat on its controller, its lowest corner, so only the controller does any of this; but
 * every block keeps a copy of its runaway, so a battery re-formed round a new controller (a block joined on below it,
 * or its controller broken) burns on. As the lead-acid battery does, an emptied one still takes charge.
 */
public class LithiumBatteryBlockEntity extends MultiBlockBatteryEntity implements IHaveGoggleInformation {
	/** Where its cells run away, °C: the electrolyte and the cobalt oxide start to break down and feed the heat. */
	public static final float RUNAWAY_AT = 150;
	/** Where it starts to hiss, warning of it, and its goggles say it runs hot. */
	public static final float HISSES_AT = 90;
	/** Ticks it vents smoke before it catches: three seconds. */
	public static final int VENT_TICKS = 60;
	/** Ticks it burns: ten seconds, and up to thirty more the fuller it was. */
	public static final int BURN_TICKS = 200, BURN_TICKS_FULL = 600;
	/** Watts a face of fire, lava, magma or a lit campfire against it gives it. */
	public static final double FIRE_WATTS = 150;
	/** Watts it pushes, burning, into each lithium battery block against it. */
	public static final double SPREAD_WATTS = 400;
	/** How long after it was last charged past full its goggles say so: two seconds. */
	public static final int OVERCHARGE_SHOWS = 40;
	/** Seconds a tick, as Power Grid counts a battery's charge. */
	private static final double TICK = .05;

	public enum State {
		/** Working, however warm. */
		NORMAL,
		/** Run away: venting smoke, about to catch. */
		VENTING,
		/** Burning. */
		BURNING
	}

	private State state = State.NORMAL;
	/** Ticks left of venting or burning. */
	private int stateTicks;
	/** How long it burns, all told, and its charge when it caught. */
	private int burnTicks;
	private double burnEnergy;
	/** Watts it takes from fire, lava, magma or campfires beside it, counted once a second. */
	private double outsideWatts;
	/** The game time it was last charged past full, or -1 if it never was. */
	private long lastOvercharged = -1;
	/**
	 * Whether its goggles say it is charged past full: from the first tick it is until {@link #OVERCHARGE_SHOWS} ticks
	 * after the last. The server keeps it and sends it, so a client never has to count the time itself.
	 */
	private boolean overcharged;

	public LithiumBatteryBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	/**
	 * Power Grid's heat settings, but with the runaway's temperature, not Power Grid's batteries' 175 °C. Power Grid
	 * sets the heat it sheds again when the battery forms (MultiBlockBatteryEntity.updateThermals, at initialize): from
	 * then on a block sheds {@link LithiumBatteryBlock#RATED_POWER} at 175 °C, as its own batteries do.
	 */
	@Override
	public ThermalBehaviour specifyThermalBehaviour() {
		return ThermalBehaviour.forMaxPower(this, (float) LithiumBatteryBlock.THERMAL_MASS,
			(float) LithiumBatteryBlock.RATED_POWER, RUNAWAY_AT);
	}

	/** As Power Grid's, but overheating runs it away rather than blowing it up. */
	@Override
	public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
		super.addBehaviours(behaviours);
		if (thermalBehaviour != null)
			thermalBehaviour.overheatCallback(this::runAway);
	}

	// ------------------------------------------------------------------------------------------------ charge

	@Override
	public void electricalTick() {
		if (sourceCoupling == null || level == null || level.isClientSide) {
			super.electricalTick();
			return;
		}
		double before = energy, current = sourceCoupling.getCurrent();
		float power = calculatePower();
		super.electricalTick();
		if (!isController())
			return;
		if (state != State.NORMAL) {
			updateParameters();
			return;
		}
		// emptied, it has no voltage for Power Grid to count charge by: current pushed in charges it from empty
		if (before <= 0 && current > 0 && capacity > 0) {
			energy = Math.min(capacity, current * spec.calculateVoltage(0f) * TICK);
			updateParameters();
			setChanged();
		}
		// what was pushed in past full: Power Grid throws it away; here it turns to heat (card 66)
		double past = before - power * TICK - capacity;
		if (past > 0)
			overcharge(past);
	}

	/** {@code joules} pushed in past full this tick: all of it heat. */
	public void overcharge(double joules) {
		if (thermalBehaviour != null)
			thermalBehaviour.applyTickPower(joules / TICK);
		if (level != null) {
			lastOvercharged = level.getGameTime();
			if (!overcharged) {
				overcharged = true;
				setChanged();
				sendData();
			}
		}
	}

	/** Whether it is being charged past full, or was in the last {@link #OVERCHARGE_SHOWS} ticks. */
	public boolean isOvercharged() {
		return controllerOrSelf().overcharged;
	}

	/** The goggles' warning taken down {@link #OVERCHARGE_SHOWS} ticks after the last charge past full. */
	private void overchargeEnds(ServerLevel server) {
		if (overcharged && server.getGameTime() - lastOvercharged > OVERCHARGE_SHOWS) {
			overcharged = false;
			setChanged();
			sendData();
		}
	}

	/**
	 * Power Grid's own, but it sets the resistance even when empty, as the lead-acid battery does, so an emptied one
	 * takes charge again; run away, it gives and takes nothing.
	 */
	@Override
	public void updateParameters() {
		if (sourceCoupling == null)
			return;
		if (state != State.NORMAL) {
			sourceCoupling.setVoltage(0);
			sourceCoupling.setResistance(10_000f);
			return;
		}
		float charge = capacity > 0 ? (float) Math.max(0, Math.min(1, energy / capacity)) : 0f;
		if (energy > 0)
			sourceCoupling.setVoltage(spec.calculateVoltage(charge));
		sourceCoupling.setResistance(spec.calculateResistance(charge) / Math.max(1, getSize()));
	}

	// ------------------------------------------------------------------------------------------------ heat

	@Override
	public void tick() {
		super.tick();
		if (!(level instanceof ServerLevel server))
			return;
		if (!isController()) {
			follow();
			return;
		}
		overchargeEnds(server);
		switch (state) {
			case NORMAL -> warm(server);
			case VENTING -> vent(server);
			case BURNING -> burn(server);
		}
	}

	/**
	 * A block that is not the controller keeps a copy of its battery's runaway. Should the battery re-form round a new
	 * controller that has not run away (a block joined on below it, or the controller broken and the rest joined up
	 * again), the copy hands it the runaway, and the battery burns on.
	 */
	private void follow() {
		if (!(getControllerBE() instanceof LithiumBatteryBlockEntity controller) || controller == this)
			return;
		if (controller.state != State.NORMAL) {
			if (state != controller.state)
				setChanged();
			copyRunaway(controller, this);
		} else if (state != State.NORMAL) {
			copyRunaway(this, controller);
			controller.updateParameters();
			controller.setChanged();
			controller.sendData();
		}
	}

	private static void copyRunaway(LithiumBatteryBlockEntity from, LithiumBatteryBlockEntity to) {
		to.state = from.state;
		to.stateTicks = from.stateTicks;
		to.burnTicks = from.burnTicks;
		to.burnEnergy = from.burnEnergy;
	}

	/** Working: the heat from outside, a warning hiss when hot, and the runaway past {@link #RUNAWAY_AT}. */
	private void warm(ServerLevel server) {
		// once a second, each battery on its own tick of the second
		if (Math.floorMod(server.getGameTime() + worldPosition.hashCode(), 20) == 0)
			outsideWatts = outsideHeat(server);
		if (thermalBehaviour == null)
			return;
		if (outsideWatts > 0)
			thermalBehaviour.applyTickPower(outsideWatts);
		float t = thermalBehaviour.getTemperature();
		if (t >= RUNAWAY_AT) {
			runAway();
			return;
		}
		if (t >= HISSES_AT && server.getGameTime() % 40 == 0) {
			server.playSound(null, worldPosition, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, .2f, 1.9f);
			double[] top = top();
			server.sendParticles(ParticleTypes.SMOKE, top[0], top[1], top[2], 2, .2, .05, .2, .01);
		}
	}

	/** Watts from fire, lava, magma or lit campfires against its faces. */
	private double outsideHeat(ServerLevel server) {
		double watts = 0;
		for (BlockPos pos : around())
			if (heats(server.getBlockState(pos), server, pos))
				watts += FIRE_WATTS;
		return watts;
	}

	private static boolean heats(BlockState state, ServerLevel level, BlockPos pos) {
		return state.getBlock() instanceof BaseFireBlock || state.is(Blocks.MAGMA_BLOCK)
			|| CampfireBlock.isLitCampfire(state) || level.getFluidState(pos).is(FluidTags.LAVA);
	}

	/** Its cells run away: from here nothing stops it. Only the controller runs away; the rest pass it on. */
	public void runAway() {
		if (!isController()) {
			if (getControllerBE() instanceof LithiumBatteryBlockEntity controller)
				controller.runAway();
			return;
		}
		if (state != State.NORMAL || !(level instanceof ServerLevel))
			return;
		state = State.VENTING;
		stateTicks = VENT_TICKS;
		updateParameters();
		setChanged();
		sendData();
	}

	/** Venting: thick smoke and a hiss, for {@link #VENT_TICKS} ticks, then it catches. */
	private void vent(ServerLevel server) {
		double[] top = top();
		server.sendParticles(ParticleTypes.LARGE_SMOKE, top[0], top[1], top[2], 3, .25 * getWidth(), .1, .25 * getWidth(),
			.03);
		if (stateTicks % 10 == 0)
			server.playSound(null, worldPosition, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, .8f, .6f);
		if (--stateTicks > 0)
			return;
		state = State.BURNING;
		double charge = capacity > 0 ? Math.max(0, Math.min(1, energy / capacity)) : 0;
		burnTicks = stateTicks = BURN_TICKS + (int) Math.round(BURN_TICKS_FULL * charge);
		burnEnergy = energy;
		server.playSound(null, worldPosition, SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 1f, .8f);
		setChanged();
		sendData();
	}

	/**
	 * Burning: flames out of its top and sides, fire set round it, anything close alight, its charge burning down with
	 * it, and heat pushed into the lithium batteries beside it. Burnt out, it is a shell.
	 */
	private void burn(ServerLevel server) {
		RandomSource random = server.random;
		int w = Math.max(1, getWidth()), h = Math.max(1, getHeight());
		double[] top = top();
		server.sendParticles(ParticleTypes.FLAME, top[0], top[1], top[2], 6 * w, .3 * w, .15, .3 * w, .04);
		server.sendParticles(ParticleTypes.LARGE_SMOKE, top[0], top[1] + .4, top[2], 2 * w, .3 * w, .2, .3 * w, .03);
		Direction side = Direction.from2DDataValue(random.nextInt(4));
		double sx = worldPosition.getX() + w / 2.0 + side.getStepX() * (w / 2.0 + .05);
		double sz = worldPosition.getZ() + w / 2.0 + side.getStepZ() * (w / 2.0 + .05);
		server.sendParticles(ParticleTypes.FLAME, sx, worldPosition.getY() + h * random.nextDouble(), sz, 2,
			.3 * Math.abs(side.getStepZ()), .2, .3 * Math.abs(side.getStepX()), .02);
		if (stateTicks % 20 == 0)
			server.playSound(null, worldPosition, SoundEvents.BLAZE_BURN, SoundSource.BLOCKS, 1f, .7f);
		energy = burnTicks > 0 ? burnEnergy * Math.max(0, stateTicks - 1) / burnTicks : 0;
		if (stateTicks % 10 == 0) {
			setFires(server, random, w, h);
			AABB near = new AABB(worldPosition).expandTowards(w - 1, h - 1, w - 1).inflate(1.5);
			for (LivingEntity living : server.getEntitiesOfClass(LivingEntity.class, near))
				if (!living.fireImmune()) {
					living.setSecondsOnFire(5);
					living.hurt(server.damageSources().inFire(), 2);
				}
		}
		if (stateTicks % 5 == 0)
			for (BlockPos pos : around())
				if (server.getBlockEntity(pos) instanceof LithiumBatteryBlockEntity other) {
					LithiumBatteryBlockEntity battery = other.controllerOrSelf();
					if (battery != this && battery.thermalBehaviour != null)
						battery.thermalBehaviour.applyTickPower(SPREAD_WATTS * 5);
				}
		if (--stateTicks > 0)
			return;
		burnOut(server, w, h);
	}

	/** One try in two at a fire on a free spot two blocks round it, where fire can stand. */
	private void setFires(ServerLevel server, RandomSource random, int w, int h) {
		if (random.nextBoolean())
			return;
		BlockPos pos = worldPosition.offset(random.nextInt(w + 4) - 2, random.nextInt(h + 2), random.nextInt(w + 4) - 2);
		if (server.isEmptyBlock(pos) && BaseFireBlock.canBePlacedAt(server, pos, Direction.UP))
			server.setBlockAndUpdate(pos, BaseFireBlock.getState(server, pos));
	}

	/** Burnt out: every block of it is a burnt shell, this, the controller, last. */
	private void burnOut(ServerLevel server, int w, int h) {
		BlockState shell = ModPegmatites.BURNT_LITHIUM_BATTERY.get().defaultBlockState();
		BlockPos origin = worldPosition;
		server.sendParticles(ParticleTypes.LARGE_SMOKE, origin.getX() + w / 2.0, origin.getY() + h + .2,
			origin.getZ() + w / 2.0, 20 * w, .4 * w, .3, .4 * w, .02);
		server.playSound(null, origin, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 1f, .5f);
		for (int x = 0; x < w; x++)
			for (int y = 0; y < h; y++)
				for (int z = 0; z < w; z++) {
					BlockPos pos = origin.offset(x, y, z);
					if (!pos.equals(origin) && server.getBlockState(pos).getBlock() instanceof LithiumBatteryBlock)
						server.setBlockAndUpdate(pos, shell);
				}
		server.setBlockAndUpdate(origin, shell);
	}

	/** Every block against the battery's faces, outside it. */
	private List<BlockPos> around() {
		int w = Math.max(1, getWidth()), h = Math.max(1, getHeight());
		List<BlockPos> out = new ArrayList<>();
		BlockPos o = worldPosition;
		for (int a = 0; a < w; a++)
			for (int y = 0; y < h; y++) {
				out.add(o.offset(a, y, -1));
				out.add(o.offset(a, y, w));
				out.add(o.offset(-1, y, a));
				out.add(o.offset(w, y, a));
			}
		for (int x = 0; x < w; x++)
			for (int z = 0; z < w; z++) {
				out.add(o.offset(x, -1, z));
				out.add(o.offset(x, h, z));
			}
		return out;
	}

	/** Just over the middle of the battery's top. */
	private double[] top() {
		int w = Math.max(1, getWidth()), h = Math.max(1, getHeight());
		return new double[] { worldPosition.getX() + w / 2.0, worldPosition.getY() + h + .1, worldPosition.getZ() + w / 2.0 };
	}

	/** Whether the battery this block is part of has run away: venting or burning. */
	public boolean isRunningAway() {
		return controllerOrSelf().state != State.NORMAL;
	}

	public State runawayState() {
		return controllerOrSelf().state;
	}

	/** Its temperature, °C, as Power Grid counts it on the controller. */
	public float temperature() {
		LithiumBatteryBlockEntity battery = controllerOrSelf();
		return battery.thermalBehaviour == null ? 20 : battery.thermalBehaviour.getTemperature();
	}

	private LithiumBatteryBlockEntity controllerOrSelf() {
		return !isController() && getControllerBE() instanceof LithiumBatteryBlockEntity controller ? controller : this;
	}

	@Override
	public void write(CompoundTag tag, boolean clientPacket) {
		super.write(tag, clientPacket);
		tag.putString("Runaway", state.name());
		tag.putInt("RunawayTicks", stateTicks);
		tag.putInt("BurnTicks", burnTicks);
		tag.putDouble("BurnEnergy", burnEnergy);
		tag.putLong("LastOvercharged", lastOvercharged);
		tag.putBoolean("Overcharged", overcharged);
	}

	@Override
	protected void read(CompoundTag tag, boolean clientPacket) {
		super.read(tag, clientPacket);
		try {
			state = tag.contains("Runaway") ? State.valueOf(tag.getString("Runaway")) : State.NORMAL;
		} catch (IllegalArgumentException e) {
			state = State.NORMAL;
		}
		stateTicks = tag.getInt("RunawayTicks");
		burnTicks = tag.getInt("BurnTicks");
		burnEnergy = tag.getDouble("BurnEnergy");
		lastOvercharged = tag.contains("LastOvercharged") ? tag.getLong("LastOvercharged") : -1;
		overcharged = tag.getBoolean("Overcharged");
	}

	@Override
	public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
		LithiumBatteryBlockEntity battery = controllerOrSelf();
		tooltip.add(line(Component.translatable("block.esoterra_core.lithium_battery")));
		tooltip.add(line(Component.translatable("esoterra_core.goggles.lithium_battery.charge",
			String.format("%,d", Math.round(battery.energy / 3600)), String.format("%,d", Math.round(battery.capacity / 3600)))
			.withStyle(ChatFormatting.GRAY)));
		float t = temperature();
		tooltip.add(line(Component.translatable("esoterra_core.goggles.lithium_battery.temperature", Math.round(t))
			.withStyle(t >= HISSES_AT ? ChatFormatting.GOLD : ChatFormatting.GRAY)));
		switch (battery.state) {
			case VENTING -> tooltip.add(line(Component.translatable("esoterra_core.goggles.lithium_battery.venting")
				.withStyle(ChatFormatting.RED)));
			case BURNING -> tooltip.add(line(Component.translatable("esoterra_core.goggles.lithium_battery.burning")
				.withStyle(ChatFormatting.RED)));
			default -> {
				if (isOvercharged())
					tooltip.add(line(Component.translatable("esoterra_core.goggles.lithium_battery.overcharged")
						.withStyle(ChatFormatting.GOLD)));
				else if (t >= HISSES_AT)
					tooltip.add(line(Component.translatable("esoterra_core.goggles.lithium_battery.hot")
						.withStyle(ChatFormatting.GOLD)));
			}
		}
		return true;
	}

	private static Component line(Component text) {
		return Component.literal("    ").append(text);
	}
}
