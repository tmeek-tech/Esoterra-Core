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
 * A rocket sized up where it stands (0.47.0: a stack of sections; in stages since 0.54.0): whether its sections are in
 * order, its stages and what each holds, what it weighs, the trip flown out in advance ({@link RocketPlan#forecast}),
 * and everything that stops it launching. Its nose keeps one fresh for goggles and checks a new one before it lifts off;
 * the rocket takes its starting numbers from the last.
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
	 * What stops a launch ({@code blocking}), or only warns: a lang key under {@code esoterra_core.rocket.problem.}. An
	 * argument that is a block's lang key is shown as its name.
	 */
	public record Problem(String key, boolean blocking, List<String> args) {
		public MutableComponent text() {
			Object[] shown = args.stream()
				.map(a -> a.startsWith("block.") ? (Object) Component.translatable(a) : a)
				.toArray();
			return Component.translatable("esoterra_core.rocket.problem." + key, shown);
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

	/**
	 * One stage as it stands (0.54.0): an engine, the tanks over it and the decoupler on top, if there is one. Its blocks
	 * are those from {@code y0} up to {@code y1}, counted from the foot of the rocket's lowest section.
	 */
	public static final class StagePlan {
		public RocketPlan.Fuel fuel = RocketPlan.Fuel.KEROSENE;
		public int keroseneTanks, hydrogenTanks, oxygenTanks;
		public boolean decoupler;
		public double fuelMb, oxygenMb, dry;
		/** mB of the other fuel, in a stage holding both, which it can't burn. */
		public double otherFuelMb;
		public int y0, y1;

		public RocketPlan.Stage stage() {
			return new RocketPlan.Stage(fuel, fuelMb, oxygenMb, dry + otherFuelMb * otherFuel().density);
		}

		public int fuelTanks() {
			return keroseneTanks + hydrogenTanks;
		}

		public boolean mixed() {
			return keroseneTanks > 0 && hydrogenTanks > 0;
		}

		RocketPlan.Fuel otherFuel() {
			return fuel == RocketPlan.Fuel.KEROSENE ? RocketPlan.Fuel.HYDROGEN : RocketPlan.Fuel.KEROSENE;
		}

		CompoundTag write() {
			CompoundTag tag = new CompoundTag();
			tag.putString("Fuel", fuel.name());
			tag.putInt("Kerosene", keroseneTanks);
			tag.putInt("Hydrogen", hydrogenTanks);
			tag.putInt("Oxygen", oxygenTanks);
			tag.putBoolean("Decoupler", decoupler);
			tag.putDouble("FuelMb", fuelMb);
			tag.putDouble("OxygenMb", oxygenMb);
			tag.putDouble("OtherMb", otherFuelMb);
			tag.putDouble("Dry", dry);
			tag.putInt("Y0", y0);
			tag.putInt("Y1", y1);
			return tag;
		}

		static StagePlan read(CompoundTag tag) {
			StagePlan s = new StagePlan();
			try {
				s.fuel = RocketPlan.Fuel.valueOf(tag.getString("Fuel"));
			} catch (IllegalArgumentException e) {
				s.fuel = RocketPlan.Fuel.KEROSENE;
			}
			s.keroseneTanks = tag.getInt("Kerosene");
			s.hydrogenTanks = tag.getInt("Hydrogen");
			s.oxygenTanks = tag.getInt("Oxygen");
			s.decoupler = tag.getBoolean("Decoupler");
			s.fuelMb = tag.getDouble("FuelMb");
			s.oxygenMb = tag.getDouble("OxygenMb");
			s.otherFuelMb = tag.getDouble("OtherMb");
			s.dry = tag.getDouble("Dry");
			s.y0 = tag.getInt("Y0");
			s.y1 = tag.getInt("Y1");
			return s;
		}
	}

	public Trip trip = Trip.NONE;
	public int sections, engines, keroseneTanks, hydrogenTanks, oxygenTanks, holds, decouplers;
	/** Kilograms: the sections empty, the fuel in their tanks, what their holds hold, and who sits in the nose. */
	public double dry, fluid, cargo, crew;
	/** mB of kerosene, liquid hydrogen and liquid oxygen aboard. */
	public double kerosene, hydrogen, oxygen;
	public int seats, seated, players;
	/** Bottom first. */
	public final List<StagePlan> stages = new ArrayList<>();
	/** Kilograms riding on the top stage: holds and what they hold, the nose and its crew. */
	public double payload;
	public RocketPlan.Forecast forecast = RocketPlan.Forecast.GROUNDED;
	/** Whether what's left after landing on the moon takes it home again. */
	public boolean comesHome;
	public final List<Problem> problems = new ArrayList<>();
	/** The bottom engine's nozzle, where it is in the world: where its flame comes out. */
	public final List<BlockPos> nozzles = new ArrayList<>();
	/** The stack surveyed, on the side that surveyed it. */
	public RocketStack stack = RocketStack.EMPTY;

	public double mass() {
		return dry + fluid + cargo + crew;
	}

	public List<RocketPlan.Stage> planStages() {
		return stages.stream().map(StagePlan::stage).toList();
	}

	/** Its propellant that can burn, every stage's. */
	public double usable() {
		double sum = 0;
		for (StagePlan stage : stages)
			sum += stage.stage().usable();
		return sum;
	}

	public double emptyMass() {
		return mass() - usable();
	}

	/** The thrust it lifts off on: its bottom engine's, as only the bottom stage burns. */
	public double thrust() {
		return engines > 0 ? RocketPlan.THRUST : 0;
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

	/** Delta-v its stages can give it, full, each dropped as it runs dry. */
	public double deltaV() {
		return RocketPlan.deltaV(planStages(), payload);
	}

	/** Delta-v the trip takes, as flown out. */
	public double needed() {
		return forecast.lifts() && forecast.enough() ? forecast.deltaV()
			: trip.route() == null ? 0 : trip.route().deltaV();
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
		RocketStack.Section bottom = stack.bottom();
		int foot = bottom == null ? 0 : bottom.origin().getY();
		StagePlan stage = null;
		for (RocketStack.Section section : stack.sections) {
			sections++;
			dry += section.kind().mass;
			BlockEntity core = level.getBlockEntity(section.core());
			RocketSection.Kind kind = section.kind();
			// a stage starts at the bottom, and again over each decoupler
			if (stage == null && kind != RocketSection.Kind.CARGO && kind != RocketSection.Kind.NOSE) {
				stage = new StagePlan();
				stage.y0 = section.origin().getY() - foot;
				stages.add(stage);
			}
			if (stage != null && kind != RocketSection.Kind.CARGO && kind != RocketSection.Kind.NOSE) {
				stage.dry += kind.mass;
				stage.y1 = section.top() - foot;
			} else {
				payload += kind.mass;
			}
			switch (kind) {
				case ENGINE -> {
					engines++;
					if (engines == 1)
						nozzles.add(section.bottomMiddle());
				}
				case KEROSENE_TANK, HYDROGEN_TANK, OXYGEN_TANK -> {
					FluidStack held = core instanceof RocketTankBlockEntity tank ? tank.fluid() : FluidStack.EMPTY;
					if (kind == RocketSection.Kind.KEROSENE_TANK) {
						keroseneTanks++;
						stage.keroseneTanks++;
						if (isKerosene(held)) {
							kerosene += held.getAmount();
							stage.fuelMb += held.getAmount();
						}
					} else if (kind == RocketSection.Kind.HYDROGEN_TANK) {
						hydrogenTanks++;
						stage.hydrogenTanks++;
						if (isHydrogen(held)) {
							hydrogen += held.getAmount();
							stage.otherFuelMb += held.getAmount();
						}
					} else {
						oxygenTanks++;
						stage.oxygenTanks++;
						if (isOxygen(held)) {
							oxygen += held.getAmount();
							stage.oxygenMb += held.getAmount();
						}
					}
				}
				case DECOUPLER -> {
					decouplers++;
					if (stage != null)
						stage.decoupler = true;
					stage = null;
				}
				case CARGO -> {
					holds++;
					if (core instanceof RocketCargoBlockEntity hold) {
						cargo += hold.itemCount() * RocketPlan.ITEM_MASS;
						payload += hold.itemCount() * RocketPlan.ITEM_MASS;
					}
				}
				case NOSE -> {
					for (BlockPos seat : RocketSection.seats(section.facing())) {
						seats++;
						BlockPos at = section.origin().offset(seat);
						for (RocketSeat entity : level.getEntitiesOfClass(RocketSeat.class, new AABB(at)))
							for (Entity rider : entity.getPassengers()) {
								seated++;
								crew += RocketPlan.RIDER_MASS;
								payload += RocketPlan.RIDER_MASS;
								if (rider instanceof Player)
									players++;
							}
					}
				}
				default -> {
				}
			}
		}
		// a stage burns hydrogen if it has hydrogen tanks and no kerosene ones; the fuel it can't burn rides along
		for (StagePlan s : stages) {
			if (s.hydrogenTanks > 0 && s.keroseneTanks == 0) {
				s.fuel = RocketPlan.Fuel.HYDROGEN;
				double h = s.otherFuelMb;
				s.otherFuelMb = s.fuelMb;
				s.fuelMb = h;
			}
		}
		fluid = kerosene * RocketPlan.KEROSENE_DENSITY + hydrogen * RocketPlan.HYDROGEN_DENSITY
			+ oxygen * RocketPlan.OXYGEN_DENSITY;
	}

	private void judge(Level level) {
		RocketPlan.Route route = trip.route();
		if (route == null)
			problem("nowhere", true);
		if (stack.isEmpty())
			return;

		// bottom up: an engine, its tanks, and over a decoupler the next stage's engine and tanks; then any holds, and
		// the nose on top. The first section out of that order is named; one that is missing has its own say, so a
		// nose straight on an engine is short of tanks, not out of order
		RocketStack.Section misplaced = null;
		List<RocketStack.Section> list = stack.sections;
		RocketSection.Kind before = null;
		for (int i = 0; i < list.size() && misplaced == null; i++) {
			RocketStack.Section section = list.get(i);
			RocketSection.Kind kind = section.kind();
			boolean fits = switch (kind) {
				case ENGINE -> before == null || before == RocketSection.Kind.DECOUPLER;
				case KEROSENE_TANK, HYDROGEN_TANK, OXYGEN_TANK -> before == RocketSection.Kind.ENGINE
					|| (before != null && before.isTank());
				case DECOUPLER -> before == RocketSection.Kind.ENGINE || (before != null && before.isTank());
				case CARGO -> before == RocketSection.Kind.ENGINE || before == RocketSection.Kind.CARGO
					|| (before != null && before.isTank());
				case NOSE -> before == RocketSection.Kind.ENGINE || before == RocketSection.Kind.CARGO
					|| (before != null && before.isTank());
				case PAD -> false;
			};
			// with no engine at all, its own problem says so
			if (!fits && !(kind != RocketSection.Kind.ENGINE && before == null && engines == 0))
				misplaced = section;
			else if (kind == RocketSection.Kind.NOSE && i != list.size() - 1)
				misplaced = list.get(i + 1);
			before = kind;
		}
		if (misplaced == null && before == RocketSection.Kind.DECOUPLER)
			misplaced = list.get(list.size() - 1);
		if (engines == 0)
			problem("no_engine", true);
		if (stack.nose() == null)
			problem("no_nose", true);
		if (misplaced != null)
			problem("out_of_order", true, blockKey(misplaced), at(misplaced.origin().offset(1, 0, 1)));
		boolean staged = stages.size() > 1;
		for (int i = 0; i < stages.size(); i++) {
			StagePlan stage = stages.get(i);
			String which = String.valueOf(i + 1);
			if (stage.fuelTanks() == 0)
				problem(staged ? "stage_no_fuel_tank" : "no_fuel_tank", true, which);
			if (stage.oxygenTanks == 0)
				problem(staged ? "stage_no_oxygen_tank" : "no_oxygen_tank", true, which);
			if (stage.mixed())
				problem("mixed_fuels", true, which);
		}
		for (RocketStack.Section engine : stack.of(RocketSection.Kind.ENGINE))
			if (RocketEngineBlock.isCrumpled(level.getBlockState(engine.core()))) {
				problem("crumpled", true, at(engine.origin().offset(1, 0, 1)));
				break;
			}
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

		if (route == null || engines == 0 || misplaced != null || problems.stream().anyMatch(p -> p.key()
			.contains("fuel_tank") || p.key().contains("oxygen_tank") || p.key().equals("mixed_fuels")))
			return;
		double mass = mass();
		double lift = thrust() / (mass * route.fromG());
		if (lift < RocketPlan.MIN_LIFT) {
			problem("too_heavy", true, String.format("%.2f", lift), String.format("%.1f", RocketPlan.MIN_LIFT));
			return;
		}
		// from where its lowest blocks are, as the flight counts it
		RocketStack.Section bottom = stack.bottom();
		List<RocketPlan.Stage> plan = planStages();
		forecast = RocketPlan.forecast(plan, payload, bottom.origin().getY(), route);
		if (!forecast.enough())
			problem("short", true, whole(deltaV()), whole(route.deltaV()));
		else if (forecast.touchdown() > RocketPlan.HARD_LANDING)
			problem("cant_land", true, String.format("%.0f", forecast.touchdown()));

		// left over of one or other in a stage, burning at its mixture
		for (int i = 0; i < stages.size(); i++) {
			StagePlan stage = stages.get(i);
			RocketPlan.Stage s = stage.stage();
			double usable = s.usable();
			double fuelLeft = stage.fuelMb - stage.fuel.fuelIn(usable);
			double oxygenLeft = stage.oxygenMb - stage.fuel.oxygenIn(usable);
			String suffix = staged ? "_in_stage" : "";
			if (fuelLeft >= 1000)
				problem((stage.fuel == RocketPlan.Fuel.KEROSENE ? "spare_kerosene" : "spare_hydrogen") + suffix,
					false, whole(fuelLeft), i + 1);
			else if (oxygenLeft >= 1000)
				problem((stage.fuel == RocketPlan.Fuel.KEROSENE ? "spare_oxygen" : "spare_oxygen_hydrogen") + suffix,
					false, whole(oxygenLeft), i + 1);
		}

		if (trip == Trip.TO_MOON && canLaunch()) {
			List<RocketPlan.Stage> there = forecast.left(plan);
			RocketPlan.Forecast home = RocketPlan.forecast(there, payload, 90, RocketPlan.Route.HOME);
			comesHome = home.lifts() && home.enough() && home.touchdown() <= RocketPlan.HARD_LANDING;
			if (!comesHome)
				problem("one_way", false);
			else {
				// hydrogen for the way home boils away while it waits on the moon: how long until it's too little
				double minutes = Double.POSITIVE_INFINITY;
				for (int i = 0; i < there.size(); i++) {
					RocketPlan.Stage s = there.get(i);
					if (s.fuel() != RocketPlan.Fuel.HYDROGEN)
						continue;
					int tanks = stages.get(forecast.landingStage() + i).hydrogenTanks;
					double spare = s.fuelMb() - s.fuel().fuelIn(home.burnt()[i]);
					minutes = Math.min(minutes, spare / (tanks * RocketTankBlockEntity.BOIL_OFF * 60.0));
				}
				if (minutes < Double.POSITIVE_INFINITY)
					problem("boils_off", false, String.format("%.0f", Math.max(0, minutes)));
			}
		}
	}

	private static String blockKey(RocketStack.Section section) {
		return "block.esoterra_core." + switch (section.kind()) {
			case PAD -> "launch_pad";
			case ENGINE -> "rocket_engine";
			case KEROSENE_TANK -> "rocket_kerosene_tank";
			case HYDROGEN_TANK -> "rocket_hydrogen_tank";
			case OXYGEN_TANK -> "rocket_oxygen_tank";
			case DECOUPLER -> "rocket_decoupler";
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
		return is(stack, Chemical.LIQUID_OXYGEN);
	}

	public static boolean isHydrogen(FluidStack stack) {
		return is(stack, Chemical.LIQUID_HYDROGEN);
	}

	private static boolean is(FluidStack stack, Chemical chemical) {
		return !stack.isEmpty() && stack.getFluid().getFluidType() == ModFluids.chemical(chemical).type().get();
	}

	/** Whether a tank of this kind takes this fuel. */
	public static boolean holds(RocketSection.Kind kind, FluidStack stack) {
		return switch (kind) {
			case KEROSENE_TANK -> isKerosene(stack);
			case HYDROGEN_TANK -> isHydrogen(stack);
			case OXYGEN_TANK -> isOxygen(stack);
			default -> false;
		};
	}

	// ------------------------------------------------------------------------------------------------ sync

	public CompoundTag write() {
		CompoundTag tag = new CompoundTag();
		tag.putString("Trip", trip.name());
		tag.putInt("Sections", sections);
		tag.putInt("Engines", engines);
		tag.putInt("KeroseneTanks", keroseneTanks);
		tag.putInt("HydrogenTanks", hydrogenTanks);
		tag.putInt("OxygenTanks", oxygenTanks);
		tag.putInt("Holds", holds);
		tag.putInt("Decouplers", decouplers);
		tag.putDouble("Dry", dry);
		tag.putDouble("Fluid", fluid);
		tag.putDouble("Cargo", cargo);
		tag.putDouble("Crew", crew);
		tag.putDouble("Payload", payload);
		tag.putDouble("Kerosene", kerosene);
		tag.putDouble("Hydrogen", hydrogen);
		tag.putDouble("Oxygen", oxygen);
		tag.putInt("Seats", seats);
		tag.putInt("Seated", seated);
		tag.putInt("Players", players);
		ListTag stageList = new ListTag();
		stages.forEach(s -> stageList.add(s.write()));
		tag.put("Stages", stageList);
		if (forecast.lifts()) {
			CompoundTag f = new CompoundTag();
			f.putBoolean("Enough", forecast.enough());
			f.putDouble("Climb", forecast.climbDeltaV());
			f.putDouble("Crossing", forecast.crossingDeltaV());
			f.putDouble("Landing", forecast.landingDeltaV());
			f.putInt("ClimbTicks", forecast.climbTicks());
			f.putInt("LandingTicks", forecast.landingTicks());
			f.putDouble("Touchdown", forecast.touchdown());
			f.putDouble("Landed", forecast.landedMass());
			f.putInt("Lander", forecast.landingStage());
			f.putIntArray("Drops", forecast.drops());
			ListTag burnt = new ListTag();
			for (double b : forecast.burnt())
				burnt.add(net.minecraft.nbt.DoubleTag.valueOf(b));
			f.put("Burnt", burnt);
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
		s.hydrogenTanks = tag.getInt("HydrogenTanks");
		s.oxygenTanks = tag.getInt("OxygenTanks");
		s.holds = tag.getInt("Holds");
		s.decouplers = tag.getInt("Decouplers");
		s.dry = tag.getDouble("Dry");
		s.fluid = tag.getDouble("Fluid");
		s.cargo = tag.getDouble("Cargo");
		s.crew = tag.getDouble("Crew");
		s.payload = tag.getDouble("Payload");
		s.kerosene = tag.getDouble("Kerosene");
		s.hydrogen = tag.getDouble("Hydrogen");
		s.oxygen = tag.getDouble("Oxygen");
		s.seats = tag.getInt("Seats");
		s.seated = tag.getInt("Seated");
		s.players = tag.getInt("Players");
		tag.getList("Stages", Tag.TAG_COMPOUND).forEach(t -> s.stages.add(StagePlan.read((CompoundTag) t)));
		if (tag.contains("Forecast")) {
			CompoundTag f = tag.getCompound("Forecast");
			ListTag burntList = f.getList("Burnt", Tag.TAG_DOUBLE);
			double[] burnt = new double[burntList.size()];
			for (int i = 0; i < burnt.length; i++)
				burnt[i] = burntList.getDouble(i);
			s.forecast = new RocketPlan.Forecast(true, f.getBoolean("Enough"), f.getDouble("Climb"),
				f.getDouble("Crossing"), f.getDouble("Landing"), f.getInt("ClimbTicks"), f.getInt("LandingTicks"),
				f.getDouble("Touchdown"), f.getDouble("Landed"), f.getInt("Lander"), f.getIntArray("Drops"), burnt);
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
		if (stages.size() > 1)
			tooltip.add(line(lang("stages", stages.size()).withStyle(ChatFormatting.GRAY)));
		tooltip.add(line(fuelLine(keroseneTanks, kerosene, hydrogenTanks, hydrogen, oxygenTanks, oxygen)
			.withStyle(ChatFormatting.GRAY)));
		tooltip.add(line(lang("seats", seated, seats).withStyle(ChatFormatting.GRAY)));
		if (!detailed || !forecast.lifts())
			return;
		if (stages.size() > 1)
			for (int i = 0; i < stages.size(); i++) {
				StagePlan stage = stages.get(i);
				int drop = i < forecast.drops().length ? forecast.drops()[i] : RocketPlan.LANDS;
				MutableComponent when = drop >= 0 ? lang("stage.drops_at", String.format("%.0f", drop / 20.0))
					: lang(drop == RocketPlan.DROPS_IN_CROSSING ? "stage.drops_crossing" : "stage.lands");
				tooltip.add(line(lang("stage", i + 1, lang("fuel." + stage.fuel.name().toLowerCase(Locale.ROOT)),
					stage.fuelTanks(), stage.oxygenTanks, when).withStyle(ChatFormatting.DARK_GRAY)));
			}
		tooltip.add(line(lang("climb", String.format("%.0f", forecast.climbTicks() / 20.0), whole(forecast.climbDeltaV()))
			.withStyle(ChatFormatting.DARK_GRAY)));
		tooltip.add(line(lang("crossing", whole(forecast.crossingDeltaV())).withStyle(ChatFormatting.DARK_GRAY)));
		tooltip.add(line(lang("landing", whole(forecast.landingDeltaV())).withStyle(ChatFormatting.DARK_GRAY)));
		tooltip.add(line(lang("weights", sections, tonnes(dry), tonnes(fluid), tonnes(cargo + crew))
			.withStyle(ChatFormatting.DARK_GRAY)));
	}

	/** What's aboard: each fuel there are tanks for, and how much of it. */
	static MutableComponent fuelLine(int keroseneTanks, double kerosene, int hydrogenTanks, double hydrogen,
		int oxygenTanks, double oxygen) {
		MutableComponent text = Component.empty();
		boolean any = false;
		if (keroseneTanks > 0 || hydrogenTanks == 0) {
			text.append(lang("fuel.kerosene_held", whole(kerosene), keroseneTanks));
			any = true;
		}
		if (hydrogenTanks > 0) {
			if (any)
				text.append(", ");
			text.append(lang("fuel.hydrogen_held", whole(hydrogen), hydrogenTanks));
		}
		text.append(", ");
		text.append(lang("fuel.oxygen_held", whole(oxygen), oxygenTanks));
		return lang("fuel.held", text);
	}

	static String tonnes(double kg) {
		return kg >= 100_000 ? whole(kg / 1000) : String.format("%.1f", kg / 1000);
	}

	static MutableComponent lang(String key, Object... args) {
		return Component.translatable("esoterra_core.goggles.rocket." + key, args);
	}

	static Component line(Component text) {
		return Component.literal("    ").append(text);
	}
}
