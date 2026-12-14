package com.mcremix.pile;

import static com.mcremix.pile.PileModel.*;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.mcremix.McRemix;
import com.mcremix.fluids.Chemical;
import com.simibubi.create.content.contraptions.AbstractContraptionEntity;
import com.simibubi.create.content.contraptions.Contraption;
import com.simibubi.create.content.fluids.tank.BoilerData;
import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.advancements.Advancement;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * A running graphite pile (0.132.0): what its leading channel keeps and works out ({@link PileModel} has the physics).
 * Each tick its power and its graphite's heat move on; each second it reads its channels, rods and solution, works out
 * its multiplication, and burns its slugs, irradiates its targets, wears its rods, fails cans too hot to hold
 * (card 107's pick: a fire, smoking radioactive smoke out of the line's open ends until water reaches the line, as
 * Windscale burned in 1957), and tells the boilers on its top how hot it is (card 106's pick). Going critical it sounds
 * a deep note, hums while it runs and sounds another as it shuts down (0.139.0), as a beacon does, pitched low; and with
 * a can within {@link #WARNS_WITHIN} degrees of failing it rings an alarm, and the can holds {@link #FAILS_AFTER}
 * seconds past its limit, time to get rods in (0.139.0, for a pile more fun to run).
 */
public final class PileCore {
	/** Seconds a slug may be over its can's limit before the can fails: ten since 0.139.0, two before. */
	public static final int FAILS_AFTER = 10;
	/** A can this close to its limit, C, or past it, rings the alarm, as the goggles show it red. */
	public static final double WARNS_WITHIN = 50;
	/** Seconds between the alarm's rings. */
	public static final int RINGS_EVERY = 2;
	/**
	 * Dose a second a block away for each kW a fresh slug would make in a channel: a running pile's own (card 113). A
	 * block off the face of an eight-block pile that comes to 0.74 a second for each MW it runs at, about what fills
	 * whoever stands there; at 3 MW they fill in under a minute, at 8 in a quarter of one, so a big pile wants a shield.
	 */
	public static final double DOSE_PER_KW = 0.06;
	/** And a channel on fire, its burning fuel's fission products let loose. */
	public static final double BURNING_DOSE = 3.0;
	/** What a block of gadolinium solution is worth to a pile, as a rod block is 1 (card 115), both times
	 * {@link PileModel#ROD_WORTH}. */
	public static final double GADOLINIUM_WORTH = 2.5;
	/** Chances a second a burning channel sets the next along its line alight, and one across from it. */
	public static final double SPREADS_ALONG = 0.05, SPREADS_ACROSS = 0.01;
	/** The graphite has to be this hot for a fire to spread, C. */
	public static final double SPREADS_FROM = 250;
	/** Smoke a burning channel sends out of its line's open ends a second, mB. */
	public static final int SMOKE = 20;
	/**
	 * A pile critical cold and running past this, kW, has gone critical: whoever stands within {@link #WITNESSES} blocks
	 * of it gets {@link #CRITICAL}, the hidden advancement The Pile's milestone quest waits on.
	 */
	public static final double CRITICAL_POWER = 1;
	public static final int WITNESSES = 48;
	/** Running, it hums every this many seconds; once running, it counts as shut down under half a kilowatt. */
	public static final int HUMS_EVERY = 4;
	public static final ResourceLocation CRITICAL = new ResourceLocation(McRemix.ID, "pile/critical");

	private Pile pile;
	public double power, graphite = 20, decay;
	/** What it last told the boilers on top: -1 nothing, 0 passive, 1 or 2 a block. */
	public int heat = -1;
	/** Worked out each second. */
	public double kCold, k, source, absorbed, weighted, heated, hottest = 20, draw;
	public int slugs, burning;
	/** Whether a can is within {@link #WARNS_WITHIN} degrees of failing, or past it, this second: the alarm rings. */
	public boolean alarm;
	private int seconds;
	/** How its graphite's outside glows (0.139.0, {@link GraphiteBlock}): -1 until it has set it once. */
	private int glowing = -1;
	/** Whether it was running last second, past {@link #CRITICAL_POWER}: for the notes it sounds starting and stopping. */
	private boolean running;

	PileCore(Pile pile, double power, double graphite, double decay, int heat) {
		this.pile = pile;
		this.power = power;
		this.graphite = Math.max(20, graphite);
		this.decay = decay;
		this.heat = heat;
		// a pile loaded back in running sounds no note
		this.running = power >= CRITICAL_POWER;
	}

	public Pile pile() {
		return pile;
	}

	/** How its graphite glows, 0 to 3, as a can's heat would at its graphite's temperature ({@link GraphiteBlock}). */
	public int glowing() {
		return glowing >= 0 ? glowing : FuelChannelBlock.heat(graphite, 0);
	}

	void retrace(Pile pile) {
		this.pile = pile;
		// the graphite it has now may not glow as it should
		glowing = -1;
	}

	// ------------------------------------------------------------------------------------------------ each tick

	void tick() {
		double dt = 0.05;
		double fuelOver = slugs == 0 ? 0 : power / (slugs * SLUG_CONDUCTANCE);
		k = hot(kCold, graphite, fuelOver);
		power = step(power, k, source, dt);
		decay += (DECAY_SHARE * power - decay) / DECAY_TIME * dt;
		draw = BOILER_DRAW * Math.max(0, graphite - BOILS_FROM) * heated;
		double air = AIR_LOSS * pile.openFaces * (graphite - 20);
		double heatIn = power + decay + FIRE * burning - draw - air;
		graphite = Math.max(20, Math.min(HOTTEST, graphite + heatIn / (HEAT_CAPACITY * pile.blocks.size()) * dt));
	}

	// ------------------------------------------------------------------------------------------------ each second

	void second(ServerLevel level) {
		seconds++;
		int n = pile.channels.size();
		FuelChannelBlockEntity[] channels = new FuelChannelBlockEntity[n];
		PileLoads.Kind[] kinds = new PileLoads.Kind[n];
		double[] weights = new double[n];
		double moderated = 0;
		absorbed = 0;
		source = 0;
		weighted = 0;
		slugs = 0;
		burning = 0;
		for (int i = 0; i < n; i++) {
			BlockPos at = pile.channels.get(i);
			if (!level.isLoaded(at) || !(level.getBlockEntity(at) instanceof FuelChannelBlockEntity channel)) {
				kinds[i] = PileLoads.Kind.NONE;
				continue;
			}
			channels[i] = channel;
			ItemStack load = channel.load();
			kinds[i] = PileLoads.kind(level, load);
			double phi = pile.flux[i];
			switch (kinds[i]) {
				case SLUG -> {
					weights[i] = (1 - BURN_LOSS * channel.burnup()) * pile.moderation[i];
					moderated += weights[i];
					weighted += weights[i] * phi;
					slugs++;
				}
				case SPENT -> absorbed += PileLoads.SPENT_WORTH * phi * phi;
				case TARGET -> absorbed += PileLoads.TARGET_WORTH * phi * phi;
				case SOURCE -> source += PileLoads.source(load);
				default -> {}
			}
			if (channel.getBlockState().getValue(FuelChannelBlock.BURNING))
				burning++;
		}
		source += SPONTANEOUS * slugs;
		absorbers(level);
		// strung out too far to trace whole, it is no pile
		kCold = pile.tooBig ? 0
			: kInfinity(moderated / pile.volume()) * pile.nonLeakage * pile.filled / (1 + absorbed / pile.fluxSquares);

		// what each channel's slug makes and what its target takes, and the cans
		hottest = graphite;
		alarm = false;
		for (int i = 0; i < n; i++) {
			FuelChannelBlockEntity channel = channels[i];
			if (channel == null)
				continue;
			double flux = flux(pile.flux[i]);
			double made = kinds[i] == PileLoads.Kind.SLUG && weighted > 0 ? power * weights[i] * pile.flux[i] / weighted : 0;
			double can = graphite + made / SLUG_CONDUCTANCE;
			channel.measured(flux, made, can);
			switch (kinds[i]) {
				case SLUG -> {
					hottest = Math.max(hottest, can);
					channel.burn(made);
					double fails = channel.load().getItem() instanceof FuelSlugItem slug ? slug.can().fails
						: Double.POSITIVE_INFINITY;
					alarm |= can > fails - WARNS_WITHIN;
					if (can > fails) {
						if (channel.overheated() >= FAILS_AFTER)
							ignite(level, channel);
					} else
						channel.cooled();
				}
				case TARGET -> IrradiatingRecipe.of(level, channel.load()).ifPresent(recipe -> {
					if (flux >= recipe.minFlux())
						channel.irradiate(flux, recipe);
				});
				default -> channel.cooled();
			}
		}
		if (burning > 0)
			fire(level);
		if (alarm && seconds % RINGS_EVERY == 0)
			level.playSound(null, BlockPos.containing(middle()), SoundEvents.BELL_BLOCK, SoundSource.BLOCKS, 2f, 1.4f);
		int glow = FuelChannelBlock.heat(graphite, Math.max(0, glowing));
		if (glow != glowing) {
			GraphiteBlock.glow(level, pile, glow);
			glowing = glow;
		}
		boilers(level);
		if (kCold >= 1 && power >= CRITICAL_POWER && seconds % 5 == 0)
			witnessed(level);
		sound(level);
	}

	/**
	 * A deep note as it goes critical and runs up past a kilowatt, a hum while it runs, louder the harder, and a falling
	 * note as it shuts down (0.139.0): the beacon's, pitched low, from its middle.
	 */
	private void sound(ServerLevel level) {
		boolean now = running ? power >= CRITICAL_POWER / 2 : power >= CRITICAL_POWER;
		BlockPos middle = BlockPos.containing(middle());
		if (now != running) {
			running = now;
			level.playSound(null, middle, now ? SoundEvents.BEACON_ACTIVATE : SoundEvents.BEACON_DEACTIVATE,
				SoundSource.BLOCKS, 1f, 0.6f);
		} else if (running && seconds % HUMS_EVERY == 0)
			// a megawatt hums at half its loudest, ten at its loudest
			level.playSound(null, middle, SoundEvents.BEACON_AMBIENT, SoundSource.BLOCKS,
				(float) Math.max(0.25, Math.min(1, 0.5 + 0.5 * Math.log10(Math.max(1, power) / 1000))), 0.5f);
	}

	/** The middle of its box. */
	private Vec3 middle() {
		return new Vec3((pile.minX + pile.maxX + 1) / 2.0, (pile.minY + pile.maxY + 1) / 2.0,
			(pile.minZ + pile.maxZ + 1) / 2.0);
	}

	/** Gives everyone near a pile gone critical {@link #CRITICAL}. */
	private void witnessed(ServerLevel level) {
		Advancement advancement = level.getServer().getAdvancements().getAdvancement(CRITICAL);
		if (advancement == null)
			return;
		Vec3 middle = middle();
		for (ServerPlayer player : level.players())
			if (player.position().distanceToSqr(middle) <= WITNESSES * WITNESSES)
				player.getAdvancements().award(advancement, "critical");
	}

	/** What a fresh slug would make where the flux's shape is {@code phi}, kW: the flux there. */
	public double flux(double phi) {
		return weighted > 0 ? power * phi / weighted : 0;
	}

	/** The rods and gadolinium solution in its holes, and the rods carried through its box, still moving (card 105). */
	private void absorbers(ServerLevel level) {
		for (BlockPos hole : pile.holes) {
			if (!level.isLoaded(hole))
				continue;
			BlockState state = level.getBlockState(hole);
			double phi = pile.fluxAt(hole);
			if (state.getBlock() instanceof ControlRodBlock rod) {
				absorbed += PileModel.ROD_WORTH * rod.worth(state) * phi * phi;
				// the rod wears as it takes neutrons
				double chance = flux(phi) / rod.kind.wearsEvery;
				int wear = state.getValue(ControlRodBlock.WEAR);
				if (wear < ControlRodBlock.STEPS - 1 && level.random.nextDouble() < chance)
					level.setBlock(hole, state.setValue(ControlRodBlock.WEAR, wear + 1), Block.UPDATE_CLIENTS);
				continue;
			}
			FluidState fluid = state.getFluidState();
			if (!fluid.isEmpty() && fluid.getType().isSame(Chemical.GADOLINIUM_LIQUOR.fluid()))
				absorbed += PileModel.ROD_WORTH * GADOLINIUM_WORTH * fluid.getAmount() / 8.0 * phi * phi;
		}
		AABB box = new AABB(pile.minX, pile.minY, pile.minZ, pile.maxX + 1, pile.maxY + 1, pile.maxZ + 1);
		for (AbstractContraptionEntity entity : level.getEntitiesOfClass(AbstractContraptionEntity.class, box.inflate(1))) {
			Contraption contraption = entity.getContraption();
			if (contraption == null)
				continue;
			for (StructureTemplate.StructureBlockInfo info : contraption.getBlocks().values()) {
				if (!(info.state().getBlock() instanceof ControlRodBlock rod))
					continue;
				BlockPos at = BlockPos.containing(entity.toGlobalVector(Vec3.atCenterOf(info.pos()), 1));
				if (pile.inBox(at) && !pile.contains(at)) {
					double phi = pile.fluxAt(at);
					absorbed += PileModel.ROD_WORTH * rod.worth(info.state()) * phi * phi;
				}
			}
		}
	}

	// ------------------------------------------------------------------------------------------------ fire

	/** A can too hot to hold fails, and its slug catches fire. */
	static void ignite(ServerLevel level, FuelChannelBlockEntity channel) {
		BlockPos pos = channel.getBlockPos();
		BlockState state = channel.getBlockState();
		if (state.getValue(FuelChannelBlock.BURNING))
			return;
		channel.catchFire();
		level.playSound(null, pos, SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 1f, 0.6f);
		level.sendParticles(ParticleTypes.LAVA, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 6, 0.4, 0.4, 0.4,
			0);
	}

	/**
	 * Each line on fire: water reaching any block of it puts the whole line out; otherwise it smokes out of its open
	 * ends, and, the graphite hot enough, may set the slugs next along it and across from it alight.
	 */
	private void fire(ServerLevel level) {
		Set<Long> seen = new HashSet<>();
		for (BlockPos pos : pile.channels) {
			if (!level.isLoaded(pos))
				continue;
			BlockState state = level.getBlockState(pos);
			if (!(state.getBlock() instanceof FuelChannelBlock) || !state.getValue(FuelChannelBlock.BURNING))
				continue;
			List<BlockPos> line = FuelChannelBlock.line(level, pos);
			if (line.isEmpty() || !seen.add(line.get(0).asLong()))
				continue;
			if (wet(level, line)) {
				quench(level, line);
				continue;
			}
			int alight = 0;
			for (BlockPos at : line)
				if (level.getBlockState(at).getValue(FuelChannelBlock.BURNING))
					alight++;
			smoke(level, line, state.getValue(FuelChannelBlock.AXIS), SMOKE * alight);
			if (graphite < SPREADS_FROM)
				continue;
			for (int i = 0; i < line.size(); i++) {
				if (!level.getBlockState(line.get(i)).getValue(FuelChannelBlock.BURNING))
					continue;
				for (int j : new int[] { i - 1, i + 1 })
					if (j >= 0 && j < line.size() && level.random.nextDouble() < SPREADS_ALONG)
						spread(level, line.get(j));
				Direction.Axis axis = state.getValue(FuelChannelBlock.AXIS);
				for (Direction side : Direction.values())
					if (side.getAxis() != axis && level.random.nextDouble() < SPREADS_ACROSS)
						for (int d = 1; d <= 2; d++)
							spread(level, line.get(i).relative(side, d));
			}
		}
	}

	/** Sets the slug at {@code pos} alight, if it holds one. */
	private static void spread(ServerLevel level, BlockPos pos) {
		if (level.getBlockEntity(pos) instanceof FuelChannelBlockEntity channel) {
			PileLoads.Kind kind = PileLoads.kind(level, channel.load());
			if (kind == PileLoads.Kind.SLUG || kind == PileLoads.Kind.SPENT)
				ignite(level, channel);
		}
	}

	/** Whether water touches any block of a line. */
	static boolean wet(ServerLevel level, List<BlockPos> line) {
		for (BlockPos pos : line)
			for (Direction side : Direction.values())
				if (level.getFluidState(pos.relative(side)).is(FluidTags.WATER))
					return true;
		return false;
	}

	/** Water through a line puts out every channel of it on fire, in a burst of steam. */
	private void quench(ServerLevel level, List<BlockPos> line) {
		int out = 0;
		for (BlockPos pos : line) {
			BlockState state = level.getBlockState(pos);
			if (!state.getValue(FuelChannelBlock.BURNING))
				continue;
			level.setBlock(pos, state.setValue(FuelChannelBlock.BURNING, false), Block.UPDATE_CLIENTS);
			level.sendParticles(ParticleTypes.CLOUD, pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, 8, 0.4, 0.3,
				0.4, 0.02);
			out++;
		}
		if (out > 0) {
			level.playSound(null, line.get(0), SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 1f, 0.8f);
			graphite = Math.max(20, graphite - 2.0 * out);
		}
	}

	/** Radioactive smoke out of a burning line's open ends, or, both shut, up through the pile's top. */
	private void smoke(ServerLevel level, List<BlockPos> line, Direction.Axis axis, int amount) {
		Direction low = Direction.fromAxisAndDirection(axis, Direction.AxisDirection.NEGATIVE);
		boolean out = false;
		for (int end = 0; end < 2; end++) {
			BlockPos last = end == 0 ? line.get(0) : line.get(line.size() - 1);
			BlockPos beyond = last.relative(end == 0 ? low : low.getOpposite());
			if (level.getBlockState(beyond).getCollisionShape(level, beyond).isEmpty()) {
				FalloutCloud.release(level, Vec3.atCenterOf(beyond), amount);
				out = true;
			}
		}
		if (!out) {
			BlockPos above = new BlockPos((pile.minX + pile.maxX) / 2, pile.maxY + 1, (pile.minZ + pile.maxZ) / 2);
			FalloutCloud.release(level, Vec3.atCenterOf(above), amount);
		}
	}

	// ------------------------------------------------------------------------------------------------ boilers

	/**
	 * The boilers on its top (card 106's pick): how many of its blocks are under one at work, counted by how much of
	 * their heat the boiler uses (one short of water or size uses less), and, its graphite having crossed a line, word to
	 * each to look at its heat again.
	 */
	private void boilers(ServerLevel level) {
		heated = 0;
		for (BlockPos pos : pile.top) {
			if (!level.isLoaded(pos.above()) || !(level.getBlockEntity(pos.above()) instanceof FluidTankBlockEntity tank))
				continue;
			FluidTankBlockEntity controller = tank.getControllerBE();
			if (controller == null)
				continue;
			BoilerData boiler = controller.boiler;
			if (!boiler.isActive() || boiler.activeHeat <= 0)
				continue;
			int used = Math.min(boiler.activeHeat, Math.min(boiler.getMaxHeatLevelForWaterSupply(),
				boiler.getMaxHeatLevelForBoilerSize(controller.getTotalTankSize())));
			heated += Math.max(0, used) / (double) boiler.activeHeat;
		}
		int now = boilerHeat(graphite, heat);
		if (now == heat)
			return;
		heat = now;
		for (BlockPos pos : pile.top)
			if (level.isLoaded(pos.above()) && level.getBlockEntity(pos.above()) instanceof FluidTankBlockEntity tank)
				tank.updateBoilerTemperature();
	}

	/** Seconds it has run since it was last traced afresh. */
	int seconds() {
		return seconds;
	}
}
