package com.mcremix.gametest;

import static com.mcremix.gametest.EarthsTests.gives;
import static com.mcremix.gametest.EarthsTests.takes;
import static com.mcremix.gametest.GT.p;
import static com.mcremix.gametest.PowerGridRecipeTests.ours;

import java.util.ArrayList;
import java.util.List;

import org.patryk3211.powergrid.electricity.creative.CreativeSourceBlockEntity;

import com.mcremix.McRemix;
import com.mcremix.flow.FlowCellBlock;
import com.mcremix.flow.FlowCellBlockEntity;
import com.mcremix.fluids.Chemical;
import com.mcremix.registry.ModCar;
import com.mcremix.registry.ModItems;
import com.mcremix.registry.ModRefinery;
import com.mcremix.registry.ModRefineryUses;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.processing.recipe.ProcessingRecipe;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * The vanadium flow battery (0.125.0, cards 41 to 43): its electrolyte stirred up in a vat; a Flow Cell between two
 * tanks of it holding 120 Wh a bucket on each side, the smaller side counting, and nothing with a tank missing or
 * empty; cells on the same tanks drawing on one charge, and a tank between two pairs halving its electrolyte between
 * them; its sight glasses a fifth of its charge at a time; and power in and out of it through a circuit.
 */
@GameTestHolder(McRemix.ID)
@PrefixGameTestTemplate(false)
public class FlowBatteryTests {
	/** What a bucket of electrolyte holds, on each side: 120 Wh. */
	private static final double BUCKET = 120 * 3600;

	/**
	 * A Flow Cell at {@code at} facing north, so its negative side is east and its positive west, with a tank of
	 * Create's on each side holding {@code negative} and {@code positive} mB of electrolyte ({@code -1}: no tank).
	 */
	static FlowCellBlockEntity cell(GameTestHelper h, BlockPos at, int negative, int positive) {
		h.setBlock(at, ModRefineryUses.FLOW_CELL.getDefaultState());
		if (negative >= 0)
			tank(h, at.east(), negative);
		if (positive >= 0)
			tank(h, at.west(), positive);
		return cellAt(h, at);
	}

	static void tank(GameTestHelper h, BlockPos at, int electrolyte) {
		h.setBlock(at, AllBlocks.FLUID_TANK.get());
		if (electrolyte > 0)
			FluidPartTests.fill(h, at, Chemical.VANADIUM_ELECTROLYTE.fluid(), electrolyte);
	}

	static FlowCellBlockEntity cellAt(GameTestHelper h, BlockPos at) {
		if (h.getBlockEntity(at) instanceof FlowCellBlockEntity cell)
			return cell;
		throw new GameTestAssertException("no Flow Cell at " + at);
	}

	static int shown(GameTestHelper h, BlockPos at) {
		return h.getBlockState(at).getValue(FlowCellBlock.CHARGE);
	}

	static String goggles(FlowCellBlockEntity cell) {
		List<Component> lines = new ArrayList<>();
		cell.addToGoggleTooltip(lines, false);
		return Keys.of(lines);
	}

	private static boolean near(double a, double b) {
		return Math.abs(a - b) < 1;
	}

	/**
	 * Vanadium oxide, sulfuric acid and sulfur dioxide, a gas and so a vat's, make a bucket of electrolyte; the cell is
	 * steel plates, copper wire, PVC, a carbon electrode and rubber.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 20)
	public static void theElectrolyteIsStirredInAVat(GameTestHelper h) {
		var electrolyte = (ProcessingRecipe<?>) ours(h, "vat_mixing/vanadium_electrolyte");
		h.assertTrue(takes(electrolyte, ModRefinery.VANADIUM_OXIDE.get())
			&& takes(electrolyte, Chemical.SULFURIC_ACID.stack(1000)) && takes(electrolyte, Chemical.SULFUR_DIOXIDE.stack(100))
			&& gives(electrolyte, Chemical.VANADIUM_ELECTROLYTE, 1000),
			"a vanadium oxide, a bucket of sulfuric acid and 100 mB of sulfur dioxide should make a bucket of electrolyte");
		var cell = ours(h, "crafting/flow_cell");
		for (ItemStack part : List.of(ModItems.CARBON_ELECTRODE.asStack(), ModItems.PVC_SHEET.asStack(),
			ModCar.RUBBER.asStack(), ModItems.STEEL_SHEET.asStack()))
			h.assertTrue(PowerGridRecipeTests.takes(cell, part), "the Flow Cell should take " + part);
		h.assertTrue(cell.getResultItem(h.getLevel().registryAccess()).is(ModRefineryUses.FLOW_CELL.get().asItem()),
			"it should make a Flow Cell");
		h.succeed();
	}

	/**
	 * Between a tank of two buckets and one of one, a cell holds 120 Wh, the smaller side's; its sight glasses show it
	 * flat, and charged, full, at about 13.6 V, as a comparator reads it. Drained, the charge drains with the
	 * electrolyte. With a tank missing, or holding no electrolyte, it holds nothing, shows none and is open.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 100)
	public static void itsChargeIsTheElectrolyteInItsTanks(GameTestHelper h) {
		BlockPos at = p(3, 2, 3), lone = p(8, 2, 3), water = p(13, 2, 3);
		cell(h, at, 2000, 1000);
		cell(h, lone, 1000, -1);
		cell(h, water, 0, 0);
		FluidPartTests.fill(h, water.east(), Fluids.WATER, 1000);
		h.startSequence()
			.thenIdle(FlowCellBlockEntity.CHECK_EVERY + 2)
			.thenExecute(() -> {
				FlowCellBlockEntity cell = cellAt(h, at);
				h.assertTrue(cell.pair() != null && near(cell.getCapacity(), BUCKET),
					"a bucket on its smaller side should hold 120 Wh, holds " + cell.getCapacity() / 3600 + " Wh");
				h.assertTrue(shown(h, at) == 1 && cell.getEnergy() == 0 && cell.voltageNow() == 0,
					"it should come flat, its glasses green and blue");
				String seen = goggles(cell);
				h.assertTrue(seen.contains("[esoterra_core.goggles.flow_cell.negative]")
					&& seen.contains("[esoterra_core.goggles.flow_cell.charge]"), seen);
				cell.setEnergy(BUCKET);
				cell.check(h.getLevel());
				h.assertTrue(shown(h, at) == 5 && Math.abs(cell.voltageNow() - 13.63) < .05,
					"full, its glasses should show violet and yellow, at 13.6 V, not " + cell.voltageNow());
				h.assertTrue(h.getBlockState(at).getAnalogOutputSignal(h.getLevel(), h.absolutePos(at)) == 15,
					"a comparator should read it full");

				FlowCellBlockEntity alone = cellAt(h, lone), dry = cellAt(h, water);
				for (FlowCellBlockEntity empty : List.of(alone, dry))
					h.assertTrue(empty.pair() == null || empty.getCapacity() == 0, "without electrolyte both sides it "
						+ "should hold nothing, holds " + empty.getCapacity());
				h.assertTrue(shown(h, lone) == 0 && shown(h, water) == 0, "with nothing to hold, its glasses are smoky");
				h.assertTrue(alone.resistanceNow() == FlowCellBlockEntity.OPEN && alone.voltageNow() == 0,
					"with a tank missing it should be open");
				h.assertTrue(goggles(alone).contains("[esoterra_core.goggles.flow_cell.positive.none]"), goggles(alone));
				h.assertTrue(goggles(dry).contains("[esoterra_core.goggles.flow_cell.negative.empty]"), goggles(dry));

				// half its positive side drained away: it holds half, and its charge spills with it
				h.getBlockEntity(at.west()).getCapability(ForgeCapabilities.FLUID_HANDLER)
					.orElseThrow(IllegalStateException::new).drain(500, FluidAction.EXECUTE);
				cell.check(h.getLevel());
				h.assertTrue(near(cell.getCapacity(), BUCKET / 2) && near(cell.getEnergy(), BUCKET / 2),
					"drained to half a bucket, it should hold 60 Wh, holds " + cell.getEnergy() / 3600 + " Wh");
			})
			.thenSucceed();
	}

	/**
	 * Two cells stacked between the same two tanks, each two blocks high and four buckets full, draw on one charge: each
	 * holds what the tanks hold, not half, and charging one charges the other. A tank between two pairs halves its
	 * electrolyte between them.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 100)
	public static void cellsOnTheSameTanksShareOneCharge(GameTestHelper h) {
		BlockPos lower = p(3, 2, 3), upper = lower.above();
		for (BlockPos side : List.of(lower.east(), lower.west())) {
			h.setBlock(side, AllBlocks.FLUID_TANK.get());
			h.setBlock(side.above(), AllBlocks.FLUID_TANK.get());
		}
		h.setBlock(lower, ModRefineryUses.FLOW_CELL.getDefaultState());
		h.setBlock(upper, ModRefineryUses.FLOW_CELL.getDefaultState());
		// a middle tank shared by two pairs: the west cell's negative side and the east cell's positive
		BlockPos west = p(9, 2, 3), east = p(11, 2, 3);
		cell(h, west, 2000, 2000);
		cell(h, east, 2000, -1);
		h.startSequence()
			.thenIdle(5)
			.thenExecute(() -> {
				FluidPartTests.fill(h, lower.east(), Chemical.VANADIUM_ELECTROLYTE.fluid(), 4000);
				FluidPartTests.fill(h, lower.west(), Chemical.VANADIUM_ELECTROLYTE.fluid(), 4000);
			})
			.thenIdle(2 * FlowCellBlockEntity.CHECK_EVERY + 2)
			.thenExecute(() -> {
				FlowCellBlockEntity a = cellAt(h, lower), b = cellAt(h, upper);
				h.assertTrue(a.pair() != null && a.pair().equals(b.pair()), "both should be on the same two tanks");
				h.assertTrue(a.cells() == 2 && b.cells() == 2, "each should count two cells on its tanks");
				h.assertTrue(near(a.getCapacity(), 4 * BUCKET) && near(b.getCapacity(), 4 * BUCKET),
					"each should hold what the tanks hold, 480 Wh, holds " + a.getCapacity() / 3600 + " Wh");
				h.assertTrue(goggles(a).contains("[esoterra_core.goggles.flow_cell.shared]"), goggles(a));
				a.setEnergy(2 * BUCKET);
				b.check(h.getLevel());
				h.assertTrue(near(b.getEnergy(), 2 * BUCKET) && shown(h, upper) == 3,
					"charging one should charge the other, holds " + b.getEnergy() / 3600 + " Wh");

				FlowCellBlockEntity left = cellAt(h, west), right = cellAt(h, east);
				left.check(h.getLevel());
				right.check(h.getLevel());
				h.assertTrue(near(left.getCapacity(), BUCKET) && near(right.getCapacity(), BUCKET),
					"a tank between two pairs should halve its two buckets between them, holding " + left.getCapacity()
						/ 3600 + " and " + right.getCapacity() / 3600 + " Wh");
			})
			.thenSucceed();
	}

	/**
	 * Wired to a source at 14 V, above the 12.5 V it gives half charged, a cell takes charge; with the source at 11 V,
	 * below it, it gives charge back out.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 300)
	public static void powerGoesInAndOutThroughACircuit(GameTestHelper h) {
		BlockPos at = p(4, 2, 3), source = at.south(6);
		cell(h, at, 1000, 1000);
		ElectrolysisTests.source(h, source, 14);
		ElectrolysisTests.wireUp(h, source, at);
		double[] before = new double[1];
		h.startSequence()
			.thenIdle(FlowCellBlockEntity.CHECK_EVERY + 2)
			.thenExecute(() -> {
				FlowCellBlockEntity cell = cellAt(h, at);
				cell.setEnergy(BUCKET / 2);
				before[0] = cell.getEnergy();
			})
			.thenIdle(40)
			.thenExecute(() -> {
				double now = cellAt(h, at).getEnergy();
				h.assertTrue(now > before[0] + 1, "on 14 V it should charge, from " + before[0] + " J to " + now);
				before[0] = now;
				((CreativeSourceBlockEntity) h.getBlockEntity(source)).setValue(11);
			})
			.thenIdle(40)
			.thenExecute(() -> {
				double now = cellAt(h, at).getEnergy();
				h.assertTrue(now < before[0] - 1, "into 11 V it should give its charge back, from " + before[0]
					+ " J to " + now);
			})
			.thenSucceed();
	}

	/** Seen from its front, as it is set down facing whoever sets it, its negative side is on the left. */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 20)
	public static void itsNegativeSideIsOnTheLeft(GameTestHelper h) {
		var north = ModRefineryUses.FLOW_CELL.getDefaultState();
		h.assertTrue(FlowCellBlock.negativeSide(north) == Direction.EAST && FlowCellBlock.positiveSide(north) == Direction.WEST,
			"facing north, its negative side should be east, the left of someone facing it");
		h.assertTrue(FlowCellBlockEntity.isElectrolyte(Chemical.VANADIUM_ELECTROLYTE.stack(1))
			&& !FlowCellBlockEntity.isElectrolyte(new FluidStack(Fluids.WATER, 1)), "only vanadium electrolyte counts");
		h.succeed();
	}
}
