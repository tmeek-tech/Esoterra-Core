package com.mcremix.gametest;

import static com.mcremix.gametest.GT.p;

import com.mcremix.McRemix;
import com.mcremix.fluids.FluidHeat;
import com.mcremix.fluids.FluidPartMaterial;
import com.mcremix.fluids.Leaks;
import com.mcremix.fluids.Patina;
import com.mcremix.fluids.PipeMetal;
import com.mcremix.fluids.WindowedPipeBlock;
import com.mcremix.kinetics.AluminiumMelting;
import com.mcremix.registry.ModFluidBlocks;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.fluids.pipes.AxisPipeBlock;
import com.simibubi.create.content.fluids.pipes.FluidPipeBlock;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * This mod's pipes take a window as Create's do (Taran, 0.106.0): a wrench makes a straight length of brass, iron, steel
 * or aluminium pipe windowed, in its own metal, and back, and the windowed pipe is still the pipe in all but looks.
 */
@GameTestHolder(McRemix.ID)
@PrefixGameTestTemplate(false)
public class WindowedPipeTests {
	static final FluidPartMaterial[] METALS = FluidPartMaterial.values();

	static Block windowed(FluidPartMaterial material) {
		return ModFluidBlocks.windowedPipe(material).get();
	}

	static Block pipe(FluidPartMaterial material) {
		return ModFluidBlocks.pipe(material).get();
	}

	/**
	 * A wrench on the top of a straight pipe along x makes it its metal's windowed pipe along x, rust and all, and again
	 * makes it the pipe, straight along x as it was. A wrench on a bend makes it a straight windowed pipe, as Create's
	 * does. Create's copper casing does not go round a windowed steel pipe, as it would round a copper one.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 60)
	public static void wrenchMakesPipesWindowedAndBack(GameTestHelper h) {
		TestPlayer player = GT.player(h, p(1, 2, 1));
		BlockPos[] at = new BlockPos[METALS.length];
		for (int i = 0; i < METALS.length; i++) {
			at[i] = p(4, 2, 2 + 3 * i);
			BlockState straight = ((FluidPipeBlock) pipe(METALS[i])).getAxisState(Axis.X);
			if (METALS[i] == FluidPartMaterial.IRON)
				straight = straight.setValue(Patina.PROPERTY, Patina.WEATHERED);
			h.setBlock(at[i], straight);
		}
		BlockPos bend = p(10, 2, 8);
		h.setBlock(bend, pipe(FluidPartMaterial.IRON).defaultBlockState().setValue(FluidPipeBlock.NORTH, true)
			.setValue(FluidPipeBlock.EAST, true));
		// a pipe looks at its flows when wrenched, which it only has once it has ticked
		h.runAtTickTime(5, () -> {
			for (int i = 0; i < METALS.length; i++) {
				GT.click(h, player, at[i], Direction.UP, 1, AllItems.WRENCH.asStack());
				GT.assertIs(h, at[i], windowed(METALS[i]));
				h.assertTrue(h.getBlockState(at[i]).getValue(AxisPipeBlock.AXIS) == Axis.X,
					"the window should run along the pipe");
			}
			h.assertTrue(PatinaTests.patina(h, at[1]) == Patina.WEATHERED, "the windowed pipe keeps its rust");
			GT.click(h, player, bend, Direction.UP, 1, AllItems.WRENCH.asStack());
			GT.assertIs(h, bend, windowed(FluidPartMaterial.IRON));
			h.assertTrue(h.getBlockState(bend).getValue(AxisPipeBlock.AXIS).isHorizontal(),
				"a bend clicked on top straightens across it");
		});
		h.runAtTickTime(8, () -> {
			BlockPos steel = at[2];
			GT.click(h, player, steel, Direction.UP, 1, AllBlocks.COPPER_CASING.asStack());
			GT.assertIs(h, steel, windowed(FluidPartMaterial.STEEL));
		});
		h.runAtTickTime(12, () -> {
			for (int i = 0; i < METALS.length; i++) {
				GT.click(h, player, at[i], Direction.UP, 1, AllItems.WRENCH.asStack());
				GT.assertIs(h, at[i], pipe(METALS[i]));
				BlockState state = h.getBlockState(at[i]);
				h.assertTrue(FluidPipeBlock.isOpenAt(state, Direction.EAST) && FluidPipeBlock.isOpenAt(state,
					Direction.WEST) && !FluidPipeBlock.isOpenAt(state, Direction.UP), "the pipe should be straight again");
			}
			h.assertTrue(PatinaTests.patina(h, at[1]) == Patina.WEATHERED, "and keep its rust back again");
			h.succeed();
		});
	}

	/**
	 * A windowed pipe is its pipe in all but looks: the same metal, joining only that metal, as hot a fluid, the same
	 * rust (iron's rusted through leaks), brass as thin, aluminium as much metal when it melts, and no item of its own.
	 */
	@GameTest(template = GT.PLATFORM)
	public static void windowedPipesAreTheirPipes(GameTestHelper h) {
		BlockState copper = ((FluidPipeBlock) AllBlocks.FLUID_PIPE.get()).getAxisState(Axis.X);
		for (FluidPartMaterial metal : METALS) {
			BlockState window = windowed(metal).defaultBlockState(), plain = pipe(metal).defaultBlockState();
			String name = metal.id;
			h.assertTrue(FluidPartMaterial.of(window) == metal, name + " windowed pipe should be " + name);
			h.assertTrue(PipeMetal.of(window) != null && PipeMetal.of(window) == PipeMetal.of(plain),
				name + " windowed pipe should be a plain pipe of " + name);
			h.assertTrue(PipeMetal.clash(window, copper), name + " windowed pipe should not join a copper pipe");
			h.assertFalse(PipeMetal.clash(window, plain), name + " windowed pipe should join its own pipe");
			h.assertTrue(FluidHeat.ceiling(window) != null && FluidHeat.ceiling(window) == FluidHeat.ceiling(plain),
				name + " windowed pipe should hold what its pipe holds");
			h.assertTrue(FluidPartMaterial.failureOf(window) == FluidPartMaterial.failureOf(plain),
				name + " windowed pipe should give way as its pipe does");
			h.assertTrue(Patina.has(window) == Patina.has(plain), name + " windowed pipe should rust as its pipe does");
			h.assertTrue(window.getBlock().asItem() == Items.AIR, name + " windowed pipe should have no item");
		}
		BlockState iron = windowed(FluidPartMaterial.IRON).defaultBlockState();
		h.assertTrue(Leaks.leaks(iron.setValue(Patina.PROPERTY, Patina.OXIDIZED)), "rusted through, it leaks");
		h.assertFalse(Leaks.leaks(iron.setValue(Patina.PROPERTY, Patina.WAXED_OXIDIZED)), "waxed, it does not");
		BlockState aluminium = windowed(FluidPartMaterial.ALUMINIUM).defaultBlockState();
		h.assertTrue(AluminiumMelting.metalIn(aluminium) > 0
			&& AluminiumMelting.metalIn(aluminium) == AluminiumMelting.metalIn(pipe(FluidPartMaterial.ALUMINIUM)
				.defaultBlockState()), "a windowed aluminium pipe should melt into a pipe's worth of metal");
		BlockPos brassAt = p(4, 2, 4);
		h.setBlock(brassAt, windowed(FluidPartMaterial.BRASS).defaultBlockState().setValue(AxisPipeBlock.AXIS, Axis.Y));
		AABB box = h.getBlockState(brassAt).getShape(h.getLevel(), h.absolutePos(brassAt)).bounds();
		h.assertTrue(Math.abs(box.getXsize() - 6 / 16d) < 1e-6 && Math.abs(box.getZsize() - 6 / 16d) < 1e-6,
			"a brass windowed pipe should be six pixels across, as brass pipes are: " + box);
		h.assertTrue(windowed(FluidPartMaterial.STEEL) instanceof WindowedPipeBlock steel && steel.pipe() == pipe(
			FluidPartMaterial.STEEL), "it should give back its own pipe");
		h.succeed();
	}

	/**
	 * Water runs through a windowed iron pipe as through copper, through a windowed brass one at half the pace, as
	 * through brass pipes, and not from an iron pipe into Create's windowed copper one.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 300)
	public static void windowedPipesCarryAsTheirPipesDo(GameTestHelper h) {
		Block pump = AllBlocks.MECHANICAL_PUMP.get(), cog = AllBlocks.COGWHEEL.get(), tank = AllBlocks.FLUID_TANK.get();
		Block copper = AllBlocks.FLUID_PIPE.get(), iron = windowed(FluidPartMaterial.IRON);
		Block brass = windowed(FluidPartMaterial.BRASS);
		BlockPos copperEnd = FluidPartTests.line(h, p(3, 2, 1), Fluids.WATER, pump, cog, 64, tank, copper, copper,
			copper);
		BlockPos ironEnd = FluidPartTests.line(h, p(3, 2, 5), Fluids.WATER, pump, cog, 64, tank, iron, iron, iron);
		BlockPos brassEnd = FluidPartTests.line(h, p(3, 2, 9), Fluids.WATER, pump, cog, 64, tank, brass, brass, brass);
		BlockPos stopped = FluidPartTests.line(h, p(3, 2, 13), Fluids.WATER, pump, cog, 64, tank,
			pipe(FluidPartMaterial.IRON), AllBlocks.GLASS_FLUID_PIPE.get());
		h.runAtTickTime(280, () -> {
			int throughCopper = FluidPartTests.tankAt(h, copperEnd).getTankInventory().getFluidAmount();
			int throughIron = FluidPartTests.tankAt(h, ironEnd).getTankInventory().getFluidAmount();
			int throughBrass = FluidPartTests.tankAt(h, brassEnd).getTankInventory().getFluidAmount();
			h.assertTrue(throughCopper > 0 && throughIron * 5 >= throughCopper * 4,
				"windowed iron should carry as much as copper: " + throughIron + " mB to copper's " + throughCopper);
			h.assertTrue(throughBrass * 4 > throughCopper && throughBrass * 3 < throughCopper * 2,
				"windowed brass should carry about half: " + throughBrass + " mB to copper's " + throughCopper);
			h.assertTrue(FluidPartTests.tankAt(h, stopped).getTankInventory().isEmpty(),
				"water should not get from an iron pipe into a windowed copper one");
			h.succeed();
		});
	}

	/** A windowed aluminium pipe melts beside lava as its pipe does; a windowed iron one holds. */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 240)
	public static void windowedAluminiumMeltsBesideLava(GameTestHelper h) {
		Block aluminium = windowed(FluidPartMaterial.ALUMINIUM), iron = windowed(FluidPartMaterial.IRON);
		BlockPos aluminiumAt = p(4, 2, 4), ironAt = p(10, 2, 4);
		for (BlockPos pos : new BlockPos[] { aluminiumAt, ironAt }) {
			h.setBlock(pos.below(), Blocks.LAVA);
		}
		h.setBlock(aluminiumAt, aluminium.defaultBlockState().setValue(AxisPipeBlock.AXIS, Axis.Y));
		h.setBlock(ironAt, iron.defaultBlockState().setValue(AxisPipeBlock.AXIS, Axis.Y));
		h.runAtTickTime(200, () -> {
			GT.assertNotIs(h, aluminiumAt, aluminium);
			h.assertTrue(FluidPartTests.roughAluminiumNear(h, aluminiumAt), "it should set as rough aluminium");
			GT.assertIs(h, ironAt, iron);
			h.succeed();
		});
	}

	/** Broken, a windowed pipe gives back its own pipe, and a rusty iron one a pipe just as rusty. */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 20)
	public static void brokenWindowedPipesGiveBackTheirPipe(GameTestHelper h) {
		BlockPos[] at = new BlockPos[METALS.length];
		for (int i = 0; i < METALS.length; i++) {
			at[i] = p(2 + 4 * i, 2, 8);
			BlockState state = windowed(METALS[i]).defaultBlockState().setValue(AxisPipeBlock.AXIS, Axis.X);
			if (METALS[i] == FluidPartMaterial.IRON)
				state = state.setValue(Patina.PROPERTY, Patina.WEATHERED);
			h.setBlock(at[i], state);
		}
		h.runAtTickTime(2, () -> {
			for (BlockPos pos : at)
				h.getLevel().destroyBlock(h.absolutePos(pos), true);
		});
		h.runAtTickTime(4, () -> {
			for (int i = 0; i < METALS.length; i++) {
				ItemStack drop = PatinaTests.dropped(h, at[i]);
				h.assertTrue(drop.is(pipe(METALS[i]).asItem()),
					METALS[i].id + " windowed pipe should drop its pipe, not " + drop);
				if (METALS[i] == FluidPartMaterial.IRON)
					h.assertTrue(Patina.of(drop) == Patina.WEATHERED, "the iron pipe should come back as rusty");
			}
			h.succeed();
		});
	}
}
