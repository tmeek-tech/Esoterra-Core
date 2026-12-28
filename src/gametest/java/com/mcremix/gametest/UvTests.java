package com.mcremix.gametest;

import static com.mcremix.gametest.EarthsTests.gives;
import static com.mcremix.gametest.EarthsTests.mixing;
import static com.mcremix.gametest.EarthsTests.takes;
import static com.mcremix.gametest.GT.p;
import static com.mcremix.gametest.PowerGridRecipeTests.ours;
import static com.mcremix.gametest.RefineryTests.chance;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import javax.annotation.Nullable;
import javax.imageio.ImageIO;

import com.mcremix.McRemix;
import com.mcremix.arcfurnace.ArcFurnaceRecipe;
import com.mcremix.crucible.MeltingRecipe;
import com.mcremix.flint.FlintTools;
import com.mcremix.fluids.Chemical;
import com.mcremix.fluids.MoltenMetal;
import com.mcremix.heat.HeatLevel;
import com.mcremix.ores.HiddenOreBlock;
import com.mcremix.ores.Host;
import com.mcremix.ores.Mineral;
import com.mcremix.pressurizer.VacuumSealingRecipe;
import com.mcremix.radiation.Radioactivity;
import com.mcremix.registry.ModItems;
import com.mcremix.registry.ModOres;
import com.mcremix.registry.ModPowerGrid;
import com.mcremix.registry.ModUranium;
import com.mcremix.registry.ModUv;
import com.mcremix.uv.UvLampBlock;
import com.mcremix.uv.UvLampBlockEntity;
import com.mcremix.uv.UvLampItem;
import com.mcremix.uv.UvLight;
import com.simibubi.create.content.processing.basin.BasinRecipe;
import com.simibubi.create.content.processing.recipe.HeatCondition;
import com.simibubi.create.content.processing.recipe.ProcessingRecipe;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * The UV Lamp and what glows under it (0.158.0): switching it in hand, setting it down, redstone and the wrench; what its
 * light goes through and how far; the ores that pass for plain rock; autunite's crust; and the recipes. What glows is
 * drawn by the client, which no test here runs, but the pictures of it are read.
 */
@GameTestHolder(McRemix.ID)
@PrefixGameTestTemplate(false)
public class UvTests {
	private static void assertLamp(GameTestHelper h, BlockPos rel, Direction facing, boolean standing, boolean lit) {
		BlockState state = h.getBlockState(rel);
		h.assertTrue(state.is(ModUv.UV_LAMP.get()) && state.getValue(UvLampBlock.FACING) == facing
			&& state.getValue(UvLampBlock.STANDING) == standing && state.getValue(UvLampBlock.LIT) == lit,
			"a lamp at " + rel + " should shine " + facing + (standing ? ", on its feet" : ", on its bracket")
				+ (lit ? ", lit" : ", not lit") + ", is " + state);
	}

	/**
	 * Used, a lamp switches on and off, at a wall too; sneaking, it is set down: on its feet shining away from whoever
	 * set it on a floor, on its bracket shining out from a wall or a ceiling, lit if it was lit. A bare hand switches
	 * one set down, and broken it comes back.
	 */
	@GameTest(template = GT.PLATFORM)
	public static void aLampIsSwitchedInHandAndSetDownSneaking(GameTestHelper h) {
		TestPlayer player = GT.player(h, p(4, 2, 2));
		ItemStack lamp = ModUv.UV_LAMP.asStack();
		h.assertFalse(UvLampItem.isLit(lamp), "a new lamp should be off");
		h.assertTrue(GT.click(h, player, p(4, 1, 5), Direction.UP, 0, lamp) == InteractionResult.PASS
			&& h.getBlockState(p(4, 2, 5)).isAir(), "a lamp used on the floor should not go down unless sneaking");
		player.gameMode.useItem(player, h.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND);
		lamp = player.getMainHandItem();
		h.assertTrue(UvLampItem.isLit(lamp) && UvLampItem.litSince(lamp) == h.getLevel().getGameTime()
			&& UvLampItem.litIn(player) == lamp, "using a lamp should switch it on, is " + lamp.getTag());
		player.gameMode.useItem(player, h.getLevel(), lamp, InteractionHand.MAIN_HAND);
		h.assertTrue(!UvLampItem.isLit(player.getMainHandItem()) && UvLampItem.litIn(player) == null
			&& ItemStack.isSameItemSameTags(player.getMainHandItem(), ModUv.UV_LAMP.asStack()),
			"using it again should switch it off and leave it as new, is " + player.getMainHandItem().getTag());

		player.setShiftKeyDown(true);
		GT.click(h, player, p(4, 1, 5), Direction.UP, 0, ModUv.UV_LAMP.asStack());
		assertLamp(h, p(4, 2, 5), Direction.SOUTH, true, false);
		h.assertTrue(player.getMainHandItem().isEmpty(), "setting a lamp down should use it up");
		for (int y = 2; y <= 6; y++)
			h.setBlock(p(8, y, 8), Blocks.STONE);
		ItemStack lit = ModUv.UV_LAMP.asStack();
		UvLampItem.setLit(lit, true, 1);
		GT.click(h, player, p(8, 4, 8), Direction.EAST, .5, lit);
		assertLamp(h, p(9, 4, 8), Direction.EAST, false, true);
		h.setBlock(p(10, 6, 8), Blocks.STONE);
		GT.click(h, player, p(10, 6, 8), Direction.DOWN, 0, ModUv.UV_LAMP.asStack());
		assertLamp(h, p(10, 5, 8), Direction.DOWN, false, false);

		player.setShiftKeyDown(false);
		h.assertTrue(GT.click(h, player, p(4, 2, 5), Direction.UP, 0, ItemStack.EMPTY).consumesAction(),
			"a bare hand should switch a lamp set down");
		assertLamp(h, p(4, 2, 5), Direction.SOUTH, true, true);
		h.assertTrue(h.getBlockEntity(p(4, 2, 5)) instanceof UvLampBlockEntity be && be.isLit()
			&& be.beam().equals(new Vec3(0, 0, 1)), "its block entity should shine as its block does");
		h.assertTrue(h.getBlockState(p(4, 2, 5)).getLightEmission(h.getLevel(), h.absolutePos(p(4, 2, 5)))
			== UvLight.BLOCK_LIGHT, "a lit lamp should light its own space a little");
		GT.click(h, player, p(4, 2, 5), Direction.UP, 0, ItemStack.EMPTY);
		assertLamp(h, p(4, 2, 5), Direction.SOUTH, true, false);
		List<ItemStack> drops = GT.breakWith(h, p(9, 4, 8), ItemStack.EMPTY);
		h.assertTrue(drops.size() == 1 && ItemStack.isSameItemSameTags(drops.get(0), ModUv.UV_LAMP.asStack()),
			"a lamp broken by hand should come back as it was made, gave " + drops);
		h.succeed();
	}

	/**
	 * A signal lights a lamp and its end puts it out; one lit by hand stays lit while things change round it with no
	 * signal. A wrench turns one from above, lays one standing on its back to shine up from a side, and stands it up again.
	 */
	@GameTest(template = GT.PLATFORM)
	public static void redstoneSwitchesALampAndAWrenchTurnsIt(GameTestHelper h) {
		BlockPos at = p(4, 2, 4);
		BlockState standing = ModUv.UV_LAMP.getDefaultState();
		h.setBlock(at, standing);
		h.setBlock(at.east(), Blocks.REDSTONE_BLOCK);
		assertLamp(h, at, Direction.NORTH, true, true);
		h.setBlock(at.east(), Blocks.AIR);
		assertLamp(h, at, Direction.NORTH, true, false);
		h.setBlock(at, standing.setValue(UvLampBlock.LIT, true));
		h.setBlock(at.east(), Blocks.STONE);
		assertLamp(h, at, Direction.NORTH, true, true);

		UvLampBlock lamp = ModUv.UV_LAMP.get();
		h.assertTrue(lamp.getRotatedBlockState(standing, Direction.UP) == standing.setValue(UvLampBlock.FACING,
			Direction.EAST), "a wrench on its top should turn a lamp");
		BlockState onItsBack = standing.setValue(UvLampBlock.STANDING, false).setValue(UvLampBlock.FACING, Direction.UP);
		h.assertTrue(lamp.getRotatedBlockState(standing, Direction.WEST) == onItsBack
			&& lamp.getRotatedBlockState(onItsBack, Direction.WEST) == standing.setValue(UvLampBlock.FACING,
				Direction.WEST), "a wrench on its side should lay a lamp on its back, and stand it up again");
		for (Direction facing : Direction.values())
			for (boolean feet : facing.getAxis() == Direction.Axis.Y ? new boolean[] { false } : new boolean[] { true, false }) {
				BlockState state = standing.setValue(UvLampBlock.FACING, facing).setValue(UvLampBlock.STANDING, feet);
				Vec3 lens = UvLampBlock.lens(state, BlockPos.ZERO);
				var shape = state.getShape(h.getLevel(), h.absolutePos(at));
				h.assertTrue(!shape.isEmpty() && shape.bounds().inflate(1e-6).contains(lens),
					"the light of " + state + " should leave from within it, leaves from " + lens + " of " + shape.bounds());
			}
		h.succeed();
	}

	private static boolean clear(GameTestHelper h, BlockPos between) {
		BlockPos from = h.absolutePos(p(4, 2, 2)), to = h.absolutePos(p(4, 2, 8));
		return UvLight.clear(h.getLevel(), Vec3.atCenterOf(from), Vec3.atCenterOf(to).subtract(0, 0, .45), to);
	}

	/**
	 * Ultraviolet goes through air, water, plants and torches, and stops at anything solid, window glass with it. The
	 * lamp's own block and the one it lights are never in the way.
	 */
	@GameTest(template = GT.PLATFORM)
	public static void anythingSolidStopsUltraviolet(GameTestHelper h) {
		BlockPos between = p(4, 2, 5);
		h.setBlock(p(4, 2, 2), ModUv.UV_LAMP.getDefaultState());
		h.setBlock(p(4, 2, 8), Blocks.STONE);
		h.assertTrue(clear(h, between), "nothing should stop it in the open");
		for (Block solid : List.of(Blocks.STONE, Blocks.GLASS, Blocks.TINTED_GLASS, Blocks.OAK_LEAVES, Blocks.ICE)) {
			h.setBlock(between, solid);
			h.assertFalse(clear(h, between), solid + " should stop ultraviolet");
		}
		// a pane standing across the light, joined to stone on both sides
		h.setBlock(between.east(), Blocks.STONE);
		h.setBlock(between.west(), Blocks.STONE);
		h.setBlock(between, Blocks.GLASS_PANE.defaultBlockState().setValue(BlockStateProperties.EAST, true)
			.setValue(BlockStateProperties.WEST, true));
		h.assertFalse(clear(h, between), "a pane of glass across it should stop ultraviolet");
		// a slab stops what is below its top and lets by what is above
		h.setBlock(between, Blocks.STONE_SLAB);
		Vec3 low = Vec3.atBottomCenterOf(h.absolutePos(p(4, 2, 2))).add(0, .3, 0);
		h.assertTrue(!UvLight.clear(h.getLevel(), low, low.add(0, 0, 6), h.absolutePos(p(4, 2, 8)))
			&& UvLight.clear(h.getLevel(), low.add(0, .5, 0), low.add(0, .5, 6), h.absolutePos(p(4, 2, 8))),
			"a slab should stop the light only as high as it goes");
		for (Block open : List.of(Blocks.WATER, Blocks.TORCH, Blocks.COBWEB, ModUv.AUTUNITE_CRUST.get())) {
			h.setBlock(between, open);
			h.assertTrue(clear(h, between), open + " should let ultraviolet by");
		}
		h.setBlock(between, Blocks.AIR);

		// down the middle, at the edge and past it, and near and far
		h.assertTrue(UvLight.cone(1) == 1 && UvLight.cone(Math.cos(Math.toRadians(UvLight.OUTER + 1))) == 0,
			"a beam should be whole down its middle and nothing past its edge");
		float last = 1;
		for (int degrees = 0; degrees <= 40; degrees++) {
			float cone = UvLight.cone(Math.cos(Math.toRadians(degrees)));
			h.assertTrue(cone <= last, "a beam should only fade away from its middle");
			last = cone;
		}
		h.assertTrue(UvLight.glow(1) == 1 && UvLight.glow(9) == 1 && UvLight.glow(14) > 0 && UvLight.glow(14) < 1
			&& UvLight.glow(UvLight.REACH) == 0, "a glow should hold up to most of the reach and be gone at its end");
		h.assertTrue(UvLight.violet(1) > UvLight.violet(5) && UvLight.violet(UvLight.VIOLET_REACH) == 0,
			"the lamp's own violet should fade with distance");
		h.assertTrue(UvLight.shows(0) == 1 && UvLight.shows(.5f) < 1 && UvLight.shows(1) > 0 && UvLight.shows(1) < .2f,
			"daylight should drown nearly all of a glow, and the dark none");
		h.succeed();
	}

	/**
	 * An ore that hides breaks as its rock does, with its sound and at its speed, so a miner can't feel it out, and its
	 * block states are drawn with the rock's own models. Mined it gives its mineral, and with Silk Touch itself.
	 */
	@GameTest(template = GT.PLATFORM)
	public static void hiddenOresPassForTheirRock(GameTestHelper h) {
		BlockPos at = p(4, 2, 4);
		ItemStack silk = new ItemStack(Items.IRON_PICKAXE);
		silk.enchant(Enchantments.SILK_TOUCH, 1);
		int ores = 0;
		for (Mineral mineral : Mineral.values()) {
			if (!mineral.hidden())
				continue;
			for (Host host : mineral.hosts) {
				Block block = ModOres.ore(mineral, host), rock = ForgeRegistries.BLOCKS.getValue(host.block);
				h.assertTrue(block instanceof HiddenOreBlock, block + " should be an ore that hides");
				h.assertTrue(((HiddenOreBlock) block).rock().is(rock), block + " should look like " + rock);
				BlockState ore = block.defaultBlockState(), plain = rock.defaultBlockState();
				BlockPos abs = h.absolutePos(at);
				h.assertTrue(ore.getDestroySpeed(h.getLevel(), abs) == plain.getDestroySpeed(h.getLevel(), abs)
					&& ore.getSoundType() == plain.getSoundType()
					&& ore.requiresCorrectToolForDrops() == plain.requiresCorrectToolForDrops()
					&& block.getExplosionResistance() == rock.getExplosionResistance()
					&& ore.getMapColor(h.getLevel(), abs) == plain.getMapColor(h.getLevel(), abs),
					ore + " should dig, sound and map just as " + plain + " does");
				h.setBlock(at, ore);
				List<ItemStack> mined = GT.breakWith(h, at, FlintTools.PICKAXE.asStack());
				h.assertTrue(mined.size() == 1 && mined.get(0).is(mineral == Mineral.SCHEELITE ? ModUv.SCHEELITE.get()
					: ModUv.POWELLITE.get()) && mined.get(0).getCount() == 1, ore + " should give its mineral, gave " + mined);
				h.setBlock(at, ore);
				List<ItemStack> whole = GT.breakWith(h, at, silk.copy());
				h.assertTrue(whole.size() == 1 && whole.get(0).is(block.asItem()), ore + " mined with Silk Touch should "
					+ "come whole, gave " + whole);
				ores++;
			}
		}
		h.assertTrue(ores >= 15, "scheelite and powellite should hide in most rocks, hide in " + ores);
		h.succeed();
	}

	/**
	 * Autunite's crust clings to whatever side it is put on, more than one to a space, comes off when what it clings to
	 * goes, gives an autunite for each side, and is a little radioactive, much less than uraninite.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 60)
	public static void autuniteCrustsWhatItIsPutOn(GameTestHelper h) {
		BlockPos rock = p(4, 3, 4), beside = rock.east();
		h.setBlock(rock, Blocks.DEEPSLATE);
		h.setBlock(beside.below(), Blocks.STONE);
		TestPlayer player = GT.player(h, p(7, 2, 4));
		ItemStack crusts = ModUv.AUTUNITE_CRUST.asStack(3);
		GT.click(h, player, rock, Direction.EAST, .5, crusts);
		GT.click(h, player, beside.below(), Direction.UP, 0, crusts);
		BlockState both = h.getBlockState(beside);
		h.assertTrue(both.is(ModUv.AUTUNITE_CRUST.get()) && both.getValue(BlockStateProperties.WEST)
			&& both.getValue(BlockStateProperties.DOWN) && !both.getValue(BlockStateProperties.UP)
			&& crusts.getCount() == 1, "two crusts should share a space, on its west and down sides, found " + both);
		List<ItemStack> two = GT.breakWith(h, beside, FlintTools.PICKAXE.asStack());
		h.assertTrue(two.stream().allMatch(s -> s.is(ModUv.AUTUNITE.get()))
			&& two.stream().mapToInt(ItemStack::getCount).sum() == 2, "two sides of crust should give two autunite, gave "
				+ two);
		double autunite = Radioactivity.of(ModUv.AUTUNITE.asStack()), uraninite = Radioactivity.of(
			ModUranium.URANINITE.asStack());
		h.assertTrue(autunite > 0 && autunite < uraninite, "autunite should be a little radioactive, less than uraninite: "
			+ autunite + " and " + uraninite);

		GT.click(h, player, rock, Direction.EAST, .5, crusts);
		GT.assertIs(h, beside, ModUv.AUTUNITE_CRUST.get());
		h.setBlock(rock, Blocks.AIR);
		h.assertBlockNotPresent(ModUv.AUTUNITE_CRUST.get(), beside);
		h.succeed();
	}

	/**
	 * The road to the lamp: a quartz pillar melted in the Arc Furnace into tubes, one sealed Hot under a deep vacuum with
	 * iron wire and a drop of mercury, and that in an aluminium case with a copper coil, Bakelite and a lever.
	 */
	@GameTest(template = GT.PLATFORM)
	public static void aLampIsQuartzMercuryAndACoil(GameTestHelper h) {
		var tube = (ArcFurnaceRecipe) ours(h, "arc_furnace/quartz_tube");
		h.assertTrue(tube.input().test(new ItemStack(Items.QUARTZ_PILLAR))
			&& tube.getResultItem(h.getLevel().registryAccess()).is(ModUv.QUARTZ_TUBE.get())
			&& !tube.input().test(new ItemStack(Items.QUARTZ_BLOCK)), "a quartz pillar should melt into tubes, and a "
				+ "block, which the crucible is made of, should not");
		var sealed = (VacuumSealingRecipe) ours(h, "vacuum_sealing/mercury_vapour_tube");
		h.assertTrue(takes(sealed, ModUv.QUARTZ_TUBE.get()) && takes(sealed, Chemical.MERCURY.stack(10))
			&& gives(sealed, ModUv.MERCURY_VAPOUR_TUBE.get()), "a quartz tube and a drop of mercury should seal into a "
				+ "mercury vapour tube");
		var aluminium = ModItems.ALUMINIUM_SHEET.get();
		var coil = ForgeRegistries.ITEMS.getValue(new net.minecraft.resources.ResourceLocation("powergrid", "copper_coil"));
		ItemStack lamp = GT.craft(h, null, ModItems.BAKELITE.get(), Items.LEVER, aluminium, coil, aluminium, aluminium,
			ModUv.MERCURY_VAPOUR_TUBE.get(), aluminium);
		h.assertTrue(lamp.is(ModUv.UV_LAMP.get().asItem()) && lamp.getCount() == 1, "the lamp should be crafted, made "
			+ lamp);
		h.succeed();
	}

	/**
	 * What the lamp finds goes where the element's other ores do: scheelite and powellite straight to the oxides of
	 * tungsten and molybdenum in hot hydrochloric acid, willemite to molten zinc or ground into phosphor, and autunite
	 * into plain sulfuric acid for as much uranium liquor as carnotite gives.
	 */
	@GameTest(template = GT.PLATFORM)
	public static void whatTheLampFindsGoesOnToItsMetal(GameTestHelper h) {
		for (String[] road : new String[][] { { "scheelite", "tungsten_oxide" }, { "powellite", "molybdenum_oxide" } }) {
			BasinRecipe oxide = mixing(h, road[1] + "_from_" + road[0]);
			h.assertTrue(takes(oxide, ForgeRegistries.ITEMS.getValue(McRemix.asResource(road[0])))
				&& takes(oxide, Chemical.HYDROCHLORIC_ACID.stack(250))
				&& gives(oxide, ForgeRegistries.ITEMS.getValue(McRemix.asResource(road[1])))
				&& gives(oxide, ForgeRegistries.ITEMS.getValue(McRemix.asResource("calcium_chloride")))
				&& oxide.getRequiredHeat() == HeatCondition.HEATED,
				"hot hydrochloric acid should take " + road[0] + " to " + road[1] + " and calcium chloride");
		}
		MeltingRecipe zinc = (MeltingRecipe) ours(h, "melting/willemite");
		h.assertTrue(MoltenMetal.of(zinc.getResult()) == MoltenMetal.ZINC && zinc.getHeat() == HeatLevel.SEARING
			&& zinc.getResult().getAmount() == MoltenMetal.INGOT, "willemite should melt Searing into an ingot of zinc");
		var ground = (ProcessingRecipe<?>) ours(h, "milling/phosphor_from_willemite");
		h.assertTrue(takes(ground, ModUv.WILLEMITE.get()) && chance(ground, ModPowerGrid.PHOSPHOR.get()) == 1.5f,
			"willemite ground should be phosphor, and half the time a second");
		BasinRecipe leach = mixing(h, "uranium_liquor_from_autunite");
		h.assertTrue(takes(leach, ModUv.AUTUNITE.get()) && takes(leach, Chemical.SULFURIC_ACID.stack(250))
			&& gives(leach, Chemical.URANIUM_LIQUOR, 125) && leach.getRequiredHeat() == HeatCondition.NONE,
			"autunite should leach in plain cold acid, for what carnotite gives");
		h.succeed();
	}

	/**
	 * What glows is a picture of the light beside the texture it lies over, the same size, or the client would lay it over
	 * crooked: every one is, and is not blank, and what lingers of one is no more than it. Every ore that hides has its
	 * four, and its own four in calcite, which glows round it; and the metals' ores that stay dark have none.
	 */
	@GameTest(template = GT.PLATFORM)
	public static void everyGlowLiesOverItsTexture(GameTestHelper h) {
		Path textures = SandMoldTests.resource("textures"), glows = textures.resolve("block").resolve("uv");
		int[] found = new int[2];
		try (Stream<Path> files = Files.walk(glows)) {
			for (Path file : files.filter(f -> f.getFileName().toString().endsWith(".png")).toList()) {
				Path name = glows.relativize(file);
				String first = name.getName(0).toString();
				BufferedImage light = read(file);
				h.assertTrue(bright(light) > 0, name + " should not be blank");
				if (first.equals("hidden")) {
					h.assertTrue(light.getWidth() == 16 && light.getHeight() == 16, name + " should be a block's face");
					continue;
				}
				if (first.equals("lingers")) {
					Path whole = glows.resolve(name.subpath(1, name.getNameCount()));
					h.assertTrue(Files.exists(whole), name + " should be part of a glow");
					BufferedImage all = read(whole);
					for (int i = 0; i < 256; i++)
						h.assertTrue(light.getRGB(i % 16, i / 16) >>> 24 <= all.getRGB(i % 16, i / 16) >>> 24,
							name + " should linger only where it glows");
					continue;
				}
				String path = name.subpath(1, name.getNameCount()).toString().replace('\\', '/');
				BufferedImage plain = texture(first, path);
				if (plain == null) {
					h.assertTrue(first.equals("minecraft"), name + " lies over " + first + ":" + path + ", which is not there");
					found[1]++;
					continue;
				}
				h.assertTrue(plain.getWidth() == light.getWidth() && plain.getHeight() == light.getHeight(),
					name + " should be as big as the texture under it");
				found[0]++;
			}
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
		h.assertTrue(found[0] > 60, "over sixty textures should glow, " + found[0] + " do (" + found[1]
			+ " of Minecraft's could not be read here)");
		for (Mineral mineral : Mineral.values())
			if (mineral.hidden())
				for (int k = 0; k < 4; k++) {
					h.assertTrue(Files.exists(glows.resolve("hidden").resolve(mineral.id + "_" + k + ".png")),
						mineral + " should have a glow for look " + k);
					h.assertTrue(!mineral.occursIn(Host.CALCITE)
						|| Files.exists(glows.resolve("hidden").resolve("calcite_" + mineral.id + "_" + k + ".png")),
						mineral + " in calcite should have a glow for look " + k);
				}
		for (Mineral dark : List.of(Mineral.HEMATITE, Mineral.CHALCOPYRITE, Mineral.CASSITERITE, Mineral.GALENA,
			Mineral.CHROMITE, Mineral.PENTLANDITE))
			for (Host host : dark.hosts)
				h.assertTrue(host == Host.CALCITE || host.soft || !Files.exists(glows.resolve(McRemix.ID).resolve("block")
					.resolve("ore").resolve(dark.blockId(host) + ".png")), dark + " in " + host + " should stay dark");
		h.succeed();
	}

	private static BufferedImage read(Path png) throws IOException {
		try (InputStream in = Files.newInputStream(png)) {
			return ImageIO.read(in);
		}
	}

	/** A texture of this mod's, Create's or, where the server has the client's files, Minecraft's. */
	@Nullable
	private static BufferedImage texture(String namespace, String path) throws IOException {
		if (namespace.equals(McRemix.ID)) {
			Path file = SandMoldTests.resource("textures").resolve(path);
			return Files.exists(file) ? read(file) : null;
		}
		ClassLoader loader = namespace.equals("create") ? com.simibubi.create.Create.class.getClassLoader()
			: Blocks.class.getClassLoader();
		try (InputStream in = loader.getResourceAsStream("assets/" + namespace + "/textures/" + path)) {
			return in == null ? null : ImageIO.read(in);
		}
	}

	private static int bright(BufferedImage image) {
		int bright = 0;
		for (int y = 0; y < image.getHeight(); y++)
			for (int x = 0; x < image.getWidth(); x++)
				if (image.getRGB(x, y) >>> 24 > 0)
					bright++;
		return bright;
	}
}
