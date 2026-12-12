package com.mcremix.gametest;

import static com.mcremix.gametest.EarthsTests.gives;
import static com.mcremix.gametest.EarthsTests.mixing;
import static com.mcremix.gametest.EarthsTests.takes;
import static com.mcremix.gametest.GT.p;
import static com.mcremix.gametest.PowerGridRecipeTests.ours;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import org.patryk3211.powergrid.collections.ModdedBlocks;
import org.patryk3211.powergrid.electricity.GlobalElectricNetworks;
import org.patryk3211.powergrid.electricity.electromagnet.ElectromagnetBlockEntity;
import org.patryk3211.powergrid.electricity.electromagnet.recipe.MagnetizingRecipe;
import org.patryk3211.powergrid.electricity.sim.node.OwnedFloatingNode;
import org.patryk3211.powergrid.electricity.wire.BlockWireEndpoint;
import org.patryk3211.powergrid.kinetics.generator.clutch.GeneratorClutchBlock;
import org.patryk3211.powergrid.kinetics.generator.inductionrotor.CommutatorBlock;
import org.patryk3211.powergrid.kinetics.generator.inductionrotor.CommutatorBlockEntity;
import org.patryk3211.powergrid.kinetics.generator.inductionrotor.InductionRotorBlock;
import org.patryk3211.powergrid.kinetics.generator.inductionrotor.InductionRotorBlockEntity;
import org.patryk3211.powergrid.kinetics.generator.rotor.RotorBehaviour;

import com.mcremix.McRemix;
import com.mcremix.electrolysis.ElectrolyserBlockEntity;
import com.mcremix.fluids.Chemical;
import com.mcremix.gaslamp.GasLampBlock;
import com.mcremix.gaslamp.GasLampBlockEntity;
import com.mcremix.hardmetals.SinteringRecipe;
import com.mcremix.heat.HeatLevel;
import com.mcremix.kiln.KilnProcessing;
import com.mcremix.magnets.FieldMagnetBlock;
import com.mcremix.magnets.FieldMagnetBlockEntity;
import com.mcremix.magnets.MagnetKind;
import com.mcremix.magnets.StrongField;
import com.mcremix.registry.ModEarths;
import com.mcremix.registry.ModHardMetals;
import com.mcremix.registry.ModItems;
import com.mcremix.registry.ModRareEarthUses;
import com.mcremix.registry.ModRareEarths;
import com.mcremix.superconductor.CableTerminationBlock;
import com.mcremix.superconductor.CableTerminationBlockEntity;
import com.mcremix.superconductor.SuperconductingCableBlock;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.processing.basin.BasinRecipe;
import com.simibubi.create.content.processing.recipe.HeatCondition;
import com.simibubi.create.content.processing.recipe.ProcessingRecipe;
import com.simibubi.create.content.processing.sequenced.SequencedAssemblyRecipe;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.tterrag.registrate.util.entry.BlockEntry;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * The rare earths' uses (0.130.0), on the picks of cards 79 to 89: field magnets of neodymium, of neodymium with
 * dysprosium and of samarium-cobalt, giving Power Grid's rotors a field as windings do, weakened by heat and, past
 * their limits, for good, and magnetized only by an Electromagnet drawing 5 A; superconducting cable, whose
 * terminations are one part of the circuit while liquid nitrogen keeps it cold, and part when it runs dry; and the Gas
 * Lamp, whose thoria mantle burns to a glowing ash the first time it lights.
 */
@GameTestHolder(McRemix.ID)
@PrefixGameTestTemplate(false)
public class RareEarthUseTests {

	// ---------------------------------------------------------------- field magnets

	/**
	 * A rotor reads a field magnet facing it as it reads a winding: four neodymium magnets round a rotor give it their
	 * whole field, 14, and two give it half; one facing away gives nothing. A large rotor reads magnets in its ring two
	 * blocks out, three of the twelve giving it a quarter of their field four times over.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 40)
	public static void fieldMagnetsGiveRotorsTheirField(GameTestHelper h) {
		rotor(h, p(3, 3, 3), ModdedBlocks.GENERATOR_INDUCTION_ROTOR.getDefaultState());
		magnet(h, p(3, 2, 3), Direction.UP);
		magnet(h, p(3, 4, 3), Direction.DOWN);
		magnet(h, p(3, 3, 2), Direction.SOUTH);
		magnet(h, p(3, 3, 4), Direction.NORTH);

		rotor(h, p(3, 3, 8), ModdedBlocks.GENERATOR_INDUCTION_ROTOR.getDefaultState());
		magnet(h, p(3, 2, 8), Direction.UP);
		magnet(h, p(3, 3, 7), Direction.SOUTH);
		magnet(h, p(3, 4, 8), Direction.UP);

		rotor(h, p(9, 5, 5), ModdedBlocks.GENERATOR_LARGE_INDUCTION_ROTOR.getDefaultState());
		for (int z = 4; z <= 6; z++)
			magnet(h, p(9, 3, z), Direction.UP);
		magnet(h, p(9, 7, 5), Direction.UP);

		h.runAtTickTime(10, () -> {
			float four = field(h, p(3, 3, 3)), two = field(h, p(3, 3, 8)), large = field(h, p(9, 5, 5));
			h.assertTrue(near(four, 14, 0.4f), "four neodymium magnets round a rotor should give it a field of 14, gave "
				+ four);
			h.assertTrue(near(two, 7, 0.2f), "two facing it should give it half that, and one facing away none: gave "
				+ two);
			h.assertTrue(near(large, 14, 0.4f), "three of a large rotor's twelve should give it 14, and one facing away "
				+ "none: gave " + large);
			h.succeed();
		});
	}

	/**
	 * A generator on field magnets gives a voltage the moment it turns, with nothing to excite it: four neodymium
	 * magnets round its rotor, driven through its clutch at 32 RPM, give 14 times its speed in radians a second, about
	 * 47 V. The same generator with nothing round its rotor gives none. Each drives an Electromagnet, since Power Grid
	 * works out a circuit only once there is something in it.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 400)
	public static void aMagnetGeneratorGivesVoltsAsSoonAsItTurns(GameTestHelper h) {
		generator(h, 3);
		magnet(h, p(3, 2, 3), Direction.UP);
		magnet(h, p(3, 4, 3), Direction.DOWN);
		magnet(h, p(3, 3, 2), Direction.SOUTH);
		magnet(h, p(3, 3, 4), Direction.NORTH);
		generator(h, 8);
		double expected = 14 * 32 * Math.PI / 30;
		h.succeedWhen(() -> {
			double magnets = volts(h, p(2, 3, 3)), bare = volts(h, p(2, 3, 8));
			h.assertTrue(Math.abs(Math.abs(magnets) - expected) < expected * 0.1, "at 32 RPM the magnet generator should give about "
				+ Math.round(expected) + " V, gives " + magnets + " (" + generatorState(h, 3) + ")");
			h.assertTrue(Math.abs(bare) < 0.01, "a generator with nothing round its rotor should give nothing, gives " + bare);
		});
	}

	/**
	 * Warmth weakens a magnet's field and cooling gives it back; past its kind's limit, what it loses stays lost. At
	 * 150 °C neodymium loses about 30% for good, while dysprosium keeps all its neodymium's magnetism, as samarium-cobalt
	 * does at 250 °C.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 40)
	public static void heatTakesAMagnetsFieldForGoodPastItsLimit(GameTestHelper h) {
		magnet(h, p(2, 2, 2), ModRareEarthUses.NEODYMIUM_FIELD_MAGNET, Direction.NORTH);
		magnet(h, p(4, 2, 2), ModRareEarthUses.NEODYMIUM_DYSPROSIUM_FIELD_MAGNET, Direction.NORTH);
		magnet(h, p(6, 2, 2), ModRareEarthUses.SAMARIUM_COBALT_FIELD_MAGNET, Direction.NORTH);
		h.runAtTickTime(5, () -> {
			magnetAt(h, p(2, 2, 2)).setTemperature(150);
			magnetAt(h, p(4, 2, 2)).setTemperature(150);
			magnetAt(h, p(6, 2, 2)).setTemperature(250);
		});
		float lost = MagnetKind.NEODYMIUM.lastingShare(150);
		h.runAtTickTime(7, () -> {
			FieldMagnetBlockEntity nd = magnetAt(h, p(2, 2, 2)), dy = magnetAt(h, p(4, 2, 2)), sm = magnetAt(h, p(6, 2, 2));
			h.assertTrue(near(nd.magnetization(), lost, 0.01f), "neodymium at 150 °C should keep " + lost
				+ " of its magnetization, keeps " + nd.magnetization());
			h.assertTrue(dy.magnetization() == 1 && sm.magnetization() == 1,
				"with dysprosium at 150 °C and samarium-cobalt at 250 °C they should keep it all");
			h.assertTrue(near(dy.field().get(), 13.5f * (1 - 0.0011f * 130), 0.1f),
				"with dysprosium at 150 °C it should give a little less field while it's warm, gives " + dy.field().get());
			h.assertTrue(near(sm.field().get(), 11.5f * (1 - 0.0003f * 230), 0.1f),
				"samarium-cobalt at 250 °C should give a little less field while it's warm, gives " + sm.field().get());
			for (FieldMagnetBlockEntity magnet : List.of(nd, dy, sm))
				magnet.setTemperature(20);
		});
		h.runAtTickTime(10, () -> {
			FieldMagnetBlockEntity nd = magnetAt(h, p(2, 2, 2));
			h.assertTrue(near(nd.magnetization(), lost, 0.01f) && near(nd.field().get(), 14 * lost, 0.15f),
				"cool again, neodymium should keep only what it had left, a field of " + 14 * lost + ", gives "
					+ nd.field().get());
			h.assertTrue(near(magnetAt(h, p(4, 2, 2)).field().get(), 13.5f, 0.05f)
				&& near(magnetAt(h, p(6, 2, 2)).field().get(), 11.5f, 0.05f),
				"cool again, the other two should give their whole field");
			h.succeed();
		});
	}

	/**
	 * Anything hot beside a magnet warms it: beside a basin of lava, a neodymium magnet soon passes 80 °C and loses some
	 * of its magnetism, while a samarium-cobalt one on the basin's other side, as hot, keeps all of its.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 600)
	public static void aMagnetBesideSomethingHotWarms(GameTestHelper h) {
		h.setBlock(p(4, 2, 3), AllBlocks.BASIN.getDefaultState());
		h.getBlockEntity(p(4, 2, 3)).getCapability(ForgeCapabilities.FLUID_HANDLER, Direction.UP).orElseThrow(
			IllegalStateException::new).fill(new FluidStack(Fluids.LAVA, 1000), FluidAction.EXECUTE);
		magnet(h, p(3, 2, 3), ModRareEarthUses.NEODYMIUM_FIELD_MAGNET, Direction.WEST);
		magnet(h, p(5, 2, 3), ModRareEarthUses.SAMARIUM_COBALT_FIELD_MAGNET, Direction.EAST);
		h.succeedWhen(() -> {
			FieldMagnetBlockEntity nd = magnetAt(h, p(3, 2, 3)), sm = magnetAt(h, p(5, 2, 3));
			h.assertTrue(nd.magnetization() < 0.9f, "beside lava neodymium should pass 80 °C and lose its magnetism, at "
				+ nd.temperature() + " °C it keeps " + nd.magnetization());
			h.assertTrue(sm.temperature() > 90 && sm.magnetization() == 1, "samarium-cobalt should warm as much and keep "
				+ "it all, at " + sm.temperature() + " °C it keeps " + sm.magnetization());
		});
	}

	/**
	 * Broken, a weakened magnet keeps what it has left on its item, and set down again it has that much; a magnet with
	 * all of it drops as a plain item that stacks with new ones.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 20)
	public static void aBrokenMagnetKeepsWhatItHasLeft(GameTestHelper h) {
		magnet(h, p(2, 2, 2), Direction.NORTH);
		magnet(h, p(4, 2, 2), Direction.NORTH);
		h.runAtTickTime(3, () -> {
			magnetAt(h, p(2, 2, 2)).setMagnetization(0.4f);
			ItemStack pick = new ItemStack(Items.IRON_PICKAXE);
			List<ItemStack> weak = GT.breakWith(h, p(2, 2, 2), pick), full = GT.breakWith(h, p(4, 2, 2), pick);
			h.assertTrue(weak.size() == 1 && near(FieldMagnetBlock.magnetization(weak.get(0)), 0.4f, 0.001f),
				"a weakened magnet should drop keeping 40% of its magnetization, dropped " + weak);
			h.assertTrue(full.size() == 1 && ItemStack.isSameItemSameTags(full.get(0),
				ModRareEarthUses.NEODYMIUM_FIELD_MAGNET.asStack()), "a whole magnet should drop as a plain item, dropped "
					+ full);
			GT.click(h, GT.player(h, p(6, 2, 4)), p(6, 1, 2), Direction.UP, 0, weak.get(0));
			h.assertTrue(h.getBlockState(p(6, 2, 2)).is(ModRareEarthUses.NEODYMIUM_FIELD_MAGNET.get())
				&& near(magnetAt(h, p(6, 2, 2)).magnetization(), 0.4f, 0.001f), "set down again it should have 40% left");
			h.succeed();
		});
	}

	/**
	 * Power Grid's Electromagnet magnetizes a rare-earth magnet only drawing 5 A or more: at 45 V, 3 A through its 15
	 * ohms, it magnetizes steel but leaves the magnet be; at 90 V it magnetizes it, and leaves one that has all its
	 * magnetization be.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 400)
	public static void onlyAStrongFieldMagnetizesAMagnet(GameTestHelper h) {
		BlockPos weakAt = p(3, 3, 3), strongAt = p(8, 3, 3);
		for (BlockPos at : List.of(weakAt, strongAt))
			h.setBlock(at, ModdedBlocks.ELECTROMAGNET.getDefaultState());
		ElectrolysisTests.source(h, p(3, 2, 6), 45);
		ElectrolysisTests.source(h, p(8, 2, 6), 90);
		for (BlockPos at : List.of(weakAt, strongAt)) {
			ElectrolysisTests.wire(h, at.offset(0, -1, 3), 0, at, 0);
			ElectrolysisTests.wire(h, at.offset(0, -1, 3), 1, at, 1);
		}
		ItemStack unmagnetized = FieldMagnetBlock.setMagnetization(ModRareEarthUses.NEODYMIUM_FIELD_MAGNET.asStack(), 0);
		h.runAtTickTime(20, () -> {
			ElectromagnetBlockEntity weak = electromagnet(h, weakAt), strong = electromagnet(h, strongAt);
			h.assertTrue(weak.getFieldStrength() > 0.25f && weak.getFieldStrength() < StrongField.FIELD,
				"at 45 V the Electromagnet should work, but below the strong field: " + weak.getFieldStrength());
			h.assertTrue(weak.getRecipe(ModItems.STEEL_INGOT.asStack()).isPresent(), "at 45 V it should magnetize steel");
			h.assertTrue(weak.getRecipe(unmagnetized).isEmpty(), "at 45 V it should leave a rare-earth magnet be");
			h.assertTrue(strong.getRecipe(unmagnetized).isPresent(), "at 90 V it should take a rare-earth magnet");
			h.assertTrue(strong.getRecipe(ModRareEarthUses.NEODYMIUM_FIELD_MAGNET.asStack()).isEmpty(),
				"it should leave a magnet that has all its magnetization be");
			for (BlockPos at : List.of(weakAt, strongAt)) {
				Vec3 under = h.absoluteVec(Vec3.atBottomCenterOf(at.below()));
				ItemEntity item = new ItemEntity(h.getLevel(), under.x, under.y + 0.1, under.z, unmagnetized.copy());
				item.setDeltaMovement(Vec3.ZERO);
				h.getLevel().addFreshEntity(item);
			}
		});
		h.succeedWhen(() -> {
			List<ItemEntity> strong = magnetsUnder(h, strongAt), weak = magnetsUnder(h, weakAt);
			h.assertTrue(strong.size() == 1 && FieldMagnetBlock.magnetization(strong.get(0).getItem()) >= 0.995f,
				"at 90 V the magnet should come out magnetized: " + strong.stream().map(e -> e.getItem()).toList());
			h.assertTrue(weak.size() == 1 && FieldMagnetBlock.magnetization(weak.get(0).getItem()) <= 0.005f,
				"at 45 V it should stay unmagnetized");
		});
	}

	// ---------------------------------------------------------------- superconducting cable

	/**
	 * Cable laid between two terminations joins them, its ends showing ports. Liquid nitrogen piped into one, and
	 * nothing else, cools the cable in five seconds: then the far termination is one with the near one, and an
	 * Electrolyser wired to it runs off a source wired to the near one. The cable boils its nitrogen off as it goes; run
	 * dry, it quenches, and the terminations part.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 300)
	public static void aColdCableJoinsItsTerminations(GameTestHelper h) {
		BlockPos near = p(2, 2, 4), far = p(6, 2, 4), cellAt = p(6, 2, 7);
		h.setBlock(near, ModRareEarthUses.CABLE_TERMINATION.getDefaultState());
		h.setBlock(far, ModRareEarthUses.CABLE_TERMINATION.getDefaultState());
		for (int x = 3; x <= 5; x++)
			placeUpdated(h, p(x, 2, 4), ModRareEarthUses.SUPERCONDUCTING_CABLE.getDefaultState());
		ElectrolysisTests.basin(h, p(7, 2, 7), Chemical.SALT_WATER.stack(1000));
		ElectrolyserBlockEntity cell = ElectrolysisTests.electrolyser(h, cellAt, Direction.EAST);
		ElectrolysisTests.feed(h, cellAt, ElectrolysisTests.electrode(), ElectrolysisTests.electrode());
		ElectrolysisTests.source(h, p(2, 2, 1), ElectrolysisTests.VOLTS);
		ElectrolysisTests.wire(h, p(2, 2, 1), 0, near, 0);
		ElectrolysisTests.wire(h, p(2, 2, 1), 1, near, 1);
		ElectrolysisTests.wire(h, far, 0, cellAt, 0);
		ElectrolysisTests.wire(h, far, 1, cellAt, 1);

		h.runAtTickTime(5, () -> {
			h.assertTrue(h.getBlockState(near).getValue(CableTerminationBlock.PORTS.get(Direction.EAST))
				&& h.getBlockState(far).getValue(CableTerminationBlock.PORTS.get(Direction.WEST))
				&& !h.getBlockState(near).getValue(CableTerminationBlock.PORTS.get(Direction.NORTH)),
				"each termination should show a port only where the cable joins it");
			BlockState cable = h.getBlockState(p(4, 2, 4));
			h.assertTrue(cable.getValue(SuperconductingCableBlock.SIDES.get(Direction.EAST))
				&& cable.getValue(SuperconductingCableBlock.SIDES.get(Direction.WEST))
				&& !cable.getValue(SuperconductingCableBlock.SIDES.get(Direction.UP)), "the cable should run east-west");
			IFluidHandler port = port(h, near, Direction.NORTH);
			h.assertTrue(port.fill(new FluidStack(Fluids.WATER, 100), FluidAction.SIMULATE) == 0,
				"a termination should take nothing but liquid nitrogen");
			h.assertFalse(h.getBlockEntity(near).getCapability(ForgeCapabilities.FLUID_HANDLER, Direction.UP).isPresent(),
				"its top is its bushings, with no port");
			h.assertTrue(port.fill(Chemical.LIQUID_NITROGEN.stack(1000), FluidAction.EXECUTE) == 1000,
				"it should take a bucket of liquid nitrogen");
			h.assertTrue(port.drain(100, FluidAction.SIMULATE).isEmpty(), "nothing should draw it back out");
		});
		h.runAtTickTime(60, () -> {
			h.assertFalse(termination(h, far).cold(), "the cable should take five seconds to cool");
			h.assertTrue(Math.abs(cell.amps()) < 1, "while it's warm nothing should reach the far termination, "
				+ cell.amps() + " A did");
		});
		h.runAtTickTime(170, () -> {
			CableTerminationBlockEntity a = termination(h, near), b = termination(h, far);
			h.assertTrue(a.cold() && b.cold() && h.getBlockState(far).getValue(CableTerminationBlock.COLD),
				"the cable should be cold by now");
			h.assertTrue(h.absolutePos(near).equals(b.main()) && a.main() == null
				&& a.linked().equals(Set.of(h.absolutePos(far))) && b.linked().isEmpty(),
				"the far termination should be one with the near one, which leads, the further west");
			h.assertTrue(Math.abs(cell.amps()) > 20, "an Electrolyser on the far termination should run off the source "
				+ "on the near one, " + cell.amps() + " A did (" + cell.status() + ")");
			int left = a.coolant().getFluidAmount();
			h.assertTrue(left < 1000 && left > 1000 - 30, "the cable should boil 2.1 mB a second off, leaving "
				+ left + " mB after about eight seconds");
			a.coolant().drain(CableTerminationBlockEntity.CAPACITY, FluidAction.EXECUTE);
		});
		h.runAtTickTime(230, () -> {
			CableTerminationBlockEntity b = termination(h, far);
			h.assertTrue(!b.cold() && b.main() == null && !h.getBlockState(far).getValue(CableTerminationBlock.COLD)
				&& termination(h, near).linked().isEmpty(), "run dry, the cable should quench and the terminations part");
			h.assertTrue(Math.abs(cell.amps()) < 1, "quenched, nothing should reach the far termination, " + cell.amps()
				+ " A did");
			h.succeed();
		});
	}

	/**
	 * Breaking a termination on a cold cable takes the leader's links to it away first, and the cable goes on cold
	 * between the rest: three terminations, the other two linked to the near one, which leads; the middle one broken,
	 * the near one links only the far one, still cold, with no Power Grid wire left on the broken one's terminals.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 260)
	public static void breakingATerminationOnAColdCableLeavesTheRestJoined(GameTestHelper h) {
		BlockPos near = p(2, 2, 4), middle = p(4, 2, 5), far = p(6, 2, 4);
		for (BlockPos at : List.of(near, middle, far))
			h.setBlock(at, ModRareEarthUses.CABLE_TERMINATION.getDefaultState());
		for (int x = 3; x <= 5; x++)
			placeUpdated(h, p(x, 2, 4), ModRareEarthUses.SUPERCONDUCTING_CABLE.getDefaultState());
		h.runAtTickTime(5, () -> {
			for (BlockPos at : List.of(near, far))
				port(h, at, Direction.NORTH).fill(Chemical.LIQUID_NITROGEN.stack(1000), FluidAction.EXECUTE);
		});
		List<OwnedFloatingNode> brokenNodes = new ArrayList<>();
		h.runAtTickTime(150, () -> {
			CableTerminationBlockEntity a = termination(h, near);
			h.assertTrue(a.cold() && a.linked().equals(Set.of(h.absolutePos(middle), h.absolutePos(far))),
				"cold, the near termination should link the other two, links " + a.linked());
			for (int terminal = 0; terminal < 2; terminal++)
				brokenNodes.add(new BlockWireEndpoint(h.absolutePos(middle), terminal).getNode(h.getLevel()));
			h.getLevel().destroyBlock(h.absolutePos(middle), false);
			h.assertTrue(a.linked().equals(Set.of(h.absolutePos(far))) || a.linked().isEmpty(),
				"broken, the middle termination should be linked no more, links " + a.linked());
		});
		h.runAtTickTime(200, () -> {
			CableTerminationBlockEntity a = termination(h, near), c = termination(h, far);
			h.assertTrue(a.cold() && c.cold() && a.linked().equals(Set.of(h.absolutePos(far))),
				"the other two should stay cold and linked, links " + a.linked());
			var graph = GlobalElectricNetworks.getWorldNetworks(h.getLevel()).globalGraph;
			for (var node : brokenNodes)
				h.assertTrue(node == null || graph.getWires(node).isEmpty(),
					"no wire should be left on the broken termination's terminals: " + graph.getWires(node));
			h.succeed();
		});
	}

	// ---------------------------------------------------------------- the gas lamp

	/**
	 * A Gas Lamp burns the gas piped into its stem and nothing else, a mB at a time: bare, its flame gives light 8. A
	 * mantle goes on by hand and, lit, burns to its ash in two seconds, which glows at light 15. Broken, a lamp gives
	 * back a mantle not yet burnt, but a burnt one crumbles. A redstone signal shuts its gas off. A lamp hanging from a
	 * block takes its gas from above.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 120)
	public static void aGasLampsMantleBurnsToAGlowingAsh(GameTestHelper h) {
		BlockPos lit = p(2, 2, 2), unlit = p(5, 2, 2), shut = p(8, 2, 2), hanging = p(11, 3, 2);
		for (BlockPos at : List.of(lit, unlit, shut))
			h.setBlock(at, ModRareEarthUses.GAS_LAMP.getDefaultState());
		h.setBlock(shut.east(), Blocks.REDSTONE_BLOCK);
		h.setBlock(hanging.above(), Blocks.STONE);
		h.setBlock(hanging, ModRareEarthUses.GAS_LAMP.getDefaultState().setValue(GasLampBlock.HANGING, true));
		IFluidHandler stem = port(h, lit, Direction.DOWN);
		h.assertTrue(stem.fill(new FluidStack(Fluids.WATER, 10), FluidAction.SIMULATE) == 0,
			"a lamp should take no water");
		h.assertFalse(h.getBlockEntity(lit).getCapability(ForgeCapabilities.FLUID_HANDLER, Direction.NORTH).isPresent(),
			"a standing lamp should take gas through its foot alone");
		h.assertTrue(stem.fill(Chemical.HYDROGEN.stack(10), FluidAction.EXECUTE) == 10, "it should take hydrogen");
		port(h, shut, Direction.DOWN).fill(Chemical.FUEL_GAS.stack(10), FluidAction.EXECUTE);
		h.assertFalse(h.getBlockEntity(hanging).getCapability(ForgeCapabilities.FLUID_HANDLER, Direction.DOWN).isPresent(),
			"a hanging lamp should take no gas from below");
		port(h, hanging, Direction.UP).fill(Chemical.ETHYLENE.stack(10), FluidAction.EXECUTE);

		h.runAtTickTime(3, () -> {
			h.assertTrue(light(h, lit) == GasLampBlock.BARE_LIGHT && light(h, hanging) == GasLampBlock.BARE_LIGHT,
				"lit and bare, a lamp should give light 8, standing or hanging");
			h.assertTrue(((GasLampBlockEntity) h.getBlockEntity(lit)).gas().getFluidAmount() == 9,
				"lighting should draw a mB of gas");
			h.assertTrue(light(h, unlit) == 0 && light(h, shut) == 0, "with no gas, or its valve shut by a redstone "
				+ "signal, it should give no light");
			h.assertTrue(((GasLampBlockEntity) h.getBlockEntity(shut)).gas().getFluidAmount() == 10,
				"shut off, it should burn none of its gas");
			ItemStack mantles = ModRareEarthUses.GAS_MANTLE.asStack(2);
			var player = GT.player(h, p(3, 2, 5));
			GT.click(h, player, lit, Direction.SOUTH, .5, mantles);
			GT.click(h, player, unlit, Direction.SOUTH, .5, mantles);
			h.assertTrue(mantles.isEmpty() && h.getBlockState(lit).getValue(GasLampBlock.MANTLE) == GasLampBlock.Mantle.NEW
				&& h.getBlockState(unlit).getValue(GasLampBlock.MANTLE) == GasLampBlock.Mantle.NEW,
				"a mantle should go on each lamp by hand");
			h.setBlock(shut.east(), Blocks.AIR);
		});
		h.runAtTickTime(10, () -> h.assertTrue(light(h, shut) == GasLampBlock.BARE_LIGHT,
			"with the signal gone it should light"));
		h.runAtTickTime(3 + GasLampBlockEntity.BURN_OFF + 5, () -> {
			h.assertTrue(h.getBlockState(lit).getValue(GasLampBlock.MANTLE) == GasLampBlock.Mantle.ASH
				&& light(h, lit) == GasLampBlock.MANTLE_LIGHT, "lit, the mantle should burn to an ash glowing at light 15");
			h.assertTrue(h.getBlockState(unlit).getValue(GasLampBlock.MANTLE) == GasLampBlock.Mantle.NEW,
				"unlit, the mantle should stay as it went on");
			ItemStack pick = new ItemStack(Items.IRON_PICKAXE);
			List<ItemStack> burnt = GT.breakWith(h, lit, pick), fresh = GT.breakWith(h, unlit, pick);
			h.assertTrue(burnt.size() == 1 && burnt.get(0).is(ModRareEarthUses.GAS_LAMP.asItem()),
				"broken, a lamp should lose its burnt mantle, dropped " + burnt);
			h.assertTrue(fresh.size() == 2 && fresh.stream().anyMatch(s -> s.is(ModRareEarthUses.GAS_MANTLE.get())),
				"and give back one not yet burnt, dropped " + fresh);
			h.setBlock(hanging.above(), Blocks.AIR);
			h.assertTrue(h.getBlockState(hanging).isAir(), "a hanging lamp should fall with what holds it");
			h.succeed();
		});
	}

	// ---------------------------------------------------------------- how they're made

	/**
	 * The magnets: an alloy melted Blazing, burst to powder by hydrogen, pressed onto a steel sheet, sintered into a
	 * magnet with no magnetization yet, and magnetized by the strong field. YBCO: yttria, barium carbonate and copper
	 * oxide, one, two and three, fired in oxygen; laid on nickel tape under silver, wound round copper and sealed in
	 * aluminium as cable. The mantle: stockings soaked in thorium and cerium nitrates.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 20)
	public static void theRareEarthUsesAreMadeAsRealOnesAre(GameTestHelper h) {
		BasinRecipe alloy = mixing(h, "neodymium_magnet_alloy");
		h.assertTrue(takes(alloy, ModRareEarths.NEODYMIUM_INGOT.get()) && takes(alloy, ModEarths.BORON.get())
			&& takes(alloy, Items.IRON_INGOT) && alloy.getRequiredHeat() == HeatCondition.SUPERHEATED
			&& gives(alloy, ModRareEarthUses.NEODYMIUM_MAGNET_ALLOY.get()), "neodymium, iron and boron should melt "
				+ "Blazing into the magnet alloy");
		h.assertTrue(takes(mixing(h, "neodymium_dysprosium_magnet_alloy"), ModRareEarths.get("dysprosium_button")),
			"dysprosium should go into the hot-running alloy");
		BasinRecipe samarium = mixing(h, "samarium_cobalt_magnet_alloy");
		h.assertTrue(takes(samarium, ModRareEarths.get("samarium_crystal")) && takes(samarium,
			ModHardMetals.COBALT_POWDER.get()) && takes(samarium, ModRareEarths.ZIRCONIUM_NUGGET.get()),
			"samarium, cobalt and a little zirconium should make samarium-cobalt");
		String[] kinds = { "neodymium", "neodymium_dysprosium", "samarium_cobalt" };
		for (String kind : kinds) {
			BasinRecipe powder = mixing(h, kind + "_magnet_powder");
			h.assertTrue(takes(powder, Chemical.HYDROGEN.stack(50)), "hydrogen should burst " + kind + " alloy to powder");
			var pressed = (ProcessingRecipe<?>) ours(h, "compacting/pressed_" + kind + "_magnet");
			h.assertTrue(takes(pressed, ModItems.STEEL_SHEET.get()), kind + " powder should be pressed onto a steel sheet");
			ItemStack sintered = ((SinteringRecipe) ours(h, "sintering/" + kind + "_field_magnet")).result();
			h.assertTrue(sintered.is(BuiltInRegistries.ITEM.get(McRemix.asResource(kind + "_field_magnet")))
				&& FieldMagnetBlock.magnetization(sintered) == 0, "a sintered " + kind + " magnet should have no "
					+ "magnetization yet, " + sintered.getTag());
			h.assertTrue(StrongField.needs((MagnetizingRecipe) ours(h, "magnetization/" + kind + "_field_magnet")),
				"magnetizing a " + kind + " magnet should take the strong field");
		}
		h.assertFalse(StrongField.needs((MagnetizingRecipe) ours(h, "magnetization/magnet")),
			"magnetizing steel should not");

		h.assertTrue(gives((ProcessingRecipe<?>) ours(h, "boiling/yttria"), ModRareEarthUses.YTTRIA.get()),
			"yttrium liquor should boil down to yttria");
		BasinRecipe witherite = mixing(h, "barium_carbonate");
		h.assertTrue(takes(witherite, ModEarths.BARIUM_SULFIDE.get()) && takes(witherite, ModItems.SODA_ASH.get()),
			"barium sulfide and soda ash should make barium carbonate");
		KilnProcessing oxide = KilnProcessing.find(h.getLevel(), new ItemStack(Items.COPPER_INGOT)).orElseThrow();
		h.assertTrue(oxide.result().is(ModRareEarthUses.COPPER_OXIDE.get()) && oxide.minHeat() == HeatLevel.HOT,
			"copper should fire Hot to its oxide");
		BasinRecipe blend = mixing(h, "ybco_blend");
		h.assertTrue(blend.getIngredients().stream().filter(i -> i.test(ModRareEarthUses.YTTRIA.asStack())).count() == 1
			&& blend.getIngredients().stream().filter(i -> i.test(ModRareEarthUses.BARIUM_CARBONATE.asStack())).count() == 2
			&& blend.getIngredients().stream().filter(i -> i.test(ModRareEarthUses.COPPER_OXIDE.asStack())).count() == 3,
			"the blend should be one, two, three");
		BasinRecipe ybco = mixing(h, "ybco");
		h.assertTrue(takes(ybco, Chemical.OXYGEN.stack(100)) && ybco.getRequiredHeat() == HeatCondition.HEATED,
			"the blend should be fired in oxygen");
		var tape = (SequencedAssemblyRecipe) ours(h, "sequenced_assembly/superconducting_tape");
		h.assertTrue(tape.getIngredient().test(ModHardMetals.NICKEL_SHEET.asStack()),
			"tape should be laid on nickel sheet");
		h.assertTrue(PowerGridRecipeTests.takes(ours(h, "coiling/superconducting_cable_core"),
			ModRareEarthUses.SUPERCONDUCTING_TAPE.asStack()), "the core should be wound of tape");
		h.assertTrue(PowerGridRecipeTests.takes(ours(h, "vacuum_sealing/superconducting_cable"),
			ModItems.ALUMINIUM_SHEET.asStack()), "the cable should be sealed in aluminium");

		Item aluminium = ModItems.ALUMINIUM_SHEET.get(), connector = ModdedBlocks.HEAVY_WIRE_CONNECTOR.asItem(),
			cable = ModRareEarthUses.SUPERCONDUCTING_CABLE.asItem();
		h.assertTrue(GT.craft(h, connector, null, connector, aluminium, cable, aluminium, aluminium, aluminium, aluminium)
			.is(ModRareEarthUses.CABLE_TERMINATION.asItem()), "a termination should be crafted round a cable's end");
		h.assertTrue(GT.craftInInventory(h, Items.STRING, Items.STRING).is(ModRareEarthUses.MANTLE_STOCKING.get()),
			"two string should knit a stocking");
		BasinRecipe mantle = mixing(h, "gas_mantle");
		h.assertTrue(takes(mantle, ModRareEarths.THORIUM_HYDROXIDE.get()) && takes(mantle,
			ModRareEarths.CERIC_HYDROXIDE.get()) && takes(mantle, Chemical.NITRIC_ACID.stack(100)),
			"stockings should be soaked in thorium and cerium nitrates");
		Item brass = AllItems.BRASS_SHEET.get(), pane = Items.GLASS_PANE, nugget = AllItems.BRASS_NUGGET.get();
		h.assertTrue(GT.craft(h, null, brass, null, pane, null, pane, nugget, AllBlocks.FLUID_PIPE.asItem(), nugget)
			.is(ModRareEarthUses.GAS_LAMP.asItem()), "a gas lamp should be crafted of brass, glass and a pipe");
		h.assertTrue(BuiltInRegistries.FLUID.getTag(GasLampBlockEntity.GASES).map(tag -> tag.size()).orElse(0) == 4,
			"a lamp should burn fuel gas, methane, hydrogen and ethylene");
		h.succeed();
	}

	// ---------------------------------------------------------------- helpers

	/** A rotor along x at {@code rel}. */
	private static void rotor(GameTestHelper h, BlockPos rel, BlockState state) {
		h.setBlock(rel, state.setValue(InductionRotorBlock.AXIS, Direction.Axis.X));
	}

	/** A neodymium field magnet at {@code rel} facing {@code facing}. */
	private static void magnet(GameTestHelper h, BlockPos rel, Direction facing) {
		magnet(h, rel, ModRareEarthUses.NEODYMIUM_FIELD_MAGNET, facing);
	}

	private static void magnet(GameTestHelper h, BlockPos rel, BlockEntry<FieldMagnetBlock> kind, Direction facing) {
		h.setBlock(rel, kind.getDefaultState().setValue(FieldMagnetBlock.FACING, facing));
	}

	private static FieldMagnetBlockEntity magnetAt(GameTestHelper h, BlockPos rel) {
		return (FieldMagnetBlockEntity) h.getBlockEntity(rel);
	}

	private static float field(GameTestHelper h, BlockPos rel) {
		return ((InductionRotorBlockEntity) h.getBlockEntity(rel)).totalField.get();
	}

	/**
	 * A generator along x at {@code z}, a block up: its commutator at x 2, a rotor at x 3, its clutch at x 4 and a creative
	 * motor driving it at 32 RPM from x 5.
	 */
	private static void generator(GameTestHelper h, int z) {
		h.setBlock(p(2, 3, z), ModdedBlocks.GENERATOR_COMMUTATOR.getDefaultState()
			.setValue(CommutatorBlock.HORIZONTAL_FACING, Direction.EAST));
		rotor(h, p(3, 3, z), ModdedBlocks.GENERATOR_INDUCTION_ROTOR.getDefaultState());
		h.setBlock(p(4, 3, z), ModdedBlocks.GENERATOR_CLUTCH.getDefaultState()
			.setValue(BlockStateProperties.FACING, Direction.EAST).setValue(GeneratorClutchBlock.POWERED, false));
		GT.motor(h, p(5, 3, z), Direction.WEST, 32);
		// its load: an Electromagnet beside the commutator
		h.setBlock(p(1, 3, z), ModdedBlocks.ELECTROMAGNET.getDefaultState());
		ElectrolysisTests.wire(h, p(2, 3, z), 0, p(1, 3, z), 0);
		ElectrolysisTests.wire(h, p(2, 3, z), 1, p(1, 3, z), 1);
	}

	/** What a test's generator at {@code z} is doing, for a failure's message. */
	private static String generatorState(GameTestHelper h, int z) {
		var commutator = (CommutatorBlockEntity) h.getBlockEntity(p(2, 3, z));
		var rotor = BlockEntityBehaviour.get(h.getBlockEntity(p(3, 3, z)), RotorBehaviour.TYPE);
		return "source " + (commutator.getAssemblySource() != null) + ", rotor at " + (rotor == null ? "none"
			: rotor.getAngularVelocity() + " RPM of " + rotor.getControllerOrThis().getPos()) + ", its field "
			+ field(h, p(3, 3, z)) + ", clutch at " + ((KineticBlockEntity) h.getBlockEntity(p(4, 3, z))).getSpeed();
	}

	/** The voltage a generator's commutator makes. */
	private static double volts(GameTestHelper h, BlockPos rel) {
		var source = ((CommutatorBlockEntity) h.getBlockEntity(rel)).getAssemblySource();
		return source == null ? 0 : source.getVoltage();
	}

	private static ElectromagnetBlockEntity electromagnet(GameTestHelper h, BlockPos rel) {
		return (ElectromagnetBlockEntity) h.getBlockEntity(rel);
	}

	/** The field magnets lying under the Electromagnet at {@code rel}. */
	private static List<ItemEntity> magnetsUnder(GameTestHelper h, BlockPos rel) {
		return h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(h.absolutePos(rel.below())).inflate(0.5),
			e -> e.getItem().is(ModRareEarthUses.NEODYMIUM_FIELD_MAGNET.asItem()));
	}

	/** A block set as one placed by hand is, joined to what is beside it. */
	private static void placeUpdated(GameTestHelper h, BlockPos rel, BlockState state) {
		h.setBlock(rel, Block.updateFromNeighbourShapes(state, h.getLevel(), h.absolutePos(rel)));
	}

	private static CableTerminationBlockEntity termination(GameTestHelper h, BlockPos rel) {
		return (CableTerminationBlockEntity) h.getBlockEntity(rel);
	}

	private static IFluidHandler port(GameTestHelper h, BlockPos rel, Direction side) {
		return h.getBlockEntity(rel).getCapability(ForgeCapabilities.FLUID_HANDLER, side)
			.orElseThrow(() -> new IllegalStateException("no fluid port on the " + side + " of " + rel));
	}

	private static int light(GameTestHelper h, BlockPos rel) {
		return h.getBlockState(rel).getLightEmission(h.getLevel(), h.absolutePos(rel));
	}

	private static boolean near(float value, float expected, float within) {
		return Math.abs(value - expected) <= within;
	}
}
