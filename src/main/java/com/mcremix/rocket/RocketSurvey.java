package com.mcremix.rocket;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import javax.annotation.Nullable;

import com.mcremix.fluids.Chemical;
import com.mcremix.moon.Moon;
import com.mcremix.oil.EngineFuel;
import com.mcremix.registry.ModFluids;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.fluids.FluidStack;

/**
 * A rocket sized up where it stands (0.47.0: a stack of sections): whether its sections are in order, what it weighs,
 * its thrust, its fuel, the trip flown out in advance ({@link RocketPlan#forecast}), and everything that stops it
 * launching. Its nose keeps one fresh for goggles and checks a new one before it lifts off; the rocket takes its
 * starting numbers from the last.
 */
public final class RocketSurvey {
	/** Where a rocket can go from here: from Earth to the moon and back, and nowhere else. */
	public enum Trip {
		TO_MOON, TO_EARTH, NONE;

		public static Trip from(Level level) {
			if (Moon.is(level))
				return TO_EARTH;
			return level.dimension() == Level.OVERWORLD ? TO_MOON : NONE;
		}

		@Nullable
		public RocketPlan.Route route() {
			return switch (this) {
				case TO_MOON -> RocketPlan.Route.OUT;
				case TO_EARTH -> RocketPlan.Route.HOME;
				case NONE -> null;
			};
		}

		public String id() {
			return name().toLowerCase(Locale.ROOT);
		}
	}

	/**
	 * What stops a launch ({@code blocking}), or only warns: a lang key under {@code mcremix.rocket.problem.}. An
	 * argument that is a block's lang key is shown as its name.
	 */
	public record Problem(String key, boolean blocking, List<String> args) {
		public MutableComponent text() {
			Object[] shown = args.stream()
				.map(a -> a.startsWith("block.") ? (Object) Component.translatable(a) : a)
				.toArray();
			return Component.translatable("mcremix.rocket.problem." + key, shown);
		}

		CompoundTag write() {
			CompoundTag tag = new CompoundTag();
			tag.putString("Key", key);
			tag.putBoolean("Blocking", blocking);
			ListTag list = new ListTag();
			args.forEach(a -> list.add(StringTag.valueOf(a)));
			tag.put("Args", list);
			return tag;
		}

		static Problem read(CompoundTag tag) {
			List<String> args = new ArrayList<>();
			tag.getList("Args", Tag.TAG_STRING).forEach(t -> args.add(t.getAsString()));
			return new Problem(tag.getString("Key"), tag.getBoolean("Blocking"), args);
		}
	}

	public Trip trip = Trip.NONE;
	public int sections, engines, keroseneTanks, oxygenTanks, holds;
	/** Kilograms: the sections empty, the fuel in their tanks, what their holds hold, and who sits in the nose. */
	public double dry, fluid, cargo, crew;
	/** mB of kerosene and of liquid oxygen aboard. */
	public double kerosene, oxygen;
	public int seats, seated, players;
	public RocketPlan.Forecast forecast = RocketPlan.Forecast.GROUNDED;
	/** Whether what's left after landing on the moon takes it home again. */
	public boolean comesHome;
	public final List<Problem> problems = new ArrayList<>();
	/** The engine's nozzle, where it is in the world: where its flame comes out. */
	public final List<BlockPos> nozzles = new ArrayList<>();
	/** The stack surveyed, on the side that surveyed it. */
	public RocketStack stack = RocketStack.EMPTY;

	public double mass() {
		return dry + fluid + cargo + crew;
	}

	/** Its propellant that can burn: kerosene and oxygen at the engine's mixture. */
	public double usable() {
		return RocketPlan.usable(kerosene, oxygen);
	}

	public double emptyMass() {
		return mass() - usable();
	}

	public double thrust() {
		return engines * RocketPlan.THRUST;
	}

	public double liftOnEarth() {
		return lift(RocketPlan.EARTH_G);
	}

	public double liftOnMoon() {
		return lift(RocketPlan.MOON_G);
	}

	private double lift(double g) {
		return mass() <= 0 ? 0 : thrust() / (mass() * g);
	}

	/** Delta-v its fuel can give it, full. */
	public double deltaV() {
		return RocketPlan.deltaV(mass(), usable());
	}

	/** Delta-v the trip takes, as flown out. */
	public double needed() {
		return forecast.lifts() ? forecast.deltaV() : trip.route() == null ? 0 : trip.route().deltaV();
	}

	public boolean canLaunch() {
		return problems.stream().noneMatch(Problem::blocking);
	}

	@Nullable
	public Problem firstBlocking() {
		return problems.stream().filter(Problem::blocking).findFirst().orElse(null);
	}

	private void problem(String key, boolean blocking, Object... args) {
		List<String> list = new ArrayList<>();
		for (Object arg : args)
			list.add(String.valueOf(arg));
		problems.add(new Problem(key, blocking, list));
	}

	private static String at(BlockPos pos) {
		return pos.getX() + " " + pos.getY() + " " + pos.getZ();
	}

	// ------------------------------------------------------------------------------------------------ surveying

	/** The rocket the part at {@code pos} is part of, or stands on, for a pad. */
	public static RocketSurvey of(Level level, BlockPos pos) {
		RocketSurvey survey = new RocketSurvey();
		survey.trip = Trip.from(level);
		survey.stack = RocketStack.of(level, pos);
		survey.measure(level);
		survey.judge(level);
		return survey;
	}

	private void measure(Level level) {
		for (RocketStack.Section section : stack.sections) {
			sections++;
			dry += section.kind().mass;
			BlockEntity core = level.getBlockEntity(section.core());
			switch (section.kind()) {
				case ENGINE -> {
					engines++;
					nozzles.add(section.bottomMiddle());
				}
				case KEROSENE_TANK, OXYGEN_TANK -> {
					boolean isKerosene = section.kind() == RocketSection.Kind.KEROSENE_TANK;
					if (isKerosene)
						keroseneTanks++;
					else
						oxygenTanks++;
					if (core instanceof RocketTankBlockEntity tank) {
						FluidStack held = tank.fluid();
						if (isKerosene && isKerosene(held))
							kerosene += held.getAmount();
						else if (!isKerosene && isOxygen(held))
							oxygen += held.getAmount();
					}
				}
				case CARGO -> {
					holds++;
					if (core instanceof RocketCargoBlockEntity hold)
						cargo += hold.itemCount() * RocketPlan.ITEM_MASS;
				}
				case NOSE -> {
					for (BlockPos seat : RocketSection.seats(section.facing())) {
						seats++;
						BlockPos at = section.origin().offset(seat);
						for (RocketSeat entity : level.getEntitiesOfClass(RocketSeat.class, new AABB(at)))
							for (Entity rider : entity.getPassengers()) {
								seated++;
								crew += RocketPlan.RIDER_MASS;
								if (rider instanceof Player)
									players++;
							}
					}
				}
				default -> {
				}
			}
		}
		fluid = kerosene * RocketPlan.KEROSENE_DENSITY + oxygen * RocketPlan.OXYGEN_DENSITY;
	}

	private void judge(Level level) {
		RocketPlan.Route route = trip.route();
		if (route == null)
			problem("nowhere", true);
		if (stack.isEmpty())
			return;

		// bottom up: the engine, tanks, any holds, the nose on top. The first section out of that order is named; one
		// that is missing has its own say, so a nose straight on an engine is short of tanks, not out of order
		RocketStack.Section misplaced = null;
		int stage = 0;
		List<RocketStack.Section> list = stack.sections;
		for (int i = 0; i < list.size() && misplaced == null; i++) {
			RocketStack.Section section = list.get(i);
			int at = stage(section.kind());
			boolean engine = section.kind() == RocketSection.Kind.ENGINE;
			if (at < stage || (engine ? i != 0 : i == 0 && engines > 0))
				misplaced = section;
			else if (section.kind() == RocketSection.Kind.NOSE && i != list.size() - 1)
				misplaced = list.get(i + 1);
			stage = Math.max(stage, at);
		}
		if (engines == 0)
			problem("no_engine", true);
		if (stack.nose() == null)
			problem("no_nose", true);
		if (misplaced != null)
			problem("out_of_order", true, blockKey(misplaced), at(misplaced.origin().offset(1, 0, 1)));
		if (keroseneTanks == 0)
			problem("no_kerosene_tank", true);
		if (oxygenTanks == 0)
			problem("no_oxygen_tank", true);
		if (trip == Trip.TO_MOON && stack.pad == null && engines > 0)
			problem("no_pad", true);
		if (players == 0 && stack.nose() != null)
			problem("no_crew", true);

		// open sky over the whole stack
		RocketStack.Section top = stack.top();
		if (top != null)
			for (int x = 0; x < 3; x++)
				for (int z = 0; z < 3; z++) {
					int wx = top.origin().getX() + x, wz = top.origin().getZ() + z;
					int sky = level.getHeight(Heightmap.Types.MOTION_BLOCKING, wx, wz);
					if (sky > top.top()) {
						problem("blocked", true, at(new BlockPos(wx, sky - 1, wz)));
						x = 3;
						break;
					}
				}

		if (route == null || engines == 0 || problems.stream().anyMatch(p -> p.key().equals("out_of_order")))
			return;
		double mass = mass();
		double lift = thrust() / (mass * route.fromG());
		if (lift < RocketPlan.MIN_LIFT) {
			problem("too_heavy", true, String.format("%.2f", lift), String.format("%.1f", RocketPlan.MIN_LIFT));
			return;
		}
		// from where its lowest blocks are, as the flight counts it
		RocketStack.Section bottom = stack.bottom();
		forecast = RocketPlan.forecast(mass, engines, bottom.origin().getY(), route);
		double usable = usable();
		if (forecast.burnt() > usable)
			problem("short", true, whole(deltaV()), whole(needed()));
		else if (forecast.touchdown() > RocketPlan.HARD_LANDING)
			problem("cant_land", true, String.format("%.0f", forecast.touchdown()));

		// left over of one or other, burning at the mixture
		double keroseneLeft = kerosene - RocketPlan.keroseneIn(usable);
		double oxygenLeft = oxygen - RocketPlan.oxygenIn(usable);
		if (keroseneLeft >= 1000)
			problem("spare_kerosene", false, whole(keroseneLeft));
		else if (oxygenLeft >= 1000)
			problem("spare_oxygen", false, whole(oxygenLeft));

		if (trip == Trip.TO_MOON && canLaunch()) {
			double keroseneThere = kerosene - RocketPlan.keroseneIn(forecast.burnt());
			double oxygenThere = oxygen - RocketPlan.oxygenIn(forecast.burnt());
			RocketPlan.Forecast home = RocketPlan.forecast(forecast.landedMass(), engines, 90, RocketPlan.Route.HOME);
			comesHome = home.lifts() && home.burnt() <= RocketPlan.usable(keroseneThere, oxygenThere)
				&& home.touchdown() <= RocketPlan.HARD_LANDING;
			if (!comesHome)
				problem("one_way", false);
		}
	}

	/** Where a section goes in a rocket, bottom up; a pad, never in one, goes nowhere. */
	private static int stage(RocketSection.Kind kind) {
		return switch (kind) {
			case ENGINE -> 0;
			case KEROSENE_TANK, OXYGEN_TANK -> 1;
			case CARGO -> 2;
			case NOSE -> 3;
			case PAD -> -1;
		};
	}

	private static String blockKey(RocketStack.Section section) {
		return "block.mcremix." + switch (section.kind()) {
			case PAD -> "launch_pad";
			case ENGINE -> "rocket_engine";
			case KEROSENE_TANK -> "rocket_kerosene_tank";
			case OXYGEN_TANK -> "rocket_oxygen_tank";
			case CARGO -> "rocket_cargo_hold";
			case NOSE -> "rocket_nose";
		};
	}

	static String whole(double value) {
		return String.format("%,d", Math.round(value));
	}

	public static boolean isKerosene(FluidStack stack) {
		return !stack.isEmpty() && stack.getFluid().is(EngineFuel.DIESEL.lesser);
	}

	public static boolean isOxygen(FluidStack stack) {
		return !stack.isEmpty()
			&& stack.getFluid().getFluidType() == ModFluids.chemical(Chemical.LIQUID_OXYGEN).type().get();
	}

	// ------------------------------------------------------------------------------------------------ sync

	public CompoundTag write() {
		CompoundTag tag = new CompoundTag();
		tag.putString("Trip", trip.name());
		tag.putInt("Sections", sections);
		tag.putInt("Engines", engines);
		tag.putInt("KeroseneTanks", keroseneTanks);
		tag.putInt("OxygenTanks", oxygenTanks);
		tag.putInt("Holds", holds);
		tag.putDouble("Dry", dry);
		tag.putDouble("Fluid", fluid);
		tag.putDouble("Cargo", cargo);
		tag.putDouble("Crew", crew);
		tag.putDouble("Kerosene", kerosene);
		tag.putDouble("Oxygen", oxygen);
		tag.putInt("Seats", seats);
		tag.putInt("Seated", seated);
		tag.putInt("Players", players);
		if (forecast.lifts()) {
			CompoundTag f = new CompoundTag();
			f.putDouble("Burnt", forecast.burnt());
			f.putDouble("Climb", forecast.climbDeltaV());
			f.putDouble("Crossing", forecast.crossingDeltaV());
			f.putDouble("Landing", forecast.landingDeltaV());
			f.putInt("ClimbTicks", forecast.climbTicks());
			f.putInt("LandingTicks", forecast.landingTicks());
			f.putDouble("Touchdown", forecast.touchdown());
			f.putDouble("Landed", forecast.landedMass());
			tag.put("Forecast", f);
		}
		tag.putBoolean("ComesHome", comesHome);
		ListTag list = new ListTag();
		problems.forEach(p -> list.add(p.write()));
		tag.put("Problems", list);
		ListTag nozzleList = new ListTag();
		nozzles.forEach(p -> nozzleList.add(NbtUtils.writeBlockPos(p)));
		tag.put("Nozzles", nozzleList);
		return tag;
	}

	public static RocketSurvey read(CompoundTag tag) {
		RocketSurvey s = new RocketSurvey();
		try {
			s.trip = Trip.valueOf(tag.getString("Trip"));
		} catch (IllegalArgumentException e) {
			s.trip = Trip.NONE;
		}
		s.sections = tag.getInt("Sections");
		s.engines = tag.getInt("Engines");
		s.keroseneTanks = tag.getInt("KeroseneTanks");
		s.oxygenTanks = tag.getInt("OxygenTanks");
		s.holds = tag.getInt("Holds");
		s.dry = tag.getDouble("Dry");
		s.fluid = tag.getDouble("Fluid");
		s.cargo = tag.getDouble("Cargo");
		s.crew = tag.getDouble("Crew");
		s.kerosene = tag.getDouble("Kerosene");
		s.oxygen = tag.getDouble("Oxygen");
		s.seats = tag.getInt("Seats");
		s.seated = tag.getInt("Seated");
		s.players = tag.getInt("Players");
		if (tag.contains("Forecast")) {
			CompoundTag f = tag.getCompound("Forecast");
			s.forecast = new RocketPlan.Forecast(true, f.getDouble("Burnt"), f.getDouble("Climb"), f.getDouble("Crossing"),
				f.getDouble("Landing"), f.getInt("ClimbTicks"), f.getInt("LandingTicks"), f.getDouble("Touchdown"),
				f.getDouble("Landed"));
		}
		s.comesHome = tag.getBoolean("ComesHome");
		tag.getList("Problems", Tag.TAG_COMPOUND).forEach(t -> s.problems.add(Problem.read((CompoundTag) t)));
		tag.getList("Nozzles", Tag.TAG_COMPOUND).forEach(t -> s.nozzles.add(NbtUtils.readBlockPos((CompoundTag) t)));
		return s;
	}

	// ------------------------------------------------------------------------------------------------ goggles

	public void addToGoggles(List<Component> tooltip, boolean detailed) {
		if (canLaunch())
			tooltip.add(line(lang("ready." + trip.id()).withStyle(ChatFormatting.GREEN)));
		else
			tooltip.add(line(lang("not_ready").withStyle(ChatFormatting.GOLD)));
		for (Problem problem : problems)
			tooltip.add(line(Component.literal(" ").append(problem.text())
				.withStyle(problem.blocking() ? ChatFormatting.RED : ChatFormatting.GOLD)));
		if (sections == 0)
			return;
		tooltip.add(line(lang("mass", tonnes(mass()), tonnes(emptyMass())).withStyle(ChatFormatting.GRAY)));
		if (engines > 0) {
			tooltip.add(line(lang("thrust", whole(thrust() / 1000)).withStyle(ChatFormatting.GRAY)));
			tooltip.add(line(lang("lift", String.format("%.2f", liftOnEarth()), String.format("%.1f", liftOnMoon()))
				.withStyle(ChatFormatting.GRAY)));
		}
		if (trip.route() != null)
			tooltip.add(line(lang("delta_v." + trip.id(), whole(deltaV()), whole(needed()))
				.withStyle(deltaV() >= needed() ? ChatFormatting.GRAY : ChatFormatting.GOLD)));
		tooltip.add(line(lang("fuel", whole(kerosene), keroseneTanks, whole(oxygen), oxygenTanks)
			.withStyle(ChatFormatting.GRAY)));
		tooltip.add(line(lang("seats", seated, seats).withStyle(ChatFormatting.GRAY)));
		if (!detailed || !forecast.lifts())
			return;
		tooltip.add(line(lang("climb", String.format("%.0f", forecast.climbTicks() / 20.0), whole(forecast.climbDeltaV()))
			.withStyle(ChatFormatting.DARK_GRAY)));
		tooltip.add(line(lang("crossing", whole(forecast.crossingDeltaV())).withStyle(ChatFormatting.DARK_GRAY)));
		tooltip.add(line(lang("landing", String.format("%.0f", forecast.landingTicks() / 20.0),
			whole(forecast.landingDeltaV())).withStyle(ChatFormatting.DARK_GRAY)));
		tooltip.add(line(lang("weights", sections, tonnes(dry), tonnes(fluid), tonnes(cargo + crew))
			.withStyle(ChatFormatting.DARK_GRAY)));
	}

	static String tonnes(double kg) {
		return kg >= 100_000 ? whole(kg / 1000) : String.format("%.1f", kg / 1000);
	}

	static MutableComponent lang(String key, Object... args) {
		return Component.translatable("mcremix.goggles.rocket." + key, args);
	}

	static Component line(Component text) {
		return Component.literal("    ").append(text);
	}
}
