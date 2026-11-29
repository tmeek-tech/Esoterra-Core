package com.mcremix.rocket;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import com.mcremix.moon.Moon;
import com.mcremix.registry.ModRocket;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.datafixers.util.Pair;
import com.simibubi.create.content.contraptions.AbstractContraptionEntity;
import com.simibubi.create.content.contraptions.Contraption;
import com.simibubi.create.content.contraptions.StructureTransform;

import dev.engine_room.flywheel.lib.transform.TransformStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.nbt.CompoundTag;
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
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate.StructureBlockInfo;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fml.DistExecutor;

/**
 * A rocket in flight (0.46.0; its sections since 0.47.0): the contraption its nose assembled, flying itself.
 * <ol>
 * <li>{@link Phase#CLIMB}: straight up on full power, burning from its tanks, until the edge of space
 * ({@link RocketPlan.Route#edge()}).</li>
 * <li>The crossing: what the trip's delta-v leaves is burnt at once, out of sight, and the rocket is saved and built
 * again over the same x and z in the other world, {@link RocketPlan#ARRIVAL_HEIGHT} above the highest ground under it,
 * with its riders teleported across and seated again, as Create takes trains through portals.</li>
 * <li>{@link Phase#LANDING}: falling, then braking on its engines to touch down, when it turns back into blocks.</li>
 * </ol>
 * Its riders can't get off while it flies. Both sides run the same position the server sends each tick; the client
 * draws the flame, smoke and the fade to black.
 */
public class RocketEntity extends AbstractContraptionEntity {
	public enum Phase {
		CLIMB, LANDING, LANDED
	}

	private static final EntityDataAccessor<Integer> PHASE = SynchedEntityData.defineId(RocketEntity.class,
		EntityDataSerializers.INT);
	private static final EntityDataAccessor<Float> THROTTLE = SynchedEntityData.defineId(RocketEntity.class,
		EntityDataSerializers.FLOAT);
	private static final EntityDataAccessor<Boolean> ARRIVED = SynchedEntityData.defineId(RocketEntity.class,
		EntityDataSerializers.BOOLEAN);

	/** Keeps the rocket's chunk loaded while it flies, riders or none. */
	private static final TicketType<ChunkPos> TICKET = TicketType.create("mcremix_rocket",
		Comparator.comparingLong(ChunkPos::toLong), 60);
	/** Riders crossing with the rocket, who may get off it for the moment it takes. */
	private static final Set<UUID> CROSSING = new HashSet<>();

	/** Ticks a rocket waits, out of sight, after crossing; and how long the screen takes to fade in and out. */
	public static final int HOLD = 30, FADE_IN = 40;
	public static final double FADE_OUT = 120;

	private RocketSurvey.Trip trip = RocketSurvey.Trip.NONE;
	private int engines;
	private RocketPlan.Flight flight = new RocketPlan.Flight(0, 0, 0);
	/** The anchor height it lands at, and whether the landing burn has begun. */
	private double ground;
	private boolean burning;
	private boolean dry;
	/** mB of kerosene and liquid oxygen aboard, burnt as it flies and put back in its tanks when it lands. */
	private double kerosene, oxygen;
	private double keroseneOwed, oxygenOwed;
	private int hold;

	// client
	private boolean lerping;
	private double lerpX, lerpY, lerpZ;
	private List<BlockPos> nozzles;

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
		rocket.engines = survey.engines;
		rocket.flight = new RocketPlan.Flight(survey.mass(), anchor.getY(), 0);
		for (StructureBlockInfo tank : tanks(contraption)) {
			FluidStack held = FluidStack.loadFluidStackFromNBT(tank.nbt().getCompound("Tank"));
			if (RocketSurvey.isKerosene(held) && holdsKerosene(tank))
				rocket.kerosene += held.getAmount();
			else if (RocketSurvey.isOxygen(held) && !holdsKerosene(tank))
				rocket.oxygen += held.getAmount();
		}
		rocket.setThrottle(1);
		return rocket;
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

	private static boolean holdsKerosene(StructureBlockInfo tank) {
		return ((RocketTankBlock) tank.state().getBlock()).kind == RocketSection.Kind.KEROSENE_TANK;
	}

	/** mB of kerosene, or of liquid oxygen, aboard. */
	public double aboard(boolean kerosene) {
		return kerosene ? this.kerosene : oxygen;
	}

	@Override
	protected void defineSynchedData() {
		super.defineSynchedData();
		entityData.define(PHASE, Phase.CLIMB.ordinal());
		entityData.define(THROTTLE, 0f);
		entityData.define(ARRIVED, false);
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
		return phase() != Phase.LANDED && isAlive();
	}

	public static boolean crossing(Entity rider) {
		return CROSSING.contains(rider.getUUID());
	}

	private double gravity() {
		return Moon.is(level()) ? RocketPlan.MOON_G : RocketPlan.EARTH_G;
	}

	private double thrust() {
		return dry ? 0 : engines * RocketPlan.THRUST;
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
		if (tickCount % 20 == 1)
			server.getChunkSource().addRegionTicket(TICKET, chunkPosition(), 2, chunkPosition());
		// a world with nobody in it stops ticking its entities after fifteen seconds: one with a rocket in flight
		// keeps going, so the rocket lands with its riders gone (left the game, say) as with them
		if (phase() != Phase.LANDED)
			server.resetEmptyTime();
		switch (phase()) {
			case CLIMB -> climb(server);
			case LANDING -> land(server);
			case LANDED -> {
			}
		}
	}

	private void climb(ServerLevel server) {
		RocketPlan.Route route = trip.route();
		if (route == null) {
			startLanding(server, false);
			return;
		}
		double throttle = feed(1) ? 1 : 0;
		flight.step(throttle, thrust(), gravity());
		setThrottle(throttle);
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

	/** Falling back to the ground of this world, from wherever it is, as it is. */
	private void startLanding(ServerLevel level, boolean arrived) {
		ground = groundUnder(level);
		flight = new RocketPlan.Flight(flight.mass, getY() - ground, flight.velocity);
		burning = false;
		setPhase(Phase.LANDING);
		entityData.set(ARRIVED, arrived);
	}

	private void land(ServerLevel server) {
		if (hold > 0) {
			hold--;
			return;
		}
		double throttle = RocketPlan.landingThrottle(flight.height, flight.velocity, flight.mass, thrust(), gravity(),
			burning);
		if (throttle > 0 && !feed(throttle))
			throttle = 0;
		burning |= throttle > 0;
		flight.step(throttle, thrust(), gravity());
		setThrottle(throttle);
		if (throttle > 0)
			RocketExhaust.blast(server, this, nozzleMouths());
		if (flight.height <= 0) {
			touchDown(server);
			return;
		}
		setPos(getX(), ground + flight.height, getZ());
	}

	private void touchDown(ServerLevel server) {
		double speed = -flight.velocity;
		setPos(getX(), ground, getZ());
		setThrottle(0);
		setPhase(Phase.LANDED);
		if (speed > RocketPlan.HARD_LANDING) {
			float hurt = (float) ((speed - RocketPlan.HARD_LANDING) * 1.5);
			for (Entity rider : getPassengers())
				rider.hurt(server.damageSources().fall(), hurt);
			server.playSound(null, getX(), getY(), getZ(), SoundEvents.GENERIC_EXPLODE, SoundSource.BLOCKS, 2,
				0.7f);
		}
		// the engines go out as it settles, and what fuel is left is back in its tanks, the lowest kept fullest
		Map<BlockPos, StructureBlockInfo> blocks = contraption.getBlocks();
		blocks.replaceAll((pos, info) -> RocketEngineBlock.isLit(info.state())
			? new StructureBlockInfo(info.pos(), info.state().setValue(RocketEngineBlock.LIT, false), info.nbt())
			: info);
		double[] left = {kerosene, oxygen};
		for (StructureBlockInfo tank : tanks(contraption)) {
			int i = holdsKerosene(tank) ? 0 : 1;
			FluidStack held = FluidStack.loadFluidStackFromNBT(tank.nbt().getCompound("Tank"));
			int keep = (int) Math.min(held.getAmount(), Math.floor(left[i] + 1e-6));
			left[i] -= keep;
			held.setAmount(keep);
			tank.nbt().put("Tank", (keep > 0 ? held : FluidStack.EMPTY).writeToNBT(new CompoundTag()));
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

	/**
	 * Takes a tick's propellant at this share of full power from what is aboard; false, and dry from then on, once
	 * either kerosene or oxygen runs out.
	 */
	private boolean feed(double throttle) {
		if (dry)
			return false;
		keroseneOwed += RocketPlan.KEROSENE_PER_TICK * engines * throttle;
		oxygenOwed += RocketPlan.OXYGEN_PER_TICK * engines * throttle;
		int k = (int) keroseneOwed, o = (int) oxygenOwed;
		boolean fed = kerosene >= k && oxygen >= o;
		kerosene = Math.max(0, kerosene - k);
		oxygen = Math.max(0, oxygen - o);
		keroseneOwed -= k;
		oxygenOwed -= o;
		if (!fed)
			dry = true;
		return fed;
	}

	/** Burns {@code k} mB of kerosene and {@code o} of oxygen if there is that much of both aboard, and nothing if not. */
	public boolean burnAll(int k, int o) {
		if (kerosene < k || oxygen < o)
			return false;
		kerosene -= k;
		oxygen -= o;
		return true;
	}

	/** The crossing: its burn, then the rocket and its riders built again in the other world. */
	private void cross(ServerLevel from, RocketPlan.Route route) {
		ServerLevel to = from.getServer().getLevel(trip == RocketSurvey.Trip.TO_MOON ? Moon.LEVEL : Level.OVERWORLD);
		if (to == null) {
			startLanding(from, false);
			return;
		}
		// the burn, all of it or none: the route leaves out what the landing needs, so a rocket its nose passed always
		// has it. One short of it falls back as it is, with all it has left for the landing
		double dv = route.crossing(flight.deltaV);
		double propellant = RocketPlan.propellantFor(flight.mass, dv);
		int k = (int) Math.ceil(RocketPlan.keroseneIn(propellant));
		int o = (int) Math.ceil(RocketPlan.oxygenIn(propellant));
		if (!burnAll(k, o)) {
			startLanding(from, false);
			return;
		}
		flight.burn(dv);

		RocketEntity next = new RocketEntity(ModRocket.ROCKET.get(), to);
		CompoundTag tag = new CompoundTag();
		saveWithoutId(tag);
		tag.remove("Passengers");
		tag.remove("UUID");
		next.load(tag);
		next.contraption.getSeatMapping().clear();
		next.ground = next.groundUnder(to);
		next.setPos(getX(), next.ground + RocketPlan.ARRIVAL_HEIGHT, getZ());
		next.flight = new RocketPlan.Flight(flight.mass, RocketPlan.ARRIVAL_HEIGHT, -RocketPlan.ARRIVAL_SPEED);
		next.burning = false;
		next.hold = HOLD;
		next.setPhase(Phase.LANDING);
		next.entityData.set(ARRIVED, true);
		next.setThrottle(0);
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

	/** Where each nozzle's flame comes out, in the world. */
	public List<Vec3> nozzleMouths() {
		List<Vec3> mouths = new ArrayList<>();
		for (BlockPos local : nozzles())
			mouths.add(toGlobalVector(new Vec3(local.getX() + 0.5, local.getY(), local.getZ() + 0.5), 1));
		return mouths;
	}

	/** Its engine's bell: the middle of its bottom layer, the engine section's core. */
	public List<BlockPos> nozzles() {
		if (nozzles == null) {
			nozzles = new ArrayList<>();
			if (contraption != null)
				contraption.getBlocks().forEach((pos, info) -> {
					if (info.state().getBlock() instanceof RocketEngineBlock engine && engine.isCore(info.state()))
						nozzles.add(pos);
				});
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
		DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.mcremix.client.RocketClient.tick(this));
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

	@Override
	@OnlyIn(Dist.CLIENT)
	public void applyLocalTransforms(PoseStack matrixStack, float partialTicks) {
		TransformStack.of(matrixStack).nudge(getId());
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
		if (spawnPacket)
			return;
		tag.putInt("Engines", engines);
		CompoundTag f = new CompoundTag();
		f.putDouble("Velocity", flight.velocity);
		f.putDouble("Height", flight.height);
		f.putDouble("Mass", flight.mass);
		f.putDouble("DeltaV", flight.deltaV);
		f.putDouble("Burnt", flight.burnt);
		tag.put("Flight", f);
		tag.putDouble("Ground", ground);
		tag.putBoolean("Burning", burning);
		tag.putBoolean("Dry", dry);
		tag.putDouble("Kerosene", kerosene);
		tag.putDouble("Oxygen", oxygen);
		tag.putDouble("KeroseneOwed", keroseneOwed);
		tag.putDouble("OxygenOwed", oxygenOwed);
		tag.putInt("Hold", hold);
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
		nozzles = null;
		if (spawnData)
			return;
		engines = tag.getInt("Engines");
		CompoundTag f = tag.getCompound("Flight");
		flight = new RocketPlan.Flight(f.getDouble("Mass"), f.getDouble("Height"), f.getDouble("Velocity"));
		flight.deltaV = f.getDouble("DeltaV");
		flight.burnt = f.getDouble("Burnt");
		ground = tag.getDouble("Ground");
		burning = tag.getBoolean("Burning");
		dry = tag.getBoolean("Dry");
		kerosene = tag.getDouble("Kerosene");
		oxygen = tag.getDouble("Oxygen");
		keroseneOwed = tag.getDouble("KeroseneOwed");
		oxygenOwed = tag.getDouble("OxygenOwed");
		hold = tag.getInt("Hold");
	}
}
