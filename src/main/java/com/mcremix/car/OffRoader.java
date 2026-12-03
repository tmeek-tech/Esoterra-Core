package com.mcremix.car;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import javax.annotation.Nullable;

import org.joml.Quaterniond;
import org.joml.Quaternionf;
import org.joml.Vector3d;

import com.mcremix.car.physics.Box;
import com.mcremix.car.physics.CarSim;
import com.mcremix.car.physics.CarSpec;
import com.mcremix.car.physics.EngineSpec;
import com.mcremix.car.physics.Wheel;
import com.mcremix.client.car.CarClient;
import com.mcremix.oil.EngineFuel;
import com.mcremix.registry.ModCar;
import com.mcremix.registry.ModOil;
import com.mcremix.registry.ModTags;
import com.mojang.datafixers.util.Pair;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllTags;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.HasCustomInventoryScreen;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.DismountHelper;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.BannerItem;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BannerBlockEntity;
import net.minecraft.world.level.block.entity.BannerPattern;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidUtil;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.items.wrapper.PlayerMainInvWrapper;
import net.minecraftforge.network.PacketDistributor;

/**
 * The off-roader (0.48.0): a lifted, open-topped four-by-four, built where it stands from its parts and driven by the
 * physics in {@link CarSim}.
 * <p>
 * Its chassis is placed first, and the rest are fitted by hand: four wheels, an engine (before the body, which covers
 * it), the body, then up to four of Create's seats on the body, in their own colours. Its engine is the Gasoline Engine
 * block itself (0.66.0; before it the car had engines of its own, a turbo diesel and from 0.55.0 a gasoline one), its
 * V6 sat down in a well in the hood with its pistons pumping in sight ({@link EngineSpec#GASOLINE}); a Diesel Engine
 * is turned away. The body is a rover's (0.52.1), in brass casing since 0.74.0,
 * under an awning: dye paints the awning, or a banner laid over it puts its own cloth and pattern there. A wrench
 * takes the parts off again, last fitted first where they cover each other, and, sneaking, picks up a bare chassis.
 * It runs on gasoline or naphtha, poured in from a bucket or tank. In the trunk behind the back seats go chests (0.74.0
 * one came with the body, where a copper drum stood; since 0.81.0 they are fitted by hand): one of any wood is a single
 * chest, a second of the same wood makes them a double one, drawn in that wood. It holds what a chest that size does:
 * click it, sneak and click anywhere on the car, or open it from a seat as an inventory, and its lid lifts while
 * anyone has it open.
 * <p>
 * Whoever sits at the wheel drives it, and their own game works out its physics, so it answers their hands at once,
 * telling the server where it went each tick ({@link CarNetwork}). With no one driving, the server works it out, parked
 * with its brakes on. It never breaks; a hard hit hurts its riders, and it runs down what it hits.
 */
public class OffRoader extends Entity implements HasCustomInventoryScreen {
	public static final CarSpec SPEC = CarSpec.OFF_ROADER;
	/** The parts, as bits: a wheel each, then the engine (a Gasoline Engine) and the body. */
	public static final int ENGINE = 1 << 4, BODY = 1 << 5, ALL_WHEELS = 0b1111;
	/** Seats, a chest's slots, and chests its trunk takes. */
	public static final int SEATS = 4, CHEST_SLOTS = 27, CHESTS = 2;
	/**
	 * Its chest in the trunk (0.74.0, Taran: "Can you make the round object in the back of the off-roader a chest
	 * instead?"; 0.81.0: "Can you make it a double chest, have it be lower into the trunk, and let it be any one of the
	 * new chests for different wood types?"), body frame: vanilla's chest drawn at {@link #CHEST_SCALE} with its latch
	 * to the back, single or double, the middle of its underside here, on the trunk's floor a tenth of a pixel under it
	 * with its lid's foot level with the top of the back panel. The trunk is a quarter block deeper than 0.74.0's
	 * (gen_car_model.py's BACK), so the lid swings up clear of the back seats. How far it reaches from there, as drawn,
	 * is {@link #chestHalfWidth} across, {@link #CHEST_HALF_DEPTH} back and forth and {@link #CHEST_HEIGHT} up.
	 */
	public static final double CHEST_X = 0, CHEST_Y = 0.3125 + 0.1 / 16, CHEST_Z = -2.005;
	public static final float CHEST_SCALE = 0.5f;
	public static final double CHEST_HALF_DEPTH = 7 / 16.0 * CHEST_SCALE, CHEST_HEIGHT = 14 / 16.0 * CHEST_SCALE;
	/** Each seat's cushion, body frame: x to the car's left, y up from the centre of mass, z forward. The driver's first. */
	public static final double[][] SEAT = { { 0.40, 0.22, -0.20 }, { -0.40, 0.22, -0.20 }, { 0.40, 0.22, -1.25 },
		{ -0.40, 0.22, -1.25 } };
	/** Where its engine sits, body frame. */
	public static final double ENGINE_Z = 1.2, ENGINE_Y = 0.33;
	/** What its parts weigh, either engine the same: with them all it weighs what its spec says. */
	private static final double ENGINE_MASS = 300, BODY_MASS = 300, WHEEL_MASS = 37.5;
	/** A rider's weight, kg. */
	private static final double RIDER = 80;
	/** How hard a jolt (m/s in a tick, gravity aside) must be to hurt the riders, and how much it hurts past that. */
	private static final double HURT_JOLT = 8, HURT_PER = 1.2;
	/** How fast it must be going to hurt what it hits, m/s, and how much it hurts past that. */
	private static final double RUN_OVER = 3.5, RUN_OVER_PER = 1.5;
	/**
	 * What the server takes from its driver's game: as far as it could go a tick on average and at most after a lag,
	 * m, and as fast as it could go and turn, m/s and rad/s.
	 */
	static final double DRIVE_REACH = 4, DRIVE_BUDGET = 64, MAX_SPEED = 50, MAX_SPIN = 20;

	private static final EntityDataAccessor<Integer> DATA_PARTS = SynchedEntityData.defineId(OffRoader.class,
		EntityDataSerializers.INT);
	/** Each seat's colour, five bits a seat: 0 none, else the dye's id plus one. */
	private static final EntityDataAccessor<Integer> DATA_SEATS = SynchedEntityData.defineId(OffRoader.class,
		EntityDataSerializers.INT);
	/** The awning's paint: a dye's id, or -1 for the red it comes in. */
	private static final EntityDataAccessor<Integer> DATA_PAINT = SynchedEntityData.defineId(OffRoader.class,
		EntityDataSerializers.INT);
	/** The chests in its trunk (0.81.0): none, or one or two of one wood, as a stack of them. */
	private static final EntityDataAccessor<ItemStack> DATA_CHESTS = SynchedEntityData.defineId(OffRoader.class,
		EntityDataSerializers.ITEM_STACK);
	/** Whether anyone has its chest open, so its lid lifts. */
	private static final EntityDataAccessor<Boolean> DATA_CHEST_OPEN = SynchedEntityData.defineId(OffRoader.class,
		EntityDataSerializers.BOOLEAN);
	/** The banner laid over its awning, one of it, or nothing. */
	private static final EntityDataAccessor<ItemStack> DATA_BANNER = SynchedEntityData.defineId(OffRoader.class,
		EntityDataSerializers.ITEM_STACK);
	private static final EntityDataAccessor<Quaternionf> DATA_ROTATION = SynchedEntityData.defineId(OffRoader.class,
		EntityDataSerializers.QUATERNION);
	/** How far down each wheel hangs, eight bits a wheel, as a share of its travel. */
	private static final EntityDataAccessor<Integer> DATA_SPRINGS = SynchedEntityData.defineId(OffRoader.class,
		EntityDataSerializers.INT);
	/** The front wheels' steering, rad. */
	private static final EntityDataAccessor<Float> DATA_STEER = SynchedEntityData.defineId(OffRoader.class,
		EntityDataSerializers.FLOAT);
	/** The engine's speed, rpm; 0 when it is off. */
	private static final EntityDataAccessor<Float> DATA_RPM = SynchedEntityData.defineId(OffRoader.class,
		EntityDataSerializers.FLOAT);
	/** The throttle, 0 to 1, and as a sign whether the brakes are on (negative). */
	private static final EntityDataAccessor<Float> DATA_PEDAL = SynchedEntityData.defineId(OffRoader.class,
		EntityDataSerializers.FLOAT);
	/** The gear: -1 reverse, 0 neutral, 1 to 5. */
	private static final EntityDataAccessor<Integer> DATA_GEAR = SynchedEntityData.defineId(OffRoader.class,
		EntityDataSerializers.INT);
	/** mB of fuel in the tank, and its power share. */
	private static final EntityDataAccessor<Float> DATA_FUEL = SynchedEntityData.defineId(OffRoader.class,
		EntityDataSerializers.FLOAT);
	private static final EntityDataAccessor<Float> DATA_FUEL_POWER = SynchedEntityData.defineId(OffRoader.class,
		EntityDataSerializers.FLOAT);
	/**
	 * How many times the server has put the car back in its driver's game. The driver's game sends it with where the car
	 * went, so the server knows what was sent before the driver's game was put right.
	 */
	private static final EntityDataAccessor<Integer> DATA_CORRECTION = SynchedEntityData.defineId(OffRoader.class,
		EntityDataSerializers.INT);
	/** Who sits in each seat, by entity id: -1 for no one. */
	@SuppressWarnings("unchecked")
	private static final EntityDataAccessor<Integer>[] DATA_RIDER = new EntityDataAccessor[SEATS];

	static {
		for (int i = 0; i < SEATS; i++)
			DATA_RIDER[i] = SynchedEntityData.defineId(OffRoader.class, EntityDataSerializers.INT);
	}

	public final CarSim sim = new CarSim(SPEC);
	private final LevelCarWorld world;
	/** What is in its chests: the first's slots, then the second's. */
	private final SimpleContainer chest = new SimpleContainer(CHEST_SLOTS * CHESTS) {
		/** A double's six rows go too when one of its chests is taken out. */
		@Override
		public boolean stillValid(Player player) {
			return isAlive() && has(BODY) && hasChest() && player.distanceToSqr(OffRoader.this) < 64
				&& !(player.containerMenu instanceof ChestMenu menu && menu.getContainer() == this
					&& menu.getRowCount() > chestCount() * 3);
		}

		@Override
		public void startOpen(Player player) {
			if (!player.isSpectator())
				openers(chestOpeners + 1);
		}

		@Override
		public void stopOpen(Player player) {
			if (!player.isSpectator())
				openers(chestOpeners - 1);
		}
	};
	/** How many have its chest open, as a chest counts them. */
	private int chestOpeners;
	private final FuelTank tank = new FuelTank();
	/** The tick the driver's game last said where the car went, and that tick's jolt and hardest hit. */
	private int lastDrive = -100;
	/** For tests: driven by the server with these controls ({@link #testDrive}). */
	private boolean testDriving, testHandbrake;
	private double testForward, testSteer;
	private double driveJolt, driveImpact;
	/** How far the driver's game may still move it ({@link #DRIVE_REACH}), and when the server last put it back. */
	private double driveBudget = DRIVE_BUDGET;
	private int lastCorrection = -100;
	/** What the blocks round it were when it went still, to wake it when they change. */
	private long groundHash;
	private boolean groundKnown;
	/** The seat the next rider to get in asked for. */
	private int wantedSeat = -1;
	/** Mobs it hit lately, so one hit counts once. */
	private final Map<UUID, Integer> struck = new HashMap<>();

	// ---------------------------------------------------------------- client: how it is drawn
	/** Its turn last tick and now, for drawing between them. */
	public final Quaternionf rotation = new Quaternionf(), rotationO = new Quaternionf();
	private final Quaternionf rotationTarget = new Quaternionf();
	/** Each wheel's hang down from its top, last tick and now; its turn about its axle; the front wheels' steering. */
	public final float[] hang = new float[4], hangO = new float[4], roll = new float[4], rollO = new float[4];
	public float steer, steerO;
	/**
	 * Its V6's crank, last tick and now (0.61.0): turned while the engine runs at a pace the eye can follow, about once
	 * a second at idle and four times at the redline, and drawn turning with the pistons pumping.
	 */
	public float crank, crankO;
	/** How far its chest's lid is open, last tick and now: 0 shut to 1 open, a tenth a tick as a chest's goes. */
	public float lid, lidO;
	private double lerpX, lerpY, lerpZ;
	private int lerpSteps, rotationSteps;
	/** Whether this game drives it now. */
	private boolean driving;
	private float yawO;

	public OffRoader(EntityType<? extends OffRoader> type, Level level) {
		super(type, level);
		world = new LevelCarWorld(level);
		blocksBuilding = true;
		sim.fuel = 0;
		for (int i = 0; i < 4; i++)
			hang[i] = hangO[i] = (float) (SPEC.travel - SPEC.restCompression);
	}

	/** A bare chassis set down at {@code x, y, z} facing {@code yaw}. */
	public static OffRoader place(Level level, double x, double y, double z, float yaw) {
		OffRoader car = ModCar.OFF_ROADER.get().create(level);
		car.setParts(0);
		car.sim.place(car.world, x, y, z, yaw);
		car.world.clear();
		car.pose();
		car.rotationO.set(car.rotation);
		car.setOldPosAndRot();
		return car;
	}

	@Override
	protected void defineSynchedData() {
		entityData.define(DATA_PARTS, ALL_WHEELS | ENGINE | BODY);
		entityData.define(DATA_SEATS, 0);
		entityData.define(DATA_PAINT, -1);
		entityData.define(DATA_CHESTS, ItemStack.EMPTY);
		entityData.define(DATA_CHEST_OPEN, false);
		entityData.define(DATA_BANNER, ItemStack.EMPTY);
		entityData.define(DATA_ROTATION, new Quaternionf());
		entityData.define(DATA_SPRINGS, 0);
		entityData.define(DATA_STEER, 0f);
		entityData.define(DATA_RPM, 0f);
		entityData.define(DATA_PEDAL, 0f);
		entityData.define(DATA_GEAR, 1);
		entityData.define(DATA_FUEL, 0f);
		entityData.define(DATA_FUEL_POWER, 1f);
		entityData.define(DATA_CORRECTION, 0);
		for (EntityDataAccessor<Integer> rider : DATA_RIDER)
			entityData.define(rider, -1);
	}

	// ---------------------------------------------------------------- its parts

	public int parts() {
		return entityData.get(DATA_PARTS);
	}

	public boolean has(int part) {
		return (parts() & part) == part;
	}

	public boolean hasWheel(int wheel) {
		return has(1 << wheel);
	}

	private void setParts(int parts) {
		entityData.set(DATA_PARTS, parts);
		fit();
	}

	/** The colour of a seat's cushion, or null if it has none. */
	@Nullable
	public DyeColor seat(int seat) {
		int c = (entityData.get(DATA_SEATS) >> (seat * 5)) & 31;
		return c == 0 ? null : DyeColor.byId(c - 1);
	}

	private void setSeat(int seat, @Nullable DyeColor colour) {
		int all = entityData.get(DATA_SEATS) & ~(31 << (seat * 5));
		if (colour != null)
			all |= (colour.getId() + 1) << (seat * 5);
		entityData.set(DATA_SEATS, all);
	}

	public boolean hasSeat(int seat) {
		return seat(seat) != null;
	}

	/** The banner over its awning, or an empty stack. */
	public ItemStack banner() {
		return entityData.get(DATA_BANNER);
	}

	/** For the Ponder scene and tests: lays one of {@code banner} over the awning, or takes it away if empty. */
	public void setBanner(ItemStack banner) {
		entityData.set(DATA_BANNER, banner.isEmpty() ? ItemStack.EMPTY : banner.copyWithCount(1));
	}

	/** The banner {@link #bannerPatterns} last read, and what it found on it: read again only when it changes. */
	@Nullable
	private ItemStack patternsOf;
	private List<Pair<Holder<BannerPattern>, DyeColor>> patterns = List.of();

	/** The banner's cloth and the patterns over it, bottom first, as a banner draws them; none without one. */
	public List<Pair<Holder<BannerPattern>, DyeColor>> bannerPatterns() {
		ItemStack banner = banner();
		if (banner != patternsOf) {
			patternsOf = banner;
			patterns = banner.getItem() instanceof BannerItem cloth
				? BannerBlockEntity.createPatterns(cloth.getColor(), BannerBlockEntity.getItemPatterns(banner))
				: List.of();
		}
		return patterns;
	}

	/** The awning's paint, or null for the red it comes in. */
	@Nullable
	public DyeColor paint() {
		int p = entityData.get(DATA_PAINT);
		return p < 0 ? null : DyeColor.byId(p);
	}

	/** Puts the sim's wheels, engine and weight in step with the parts fitted and who rides. */
	private void fit() {
		int parts = parts();
		double missing = 0;
		for (Wheel w : sim.wheels) {
			w.fitted = (parts & (1 << w.index)) != 0;
			if (!w.fitted)
				missing += WHEEL_MASS;
		}
		sim.engine = (parts & ENGINE) != 0;
		sim.fitEngine(engineSpec());
		if (!sim.engine)
			missing += ENGINE_MASS;
		if ((parts & BODY) == 0)
			missing += BODY_MASS;
		sim.extraMass = getPassengers().size() * RIDER - missing;
	}

	// ---------------------------------------------------------------- riding

	/** Whoever sits at the wheel, if a player does. */
	@Nullable
	public Player driver() {
		Entity e = rider(0);
		return e instanceof Player p ? p : null;
	}

	@Nullable
	public Entity rider(int seat) {
		int id = entityData.get(DATA_RIDER[seat]);
		if (id < 0)
			return null;
		for (Entity e : getPassengers())
			if (e.getId() == id)
				return e;
		return null;
	}

	/** The seat {@code passenger} sits in: its own if known, else where it would be put. */
	public int seatOf(Entity passenger) {
		int seat = seated(passenger);
		if (seat >= 0)
			return seat;
		// not told yet: as the server will have seated it
		int index = getPassengers().indexOf(passenger);
		for (int i = 0, n = 0; i < SEATS; i++)
			if (hasSeat(i) && entityData.get(DATA_RIDER[i]) < 0 && n++ == index)
				return i;
		return Math.max(0, index) % SEATS;
	}

	/** The seat the server put {@code passenger} in, or -1 if none. */
	private int seated(Entity passenger) {
		for (int i = 0; i < SEATS; i++)
			if (entityData.get(DATA_RIDER[i]) == passenger.getId())
				return i;
		return -1;
	}

	@Override
	protected boolean canAddPassenger(Entity passenger) {
		int free = 0;
		for (int i = 0; i < SEATS; i++)
			if (hasSeat(i) && rider(i) == null)
				free++;
		return free > 0 || level().isClientSide;
	}

	@Override
	protected void addPassenger(Entity passenger) {
		super.addPassenger(passenger);
		faceForward(passenger);
		if (level().isClientSide)
			return;
		int seat = wantedSeat >= 0 && hasSeat(wantedSeat) && rider(wantedSeat) == null ? wantedSeat : -1;
		wantedSeat = -1;
		// a player put in with no seat asked for takes the wheel if it's free; a mob takes a passenger's seat first
		int first = passenger instanceof Player ? 0 : 1;
		for (int i = first; seat < 0 && i < first + SEATS; i++) {
			int s = i % SEATS;
			if (hasSeat(s) && rider(s) == null && entityData.get(DATA_RIDER[s]) < 0)
				seat = s;
		}
		if (seat >= 0)
			entityData.set(DATA_RIDER[seat], passenger.getId());
		if (seat == 0 && passenger instanceof Player player)
			tellDriver(player);
		fit();
		wake();
	}

	/** Whoever gets in faces the way the car does, here and in the rider's own game (which keeps its own facing). */
	private void faceForward(Entity passenger) {
		passenger.setYRot(getYRot());
		passenger.yRotO = getYRot();
		passenger.setYHeadRot(getYRot());
		passenger.setYBodyRot(getYRot());
	}

	/** The engine it takes: a Gasoline Engine's V6. */
	public EngineSpec engineSpec() {
		return EngineSpec.GASOLINE;
	}

	/** What its engine runs on: gasoline, or naphtha at three quarters. */
	public EngineFuel engineFuel() {
		return EngineFuel.GASOLINE;
	}

	/** Why it won't go, if it won't. */
	private void tellDriver(Player player) {
		String why = !has(ENGINE) ? "no_engine" : (parts() & ALL_WHEELS) != ALL_WHEELS ? "no_wheels"
			: tank.fuel <= 0 ? "no_fuel" : null;
		if (why != null)
			player.displayClientMessage(Component.translatable("esoterra_core.offroader." + why), true);
	}

	@Override
	protected void removePassenger(Entity passenger) {
		super.removePassenger(passenger);
		if (level().isClientSide)
			return;
		for (int i = 0; i < SEATS; i++)
			if (entityData.get(DATA_RIDER[i]) == passenger.getId())
				entityData.set(DATA_RIDER[i], -1);
		fit();
		wake();
	}

	/** Where a seat's rider sits, in the world, as the car is turned now. */
	public Vec3 seatPosition(int seat) {
		Vector3d p = new Vector3d();
		Quaterniond q = new Quaterniond(rotation.x, rotation.y, rotation.z, rotation.w);
		q.transform(p.set(SEAT[seat][0], SEAT[seat][1], SEAT[seat][2]));
		return new Vec3(getX() + p.x, getY() + p.y, getZ() + p.z);
	}

	@Override
	protected void positionRider(Entity passenger, MoveFunction move) {
		if (!hasPassenger(passenger))
			return;
		Vec3 seat = seatPosition(seatOf(passenger));
		// a sitting rider's hips are three quarters of a block over its feet
		move.accept(passenger, seat.x, seat.y - 0.4 + passenger.getMyRidingOffset(), seat.z);
		float turned = Mth.wrapDegrees(getYRot() - yawO);
		passenger.setYRot(passenger.getYRot() + turned);
		passenger.setYHeadRot(passenger.getYHeadRot() + turned);
		clampRotation(passenger);
	}

	@Override
	public void onPassengerTurned(Entity passenger) {
		clampRotation(passenger);
	}

	/** A rider can look round, but not right behind. */
	private void clampRotation(Entity passenger) {
		passenger.setYBodyRot(getYRot());
		float off = Mth.wrapDegrees(passenger.getYRot() - getYRot());
		float clamped = Mth.clamp(off, -120, 120);
		passenger.yRotO += clamped - off;
		passenger.setYRot(passenger.getYRot() + clamped - off);
		passenger.setYHeadRot(passenger.getYRot());
	}

	@Override
	public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
		int seat = seatOf(passenger);
		double side = SEAT[seat][0] > 0 ? 1 : -1;
		Quaterniond q = new Quaterniond(rotation.x, rotation.y, rotation.z, rotation.w);
		// out its own side, else the other, else off the front or back, else on top
		double out = SPEC.halfWidth + 0.5;
		double[][] tries = { { side * out, SEAT[seat][2] }, { -side * out, SEAT[seat][2] }, { 0, SPEC.boxFront + 0.6 },
			{ 0, SPEC.boxBack - 0.6 } };
		Vector3d p = new Vector3d();
		for (double[] at : tries) {
			q.transform(p.set(at[0], 0, at[1]));
			double x = getX() + p.x, z = getZ() + p.z;
			BlockPos base = BlockPos.containing(x, getY() + 0.5, z);
			for (int dy = 0; dy >= -2; dy--) {
				BlockPos pos = base.offset(0, dy, 0);
				double floor = level().getBlockFloorHeight(pos);
				if (!DismountHelper.isBlockFloorValid(floor))
					continue;
				Vec3 spot = new Vec3(x, pos.getY() + floor, z);
				for (Pose pose : passenger.getDismountPoses())
					if (DismountHelper.canDismountTo(level(), passenger, passenger.getLocalBoundsForPose(pose).move(spot))) {
						passenger.setPose(pose);
						return spot;
					}
			}
		}
		return new Vec3(getX(), getBoundingBox().maxY, getZ());
	}

	@Override
	public boolean shouldRiderSit() {
		return true;
	}

	@Override
	@Nullable
	public LivingEntity getControllingPassenger() {
		// it is driven by its own packet, not as a vanilla vehicle is
		return null;
	}

	@Override
	public boolean isControlledByLocalInstance() {
		return level().isClientSide && driving;
	}

	// ---------------------------------------------------------------- ticking

	@Override
	public void tick() {
		yawO = getYRot();
		super.tick();
		if (level().isClientSide)
			tickClient();
		else
			tickServer();
	}

	private void tickServer() {
		resync();
		// a rider forced in with no seat to sit in gets out again
		for (Entity rider : getPassengers())
			if (seated(rider) < 0)
				rider.stopRiding();
		fit();
		Player driver = driver();
		driveBudget = Math.min(DRIVE_BUDGET, driveBudget + DRIVE_REACH);
		sim.driver = driver != null || testDriving;
		sim.parked = !sim.driver;
		sim.fuel = tank.fuel;
		sim.fuelPower = tank.power;
		boolean remote = driver != null && tickCount - lastDrive <= 10;
		double jolt, impact;
		if (remote) {
			jolt = driveJolt;
			impact = driveImpact;
			driveJolt = driveImpact = 0;
		} else {
			sim.inputForward = testDriving ? testForward : 0;
			sim.inputSteer = testDriving ? testSteer : 0;
			sim.inputHandbrake = testDriving && testHandbrake;
			step();
			sim.burnFuel();
			tank.fuel = sim.fuel;
			jolt = sim.jolt;
			impact = sim.impact;
		}
		watchGround();
		pose();
		hurtRiders(jolt, impact);
		runOver(true);
		// tell everyone how it stands
		entityData.set(DATA_ROTATION, new Quaternionf(rotation));
		int springs = 0;
		for (Wheel w : sim.wheels)
			springs |= Mth.clamp((int) Math.round(w.extension / SPEC.travel * 255), 0, 255) << (w.index * 8);
		entityData.set(DATA_SPRINGS, springs);
		entityData.set(DATA_STEER, (float) ((sim.wheels[0].steer + sim.wheels[1].steer) / 2));
		entityData.set(DATA_RPM, sim.drive.running ? (float) sim.drive.rpm : 0f);
		entityData.set(DATA_PEDAL, sim.brake > 0 || sim.inputHandbrake ? -1f : (float) sim.throttle);
		entityData.set(DATA_GEAR, sim.drive.gear);
		entityData.set(DATA_FUEL, (float) tank.fuel);
		entityData.set(DATA_FUEL_POWER, (float) tank.power);
		if (tickCount % 40 == 0)
			struck.values().removeIf(t -> tickCount - t > 40);
		// as a chest does, count again now and then who really has it open, should one have gone without closing it
		if (chestOpeners > 0 && tickCount % 5 == 0) {
			int open = 0;
			for (Player player : level().players())
				if (player.containerMenu instanceof ChestMenu menu && menu.getContainer() == chest
					&& !player.isSpectator())
					open++;
			openers(open);
		}
	}

	/** Steps the physics a tick, with any other cars near it as things to bump into. */
	private void step() {
		world.clear();
		for (OffRoader other : level().getEntitiesOfClass(OffRoader.class, getBoundingBox().inflate(3), e -> e != this))
			for (Box b : other.bodyBoxes())
				world.addObstacle(b);
		sim.tick(world);
	}

	/** Takes the sim's pose as its own. */
	private void pose() {
		Vector3d p = sim.body.pos;
		Quaterniond q = sim.body.rot;
		rotation.set((float) q.x, (float) q.y, (float) q.z, (float) q.w);
		Vector3d f = sim.forward(new Vector3d());
		setYRot((float) Math.toDegrees(-Math.atan2(f.x, f.z)));
		setPos(p.x, p.y, p.z);
	}

	/**
	 * Asleep, it looks round now and then: when a block it stands on or in changes (dug out from under it, water let
	 * in), it wakes to it.
	 */
	private void watchGround() {
		if (!sim.asleep) {
			groundKnown = false;
			return;
		}
		if (groundKnown && (tickCount + getId()) % 10 != 0)
			return;
		AABB box = getBoundingBox();
		long hash = 1;
		for (BlockPos pos : BlockPos.betweenClosed(Mth.floor(box.minX), Mth.floor(box.minY) - 1, Mth.floor(box.minZ),
			Mth.floor(box.maxX), Mth.floor(box.maxY), Mth.floor(box.maxZ)))
			hash = hash * 31 + Block.getId(level().getBlockState(pos));
		if (groundKnown && hash != groundHash)
			sim.wake();
		groundHash = hash;
		groundKnown = true;
	}

	/**
	 * The driver's game says where the car went this tick. The server takes its word within reason: no further than it
	 * could have got since ({@link #DRIVE_REACH}), no faster than it goes, burning at least what its engine idles on,
	 * and jolted no harder than its speed changed. Asked to go further, it puts the car back in the driver's game.
	 */
	public void acceptDrive(CarNetwork.DriveState s) {
		// sent before its game was put right, or moved by the server since: not taken
		if (!s.sane() || s.correction != entityData.get(DATA_CORRECTION) || resync())
			return;
		double moved = Math.sqrt(sim.body.pos.distanceSquared(s.x, s.y, s.z));
		if (moved > driveBudget) {
			if (driver() instanceof ServerPlayer player && tickCount - lastCorrection >= 5)
				correct(player);
			return;
		}
		driveBudget -= moved;
		lastDrive = tickCount;
		if (driver() instanceof ServerPlayer player) {
			double dx = s.x - sim.body.pos.x, dz = s.z - sim.body.pos.z;
			int cm = (int) Math.round(Math.sqrt(dx * dx + dz * dz) * 100);
			if (cm > 0)
				player.awardStat(ModCar.DRIVEN.get(), cm);
		}
		Vector3d before = new Vector3d(sim.body.vel);
		Vector3d vel = new Vector3d(s.vx, s.vy, s.vz);
		if (vel.length() > MAX_SPEED)
			vel.normalize(MAX_SPEED);
		Vector3d spin = new Vector3d(s.sx, s.sy, s.sz);
		if (spin.length() > MAX_SPIN)
			spin.normalize(MAX_SPIN);
		sim.body.pos.set(s.x, s.y, s.z);
		sim.body.rot.set(s.qx, s.qy, s.qz, s.qw).normalize();
		sim.body.vel.set(vel);
		sim.body.spin.set(spin);
		sim.body.updateFrame();
		sim.steer = Mth.clamp(s.steer, -1, 1);
		sim.traction = Mth.clamp(s.traction, 0, 1);
		sim.throttle = Mth.clamp(s.throttle, 0, 1);
		sim.brake = Mth.clamp(s.brake, 0, 1);
		sim.inputHandbrake = s.handbrake;
		sim.drive.gear = Mth.clamp(s.gear, -1, 5);
		sim.drive.running = sim.engine && tank.fuel > 0 && s.rpm > 0;
		sim.drive.rpm = sim.drive.running ? Math.min(s.rpm, sim.engineSpec().redlineRpm + 500) : 0;
		double wheelSpin = MAX_SPEED * 1.5 / SPEC.wheelRadius;
		for (int i = 0; i < 4; i++) {
			Wheel w = sim.wheels[i];
			w.extension = Mth.clamp(s.extension[i], 0, SPEC.travel);
			w.compression = SPEC.travel - w.extension;
			w.spin = Mth.clamp(s.spin[i], -wheelSpin, wheelSpin);
			// what the server last knew of the ground under it and its tread is stale now
			w.held = Double.NaN;
			w.treadX = w.treadY = 0;
		}
		sim.wake();
		double burnt = Mth.clamp(s.burnt, 0, 1);
		if (sim.drive.running)
			burnt = Math.max(burnt, sim.engineSpec().idleBurn * CarSim.TICK);
		tank.fuel = Math.max(0, tank.fuel - burnt);
		double change = vel.sub(before, new Vector3d()).add(0, world.gravity() * CarSim.TICK, 0).length();
		driveJolt = Math.max(driveJolt, Mth.clamp(s.jolt, 0, change + 1));
		driveImpact = Math.max(driveImpact, Mth.clamp(s.impact, 0, before.length() + 1));
		pose();
	}

	/**
	 * If it was moved from outside since the physics last moved it (summoned, teleported), the physics starts again from
	 * there, and its driver's game is told.
	 */
	private boolean resync() {
		if (sim.body.pos.distanceSquared(getX(), getY(), getZ()) <= 1e-6)
			return false;
		sim.body.pos.set(getX(), getY(), getZ());
		sim.body.vel.zero();
		sim.body.spin.zero();
		sim.body.updateFrame();
		for (Wheel w : sim.wheels)
			w.held = Double.NaN;
		sim.wake();
		if (driver() instanceof ServerPlayer player)
			correct(player);
		return true;
	}

	/** Puts the car back where the server has it, in its driver's game. */
	private void correct(ServerPlayer driver) {
		lastCorrection = tickCount;
		entityData.set(DATA_CORRECTION, entityData.get(DATA_CORRECTION) + 1);
		CarNetwork.Correction c = new CarNetwork.Correction();
		c.id = getId();
		c.x = sim.body.pos.x;
		c.y = sim.body.pos.y;
		c.z = sim.body.pos.z;
		c.qx = (float) sim.body.rot.x;
		c.qy = (float) sim.body.rot.y;
		c.qz = (float) sim.body.rot.z;
		c.qw = (float) sim.body.rot.w;
		c.vx = (float) sim.body.vel.x;
		c.vy = (float) sim.body.vel.y;
		c.vz = (float) sim.body.vel.z;
		CarNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> driver), c);
	}

	/** The server put it back, in this game, which drives it: it goes on from there. */
	public void corrected(CarNetwork.Correction c) {
		if (!driving)
			return;
		sim.body.pos.set(c.x, c.y, c.z);
		sim.body.rot.set(c.qx, c.qy, c.qz, c.qw).normalize();
		sim.body.vel.set(c.vx, c.vy, c.vz);
		sim.body.spin.zero();
		sim.body.updateFrame();
		for (Wheel w : sim.wheels) {
			w.held = Double.NaN;
			w.treadX = w.treadY = 0;
		}
		sim.wake();
		pose();
		setOldPosAndRot();
		rotationO.set(rotation);
	}

	private void hurtRiders(double jolt, double impact) {
		if (impact > 4)
			level().playSound(null, getX(), getY(), getZ(), SoundEvents.ZOMBIE_ATTACK_IRON_DOOR, SoundSource.NEUTRAL,
				(float) Math.min(1.5, impact / 10), 0.6f + random.nextFloat() * 0.2f);
		if (jolt <= HURT_JOLT)
			return;
		float hurt = (float) ((jolt - HURT_JOLT) * HURT_PER);
		for (Entity rider : getPassengers())
			rider.hurt(ModCar.crash(level()), hurt);
	}

	/**
	 * What it runs into gets hurt and thrown, by how fast the car comes at it, and slows the car by what it weighs. The
	 * server hurts; whichever game works out the car's physics feels the bump.
	 */
	private void runOver(boolean server) {
		Vector3d v = sim.body.vel;
		double speed = v.length();
		if (speed < RUN_OVER)
			return;
		AABB reach = getBoundingBox().inflate(0.3);
		Vector3d local = new Vector3d();
		for (LivingEntity mob : level().getEntitiesOfClass(LivingEntity.class, reach,
			e -> e.isAlive() && !e.isSpectator() && e.getRootVehicle() != this && !isPassengerOfSameVehicle(e))) {
			// inside the body's box, as the car is turned?
			Vec3 c = mob.position().add(0, mob.getBbHeight() / 2, 0);
			sim.body.pointToBody(local.set(c.x, c.y, c.z), local);
			double r = mob.getBbWidth() / 2 + 0.15;
			if (Math.abs(local.x) > SPEC.halfWidth + r || local.z > SPEC.boxFront + r || local.z < SPEC.boxBack - r
				|| local.y > SPEC.boxTop + mob.getBbHeight() / 2 || local.y < -SPEC.restHeight() - mob.getBbHeight() / 2)
				continue;
			Vec3 mv = mob.getDeltaMovement().scale(20);
			double cx = v.x - mv.x, cy = v.y - mv.y, cz = v.z - mv.z;
			double closing = Math.sqrt(cx * cx + cy * cy + cz * cz);
			// only what it drives at, not what it brushes past behind it
			Vec3 to = c.subtract(getX(), getY(), getZ());
			if (closing < RUN_OVER || to.x * v.x + to.z * v.z <= 0)
				continue;
			Integer last = struck.get(mob.getUUID());
			if (last != null && tickCount - last < 10)
				continue;
			struck.put(mob.getUUID(), tickCount);
			if (server) {
				Player driver = driver();
				mob.hurt(ModCar.runOver(level(), this, driver), (float) ((closing - RUN_OVER) * RUN_OVER_PER));
				mob.push(cx / 20 * 0.9, 0.25 + closing / 60, cz / 20 * 0.9);
				mob.hurtMarked = true;
				level().playSound(null, mob.getX(), mob.getY(), mob.getZ(), SoundEvents.PLAYER_ATTACK_KNOCKBACK,
					SoundSource.NEUTRAL, 1, 0.7f);
			}
			// the car feels it as a bump
			double weight = 80 * mob.getBbWidth() * mob.getBbWidth() * mob.getBbHeight() / (0.6 * 0.6 * 1.8);
			double share = Math.min(0.5, weight / (sim.body.mass() + weight));
			sim.body.vel.mul(1 - share * 0.5);
		}
	}

	// ---------------------------------------------------------------- client

	private void tickClient() {
		rotationO.set(rotation);
		steerO = steer;
		crankO = crank;
		lidO = lid;
		lid = Mth.clamp(lid + (entityData.get(DATA_CHEST_OPEN) ? 0.1f : -0.1f), 0, 1);
		System.arraycopy(hang, 0, hangO, 0, 4);
		System.arraycopy(roll, 0, rollO, 0, 4);
		fit();
		boolean local = CarClient.drivenHere(this);
		if (local) {
			if (!driving)
				takeOver();
			driving = true;
			CarClient.readControls(this);
			sim.driver = true;
			sim.parked = false;
			sim.fuel = entityData.get(DATA_FUEL);
			sim.fuelPower = entityData.get(DATA_FUEL_POWER);
			step();
			sim.burnFuel();
			runOver(false);
			pose();
			CarNetwork.CHANNEL.sendToServer(state());
			for (Wheel w : sim.wheels) {
				hang[w.index] = (float) w.extension;
				roll[w.index] = (float) (rollO[w.index] + w.spin * CarSim.TICK);
			}
			steer = (float) ((sim.wheels[0].steer + sim.wheels[1].steer) / 2);
		} else {
			driving = false;
			if (lerpSteps > 0) {
				double x = getX() + (lerpX - getX()) / lerpSteps;
				double y = getY() + (lerpY - getY()) / lerpSteps;
				double z = getZ() + (lerpZ - getZ()) / lerpSteps;
				lerpSteps--;
				setPos(x, y, z);
			}
			if (rotationSteps > 0) {
				rotation.slerp(rotationTarget, 1f / rotationSteps);
				rotationSteps--;
			}
			// its heading, as the server has it, so a rider turns with it
			Vector3d fw = new Quaterniond(rotation.x, rotation.y, rotation.z, rotation.w).transform(new Vector3d(0, 0, 1));
			setYRot((float) Math.toDegrees(-Math.atan2(fw.x, fw.z)));
			int springs = entityData.get(DATA_SPRINGS);
			for (int i = 0; i < 4; i++)
				hang[i] = (float) (((springs >> (i * 8)) & 255) / 255.0 * SPEC.travel);
			steer = entityData.get(DATA_STEER);
			// wheels turn as the car rolls
			Vec3 moved = position().subtract(xo, yo, zo);
			double ahead = moved.x * fw.x + moved.y * fw.y + moved.z * fw.z;
			for (int i = 0; i < 4; i++)
				roll[i] = (float) (rollO[i] + ahead / SPEC.wheelRadius);
			// keep the sim where it is, ready for a driver
			sim.body.pos.set(getX(), getY(), getZ());
			sim.body.rot.set(rotation.x, rotation.y, rotation.z, rotation.w);
			sim.body.updateFrame();
		}
		for (int i = 0; i < 4; i++) {
			float a = roll[i] % (float) (2 * Math.PI);
			rollO[i] += a - roll[i];
			roll[i] = a;
		}
		double rpm = engineRpm();
		if (rpm > 0)
			crank += (float) ((0.8 + rpm / 2000) * 2 * Math.PI / 20);
		float c = crank % (float) (2 * Math.PI);
		crankO += c - crank;
		crank = c;
		CarClient.effects(this);
	}

	/** The local game starts driving: from where the car stands and how it was moving. */
	private void takeOver() {
		sim.body.pos.set(getX(), getY(), getZ());
		sim.body.rot.set(rotation.x, rotation.y, rotation.z, rotation.w).normalize();
		sim.body.vel.set((getX() - xo) * 20, (getY() - yo) * 20, (getZ() - zo) * 20);
		sim.body.spin.zero();
		sim.body.updateFrame();
		for (Wheel w : sim.wheels) {
			w.extension = hang[w.index];
			w.compression = SPEC.travel - w.extension;
			w.held = Double.NaN;
		}
		sim.drive.gear = 1;
		sim.wake();
	}

	private CarNetwork.DriveState state() {
		CarNetwork.DriveState s = new CarNetwork.DriveState();
		s.id = getId();
		s.correction = entityData.get(DATA_CORRECTION);
		s.x = sim.body.pos.x;
		s.y = sim.body.pos.y;
		s.z = sim.body.pos.z;
		Quaterniond q = sim.body.rot;
		s.qx = (float) q.x;
		s.qy = (float) q.y;
		s.qz = (float) q.z;
		s.qw = (float) q.w;
		s.vx = (float) sim.body.vel.x;
		s.vy = (float) sim.body.vel.y;
		s.vz = (float) sim.body.vel.z;
		s.sx = (float) sim.body.spin.x;
		s.sy = (float) sim.body.spin.y;
		s.sz = (float) sim.body.spin.z;
		s.steer = (float) sim.steer;
		s.rpm = sim.drive.running ? (float) sim.drive.rpm : 0;
		s.burnt = (float) sim.burnt;
		s.jolt = (float) sim.jolt;
		s.impact = (float) sim.impact;
		s.traction = (float) sim.traction;
		s.throttle = (float) sim.throttle;
		s.brake = (float) sim.brake;
		s.gear = (byte) sim.drive.gear;
		s.handbrake = sim.inputHandbrake;
		for (Wheel w : sim.wheels) {
			s.extension[w.index] = (float) w.extension;
			s.spin[w.index] = (float) w.spin;
		}
		return s;
	}

	@Override
	public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps, boolean teleport) {
		lerpX = x;
		lerpY = y;
		lerpZ = z;
		lerpSteps = teleport ? 1 : 2;
	}

	@Override
	public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
		super.onSyncedDataUpdated(key);
		if (key == DATA_ROTATION && level().isClientSide && !driving) {
			rotationTarget.set(entityData.get(DATA_ROTATION));
			if (tickCount < 2) {
				rotation.set(rotationTarget);
				rotationO.set(rotation);
			}
			rotationSteps = 2;
		}
		if (key == DATA_PARTS)
			fit();
	}

	@Override
	public void recreateFromPacket(ClientboundAddEntityPacket packet) {
		super.recreateFromPacket(packet);
		lerpX = getX();
		lerpY = getY();
		lerpZ = getZ();
	}

	// ---------------------------------------------------------------- shape

	@Override
	protected AABB makeBoundingBox() {
		if (rotation == null)
			return super.makeBoundingBox();
		Quaterniond q = new Quaterniond(rotation.x, rotation.y, rotation.z, rotation.w);
		double minX = Double.MAX_VALUE, minY = Double.MAX_VALUE, minZ = Double.MAX_VALUE, maxX = -Double.MAX_VALUE,
			maxY = -Double.MAX_VALUE, maxZ = -Double.MAX_VALUE;
		Vector3d p = new Vector3d();
		for (int i = 0; i < 8; i++) {
			q.transform(p.set((i & 1) == 0 ? -SPEC.halfWidth : SPEC.halfWidth,
				(i & 2) == 0 ? -SPEC.restHeight() - 0.05 : SPEC.boxTop, (i & 4) == 0 ? SPEC.boxBack : SPEC.boxFront));
			minX = Math.min(minX, p.x);
			minY = Math.min(minY, p.y);
			minZ = Math.min(minZ, p.z);
			maxX = Math.max(maxX, p.x);
			maxY = Math.max(maxY, p.y);
			maxZ = Math.max(maxZ, p.z);
		}
		Vec3 at = position();
		return new AABB(at.x + minX, at.y + minY, at.z + minZ, at.x + maxX, at.y + maxY, at.z + maxZ);
	}

	/** Its body as a few boxes lined up along it, as near its turned shape as square boxes come. */
	public List<Box> bodyBoxes() {
		List<Box> out = new ArrayList<>();
		Quaterniond q = new Quaterniond(rotation.x, rotation.y, rotation.z, rotation.w);
		Vector3d p = new Vector3d();
		int n = 6;
		double len = (SPEC.boxFront - SPEC.boxBack) / n;
		for (int s = 0; s < n; s++) {
			double z0 = SPEC.boxBack + s * len, z1 = z0 + len;
			double minX = Double.MAX_VALUE, minY = Double.MAX_VALUE, minZ = Double.MAX_VALUE, maxX = -Double.MAX_VALUE,
				maxY = -Double.MAX_VALUE, maxZ = -Double.MAX_VALUE;
			for (int i = 0; i < 8; i++) {
				q.transform(p.set((i & 1) == 0 ? -SPEC.halfWidth * 0.9 : SPEC.halfWidth * 0.9,
					(i & 2) == 0 ? SPEC.boxBottom : 0.70, (i & 4) == 0 ? z0 : z1));
				minX = Math.min(minX, p.x);
				minY = Math.min(minY, p.y);
				minZ = Math.min(minZ, p.z);
				maxX = Math.max(maxX, p.x);
				maxY = Math.max(maxY, p.y);
				maxZ = Math.max(maxZ, p.z);
			}
			out.add(new Box(getX() + minX, getY() + minY, getZ() + minZ, getX() + maxX, getY() + maxY, getZ() + maxZ));
		}
		return out;
	}

	@Override
	public AABB getBoundingBoxForCulling() {
		return getBoundingBox().inflate(0.5);
	}

	@Override
	public boolean isPickable() {
		return isAlive();
	}

	@Override
	public boolean isPushable() {
		return false;
	}

	@Override
	public boolean canBeCollidedWith() {
		return false;
	}

	@Override
	public boolean isPushedByFluid() {
		return false;
	}

	@Override
	public boolean canChangeDimensions() {
		return false;
	}

	@Override
	public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
		return false;
	}

	@Override
	public boolean ignoreExplosion() {
		return true;
	}

	@Override
	public ItemStack getPickResult() {
		return ModCar.CHASSIS.asStack();
	}

	/** It never breaks; only a creative player's blow takes it away. */
	@Override
	public boolean hurt(DamageSource source, float amount) {
		if (isInvulnerableTo(source) || level().isClientSide || isRemoved())
			return false;
		if (source.getEntity() instanceof Player player && player.getAbilities().instabuild && !isVehicle()) {
			discard();
			return true;
		}
		return false;
	}

	@Override
	public Packet<ClientGamePacketListener> getAddEntityPacket() {
		return new ClientboundAddEntityPacket(this);
	}

	public void wake() {
		sim.wake();
	}

	// ---------------------------------------------------------------- building, painting, fuel

	@Override
	public InteractionResult interact(Player player, InteractionHand hand) {
		return use(player, hand, null);
	}

	@Override
	public InteractionResult interactAt(Player player, Vec3 hit, InteractionHand hand) {
		return use(player, hand, hit);
	}

	/** Where on the car a click landed, body frame; at its middle if not known. */
	private Vector3d hitPoint(@Nullable Vec3 hit) {
		Vector3d p = new Vector3d();
		if (hit == null)
			return p;
		Quaterniond q = new Quaterniond(rotation.x, rotation.y, rotation.z, rotation.w).conjugate();
		return q.transform(p.set(hit.x, hit.y, hit.z));
	}

	private InteractionResult use(Player player, InteractionHand hand, @Nullable Vec3 hit) {
		ItemStack held = player.getItemInHand(hand);
		Vector3d at = hitPoint(hit);
		boolean client = level().isClientSide;
		if (AllTags.AllItemTags.WRENCH.matches(held))
			return client ? InteractionResult.SUCCESS : wrench(player, at);
		if (held.is(ModCar.WHEEL.get()))
			return fitWheel(player, held, at);
		if (held.is(ModOil.GASOLINE_ENGINE.asItem()))
			return fitEngine(player, held);
		if (held.is(ModOil.DIESEL_ENGINE.asItem())) {
			// a gasoline engine or nothing (0.66.0)
			if (!client)
				player.displayClientMessage(Component.translatable("esoterra_core.offroader.not_diesel"), true);
			return InteractionResult.sidedSuccess(client);
		}
		if (held.is(ModCar.BODY.get()))
			return fitBody(player, held);
		for (DyeColor colour : DyeColor.values())
			if (AllBlocks.SEATS.get(colour).isIn(held))
				return fitSeat(player, held, colour, at);
		if (held.getItem() instanceof BannerItem && has(BODY))
			return layBanner(player, held);
		if (held.getItem() instanceof DyeItem dye && has(BODY))
			return paint(player, held, dye.getDyeColor());
		if (held.is(ModTags.Items.WOODEN_CHESTS) && fitChest(player, held))
			return InteractionResult.sidedSuccess(client);
		if (FluidUtil.getFluidHandler(held).isPresent()) {
			InteractionResult fuelled = refuel(player, hand);
			if (fuelled != InteractionResult.PASS)
				return fuelled;
		}
		// its chest, clicked on, or the car anywhere sneaking
		if (player.isSecondaryUseActive() || hit != null && aimsAtChest(player, hit)) {
			if (!has(BODY) || !hasChest())
				return InteractionResult.PASS;
			if (!client)
				openCustomInventoryScreen(player);
			return InteractionResult.sidedSuccess(client);
		}
		if (player.isPassenger() && player.getVehicle() == this)
			return InteractionResult.PASS;
		int seat = nearestSeat(at, true);
		if (seat < 0) {
			if (!client)
				player.displayClientMessage(Component.translatable(
					has(BODY) ? "esoterra_core.offroader.no_seat" : "esoterra_core.offroader.no_body"), true);
			return InteractionResult.sidedSuccess(client);
		}
		if (!client) {
			wantedSeat = seat;
			if (!player.startRiding(this))
				wantedSeat = -1;
		}
		return InteractionResult.sidedSuccess(client);
	}

	/** The fitted seat nearest a point, body frame; free ones only if asked. */
	private int nearestSeat(Vector3d at, boolean free) {
		int best = -1;
		double bestD = Double.MAX_VALUE;
		for (int i = 0; i < SEATS; i++) {
			if (!hasSeat(i) || free && rider(i) != null)
				continue;
			double dx = at.x - SEAT[i][0], dz = at.z - SEAT[i][2];
			double d = dx * dx + dz * dz;
			if (d < bestD) {
				bestD = d;
				best = i;
			}
		}
		return best;
	}

	/**
	 * Whether a click that met the car's box at {@code hit} (from its position) was aimed at its chest: the line from
	 * {@code player}'s eyes through it passes through the chest, a little larger than drawn, before any seat.
	 */
	private boolean aimsAtChest(Player player, Vec3 hit) {
		if (!has(BODY) || !hasChest())
			return false;
		Quaterniond back = new Quaterniond(rotation.x, rotation.y, rotation.z, rotation.w).conjugate();
		Vec3 eye = player.getEyePosition().subtract(position());
		Vector3d from = back.transform(new Vector3d(eye.x, eye.y, eye.z));
		Vector3d along = back.transform(new Vector3d(hit.x, hit.y, hit.z)).sub(from);
		double m = 0.05, across = chestHalfWidth(chestCount()) + m, along2 = CHEST_HALF_DEPTH + m;
		double toChest = enters(from, along, CHEST_X - across, CHEST_Y - m, CHEST_Z - along2, CHEST_X + across,
			CHEST_Y + CHEST_HEIGHT + m, CHEST_Z + along2);
		if (toChest == Double.MAX_VALUE)
			return false;
		for (int i = 0; i < SEATS; i++)
			if (hasSeat(i) && enters(from, along, SEAT[i][0] - 0.25, SEAT[i][1] - 0.15, SEAT[i][2] - 0.40,
				SEAT[i][0] + 0.25, SEAT[i][1] + 0.65, SEAT[i][2] + 0.32) < toChest)
				return false;
		return true;
	}

	/**
	 * How far along {@code along} from {@code from} the line first comes into a box, in lengths of {@code along} and
	 * not behind {@code from}; {@link Double#MAX_VALUE} if it misses it.
	 */
	static double enters(Vector3d from, Vector3d along, double x0, double y0, double z0, double x1, double y1,
		double z1) {
		double near = 0, far = Double.MAX_VALUE;
		double[] o = { from.x, from.y, from.z }, d = { along.x, along.y, along.z }, lo = { x0, y0, z0 },
			hi = { x1, y1, z1 };
		for (int a = 0; a < 3; a++) {
			if (Math.abs(d[a]) < 1e-9) {
				if (o[a] < lo[a] || o[a] > hi[a])
					return Double.MAX_VALUE;
				continue;
			}
			double t0 = (lo[a] - o[a]) / d[a], t1 = (hi[a] - o[a]) / d[a];
			near = Math.max(near, Math.min(t0, t1));
			far = Math.min(far, Math.max(t0, t1));
			if (near > far)
				return Double.MAX_VALUE;
		}
		return near;
	}

	/** A wheel's middle, body frame, as it hangs at rest. */
	private static Vector3d wheelPoint(int wheel, Vector3d dest) {
		boolean front = wheel < 2, left = wheel % 2 == 0;
		return dest.set(left ? SPEC.halfTrack : -SPEC.halfTrack, SPEC.hardpointY - (SPEC.travel - SPEC.restCompression),
			front ? SPEC.frontAxle : SPEC.rearAxle);
	}

	private InteractionResult fitWheel(Player player, ItemStack held, Vector3d at) {
		int best = -1;
		double bestD = Double.MAX_VALUE;
		Vector3d p = new Vector3d();
		for (int i = 0; i < 4; i++) {
			if (hasWheel(i))
				continue;
			double d = wheelPoint(i, p).distanceSquared(at);
			if (d < bestD) {
				bestD = d;
				best = i;
			}
		}
		if (best < 0)
			return InteractionResult.PASS;
		if (!level().isClientSide) {
			setParts(parts() | (1 << best));
			used(player, held);
			level().playSound(null, getX(), getY(), getZ(), SoundEvents.NETHERITE_BLOCK_PLACE, SoundSource.NEUTRAL, 1,
				0.7f);
			wake();
		}
		return InteractionResult.sidedSuccess(level().isClientSide);
	}

	/** Fits a Gasoline Engine, while there's no body in the way. */
	private InteractionResult fitEngine(Player player, ItemStack held) {
		if (has(ENGINE))
			return InteractionResult.PASS;
		if (has(BODY)) {
			if (!level().isClientSide)
				player.displayClientMessage(Component.translatable("esoterra_core.offroader.body_in_way"), true);
			return InteractionResult.sidedSuccess(level().isClientSide);
		}
		if (!level().isClientSide) {
			setParts(parts() | ENGINE);
			used(player, held);
			level().playSound(null, getX(), getY(), getZ(), SoundEvents.ANVIL_PLACE, SoundSource.NEUTRAL, 0.5f, 0.8f);
			wake();
		}
		return InteractionResult.sidedSuccess(level().isClientSide);
	}

	private InteractionResult fitBody(Player player, ItemStack held) {
		if (has(BODY))
			return InteractionResult.PASS;
		if (!level().isClientSide) {
			setParts(parts() | BODY);
			used(player, held);
			level().playSound(null, getX(), getY(), getZ(), SoundEvents.IRON_DOOR_CLOSE, SoundSource.NEUTRAL, 1, 0.6f);
			wake();
		}
		return InteractionResult.sidedSuccess(level().isClientSide);
	}

	private InteractionResult fitSeat(Player player, ItemStack held, DyeColor colour, Vector3d at) {
		if (!has(BODY)) {
			if (!level().isClientSide)
				player.displayClientMessage(Component.translatable("esoterra_core.offroader.no_body"), true);
			return InteractionResult.sidedSuccess(level().isClientSide);
		}
		int best = -1;
		double bestD = Double.MAX_VALUE;
		for (int i = 0; i < SEATS; i++) {
			if (hasSeat(i))
				continue;
			double dx = at.x - SEAT[i][0], dz = at.z - SEAT[i][2];
			if (dx * dx + dz * dz < bestD) {
				bestD = dx * dx + dz * dz;
				best = i;
			}
		}
		if (best < 0)
			return InteractionResult.PASS;
		if (!level().isClientSide) {
			setSeat(best, colour);
			used(player, held);
			level().playSound(null, getX(), getY(), getZ(), SoundEvents.WOOL_PLACE, SoundSource.NEUTRAL, 1, 1);
		}
		return InteractionResult.sidedSuccess(level().isClientSide);
	}

	/**
	 * A chest of any wood into its trunk (0.81.0), when there's a body: the first stands there alone, and a second of
	 * the same wood beside it makes them one double chest. Whether it went in.
	 */
	private boolean fitChest(Player player, ItemStack held) {
		ItemStack chests = chests();
		if (!has(BODY) || chests.getCount() >= CHESTS || !chests.isEmpty() && !chests.is(held.getItem()))
			return false;
		if (!level().isClientSide) {
			setChests(new ItemStack(held.getItem(), chests.getCount() + 1));
			used(player, held);
			Vector3d at = toWorld(CHEST_X, CHEST_Y, CHEST_Z, new Vector3d());
			level().playSound(null, at.x, at.y, at.z, SoundEvents.WOOD_PLACE, SoundSource.NEUTRAL, 1, 0.8f);
		}
		return true;
	}

	/**
	 * Takes the last chest fitted back out of its trunk, what was in it spilling out as a broken chest's things do, and
	 * shuts it on anyone looking in.
	 */
	private void takeChest(Player player) {
		ItemStack chests = chests();
		int left = chests.getCount() - 1;
		for (Player looking : level().players())
			if (looking.containerMenu instanceof ChestMenu menu && menu.getContainer() == chest)
				looking.closeContainer();
		for (int i = left * CHEST_SLOTS; i < (left + 1) * CHEST_SLOTS; i++)
			spawnAtLocation(chest.removeItemNoUpdate(i));
		setChests(left > 0 ? new ItemStack(chests.getItem(), left) : ItemStack.EMPTY);
		give(player, new ItemStack(chests.getItem()));
	}

	/** Dye paints the awning, taking down a banner laid over it. */
	private InteractionResult paint(Player player, ItemStack held, DyeColor colour) {
		if (paint() == colour && banner().isEmpty())
			return InteractionResult.PASS;
		if (!level().isClientSide) {
			takeBanner(player);
			entityData.set(DATA_PAINT, colour.getId());
			used(player, held);
			level().playSound(null, getX(), getY(), getZ(), SoundEvents.DYE_USE, SoundSource.NEUTRAL, 1, 1);
		}
		return InteractionResult.sidedSuccess(level().isClientSide);
	}

	/** A banner laid over the awning, giving back one already there. */
	private InteractionResult layBanner(Player player, ItemStack held) {
		if (ItemStack.isSameItemSameTags(held, banner()))
			return InteractionResult.PASS;
		if (!level().isClientSide) {
			takeBanner(player);
			setBanner(held);
			used(player, held);
			level().playSound(null, getX(), getY(), getZ(), SoundEvents.WOOL_PLACE, SoundSource.NEUTRAL, 1, 0.8f);
		}
		return InteractionResult.sidedSuccess(level().isClientSide);
	}

	/** Gives back the banner over the awning, if there is one. */
	private void takeBanner(Player player) {
		if (!banner().isEmpty()) {
			give(player, banner().copy());
			setBanner(ItemStack.EMPTY);
		}
	}

	private static void used(Player player, ItemStack held) {
		if (!player.getAbilities().instabuild)
			held.shrink(1);
	}

	/**
	 * A wrench takes off the part nearest where it touched, of those nothing covers (the body only once its seats and
	 * chests are out); sneaking, a bare chassis.
	 */
	private InteractionResult wrench(Player player, Vector3d at) {
		if (isVehicle())
			return InteractionResult.SUCCESS;
		int parts = parts();
		if (parts == 0 && seatsFitted() == 0) {
			if (player.isShiftKeyDown()) {
				give(player, ModCar.CHASSIS.asStack());
				level().playSound(null, getX(), getY(), getZ(), SoundEvents.ITEM_PICKUP, SoundSource.NEUTRAL, 1, 0.8f);
				discard();
			}
			return InteractionResult.SUCCESS;
		}
		// what could come off, and where
		Vector3d p = new Vector3d();
		double bestD = Double.MAX_VALUE;
		Runnable best = null;
		for (int i = 0; i < SEATS; i++) {
			if (!hasSeat(i))
				continue;
			double d = p.set(SEAT[i][0], SEAT[i][1], SEAT[i][2]).distanceSquared(at);
			if (d < bestD) {
				bestD = d;
				int seat = i;
				best = () -> {
					DyeColor colour = seat(seat);
					setSeat(seat, null);
					give(player, AllBlocks.SEATS.get(colour).asStack());
				};
			}
		}
		if (!banner().isEmpty()) {
			double d = p.set(0, 1.54, -0.73).distanceSquared(at);
			if (d < bestD) {
				bestD = d;
				best = () -> takeBanner(player);
			}
		}
		if (hasChest()) {
			double d = p.set(CHEST_X, CHEST_Y + CHEST_HEIGHT / 2, CHEST_Z).distanceSquared(at);
			if (d < bestD) {
				bestD = d;
				best = () -> takeChest(player);
			}
		}
		// the body, once its seats and chests are out
		if (seatsFitted() == 0 && !hasChest() && has(BODY)) {
			double d = p.set(0, 0.3, -0.6).distanceSquared(at) * 0.5;
			if (d < bestD) {
				bestD = d;
				best = () -> {
					setParts(parts() & ~BODY);
					give(player, ModCar.BODY.asStack());
					takeBanner(player);
				};
			}
		}
		if (!has(BODY) && has(ENGINE)) {
			double d = p.set(0, ENGINE_Y, ENGINE_Z).distanceSquared(at);
			if (d < bestD) {
				bestD = d;
				best = () -> {
					setParts(parts() & ~ENGINE);
					give(player, ModOil.GASOLINE_ENGINE.asStack());
				};
			}
		}
		for (int i = 0; i < 4; i++) {
			if (!hasWheel(i))
				continue;
			double d = wheelPoint(i, p).distanceSquared(at);
			if (d < bestD) {
				bestD = d;
				int wheel = i;
				best = () -> {
					setParts(parts() & ~(1 << wheel));
					give(player, ModCar.WHEEL.asStack());
				};
			}
		}
		if (best != null) {
			best.run();
			level().playSound(null, getX(), getY(), getZ(), SoundEvents.ITEM_FRAME_REMOVE_ITEM, SoundSource.NEUTRAL, 1,
				0.6f);
			wake();
		}
		return InteractionResult.SUCCESS;
	}

	private int seatsFitted() {
		int n = 0;
		for (int i = 0; i < SEATS; i++)
			if (hasSeat(i))
				n++;
		return n;
	}

	private void give(Player player, ItemStack stack) {
		if (!player.getAbilities().instabuild || !player.getInventory().contains(stack))
			if (!player.getInventory().add(stack))
				spawnAtLocation(stack);
	}

	private InteractionResult refuel(Player player, InteractionHand hand) {
		ItemStack held = player.getItemInHand(hand);
		FluidStack in = FluidUtil.getFluidContained(held).orElse(FluidStack.EMPTY);
		EngineFuel kind = EngineFuel.of(in);
		if (kind == null)
			return InteractionResult.PASS;
		if (level().isClientSide)
			return InteractionResult.SUCCESS;
		if (!tank.takes(kind)) {
			player.displayClientMessage(Component.translatable("esoterra_core.offroader.wrong_fuel"), true);
			return InteractionResult.SUCCESS;
		}
		if (tank.fuel >= SPEC.tank - 1) {
			player.displayClientMessage(Component.translatable("esoterra_core.offroader.tank_full"), true);
			return InteractionResult.SUCCESS;
		}
		var result = FluidUtil.tryEmptyContainerAndStow(held, tank, new PlayerMainInvWrapper(player.getInventory()),
			(int) (SPEC.tank - tank.fuel), player, true);
		if (result.isSuccess()) {
			player.setItemInHand(hand, result.getResult());
			player.displayClientMessage(Component.translatable("esoterra_core.offroader.fuel", (int) tank.fuel,
				(int) SPEC.tank), true);
		}
		return InteractionResult.SUCCESS;
	}

	public double fuel() {
		return level().isClientSide ? entityData.get(DATA_FUEL) : tank.fuel;
	}

	public float rpm() {
		return entityData.get(DATA_RPM);
	}

	/** The throttle, 0 to 1; negative with the brakes on. */
	public float pedal() {
		return entityData.get(DATA_PEDAL);
	}

	public int gear() {
		return driving ? sim.drive.gear : entityData.get(DATA_GEAR);
	}

	public boolean drivingHere() {
		return driving;
	}

	/** Its V6's crank, radians, {@code partial} into the tick. */
	public float crank(float partial) {
		return Mth.lerp(partial, crankO, crank);
	}

	public boolean engineRunning() {
		return driving ? sim.drive.running : rpm() > 0;
	}

	/** The engine's speed, rpm, as this game knows it; 0 when it is off. */
	public double engineRpm() {
		return driving ? sim.drive.running ? sim.drive.rpm : 0 : rpm();
	}

	public boolean braking() {
		return driving ? sim.brake > 0 || sim.inputHandbrake : pedal() < 0;
	}

	/** The throttle, 0 to 1. */
	public double throttleNow() {
		return driving ? sim.throttle : Math.max(0, pedal());
	}

	/** How fast it goes, m/s. */
	public double speed() {
		return driving ? Math.abs(sim.forwardSpeed) : motion(new Vector3d()).length();
	}

	/** Its velocity, m/s, from how it moved this tick. */
	public Vector3d motion(Vector3d dest) {
		return dest.set((getX() - xo) * 20, (getY() - yo) * 20, (getZ() - zo) * 20);
	}

	/** A point of the car, body frame, in the world as it stands now. */
	public Vector3d toWorld(double x, double y, double z, Vector3d dest) {
		new Quaterniond(rotation.x, rotation.y, rotation.z, rotation.w).transform(dest.set(x, y, z));
		return dest.add(getX(), getY(), getZ());
	}

	/** Under a wheel, where its tyre meets the ground (or would). */
	public Vector3d wheelBottom(int wheel, Vector3d dest) {
		boolean front = wheel < 2, left = wheel % 2 == 0;
		toWorld(left ? SPEC.halfTrack : -SPEC.halfTrack, SPEC.hardpointY - hang[wheel],
			front ? SPEC.frontAxle : SPEC.rearAxle, dest);
		return dest.sub(0, SPEC.wheelRadius, 0);
	}

	/** How it leans, as drawn {@code partial} through the tick: its turn with its heading taken out. */
	public Quaternionf tilt(float partial, Quaternionf dest) {
		rotationO.slerp(rotation, partial, dest);
		org.joml.Vector3f f = dest.transform(new org.joml.Vector3f(0, 0, 1));
		Quaternionf heading = new Quaternionf().rotationY((float) Math.atan2(f.x, f.z));
		return dest.mul(heading.conjugate());
	}

	/**
	 * Opens its chest, three rows or a double's six. With none in its trunk nothing opens, and a rider's inventory key
	 * opens their own inventory instead (MultiPlayerGameModeMixin).
	 */
	@Override
	public void openCustomInventoryScreen(Player player) {
		int chests = chestCount();
		if (!has(BODY) || chests == 0 || level().isClientSide)
			return;
		player.openMenu(new SimpleMenuProvider((id, inventory, p) -> chests > 1
			? ChestMenu.sixRows(id, inventory, chest)
			: ChestMenu.threeRows(id, inventory, chest), Component.translatable("esoterra_core.offroader.chest")));
	}

	/** What is in its chests, all 54 slots, a second chest's after the first's. */
	public Container chest() {
		return chest;
	}

	/** The chests in its trunk, as a stack of them: empty, or one or two of one wood. */
	public ItemStack chests() {
		return entityData.get(DATA_CHESTS);
	}

	public int chestCount() {
		return chests().getCount();
	}

	public boolean hasChest() {
		return !chests().isEmpty();
	}

	/** For tests and the Ponder scene, and fitting by hand: these chests in its trunk, as many as the stack holds. */
	public void setChests(ItemStack chests) {
		entityData.set(DATA_CHESTS, chests.isEmpty() ? ItemStack.EMPTY
			: new ItemStack(chests.getItem(), Math.min(chests.getCount(), CHESTS)));
	}

	/** Half the width of its chest as drawn: a single chest's seven pixels, a double's fifteen. */
	public static double chestHalfWidth(int chests) {
		return (chests > 1 ? 15 : 7) / 16.0 * CHEST_SCALE;
	}

	/** Whether anyone has its chest open. */
	public boolean chestOpen() {
		return entityData.get(DATA_CHEST_OPEN);
	}

	/** Sets how many have its chest open, its lid lifting or shutting, with a chest's sound, as that goes past none. */
	private void openers(int count) {
		chestOpeners = Math.max(0, count);
		boolean open = chestOpeners > 0;
		if (open == chestOpen() || level().isClientSide)
			return;
		entityData.set(DATA_CHEST_OPEN, open);
		Vector3d at = toWorld(CHEST_X, CHEST_Y + CHEST_HEIGHT / 2, CHEST_Z, new Vector3d());
		level().playSound(null, at.x, at.y, at.z, open ? SoundEvents.CHEST_OPEN : SoundEvents.CHEST_CLOSE,
			SoundSource.NEUTRAL, 0.5f, level().random.nextFloat() * 0.1f + 0.9f);
	}

	/** What the car's tank takes: gasoline or naphtha, engine in or not, mixing their power as they mix. */
	private final class FuelTank implements IFluidHandler {
		double fuel, power = 1;

		boolean takes(EngineFuel k) {
			return k == engineFuel();
		}

		@Override
		public int getTanks() {
			return 1;
		}

		@Override
		public FluidStack getFluidInTank(int tank) {
			return FluidStack.EMPTY;
		}

		@Override
		public int getTankCapacity(int tank) {
			return (int) SPEC.tank;
		}

		@Override
		public boolean isFluidValid(int tank, FluidStack stack) {
			EngineFuel k = EngineFuel.of(stack);
			return k != null && takes(k);
		}

		@Override
		public int fill(FluidStack resource, FluidAction action) {
			EngineFuel k = EngineFuel.of(resource);
			if (k == null || !takes(k))
				return 0;
			float p = k.power(resource);
			int amount = (int) Math.min(resource.getAmount(), SPEC.tank - fuel);
			if (amount <= 0)
				return 0;
			if (action.execute()) {
				power = fuel > 0 ? (power * fuel + p * amount) / (fuel + amount) : p;
				fuel += amount;
			}
			return amount;
		}

		@Override
		public FluidStack drain(FluidStack resource, FluidAction action) {
			return FluidStack.EMPTY;
		}

		@Override
		public FluidStack drain(int maxDrain, FluidAction action) {
			return FluidStack.EMPTY;
		}
	}

	// ---------------------------------------------------------------- saving

	@Override
	protected void readAdditionalSaveData(CompoundTag tag) {
		entityData.set(DATA_PARTS, tag.getInt("Parts"));
		entityData.set(DATA_SEATS, tag.getInt("Seats"));
		entityData.set(DATA_PAINT, tag.contains("Paint") ? tag.getInt("Paint") : -1);
		entityData.set(DATA_BANNER, tag.contains("Banner") ? ItemStack.of(tag.getCompound("Banner")) : ItemStack.EMPTY);
		setChests(tag.contains("Chests") ? ItemStack.of(tag.getCompound("Chests")) : ItemStack.EMPTY);
		tank.fuel = tag.getDouble("Fuel");
		tank.power = tag.contains("FuelPower") ? tag.getDouble("FuelPower") : 1;
		ListTag rot = tag.getList("Turn", 5);
		if (rot.size() == 4) {
			rotation.set(rot.getFloat(0), rot.getFloat(1), rot.getFloat(2), rot.getFloat(3)).normalize();
			rotationO.set(rotation);
		}
		sim.body.pos.set(getX(), getY(), getZ());
		sim.body.rot.set(rotation.x, rotation.y, rotation.z, rotation.w);
		sim.body.updateFrame();
		// in the data it is first sent with, so a game that sees it load sees it as it stands, not facing south for a
		// tick, and a rider who gets in at once drives it from there (0.53.3)
		entityData.set(DATA_ROTATION, new Quaternionf(rotation));
		chest.clearContent();
		var items = net.minecraft.core.NonNullList.withSize(chest.getContainerSize(), ItemStack.EMPTY);
		ContainerHelper.loadAllItems(tag, items);
		for (int i = 0; i < items.size(); i++)
			chest.setItem(i, items.get(i));
		fit();
		setBoundingBox(makeBoundingBox());
	}

	@Override
	protected void addAdditionalSaveData(CompoundTag tag) {
		tag.putInt("Parts", parts());
		tag.putInt("Seats", entityData.get(DATA_SEATS));
		tag.putInt("Paint", entityData.get(DATA_PAINT));
		if (!banner().isEmpty())
			tag.put("Banner", banner().save(new CompoundTag()));
		if (hasChest())
			tag.put("Chests", chests().save(new CompoundTag()));
		tag.putDouble("Fuel", tank.fuel);
		tag.putDouble("FuelPower", tank.power);
		ListTag rot = new ListTag();
		for (float f : new float[] { rotation.x, rotation.y, rotation.z, rotation.w })
			rot.add(net.minecraft.nbt.FloatTag.valueOf(f));
		tag.put("Turn", rot);
		var items = net.minecraft.core.NonNullList.withSize(chest.getContainerSize(), ItemStack.EMPTY);
		for (int i = 0; i < items.size(); i++)
			items.set(i, chest.getItem(i));
		ContainerHelper.saveAllItems(tag, items);
	}

	@Override
	public void remove(RemovalReason reason) {
		if (!level().isClientSide && reason.shouldDestroy()) {
			for (int i = 0; i < chest.getContainerSize(); i++)
				spawnAtLocation(chest.removeItemNoUpdate(i));
			spawnAtLocation(banner().copy());
		}
		super.remove(reason);
	}

	/**
	 * For tests and the Ponder scene: fits every part, four seats of {@code colour} and two of vanilla's chests, and
	 * fills the tank.
	 */
	public void fitEverything(@Nullable DyeColor colour, double fuel) {
		setParts(ALL_WHEELS | ENGINE | BODY);
		for (int i = 0; i < SEATS; i++)
			setSeat(i, colour == null ? DyeColor.BROWN : colour);
		setChests(new ItemStack(net.minecraft.world.item.Items.CHEST, CHESTS));
		tank.fuel = fuel;
		tank.power = 1;
	}

	/**
	 * For the Ponder scene, where nothing simulates it, and tests: these parts and the first {@code seats} seats fitted,
	 * and its springs as they hang at rest.
	 */
	public void forPonder(int parts, int seats, @Nullable DyeColor paint) {
		setParts(parts);
		for (int i = 0; i < SEATS; i++)
			setSeat(i, i < seats ? DyeColor.BROWN : null);
		entityData.set(DATA_PAINT, paint == null ? -1 : paint.getId());
		int rest = Mth.clamp((int) Math.round((SPEC.travel - SPEC.restCompression) / SPEC.travel * 255), 0, 255);
		entityData.set(DATA_SPRINGS, rest | rest << 8 | rest << 16 | rest << 24);
	}

	/** For the Ponder scene, where no one can open it: its chest's lid lifts, or shuts again, as if someone had. */
	public void showChestOpen(boolean open) {
		entityData.set(DATA_CHEST_OPEN, open);
	}

	/** For tests: the server drives it, as if someone sat at the wheel with these hands on the controls. */
	public void testDrive(double forward, double steer, boolean handbrake) {
		testDriving = true;
		testForward = forward;
		testSteer = steer;
		testHandbrake = handbrake;
		wake();
	}

	/** For tests: nobody at the wheel again. */
	public void stopTestDrive() {
		testDriving = false;
	}

	public double tankFuel() {
		return tank.fuel;
	}
}
