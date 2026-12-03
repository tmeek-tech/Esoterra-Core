package com.mcremix.rocket;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import javax.annotation.Nullable;

import com.mcremix.moon.Moon;
import com.mcremix.registry.ModRocket;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.datafixers.util.Pair;
import com.mojang.math.Axis;
import com.simibubi.create.content.contraptions.AbstractContraptionEntity;
import com.simibubi.create.content.contraptions.Contraption;
import com.simibubi.create.content.contraptions.StructureTransform;

import dev.engine_room.flywheel.lib.transform.TransformStack;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate.StructureBlockInfo;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fml.DistExecutor;

/**
 * A rocket in flight (0.46.0; its sections since 0.47.0; in stages, flown by hand, since 0.54.0): the contraption its
 * nose assembled.
 * <ol>
 * <li>{@link Phase#CLIMB}: straight up on full power, burning from its bottom stage's tanks, until the edge of space
 * ({@link RocketPlan.Route#edge()}). A stage that runs dry on the way drops away, tumbling, and is lost; the engine
 * over it lights.</li>
 * <li>The crossing: what the trip's delta-v leaves is burnt at once, out of sight, stage by stage, and the rocket is
 * saved and built again over the same x and z in the other world, {@link RocketPlan#ARRIVAL_HEIGHT} above the highest
 * ground under it, with its riders teleported across and seated again, as Create takes trains through portals.</li>
 * <li>{@link Phase#LANDING}: falling, then braking on its engine to touch down, when it turns back into blocks. The
 * first player aboard flies it, W and S on the throttle; with no player aboard its flight computer lands it. Faster
 * than {@link RocketPlan#SOFT_LANDING}, its legs crumple.</li>
 * </ol>
 * A spent stage is a rocket of its own in {@link Phase#SPENT}: it falls, tumbling, and is gone where it hits the
 * ground, leaving nothing behind (Taran's card: "It's lost, as most real stages are").
 * <p>
 * Its riders can't get off while it flies. Both sides run the same position the server sends each tick; the client
 * draws the flame, the smoke, the pilot's instruments and the fade to black.
 */
public class RocketEntity extends AbstractContraptionEntity {
	public enum Phase {
		CLIMB, LANDING, LANDED, SPENT
	}

	private static final EntityDataAccessor<Integer> PHASE = SynchedEntityData.defineId(RocketEntity.class,
		EntityDataSerializers.INT);
	private static final EntityDataAccessor<Float> THROTTLE = SynchedEntityData.defineId(RocketEntity.class,
		EntityDataSerializers.FLOAT);
	private static final EntityDataAccessor<Boolean> ARRIVED = SynchedEntityData.defineId(RocketEntity.class,
		EntityDataSerializers.BOOLEAN);
	/** The local height below which its blocks are gone, dropped with spent stages. */
	private static final EntityDataAccessor<Integer> FLOOR = SynchedEntityData.defineId(RocketEntity.class,
		EntityDataSerializers.INT);
	/** How hot the burning engine's bell glows, 0 to 3. */
	private static final EntityDataAccessor<Integer> HEAT = SynchedEntityData.defineId(RocketEntity.class,
		EntityDataSerializers.INT);
	/** For the instruments: height over the ground, speed up, the burning stage's fuel left as a share, the throttle
	 * that would hover, and who flies it. */
	private static final EntityDataAccessor<Float> ALTITUDE = SynchedEntityData.defineId(RocketEntity.class,
		EntityDataSerializers.FLOAT);
	private static final EntityDataAccessor<Float> VELOCITY = SynchedEntityData.defineId(RocketEntity.class,
		EntityDataSerializers.FLOAT);
	private static final EntityDataAccessor<Float> FUEL = SynchedEntityData.defineId(RocketEntity.class,
		EntityDataSerializers.FLOAT);
	private static final EntityDataAccessor<Float> HOVER = SynchedEntityData.defineId(RocketEntity.class,
		EntityDataSerializers.FLOAT);
	private static final EntityDataAccessor<Optional<UUID>> PILOT = SynchedEntityData.defineId(RocketEntity.class,
		EntityDataSerializers.OPTIONAL_UUID);

	/** Keeps the rocket's chunk loaded while it flies, riders or none. */
	private static final TicketType<ChunkPos> TICKET = TicketType.create("esoterra_core_rocket",
		Comparator.comparingLong(ChunkPos::toLong), 60);
	/** Riders crossing with the rocket, who may get off it for the moment it takes. */
	private static final Set<UUID> CROSSING = new HashSet<>();

	/** Ticks a rocket waits, out of sight, after crossing; and how long the screen takes to fade in and out. */
	public static final int HOLD = 30, FADE_IN = 40;
	public static final double FADE_OUT = 120;
	/** How far the pilot's throttle moves in a tick of W or S held: all the way in a second and a quarter. */
	public static final double THROTTLE_RATE = 0.04;
	/** Ticks of burning that make the bell glow red, orange and white (counted from ignition, on the pad). */
	static final int[] HEAT_AT = {40, 100, 180};
	/** A spent stage falls this long at most, and spins this many degrees a tick. */
	static final int SPENT_LIFE = 20 * 60;
	static final float SPIN = 2.5f;
	/** Air's drag on a falling spent stage, per metre of speed squared: it falls no faster than about 140 m/s. */
	static final double DRAG = 0.0005;

	/** One stage's tanks as it flies: what it burns and how much of that and of oxygen is left, and its blocks. */
	static final class Burner {
		RocketPlan.Fuel fuel = RocketPlan.Fuel.KEROSENE;
		double fuelMb, oxygenMb, dry;
		/** What it could burn when it lifted off, for the gauge. */
		double full;
		int y0, y1;
		double fuelOwed, oxygenOwed;

		double mass() {
			return dry + Math.max(0, fuelMb) * fuel.density + Math.max(0, oxygenMb) * RocketPlan.OXYGEN_DENSITY;
		}

		double usable() {
			return fuel.usable(fuelMb, oxygenMb);
		}

		RocketPlan.Stage plan() {
			return new RocketPlan.Stage(fuel, fuelMb, oxygenMb, dry);
		}

		/** Takes a tick's propellant at this share of an engine's full power: all of it, or none if short. */
		boolean feed(double share) {
			double fo = fuelOwed + fuel.fuelPerTick() * share, oo = oxygenOwed + fuel.oxygenPerTick() * share;
			int f = (int) fo, o = (int) oo;
			if (fuelMb < f || oxygenMb < o)
				return false;
			fuelMb -= f;
			oxygenMb -= o;
			fuelOwed = fo - f;
			oxygenOwed = oo - o;
			return true;
		}

		/** Takes this many kilograms of burnt propellant from its tanks at once, as the crossing burns. */
		void burn(double propellant) {
			fuelMb = Math.max(0, fuelMb - Math.ceil(fuel.fuelIn(propellant)));
			oxygenMb = Math.max(0, oxygenMb - Math.ceil(fuel.oxygenIn(propellant)));
		}

		CompoundTag write() {
			CompoundTag tag = new CompoundTag();
			tag.putString("Fuel", fuel.name());
			tag.putDouble("FuelMb", fuelMb);
			tag.putDouble("OxygenMb", oxygenMb);
			tag.putDouble("Dry", dry);
			tag.putDouble("Full", full);
			tag.putInt("Y0", y0);
			tag.putInt("Y1", y1);
			tag.putDouble("FuelOwed", fuelOwed);
			tag.putDouble("OxygenOwed", oxygenOwed);
			return tag;
		}

		static Burner read(CompoundTag tag) {
			Burner b = new Burner();
			try {
				b.fuel = RocketPlan.Fuel.valueOf(tag.getString("Fuel"));
			} catch (IllegalArgumentException e) {
				b.fuel = RocketPlan.Fuel.KEROSENE;
			}
			b.fuelMb = tag.getDouble("FuelMb");
			b.oxygenMb = tag.getDouble("OxygenMb");
			b.dry = tag.getDouble("Dry");
			b.full = tag.getDouble("Full");
			b.y0 = tag.getInt("Y0");
			b.y1 = tag.getInt("Y1");
			b.fuelOwed = tag.getDouble("FuelOwed");
			b.oxygenOwed = tag.getDouble("OxygenOwed");
			return b;
		}
	}

	private RocketSurvey.Trip trip = RocketSurvey.Trip.NONE;
	/** Bottom first; those below {@link #stage} are gone. */
	private final List<Burner> stages = new ArrayList<>();
	private int stage;
	/** Kilograms riding on the top stage: holds and their cargo, the nose and its crew. */
	private double payload;
	private RocketPlan.Flight flight = new RocketPlan.Flight(0, 0, 0);
	/** The anchor height it lands at, or lifted off from; and whether the landing burn has begun. */
	private double ground;
	private boolean burning;
	/** Its burning stage is out of fuel, with none over it to light. */
	private boolean dry;
	/** Where the pilot has the throttle, flying by hand. */
	private double lever;
	/** Ticks its engine has burnt, for the glow of its bell; cooling as it stops. */
	private int burnt;
	private int hold;
	/** A spent stage's sideways drift, m/s, and which way it tumbles. */
	private double driftX, driftZ;

	// client
	private boolean lerping;
	private double lerpX, lerpY, lerpZ;
	private List<BlockPos> nozzles;
	private int shownFloor, shownHeat = -1;
	private BlockPos shownEngine;

	public RocketEntity(EntityType<?> type, Level level) {
		super(type, level);
	}

	/** A new rocket, lifting off with the numbers its nose last worked out, and the fuel its tanks hold. */
	public static RocketEntity launch(Level level, RocketContraption contraption, RocketSurvey survey) {
		RocketEntity rocket = new RocketEntity(ModRocket.ROCKET.get(), level);
		rocket.setContraption(contraption);
		BlockPos anchor = contraption.anchor;
		rocket.setPos(anchor.getX(), anchor.getY(), anchor.getZ());
		rocket.trip = survey.trip;
		rocket.payload = survey.payload;
		// what each stage holds, from its tanks as they went up: boil-off may have taken some since the last count
		for (RocketSurvey.StagePlan plan : survey.stages) {
			Burner b = new Burner();
			b.fuel = plan.fuel;
			b.y0 = plan.y0;
			b.y1 = plan.y1;
			b.dry = plan.stage().dryMass();
			rocket.stages.add(b);
		}
		for (StructureBlockInfo tank : tanks(contraption)) {
			Burner b = rocket.stageAt(tank.pos().getY());
			if (b == null)
				continue;
			RocketSection.Kind kind = ((RocketTankBlock) tank.state().getBlock()).kind;
			FluidStack held = FluidStack.loadFluidStackFromNBT(tank.nbt().getCompound("Tank"));
			if (!RocketSurvey.holds(kind, held))
				continue;
			if (kind == RocketSection.Kind.OXYGEN_TANK)
				b.oxygenMb += held.getAmount();
			else if (kind == fuelTank(b.fuel))
				b.fuelMb += held.getAmount();
		}
		for (Burner b : rocket.stages)
			b.full = b.usable();
		rocket.ground = anchor.getY();
		rocket.flight = new RocketPlan.Flight(rocket.massNow(), anchor.getY(), 0);
		// the engine has burnt three seconds on the pad already
		rocket.burnt = RocketNoseBlockEntity.IGNITION;
		rocket.setThrottle(1);
		return rocket;
	}

	static RocketSection.Kind fuelTank(RocketPlan.Fuel fuel) {
		return fuel == RocketPlan.Fuel.HYDROGEN ? RocketSection.Kind.HYDROGEN_TANK : RocketSection.Kind.KEROSENE_TANK;
	}

	/** Its tank sections' cores, as they went up, lowest first. */
	static List<StructureBlockInfo> tanks(Contraption contraption) {
		List<StructureBlockInfo> tanks = new ArrayList<>();
		for (StructureBlockInfo info : contraption.getBlocks().values())
			if (info.state().getBlock() instanceof RocketTankBlock tank && tank.isCore(info.state())
				&& info.nbt() != null)
				tanks.add(info);
		tanks.sort(Comparator.comparingInt(info -> info.pos().getY()));
		return tanks;
	}

	@Nullable
	private Burner stageAt(int y) {
		for (Burner b : stages)
			if (y >= b.y0 && y < b.y1)
				return b;
		return null;
	}

	@Nullable
	private Burner current() {
		return stage < stages.size() ? stages.get(stage) : null;
	}

	/** What it weighs: what's left of its stages, and what they carry. */
	private double massNow() {
		double mass = payload;
		for (int i = stage; i < stages.size(); i++)
			mass += stages.get(i).mass();
		return mass;
	}

	/** How many stages it has left, the one burning, and the mB of fuel and of oxygen in one. */
	public int stagesLeft() {
		return stages.size() - stage;
	}

	public int stage() {
		return stage;
	}

	public double fuelIn(int stage) {
		return stage < stages.size() ? stages.get(stage).fuelMb : 0;
	}

	public double oxygenIn(int stage) {
		return stage < stages.size() ? stages.get(stage).oxygenMb : 0;
	}

	/** Takes a tick's propellant from the burning stage at this share of full power, as the engine does. */
	public boolean feed(double share) {
		Burner b = current();
		return b != null && b.feed(share);
	}

	@Override
	protected void defineSynchedData() {
		super.defineSynchedData();
		entityData.define(PHASE, Phase.CLIMB.ordinal());
		entityData.define(THROTTLE, 0f);
		entityData.define(ARRIVED, false);
		entityData.define(FLOOR, 0);
		entityData.define(HEAT, 0);
		entityData.define(ALTITUDE, 0f);
		entityData.define(VELOCITY, 0f);
		entityData.define(FUEL, 1f);
		entityData.define(HOVER, 0f);
		entityData.define(PILOT, Optional.empty());
	}

	public Phase phase() {
		return Phase.values()[Mth.clamp(entityData.get(PHASE), 0, Phase.values().length - 1)];
	}

	private void setPhase(Phase phase) {
		entityData.set(PHASE, phase.ordinal());
	}

	public float throttle() {
		return entityData.get(THROTTLE);
	}

	private void setThrottle(double throttle) {
		float value = (float) throttle;
		if (entityData.get(THROTTLE) != value)
			entityData.set(THROTTLE, value);
	}

	public boolean flying() {
		Phase phase = phase();
		return phase != Phase.LANDED && phase != Phase.SPENT && isAlive();
	}

	public boolean spent() {
		return phase() == Phase.SPENT;
	}

	public boolean arrived() {
		return entityData.get(ARRIVED);
	}

	/** Its instruments' readings: height over the ground, speed up, fuel left in the burning stage, and hover. */
	public float altitude() {
		return entityData.get(ALTITUDE);
	}

	public float velocity() {
		return entityData.get(VELOCITY);
	}

	public float fuelLeft() {
		return entityData.get(FUEL);
	}

	public float hover() {
		return entityData.get(HOVER);
	}

	public int heat() {
		return entityData.get(HEAT);
	}

	/** Whether this rider flies it: the first player aboard. */
	public boolean flownBy(Entity rider) {
		return entityData.get(PILOT).map(rider.getUUID()::equals).orElse(false);
	}

	/** Whether its landing is still in the dark hold after the crossing. */
	public boolean holding() {
		return hold > 0 || phase() == Phase.LANDING && arrived() && tickCount < HOLD;
	}

	public static boolean crossing(Entity rider) {
		return CROSSING.contains(rider.getUUID());
	}

	public double gravity() {
		return Moon.is(level()) ? RocketPlan.MOON_G : RocketPlan.EARTH_G;
	}

	@Nullable
	private Player pilot() {
		for (Entity rider : getPassengers())
			if (rider instanceof Player player && player.isAlive())
				return player;
		return null;
	}

	// ------------------------------------------------------------------------------------------------ flight

	@Override
	protected void tickContraption() {
		if (level().isClientSide) {
			clientTick();
			return;
		}
		if (!(level() instanceof ServerLevel server))
			return;
		if (phase() == Phase.SPENT) {
			fall(server);
			return;
		}
		if (tickCount % 20 == 1)
			server.getChunkSource().addRegionTicket(TICKET, chunkPosition(), 2, chunkPosition());
		// a world with nobody in it stops ticking its entities after fifteen seconds: one with a rocket in flight
		// keeps going, so the rocket lands with its riders gone (left the game, say) as with them
		if (phase() != Phase.LANDED)
			server.resetEmptyTime();
		Player pilot = pilot();
		Optional<UUID> flyer = Optional.ofNullable(pilot).map(Entity::getUUID);
		if (!entityData.get(PILOT).equals(flyer))
			entityData.set(PILOT, flyer);
		switch (phase()) {
			case CLIMB -> climb(server);
			case LANDING -> land(server, pilot);
			default -> {
			}
		}
		instruments();
	}

	private void climb(ServerLevel server) {
		RocketPlan.Route route = trip.route();
		if (route == null) {
			startLanding(server, false);
			return;
		}
		double throttle = 0;
		if (!dry) {
			if (feed(1))
				throttle = 1;
			else if (stage + 1 < stages.size()) {
				// burnt out: the stage drops away and the next engine lights
				separate(server);
				if (feed(1))
					throttle = 1;
			} else
				dry = true;
		}
		Burner b = current();
		flight.step(throttle, RocketPlan.THRUST, gravity(), b == null ? RocketPlan.EXHAUST_SPEED : b.fuel.exhaustSpeed,
			Double.POSITIVE_INFINITY);
		setThrottle(throttle);
		heat(throttle > 0);
		setPos(getX(), flight.height, getZ());
		if (throttle > 0)
			RocketExhaust.blast(server, this, nozzleMouths());
		if (flight.height >= route.edge()) {
			cross(server, route);
			return;
		}
		// out of fuel on the way up: it falls back where it came from
		if (dry && flight.velocity < 0)
			startLanding(server, false);
	}

	/**
	 * The burning stage is spent: its blocks go from the rocket, falling away as a stage of their own, and the engine
	 * over it takes over, cold.
	 */
	private void separate(ServerLevel server) {
		Burner spent = current();
		if (spent == null || stage + 1 >= stages.size())
			return;
		int floor = stages.get(stage + 1).y0;
		double spentMass = spent.mass();
		Map<BlockPos, StructureBlockInfo> taken = ((RocketContraption) contraption).dropBelow(floor);
		stage++;
		entityData.set(FLOOR, floor);
		nozzles = null;
		burnt = 0;
		entityData.set(HEAT, 0);
		flight.mass = massNow();
		if (taken.isEmpty())
			return;
		// the stage falls away on its own, tumbling, lost
		RocketContraption stageBlocks = RocketContraption.spent(taken, spent.y0,
			BlockPos.containing(getX(), getY() + spent.y0, getZ()));
		RocketEntity falling = new RocketEntity(ModRocket.ROCKET.get(), server);
		falling.setContraption(stageBlocks);
		falling.setPos(getX(), getY() + spent.y0, getZ());
		falling.trip = trip;
		falling.flight = new RocketPlan.Flight(spentMass, getY() + spent.y0, flight.velocity);
		falling.driftX = (random.nextDouble() - 0.5) * 6;
		falling.driftZ = (random.nextDouble() - 0.5) * 6;
		falling.setPhase(Phase.SPENT);
		falling.setThrottle(0);
		server.addFreshEntity(falling);
		Vec3 at = position().add(1.5, floor, 1.5);
		server.playSound(null, at.x, at.y, at.z, SoundEvents.FIREWORK_ROCKET_BLAST_FAR, SoundSource.BLOCKS, 6, 0.6f);
		server.playSound(null, at.x, at.y, at.z, SoundEvents.IRON_DOOR_CLOSE, SoundSource.BLOCKS, 3, 0.5f);
		server.sendParticles(ParticleTypes.CLOUD, at.x, at.y, at.z, 30, 1.4, 0.2, 1.4, 0.15);
		for (Entity rider : getPassengers())
			if (rider instanceof ServerPlayer player)
				player.displayClientMessage(Component.translatable("esoterra_core.rocket.staged", stage, stage + 1)
					.withStyle(ChatFormatting.AQUA), true);
	}

	/** A spent stage on its way down, gone where it lands. */
	private void fall(ServerLevel server) {
		double g = gravity();
		double v = flight.velocity;
		double drag = Moon.isAirless(server) ? 0 : DRAG * v * Math.abs(v);
		flight.velocity -= (g + drag) * RocketPlan.DT;
		double nx = getX() + driftX * RocketPlan.DT, ny = getY() + flight.velocity * RocketPlan.DT,
			nz = getZ() + driftZ * RocketPlan.DT;
		setPos(nx, ny, nz);
		if (tickCount > SPENT_LIFE || ny < server.getMinBuildHeight() - 64) {
			discard();
			return;
		}
		if (flight.velocity >= 0 || ny > server.getMaxBuildHeight() + 16)
			return;
		BlockPos middle = BlockPos.containing(nx + 1.5, ny, nz + 1.5);
		if (!server.hasChunkAt(middle))
			return;
		int top = server.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, middle.getX(), middle.getZ());
		if (ny > top)
			return;
		// the crash: smoke and a bang, and nothing left
		Vec3 at = new Vec3(nx + 1.5, top + 0.5, nz + 1.5);
		server.playSound(null, at.x, at.y, at.z, SoundEvents.GENERIC_EXPLODE, SoundSource.BLOCKS, 8, 0.6f);
		server.sendParticles(ParticleTypes.EXPLOSION_EMITTER, at.x, at.y, at.z, 1, 0, 0, 0, 0);
		server.sendParticles(ParticleTypes.CAMPFIRE_SIGNAL_SMOKE, at.x, at.y, at.z, 24, 1.5, 0.5, 1.5, 0.03);
		server.sendParticles(ParticleTypes.LARGE_SMOKE, at.x, at.y, at.z, 40, 2, 1, 2, 0.08);
		discard();
	}

	/** Falling back to the ground of this world, from wherever it is, as it is. */
	private void startLanding(ServerLevel level, boolean arrived) {
		ground = groundUnder(level);
		flight = new RocketPlan.Flight(flight.mass, getY() - ground, flight.velocity);
		burning = false;
		lever = 0;
		setPhase(Phase.LANDING);
		entityData.set(ARRIVED, arrived);
	}

	private void land(ServerLevel server, @Nullable Player pilot) {
		if (hold > 0) {
			hold--;
			return;
		}
		Burner b = current();
		double g = gravity();
		double thrust, throttle;
		if (pilot != null) {
			// flown by hand: W opens the throttle, S closes it, and full is a few times the rocket's weight here
			thrust = RocketPlan.pilotThrust(flight.mass, g);
			if (pilot.zza > 0.1f)
				lever = Math.min(1, lever + THROTTLE_RATE);
			else if (pilot.zza < -0.1f)
				lever = Math.max(0, lever - THROTTLE_RATE);
			throttle = lever;
		} else {
			thrust = RocketPlan.THRUST;
			throttle = RocketPlan.landingThrottle(flight.height, flight.velocity, flight.mass, thrust, g, burning);
			lever = throttle;
		}
		if (dry || b == null)
			throttle = 0;
		else if (throttle > 0 && !b.feed(throttle * thrust / RocketPlan.THRUST)) {
			throttle = 0;
			dry = true;
		}
		burning |= throttle > 0;
		flight.step(throttle, thrust, g, b == null ? RocketPlan.EXHAUST_SPEED : b.fuel.exhaustSpeed,
			Double.POSITIVE_INFINITY);
		setThrottle(pilot != null && !dry ? lever : throttle);
		heat(throttle > 0);
		if (throttle > 0)
			RocketExhaust.blast(server, this, nozzleMouths());
		if (flight.height <= 0) {
			touchDown(server);
			return;
		}
		setPos(getX(), ground + flight.height, getZ());
	}

	/** Its bell heats as its engine burns, and cools as it stops. */
	private void heat(boolean firing) {
		burnt = Math.max(0, firing ? burnt + 1 : burnt - 1);
		int heat = 0;
		for (int at : HEAT_AT)
			if (burnt >= at)
				heat++;
		if (entityData.get(HEAT) != heat)
			entityData.set(HEAT, heat);
	}

	/** The pilot's instruments: height, speed, fuel, and the throttle that would hold it still. */
	private void instruments() {
		Burner b = current();
		double altitude = phase() == Phase.LANDING ? flight.height : getY() - ground;
		entityData.set(ALTITUDE, (float) altitude);
		entityData.set(VELOCITY, (float) flight.velocity);
		entityData.set(FUEL, b == null || b.full <= 0 ? 0f : (float) Mth.clamp(b.usable() / b.full, 0, 1));
		double thrust = phase() == Phase.LANDING && pilot() != null ? RocketPlan.pilotThrust(flight.mass, gravity())
			: RocketPlan.THRUST;
		entityData.set(HOVER, (float) (thrust <= 0 ? 1 : Mth.clamp(flight.mass * gravity() / thrust, 0, 1)));
	}

	private void touchDown(ServerLevel server) {
		double speed = -flight.velocity;
		setPos(getX(), ground, getZ());
		setThrottle(0);
		setPhase(Phase.LANDED);
		boolean crumpled = speed > RocketPlan.SOFT_LANDING;
		if (speed > RocketPlan.HARD_LANDING) {
			float hurt = (float) ((speed - RocketPlan.HARD_LANDING) * 1.5);
			for (Entity rider : getPassengers())
				rider.hurt(server.damageSources().fall(), hurt);
			server.playSound(null, getX(), getY(), getZ(), SoundEvents.GENERIC_EXPLODE, SoundSource.BLOCKS, 2,
				0.7f);
		}
		if (crumpled) {
			server.playSound(null, getX() + 1.5, getY(), getZ() + 1.5, SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, 2,
				0.5f);
			for (Entity rider : getPassengers())
				if (rider instanceof ServerPlayer player)
					player.displayClientMessage(Component.translatable("esoterra_core.rocket.crumpled",
						String.format("%.1f", speed), RocketEngineBlock.MEND_SHEETS).withStyle(ChatFormatting.GOLD),
						true);
		} else
			for (Entity rider : getPassengers())
				if (rider instanceof ServerPlayer player)
					player.displayClientMessage(Component.translatable("esoterra_core.rocket.landed",
						String.format("%.1f", speed)).withStyle(ChatFormatting.GREEN), true);
		// the engines go out as it settles, the burning one's legs crumpled if it came down too fast
		Map<BlockPos, StructureBlockInfo> blocks = contraption.getBlocks();
		Burner lander = current();
		int legs = lander == null ? 0 : lander.y0;
		blocks.replaceAll((pos, info) -> {
			if (!RocketEngineBlock.isEngine(info.state()))
				return info;
			BlockState state = RocketEngineBlock.lit(info.state(), false);
			if (crumpled && pos.getY() >= legs && pos.getY() < legs + RocketSection.Kind.ENGINE.height)
				state = state.setValue(RocketEngineBlock.CRUMPLED, true);
			return new StructureBlockInfo(info.pos(), state, info.nbt());
		});
		// what fuel is left is back in its tanks, stage by stage, the lowest of each kind kept fullest
		for (int i = stage; i < stages.size(); i++) {
			Burner b = stages.get(i);
			double[] left = {b.fuelMb, b.oxygenMb};
			for (StructureBlockInfo tank : tanks(contraption)) {
				if (tank.pos().getY() < b.y0 || tank.pos().getY() >= b.y1)
					continue;
				RocketSection.Kind kind = ((RocketTankBlock) tank.state().getBlock()).kind;
				int which = kind == RocketSection.Kind.OXYGEN_TANK ? 1 : kind == fuelTank(b.fuel) ? 0 : -1;
				if (which < 0)
					continue;
				FluidStack held = FluidStack.loadFluidStackFromNBT(tank.nbt().getCompound("Tank"));
				if (held.isEmpty())
					continue;
				int keep = (int) Math.min(held.getAmount(), Math.floor(left[which] + 1e-6));
				left[which] -= keep;
				held.setAmount(keep);
				tank.nbt().put("Tank", (keep > 0 ? held : FluidStack.EMPTY).writeToNBT(new CompoundTag()));
			}
		}
		// its crew stay in their seats, which are the nose's again
		List<Pair<Entity, Integer>> crew = new ArrayList<>();
		for (Entity rider : getPassengers()) {
			Integer seat = contraption.getSeatMapping().get(rider.getUUID());
			if (seat != null)
				crew.add(Pair.of(rider, seat));
		}
		BlockPos landed = BlockPos.containing(getAnchorVec().add(.5, .5, .5));
		List<BlockPos> seats = contraption.getSeats();
		disassemble();
		for (Pair<Entity, Integer> pair : crew) {
			Entity rider = pair.getFirst();
			if (pair.getSecond() < seats.size() && rider.isAlive() && rider.level() == server && !rider.isPassenger())
				RocketSeat.sitDown(server, landed.offset(seats.get(pair.getSecond())), rider);
		}
	}

	/** The crossing: its burn, then the rocket and its riders built again in the other world. */
	private void cross(ServerLevel from, RocketPlan.Route route) {
		ServerLevel to = from.getServer().getLevel(trip == RocketSurvey.Trip.TO_MOON ? Moon.LEVEL : Level.OVERWORLD);
		if (to == null) {
			startLanding(from, false);
			return;
		}
		// the burn, all of it or none, stage by stage: the route leaves out what the landing needs, so a rocket its
		// nose passed always has it. One short of it falls back as it is, with all it has left for the landing
		double dv = route.crossing(flight.deltaV);
		List<RocketPlan.Stage> plan = new ArrayList<>();
		double[] left = new double[stages.size()], burntKg = new double[stages.size()];
		for (int i = 0; i < stages.size(); i++) {
			plan.add(stages.get(i).plan());
			left[i] = i < stage ? 0 : stages.get(i).usable();
		}
		RocketPlan.Crossing crossing = RocketPlan.cross(plan, stage, massNow(), dv, route.landingDeltaV(), left,
			burntKg);
		if (crossing.stage() < 0) {
			startLanding(from, false);
			return;
		}
		for (int i = stage; i < stages.size(); i++)
			if (burntKg[i] > 0)
				stages.get(i).burn(burntKg[i]);
		int dropped = crossing.stage() - stage;
		if (dropped > 0) {
			stage = crossing.stage();
			int floor = stages.get(stage).y0;
			((RocketContraption) contraption).dropBelow(floor);
			entityData.set(FLOOR, floor);
			nozzles = null;
		}
		flight.mass = massNow();
		flight.deltaV += dv;
		burnt = 0;
		entityData.set(HEAT, 0);

		RocketEntity next = new RocketEntity(ModRocket.ROCKET.get(), to);
		CompoundTag tag = new CompoundTag();
		saveWithoutId(tag);
		tag.remove("Passengers");
		tag.remove("UUID");
		next.load(tag);
		next.contraption.getSeatMapping().clear();
		next.arrive(RocketPlan.ARRIVAL_HEIGHT, RocketPlan.ARRIVAL_SPEED, HOLD);
		to.getChunkSource().addRegionTicket(TICKET, next.chunkPosition(), 2, next.chunkPosition());
		to.resetEmptyTime();
		to.addFreshEntity(next);

		// riders are seated again as they were; one aboard without a seat of its own (put there by a command or
		// another mod, as Create never does) is set down on the ground beside where the rocket arrives
		List<Pair<Entity, Integer>> riders = new ArrayList<>();
		for (Entity rider : getPassengers())
			riders.add(Pair.of(rider, contraption.getSeatMapping().get(rider.getUUID())));
		for (Pair<Entity, Integer> pair : riders) {
			Entity rider = pair.getFirst();
			Integer seat = pair.getSecond();
			Vec3 at = seat != null ? next.seatPosition(seat) : next.besideOnTheGround(to);
			CROSSING.add(rider.getUUID());
			try {
				rider.stopRiding();
				rider.getPersistentData().remove("ContraptionDismountLocation");
				Entity arrived;
				if (rider instanceof ServerPlayer player) {
					player.teleportTo(to, at.x, at.y, at.z, player.getYRot(), player.getXRot());
					arrived = player.level() == to ? player : null;
					if (arrived != null && dropped > 0)
						player.displayClientMessage(Component.translatable(dropped == 1 ? "esoterra_core.rocket.staged_crossing"
							: "esoterra_core.rocket.staged_crossing_many", dropped).withStyle(ChatFormatting.AQUA), true);
				} else {
					CompoundTag saved = rider.serializeNBT();
					rider.discard();
					arrived = EntityType.loadEntityRecursive(saved, to, e -> {
						e.moveTo(at.x, at.y, at.z, e.getYRot(), e.getXRot());
						return e;
					});
					if (arrived != null && !to.tryAddFreshEntityWithPassengers(arrived))
						arrived = null;
				}
				if (arrived != null && seat != null)
					next.addSittingPassenger(arrived, seat);
			} finally {
				CROSSING.remove(rider.getUUID());
			}
		}
		discard();
	}

	/**
	 * Coming down to land, as it arrives after the crossing: {@code height} blocks over the ground under it, falling at
	 * {@code speed}, after {@code hold} ticks held out of sight.
	 */
	public void arrive(double height, double speed, int hold) {
		ground = groundUnder(level());
		setPos(getX(), ground + height, getZ());
		flight = new RocketPlan.Flight(massNow(), height, -speed);
		burning = false;
		lever = 0;
		dry = false;
		this.hold = hold;
		setPhase(Phase.LANDING);
		entityData.set(ARRIVED, true);
		setThrottle(0);
	}

	/** On the ground just east of the rocket, clear of it. */
	private Vec3 besideOnTheGround(Level level) {
		return groundAt(level, getX() + contraption.bounds.maxX + 1.5, getZ() + 0.5);
	}

	/**
	 * On top of the ground at a spot, its chunk loaded first: beside a rocket that has just crossed, it may be in a
	 * chunk nothing has loaded yet, whose height reads as the bottom of the world (0.46.1: a rider with no seat was set
	 * down in the bedrock when that spot was in the next chunk over).
	 */
	public static Vec3 groundAt(Level level, double x, double z) {
		BlockPos column = BlockPos.containing(x, 0, z);
		level.getChunk(SectionPos.blockToSectionCoord(column.getX()), SectionPos.blockToSectionCoord(column.getZ()));
		return Vec3.atBottomCenterOf(level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, column));
	}

	private Vec3 seatPosition(int seat) {
		List<BlockPos> seats = contraption.getSeats();
		BlockPos local = seat < seats.size() ? seats.get(seat) : BlockPos.ZERO;
		return position().add(local.getX() + 0.5, local.getY() + 0.5, local.getZ() + 0.5);
	}

	/** The anchor height that sets the rocket's lowest blocks down on the highest ground under any of them. */
	double groundUnder(Level level) {
		Map<Long, Integer> lowest = new HashMap<>();
		for (BlockPos local : contraption.getBlocks().keySet())
			lowest.merge(BlockPos.asLong(local.getX(), 0, local.getZ()), local.getY(), Math::min);
		int x0 = Mth.floor(getX() + 0.5), z0 = Mth.floor(getZ() + 0.5);
		int ground = level.getMinBuildHeight();
		for (Map.Entry<Long, Integer> column : lowest.entrySet()) {
			BlockPos local = BlockPos.of(column.getKey());
			int x = x0 + local.getX(), z = z0 + local.getZ();
			// a world the rocket has just crossed to may not have this ground loaded, or made, yet: unloaded, its
			// height reads as the bottom of the world
			level.getChunk(SectionPos.blockToSectionCoord(x), SectionPos.blockToSectionCoord(z));
			int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
			ground = Math.max(ground, top - column.getValue());
		}
		return ground;
	}

	/** Where the burning engine's flame comes out, in the world. */
	public List<Vec3> nozzleMouths() {
		List<Vec3> mouths = new ArrayList<>();
		for (BlockPos local : nozzles())
			mouths.add(toGlobalVector(new Vec3(local.getX() + 0.5, local.getY(), local.getZ() + 0.5), 1));
		return mouths;
	}

	/** The burning engine's bell: the middle of the lowest engine's bottom layer, its core. */
	public List<BlockPos> nozzles() {
		if (nozzles == null) {
			nozzles = new ArrayList<>();
			if (contraption instanceof RocketContraption rocket && !spent()) {
				BlockPos engine = rocket.lowestEngine();
				if (engine != null)
					nozzles.add(engine);
			}
		}
		return nozzles;
	}

	// ------------------------------------------------------------------------------------------------ client

	private void clientTick() {
		// its riders follow in the level's passenger tick, right after this one, so they are drawn moving from where
		// they were to where they are as the rocket is: put there now, a rider's camera would run a tick ahead of the
		// rocket, blocks ahead at the speeds it flies
		if (lerping) {
			lerping = false;
			setPos(lerpX, lerpY, lerpZ);
		}
		showStages();
		DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.mcremix.client.RocketClient.tick(this));
	}

	/**
	 * What the server changed of its blocks, as it syncs it: the spent stages gone, the burning engine lit and its bell
	 * as hot as it is. Redrawn once for each change.
	 */
	private void showStages() {
		if (!(contraption instanceof RocketContraption rocket) || spent())
			return;
		int floor = entityData.get(FLOOR), heat = entityData.get(HEAT);
		if (floor == shownFloor && heat == shownHeat)
			return;
		boolean changed = false;
		if (floor != shownFloor) {
			changed = !rocket.dropBelow(floor).isEmpty();
			nozzles = null;
			shownEngine = null;
		}
		BlockPos engine = rocket.lowestEngine();
		if (engine != null && phase() != Phase.LANDED) {
			StructureBlockInfo info = rocket.getBlocks().get(engine);
			BlockState lit = RocketEngineBlock.lit(info.state(), true).setValue(RocketEngineBlock.HEAT, heat);
			changed |= rocket.restate(engine, lit);
		}
		shownFloor = floor;
		shownHeat = heat;
		shownEngine = engine;
		if (changed)
			rocket.changed();
	}

	/** How dark the screen of someone riding it is: fading out near the edge of space, and in after the crossing. */
	public float fade(float partialTicks) {
		Phase phase = phase();
		if (phase == Phase.CLIMB) {
			double edge = Moon.is(level()) ? RocketPlan.MOON_EDGE : RocketPlan.EARTH_EDGE;
			double y = Mth.lerp(partialTicks, yo, getY());
			return (float) Mth.clamp((y - (edge - FADE_OUT)) / FADE_OUT, 0, 1);
		}
		if (phase == Phase.LANDING && entityData.get(ARRIVED))
			return Mth.clamp(1 - (tickCount + partialTicks - HOLD) / FADE_IN, 0, 1);
		return 0;
	}

	/** The server sends where it is every tick; it is put there at the start of the next, so it moves smoothly. */
	@Override
	@OnlyIn(Dist.CLIENT)
	public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps, boolean teleport) {
		lerpX = x;
		lerpY = y;
		lerpZ = z;
		lerping = true;
	}

	// ------------------------------------------------------------------------------------------------ contraption

	@Override
	public Vec3 applyRotation(Vec3 localPos, float partialTicks) {
		return localPos;
	}

	@Override
	public Vec3 reverseRotation(Vec3 localPos, float partialTicks) {
		return localPos;
	}

	@Override
	protected StructureTransform makeStructureTransform() {
		return new StructureTransform(BlockPos.containing(getAnchorVec().add(.5, .5, .5)), 0, 0, 0);
	}

	@Override
	protected float getStalledAngle() {
		return 0;
	}

	@Override
	protected void handleStallInformation(double x, double y, double z, float angle) {
		setPosRaw(x, y, z);
	}

	@Override
	public ContraptionRotationState getRotationState() {
		return ContraptionRotationState.NONE;
	}

	@Override
	public Vec3 getContactPointMotion(Vec3 globalContactPoint) {
		return position().subtract(getPrevPositionVec());
	}

	/** A spent stage tumbles end over end as it falls, about its middle. */
	@Override
	@OnlyIn(Dist.CLIENT)
	public void applyLocalTransforms(PoseStack matrixStack, float partialTicks) {
		TransformStack.of(matrixStack).nudge(getId());
		if (!spent() || contraption == null)
			return;
		double midY = (contraption.bounds.minY + contraption.bounds.maxY) / 2;
		float angle = (tickCount + partialTicks) * SPIN;
		matrixStack.translate(1.5, midY, 1.5);
		matrixStack.mulPose((getId() % 2 == 0 ? Axis.XP : Axis.ZP).rotationDegrees(angle));
		matrixStack.translate(-1.5, -midY, -1.5);
	}

	/** The crew sit as low as they do in a nose standing on its pad, so their eyes are inside the cabin. */
	@Override
	public Vec3 getPassengerPosition(Entity passenger, float partialTicks) {
		Vec3 at = super.getPassengerPosition(passenger, partialTicks);
		return at == null ? null : at.subtract(0, RocketSeat.SIT_LOWER, 0);
	}

	@Override
	public boolean canChangeDimensions() {
		return false;
	}

	@Override
	public void teleportTo(double x, double y, double z) {}

	// ------------------------------------------------------------------------------------------------ saving

	@Override
	protected void writeAdditional(CompoundTag tag, boolean spawnPacket) {
		super.writeAdditional(tag, spawnPacket);
		tag.putString("Trip", trip.name());
		tag.putInt("Phase", phase().ordinal());
		tag.putBoolean("Arrived", entityData.get(ARRIVED));
		tag.putInt("Floor", entityData.get(FLOOR));
		if (spawnPacket)
			return;
		CompoundTag f = new CompoundTag();
		f.putDouble("Velocity", flight.velocity);
		f.putDouble("Height", flight.height);
		f.putDouble("Mass", flight.mass);
		f.putDouble("DeltaV", flight.deltaV);
		f.putDouble("Burnt", flight.burnt);
		tag.put("Flight", f);
		ListTag list = new ListTag();
		stages.forEach(b -> list.add(b.write()));
		tag.put("Stages", list);
		tag.putInt("Stage", stage);
		tag.putDouble("Payload", payload);
		tag.putDouble("Ground", ground);
		tag.putBoolean("Burning", burning);
		tag.putBoolean("Dry", dry);
		tag.putDouble("Lever", lever);
		tag.putInt("BurnTicks", burnt);
		tag.putInt("Hold", hold);
		tag.putDouble("DriftX", driftX);
		tag.putDouble("DriftZ", driftZ);
	}

	@Override
	protected void readAdditional(CompoundTag tag, boolean spawnData) {
		super.readAdditional(tag, spawnData);
		if (tag.isEmpty())
			return;
		try {
			trip = RocketSurvey.Trip.valueOf(tag.getString("Trip"));
		} catch (IllegalArgumentException e) {
			trip = RocketSurvey.Trip.NONE;
		}
		entityData.set(PHASE, Mth.clamp(tag.getInt("Phase"), 0, Phase.values().length - 1));
		entityData.set(ARRIVED, tag.getBoolean("Arrived"));
		entityData.set(FLOOR, tag.getInt("Floor"));
		shownFloor = tag.getInt("Floor");
		nozzles = null;
		if (spawnData)
			return;
		CompoundTag f = tag.getCompound("Flight");
		flight = new RocketPlan.Flight(f.getDouble("Mass"), f.getDouble("Height"), f.getDouble("Velocity"));
		flight.deltaV = f.getDouble("DeltaV");
		flight.burnt = f.getDouble("Burnt");
		stages.clear();
		tag.getList("Stages", Tag.TAG_COMPOUND).forEach(t -> stages.add(Burner.read((CompoundTag) t)));
		stage = tag.getInt("Stage");
		payload = tag.getDouble("Payload");
		ground = tag.getDouble("Ground");
		burning = tag.getBoolean("Burning");
		dry = tag.getBoolean("Dry");
		lever = tag.getDouble("Lever");
		burnt = tag.getInt("BurnTicks");
		hold = tag.getInt("Hold");
		driftX = tag.getDouble("DriftX");
		driftZ = tag.getDouble("DriftZ");
	}
}
