package com.mcremix.gametest;

import static com.mcremix.gametest.GT.p;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import com.mcremix.McRemix;
import com.mcremix.flint.FlintTools;
import com.mcremix.flint.Knapping;
import com.mcremix.flint.LooseFlint;
import com.mcremix.flint.LooseFlintBlock;
import com.mcremix.flint.LooseFlintFeature;
import com.mcremix.registry.ModFeatures;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkStatus;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.SimpleBlockConfiguration;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Section 146 of BUILD_NOTES (0.108.0; Taran, 2026-12-07: "Can you make flint placeable and have it generate in caves
 * close to the surface?"), 147 (0.108.1, a flat flake) and 148 (0.108.2; Taran, 2026-12-08: "make flint place in groups
 * of 1-2 but as dark grey cubes", "only generate on top of stone or gravel and replace stone buttons with WWOO
 * installed"): flint set down as loose flint, one or two cubes a block, knapping kept on stone unless the player sneaks,
 * loose flint breaking back into its flint, flint lying on stone and gravel cave floors near the ground, and WWOO's
 * stone buttons becoming flint.
 */
@GameTestHolder(McRemix.ID)
@PrefixGameTestTemplate(false)
public class LooseFlintTests {

	static int pieces(GameTestHelper h, BlockPos rel) {
		BlockState state = h.getBlockState(rel);
		return state.is(FlintTools.LOOSE_FLINT.get()) ? state.getValue(LooseFlintBlock.PIECES) : 0;
	}

	/** Flint used on the ground goes down as a cube, and a click on it adds a second; a third does nothing. */
	@GameTest(template = GT.PLATFORM)
	public static void flintGoesDownAndStacksToTwo(GameTestHelper h) {
		BlockPos dirt = p(4, 2, 4), above = dirt.above();
		h.setBlock(dirt, Blocks.DIRT);
		TestPlayer player = GT.player(h, p(4, 2, 2));
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.FLINT, 4));
		InteractionResult result = GT.click(h, player, dirt, Direction.UP, 0, player.getMainHandItem());
		h.assertTrue(result.consumesAction() && pieces(h, above) == 1 && GT.count(player, Items.FLINT) == 3,
			"flint used on dirt should go down as one cube, got " + result + ", " + h.getBlockState(above) + ", "
				+ GT.count(player, Items.FLINT) + " flint left");
		GT.click(h, player, above, Direction.UP, 0, player.getMainHandItem());
		h.assertTrue(pieces(h, above) == 2 && GT.count(player, Items.FLINT) == 2,
			"a click on it should add a second cube, is " + h.getBlockState(above));
		result = GT.click(h, player, above, Direction.UP, 0, player.getMainHandItem());
		h.assertFalse(result.consumesAction(), "a third should pass, got " + result);
		h.assertTrue(pieces(h, above) == 2 && GT.count(player, Items.FLINT) == 2 && h.getBlockState(above.above()).isAir(),
			"and change nothing: no third cube, nothing on top");
		h.assertTrue(GT.count(player, FlintTools.KNAPPED_FLINT.get()) == 0, "and knap nothing");
		h.succeed();
	}

	/**
	 * Loose flint lies turned toward whoever set it down and keeps that turn as a cube is added, and its outline turns
	 * with it: the model is turned by the blockstate, so an outline left facing north would miss the cubes. Each count's
	 * outline facing north is its model's own box (read from the models the generator wrote), so the two can't drift
	 * apart.
	 */
	@GameTest(template = GT.PLATFORM)
	public static void looseFlintTurnsWithItsOutline(GameTestHelper h) {
		BlockPos dirt = p(4, 2, 4), above = dirt.above();
		h.setBlock(dirt, Blocks.DIRT);
		TestPlayer player = GT.player(h, p(2, 2, 4));
		player.setYRot(-90); // looking east, at the dirt
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.FLINT, 2));
		GT.click(h, player, dirt, Direction.UP, 0, player.getMainHandItem());
		GT.click(h, player, above, Direction.UP, 0, player.getMainHandItem());
		BlockState laid = h.getBlockState(above);
		h.assertTrue(pieces(h, above) == 2 && laid.getValue(LooseFlintBlock.FACING) == Direction.WEST,
			"two cubes set down by a player looking east should face west, back at them, are " + laid);

		BlockPos abs = h.absolutePos(above);
		for (int n = 1; n <= LooseFlintBlock.MAX_PIECES; n++) {
			double[] model = modelBox(h, n);
			BlockState north = FlintTools.LOOSE_FLINT.get().defaultBlockState().setValue(LooseFlintBlock.PIECES, n);
			Vec3 offset = north.getOffset(h.getLevel(), abs);
			AABB facingNorth = north.getShape(h.getLevel(), abs).bounds().move(offset.reverse());
			AABB expected = new AABB(model[0] / 16, model[1] / 16, model[2] / 16, model[3] / 16, model[4] / 16,
				model[5] / 16);
			h.assertTrue(close(facingNorth, expected), n + " cubes' outline facing north should be the model's box, "
				+ facingNorth + " against " + expected);
			for (Direction facing : new Direction[] { Direction.EAST, Direction.SOUTH, Direction.WEST }) {
				AABB turned = north.setValue(LooseFlintBlock.FACING, facing).getShape(h.getLevel(), abs).bounds()
					.move(offset.reverse());
				AABB want = expected;
				for (int t = 0; t < LooseFlintBlock.turns(facing); t++) // a quarter turn clockwise: (x, z) to (1 - z, x)
					want = new AABB(1 - want.maxZ, want.minY, want.minX, 1 - want.minZ, want.maxY, want.maxX);
				h.assertTrue(close(turned, want), n + " cubes facing " + facing + ": the outline should be the model's box "
					+ "turned with them, " + want + ", is " + turned);
			}
		}
		h.succeed();
	}

	/** The model's box in pixels for {@code pieces} cubes, from every element, unturned: x0, y0, z0, x1, y1, z1. */
	static double[] modelBox(GameTestHelper h, int pieces) {
		String path = "/assets/" + McRemix.ID + "/models/block/loose_flint_" + pieces + ".json";
		try (InputStream in = LooseFlintTests.class.getResourceAsStream(path)) {
			if (in == null)
				throw new GameTestAssertException("no model at " + path);
			JsonObject model = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
			double[] box = { 16, 16, 16, 0, 0, 0 };
			for (JsonElement e : model.getAsJsonArray("elements")) {
				JsonArray from = e.getAsJsonObject().getAsJsonArray("from"), to = e.getAsJsonObject().getAsJsonArray("to");
				for (int i = 0; i < 3; i++) {
					box[i] = Math.min(box[i], from.get(i).getAsDouble());
					box[i + 3] = Math.max(box[i + 3], to.get(i).getAsDouble());
				}
			}
			return box;
		} catch (IOException e) {
			throw new GameTestAssertException("couldn't read " + path + ": " + e);
		}
	}

	static boolean close(AABB a, AABB b) {
		return Math.abs(a.minX - b.minX) < 1e-6 && Math.abs(a.minY - b.minY) < 1e-6 && Math.abs(a.minZ - b.minZ) < 1e-6
			&& Math.abs(a.maxX - b.maxX) < 1e-6 && Math.abs(a.maxY - b.maxY) < 1e-6 && Math.abs(a.maxZ - b.maxZ) < 1e-6;
	}

	/** A click on stone still knaps; a sneaking player sets the flint down on it instead. */
	@GameTest(template = GT.PLATFORM)
	public static void flintKnapsOnStoneUnlessSneaking(GameTestHelper h) {
		BlockPos stone = p(4, 2, 4), above = stone.above();
		h.setBlock(stone, Blocks.STONE);
		TestPlayer player = GT.player(h, p(4, 2, 2));
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.FLINT, 3));
		FlintTests.strike(h, player, stone, Knapping.STRIKES_NEEDED);
		h.assertTrue(GT.count(player, FlintTools.KNAPPED_FLINT.get()) == 1 && h.getBlockState(above).isAir(),
			"four clicks on stone should knap a flake and set nothing down, above is " + h.getBlockState(above));
		player.setShiftKeyDown(true);
		InteractionResult result = GT.click(h, player, stone, Direction.UP, 0, player.getMainHandItem());
		h.assertTrue(result.consumesAction() && pieces(h, above) == 1 && GT.count(player, Items.FLINT) == 1,
			"a sneaking click on stone should set the flint down, got " + result + ", " + h.getBlockState(above));
		h.assertTrue(GT.count(player, FlintTools.KNAPPED_FLINT.get()) == 1, "and knap nothing more");
		h.succeed();
	}

	/** A block that does something when used still does it: flint on a crafting table sets nothing down. */
	@GameTest(template = GT.PLATFORM)
	public static void blocksStillTakeTheirClick(GameTestHelper h) {
		BlockPos table = p(4, 2, 4);
		h.setBlock(table, Blocks.CRAFTING_TABLE);
		TestPlayer player = GT.player(h, p(4, 2, 2));
		InteractionResult result = GT.click(h, player, table, Direction.UP, 0, new ItemStack(Items.FLINT, 2));
		h.assertTrue(result.consumesAction() && h.getBlockState(table.above()).isAir()
			&& GT.count(player, Items.FLINT) == 2, "the table should take the click and the flint stay in hand, got "
				+ result + ", " + h.getBlockState(table.above()));
		// and flint won't go where there is no floor: the side of a block, over air
		BlockPos post = p(2, 3, 4);
		h.setBlock(post, Blocks.DIRT);
		result = GT.click(h, player, post, Direction.EAST, .5, new ItemStack(Items.FLINT, 2));
		h.assertFalse(result.consumesAction(), "flint on the side of a block over air should pass, got " + result);
		h.assertTrue(h.getBlockState(post.east()).isAir() && GT.count(player, Items.FLINT) == 2, "and set nothing down");
		h.succeed();
	}

	/** Loose flint breaks at once by hand into a flint for each cube, and drops them when its floor goes. */
	@GameTest(template = GT.PLATFORM)
	public static void looseFlintBreaksIntoItsFlint(GameTestHelper h) {
		BlockPos dirt = p(4, 2, 4), at = dirt.above();
		h.setBlock(dirt, Blocks.DIRT);
		BlockState two = FlintTools.LOOSE_FLINT.get().defaultBlockState().setValue(LooseFlintBlock.PIECES, 2);
		h.setBlock(at, two);
		h.assertTrue(two.getDestroySpeed(h.getLevel(), h.absolutePos(at)) == 0, "it should break at once");
		h.assertTrue(two.getBlock().getCloneItemStack(h.getLevel(), h.absolutePos(at), two).is(Items.FLINT),
			"picking it should give flint");
		List<ItemStack> drops = GT.breakWith(h, at, ItemStack.EMPTY);
		int flint = drops.stream().filter(s -> s.is(Items.FLINT)).mapToInt(ItemStack::getCount).sum();
		h.assertTrue(flint == 2 && drops.stream().allMatch(s -> s.is(Items.FLINT)),
			"two cubes broken by hand should give two flint, gave " + drops);

		h.setBlock(at, two.setValue(LooseFlintBlock.PIECES, 1));
		h.setBlock(dirt, Blocks.AIR);
		h.assertTrue(h.getBlockState(at).isAir(), "loose flint should go with its floor, is " + h.getBlockState(at));
		h.assertItemEntityCountIs(Items.FLINT, at, 1.5, 1); // one cube, one flint
		h.succeed();
	}

	/**
	 * The feature finds cave floors of stone or gravel a few blocks and more under the ground, never a floor of dirt or
	 * sand (0.108.2) or of something built, and lays flint on one: here a column of stone with a cave in it seven blocks
	 * down, one floored with gravel twelve down and a pocket only three down, and beside it caves floored with planks,
	 * dirt and sand. The columns stand clear of the platform, so all {@link LooseFlintFeature#DEEPEST} blocks under their
	 * tops are what the test built (under a test the framework leaves air and dirt of its own).
	 */
	@GameTest(template = GT.PLATFORM)
	public static void flintLiesOnCaveFloorsUnderTheGround(GameTestHelper h) {
		int top = 9 + LooseFlintFeature.DEEPEST, roof = top - 1;
		for (int x : new int[] { 1, 3 })
			for (int y = 9; y < top; y++)
				h.setBlock(p(x, y, 2), Blocks.STONE);
		BlockPos ground = p(1, top, 2);
		h.setBlock(p(1, top - 3, 2), Blocks.AIR); // three down: too shallow
		h.setBlock(p(1, top - 7, 2), Blocks.AIR); // seven down, on stone
		h.setBlock(p(1, top - 6, 2), Blocks.AIR);
		h.setBlock(p(1, top - 13, 2), Blocks.GRAVEL); // twelve down, on gravel
		h.setBlock(p(1, top - 12, 2), Blocks.AIR);
		h.setBlock(p(1, top - 11, 2), Blocks.AIR);
		// beside it, the same caves floored with planks, dirt and sand
		int[][] soft = { { 8, 0 }, { 13, 1 }, { 19, 2 } };
		Block[] floorsOf = { Blocks.OAK_PLANKS, Blocks.DIRT, Blocks.SAND };
		for (int[] f : soft) {
			h.setBlock(p(3, top - f[0], 2), floorsOf[f[1]]);
			h.setBlock(p(3, top - f[0] + 1, 2), Blocks.AIR);
			h.setBlock(p(3, top - f[0] + 2, 2), Blocks.AIR);
		}
		h.assertTrue(h.getBlockState(p(1, roof, 2)).is(Blocks.STONE), "the column should be built");

		BlockPos cave = p(1, top - 7, 2), gravelCave = p(1, top - 12, 2);
		List<BlockPos> floors = LooseFlintFeature.floors(h.getLevel(), h.absolutePos(ground));
		h.assertTrue(floors.equals(List.of(h.absolutePos(cave), h.absolutePos(gravelCave))),
			"the floors should be the cave's seven down, on stone, and twelve down, on gravel, found "
				+ floors.stream().map(h::relativePos).toList());
		h.assertTrue(LooseFlintFeature.floors(h.getLevel(), h.absolutePos(p(3, top, 2))).isEmpty(),
			"floors of planks, dirt and sand should be no floors, found "
				+ LooseFlintFeature.floors(h.getLevel(), h.absolutePos(p(3, top, 2))).stream().map(h::relativePos).toList());
		h.assertTrue(LooseFlintFeature.share(LooseFlintFeature.SHALLOWEST - 1) == 0
			&& LooseFlintFeature.share(LooseFlintFeature.SHALLOWEST) == 1
			&& LooseFlintFeature.share(LooseFlintFeature.FULL_DEPTH) == 1
			&& LooseFlintFeature.share(LooseFlintFeature.FULL_DEPTH + 1) < 1
			&& LooseFlintFeature.share(LooseFlintFeature.DEEPEST) > 0
			&& LooseFlintFeature.share(LooseFlintFeature.DEEPEST + 1) == 0,
			"floors should count in full to " + LooseFlintFeature.FULL_DEPTH + " down, then less, to none past "
				+ LooseFlintFeature.DEEPEST);

		boolean placed = ModFeatures.LOOSE_FLINT.get().place(NoneFeatureConfiguration.INSTANCE, h.getLevel(),
			h.getLevel().getChunkSource().getGenerator(), RandomSource.create(146), h.absolutePos(ground));
		h.assertTrue(placed && (pieces(h, cave) > 0) != (pieces(h, gravelCave) > 0),
			"the feature should lay flint on one of the two floors, there is " + h.getBlockState(cave) + " and "
				+ h.getBlockState(gravelCave));
		boolean elsewhere = !h.getBlockState(p(1, top - 3, 2)).isAir() || !h.getBlockState(cave.above()).isAir()
			|| !h.getBlockState(gravelCave.above()).isAir();
		for (int[] f : soft)
			elsewhere |= !h.getBlockState(p(3, top - f[0] + 1, 2)).isAir();
		h.assertFalse(elsewhere, "and nowhere else");
		// clear the columns away: they stand above what the framework clears for the next test here
		for (int x : new int[] { 1, 3 })
			for (int y = top; y >= 9; y--)
				h.setBlock(p(x, y, 2), Blocks.AIR);
		h.succeed();
	}

	/** Every overworld biome lays it as it decorates its caves, and the Nether none. */
	@GameTest(template = GT.PLATFORM)
	public static void overworldBiomesLayLooseFlint(GameTestHelper h) {
		Registry<Biome> biomes = h.getLevel().registryAccess().registryOrThrow(Registries.BIOME);
		ResourceKey<PlacedFeature> key = ResourceKey.create(Registries.PLACED_FEATURE, McRemix.asResource("loose_flint"));
		h.assertTrue(h.getLevel().registryAccess().registryOrThrow(Registries.PLACED_FEATURE).containsKey(key),
			"the placed feature should load");
		for (ResourceKey<Biome> biome : List.of(Biomes.PLAINS, Biomes.FOREST, Biomes.DESERT, Biomes.SNOWY_SLOPES,
			Biomes.OCEAN, Biomes.DRIPSTONE_CAVES)) {
			HolderSet<PlacedFeature> step = biomes.getOrThrow(biome).getGenerationSettings().features()
				.get(GenerationStep.Decoration.UNDERGROUND_DECORATION.ordinal());
			h.assertTrue(step.stream().filter(f -> f.is(key)).count() == 1, biome.location() + " should lay loose flint");
		}
		for (Holder<PlacedFeature> f : biomes.getOrThrow(Biomes.NETHER_WASTES).getGenerationSettings().features().stream()
			.flatMap(HolderSet::stream).toList())
			h.assertFalse(f.is(key), "the Nether should lay none");
		h.succeed();
	}

	/**
	 * A stone button pressed flat on a floor, as WWOO scatters over its deserts and badlands, goes down as loose flint
	 * when a chunk generates (0.108.2), turned as the button was; a button that isn't pressed, as in a structure's door,
	 * stays a button, and so does one on a wall or of another stone. Checked through a real worldgen region over the
	 * test's chunks, which runs the {@code WorldGenRegion} mixin; with WWOO loaded, every button its pebble feature can
	 * place is checked to be one that becomes flint.
	 */
	@GameTest(template = GT.PLATFORM)
	public static void wwooStoneButtonsBecomeFlint(GameTestHelper h) {
		BlockState pressed = Blocks.STONE_BUTTON.defaultBlockState().setValue(ButtonBlock.FACE, AttachFace.FLOOR)
			.setValue(ButtonBlock.FACING, Direction.EAST).setValue(ButtonBlock.POWERED, true);
		BlockState working = pressed.setValue(ButtonBlock.POWERED, false);
		BlockState onWall = pressed.setValue(ButtonBlock.FACE, AttachFace.WALL);
		BlockState oak = Blocks.OAK_BUTTON.defaultBlockState().setValue(ButtonBlock.FACE, AttachFace.FLOOR)
			.setValue(ButtonBlock.POWERED, true);

		BlockPos centre = h.absolutePos(p(4, 2, 4));
		ChunkPos mid = new ChunkPos(centre);
		List<ChunkAccess> chunks = new ArrayList<>();
		for (int dz = -1; dz <= 1; dz++)
			for (int dx = -1; dx <= 1; dx++)
				chunks.add(h.getLevel().getChunk(mid.x + dx, mid.z + dz));
		WorldGenRegion region = new WorldGenRegion(h.getLevel(), chunks, ChunkStatus.FEATURES, 1);

		BlockPos[] at = { p(2, 2, 2), p(4, 2, 2), p(6, 2, 2), p(2, 2, 4) };
		BlockState[] set = { pressed, working, onWall, oak };
		for (int i = 0; i < at.length; i++) {
			h.setBlock(at[i].below(), Blocks.SAND);
			region.setBlock(h.absolutePos(at[i]), set[i], Block.UPDATE_CLIENTS);
		}
		BlockState flint = h.getBlockState(at[0]);
		h.assertTrue(flint.is(FlintTools.LOOSE_FLINT.get()) && flint.getValue(LooseFlintBlock.FACING) == Direction.EAST,
			"a pressed stone button on the floor should go down as flint facing east, is " + flint);
		h.assertTrue(h.getBlockState(at[1]) == working && h.getBlockState(at[2]) == onWall && h.getBlockState(at[3]) == oak,
			"a button not pressed, one on a wall and an oak one should stay, are " + h.getBlockState(at[1]) + ", "
				+ h.getBlockState(at[2]) + ", " + h.getBlockState(at[3]));
		Registry<Biome> biomes = h.getLevel().registryAccess().registryOrThrow(Registries.BIOME);
		Holder<Biome> plains = biomes.getHolderOrThrow(Biomes.PLAINS);
		Holder<Biome> desert = biomes.getHolderOrThrow(Biomes.DESERT);
		h.assertTrue(LooseFlint.fromButton(pressed, centre, desert) == Blocks.AIR.defaultBlockState(),
			"a pebble in a desert should go down as nothing, is " + LooseFlint.fromButton(pressed, centre, desert));
		h.assertTrue(LooseFlint.fromButton(working, centre, desert) == null,
			"a working button in a desert should stay a button");
		BlockState badlands = LooseFlint.fromButton(pressed, centre, biomes.getHolderOrThrow(Biomes.BADLANDS));
		h.assertTrue(badlands != null && badlands.is(FlintTools.LOOSE_FLINT.get()),
			"a pebble in the badlands should still become flint, is " + badlands);
		int twos = 0;
		for (int i = 0; i < 300; i++)
			if (LooseFlint.fromButton(pressed, new BlockPos(i * 7, 64, i * 13), plains).getValue(LooseFlintBlock.PIECES) == 2)
				twos++;
		h.assertTrue(twos > 60 && twos < 140, "about one in three should be two cubes, " + twos + " of 300");

		ConfiguredFeature<?, ?> pebbles = h.getLevel().registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE)
			.get(new ResourceLocation("wythers", "decor/stone_buttons"));
		if (pebbles != null) {
			h.assertTrue(pebbles.config() instanceof SimpleBlockConfiguration, "WWOO's pebbles should be one block each");
			RandomSource random = RandomSource.create(148);
			for (int i = 0; i < 40; i++) {
				BlockState button = ((SimpleBlockConfiguration) pebbles.config()).toPlace().getState(random, centre);
				h.assertTrue(LooseFlint.fromButton(button, centre, plains) != null
					&& LooseFlint.fromButton(button, centre, desert) != null, "WWOO's pebble " + button + " should be swapped");
			}
		}
		for (BlockPos pos : at) {
			h.setBlock(pos, Blocks.AIR);
			h.setBlock(pos.below(), Blocks.AIR);
		}
		h.succeed();
	}
}
