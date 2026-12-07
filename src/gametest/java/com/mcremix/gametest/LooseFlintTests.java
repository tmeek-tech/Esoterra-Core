package com.mcremix.gametest;

import static com.mcremix.gametest.GT.p;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import com.mcremix.McRemix;
import com.mcremix.flint.FlintTools;
import com.mcremix.flint.Knapping;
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
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Section 146 of BUILD_NOTES (0.108.0; Taran, 2026-12-07: "Can you make flint placeable and have it generate in caves
 * close to the surface?") and 147 (0.108.1, Taran's card: one flat flake a block): flint set down as loose flint, a
 * flake a block, knapping kept on stone unless the player sneaks, loose flint breaking back into its flint, and flint
 * lying on cave floors near the ground.
 */
@GameTestHolder(McRemix.ID)
@PrefixGameTestTemplate(false)
public class LooseFlintTests {

	static boolean flake(GameTestHelper h, BlockPos rel) {
		return h.getBlockState(rel).is(FlintTools.LOOSE_FLINT.get());
	}

	/** Flint used on the ground goes down as one flake, and flint used on that flake does nothing: one a block. */
	@GameTest(template = GT.PLATFORM)
	public static void flintGoesDownAsOneFlake(GameTestHelper h) {
		BlockPos dirt = p(4, 2, 4), above = dirt.above();
		h.setBlock(dirt, Blocks.DIRT);
		TestPlayer player = GT.player(h, p(4, 2, 2));
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.FLINT, 3));
		InteractionResult result = GT.click(h, player, dirt, Direction.UP, 0, player.getMainHandItem());
		h.assertTrue(result.consumesAction() && flake(h, above) && GT.count(player, Items.FLINT) == 2,
			"flint used on dirt should go down as a flake, got " + result + ", " + h.getBlockState(above) + ", "
				+ GT.count(player, Items.FLINT) + " flint left");
		BlockState laid = h.getBlockState(above);
		result = GT.click(h, player, above, Direction.UP, 0, player.getMainHandItem());
		h.assertFalse(result.consumesAction(), "flint used on the flake should pass, got " + result);
		h.assertTrue(h.getBlockState(above) == laid && GT.count(player, Items.FLINT) == 2
			&& h.getBlockState(above.above()).isAir(), "and change nothing: the same flake, nothing on top, the flint in "
				+ "hand, is " + h.getBlockState(above) + " under " + h.getBlockState(above.above()));
		h.assertTrue(GT.count(player, FlintTools.KNAPPED_FLINT.get()) == 0, "and knap nothing");
		h.succeed();
	}

	/**
	 * Loose flint lies turned toward whoever set it down, and its outline turns with it: the model is turned by the
	 * blockstate, so an outline left facing north would miss the flake. The outline facing north is the model's own box
	 * (read from the model the generator wrote), so the two can't drift apart.
	 */
	@GameTest(template = GT.PLATFORM)
	public static void looseFlintTurnsWithItsOutline(GameTestHelper h) {
		BlockPos dirt = p(4, 2, 4), above = dirt.above();
		h.setBlock(dirt, Blocks.DIRT);
		TestPlayer player = GT.player(h, p(2, 2, 4));
		player.setYRot(-90); // looking east, at the dirt
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.FLINT, 1));
		GT.click(h, player, dirt, Direction.UP, 0, player.getMainHandItem());
		BlockState laid = h.getBlockState(above);
		h.assertTrue(flake(h, above) && laid.getValue(LooseFlintBlock.FACING) == Direction.WEST,
			"a flake set down by a player looking east should face west, back at them, is " + laid);

		double[] model = modelBox(h);
		BlockPos abs = h.absolutePos(above);
		BlockState north = FlintTools.LOOSE_FLINT.get().defaultBlockState();
		Vec3 offset = north.getOffset(h.getLevel(), abs);
		AABB facingNorth = north.getShape(h.getLevel(), abs).bounds().move(offset.reverse());
		AABB expected = new AABB(model[0] / 16, model[1] / 16, model[2] / 16, model[3] / 16, model[4] / 16,
			model[5] / 16);
		h.assertTrue(close(facingNorth, expected), "the outline facing north should be the model's box, "
			+ facingNorth + " against " + expected);
		for (Direction facing : new Direction[] { Direction.EAST, Direction.SOUTH, Direction.WEST }) {
			AABB turned = north.setValue(LooseFlintBlock.FACING, facing).getShape(h.getLevel(), abs).bounds()
				.move(offset.reverse());
			AABB want = expected;
			for (int t = 0; t < LooseFlintBlock.turns(facing); t++) // a quarter turn clockwise: (x, z) to (1 - z, x)
				want = new AABB(1 - want.maxZ, want.minY, want.minX, 1 - want.minZ, want.maxY, want.maxX);
			h.assertTrue(close(turned, want), "facing " + facing + " the outline should be the model's box turned with "
				+ "it, " + want + ", is " + turned);
		}
		h.succeed();
	}

	/** The model's box in pixels, from every element: x0, y0, z0, x1, y1, z1. */
	static double[] modelBox(GameTestHelper h) {
		String path = "/assets/" + McRemix.ID + "/models/block/loose_flint.json";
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
		h.assertTrue(result.consumesAction() && flake(h, above) && GT.count(player, Items.FLINT) == 1,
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

	/** Loose flint breaks at once by hand into its flint, and drops it when its floor goes. */
	@GameTest(template = GT.PLATFORM)
	public static void looseFlintBreaksIntoItsFlint(GameTestHelper h) {
		BlockPos dirt = p(4, 2, 4), at = dirt.above();
		h.setBlock(dirt, Blocks.DIRT);
		BlockState flake = FlintTools.LOOSE_FLINT.get().defaultBlockState();
		h.setBlock(at, flake);
		h.assertTrue(flake.getDestroySpeed(h.getLevel(), h.absolutePos(at)) == 0, "it should break at once");
		h.assertTrue(flake.getBlock().getCloneItemStack(h.getLevel(), h.absolutePos(at), flake).is(Items.FLINT),
			"picking it should give flint");
		List<ItemStack> drops = GT.breakWith(h, at, ItemStack.EMPTY);
		int flint = drops.stream().filter(s -> s.is(Items.FLINT)).mapToInt(ItemStack::getCount).sum();
		h.assertTrue(flint == 1 && drops.stream().allMatch(s -> s.is(Items.FLINT)),
			"a flake broken by hand should give one flint, gave " + drops);

		h.setBlock(at, flake);
		h.setBlock(dirt, Blocks.AIR);
		h.assertTrue(h.getBlockState(at).isAir(), "loose flint should go with its floor, is " + h.getBlockState(at));
		h.assertItemEntityCountIs(Items.FLINT, at, 1.5, 1);
		h.succeed();
	}

	/**
	 * The feature finds cave floors a few blocks and more under the ground, never a floor of something built, and lays
	 * flint on one: here a column of stone with a cave in it seven blocks down, a pocket only three down, and beside it a
	 * cave floored with planks. The columns stand clear of the platform, so all {@link LooseFlintFeature#DEEPEST} blocks
	 * under their tops are what the test built (under a test the framework leaves air and dirt of its own).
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
		h.setBlock(p(3, top - 8, 2), Blocks.OAK_PLANKS); // seven down, on planks
		h.setBlock(p(3, top - 7, 2), Blocks.AIR);
		h.setBlock(p(3, top - 6, 2), Blocks.AIR);
		h.assertTrue(h.getBlockState(p(1, roof, 2)).is(Blocks.STONE), "the column should be built");

		BlockPos cave = p(1, top - 7, 2);
		List<BlockPos> floors = LooseFlintFeature.floors(h.getLevel(), h.absolutePos(ground));
		h.assertTrue(floors.equals(List.of(h.absolutePos(cave))), "the only floor should be the cave's seven down, found "
			+ floors.stream().map(h::relativePos).toList());
		h.assertTrue(LooseFlintFeature.floors(h.getLevel(), h.absolutePos(p(3, top, 2))).isEmpty(),
			"a floor of planks should be no floor");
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
		h.assertTrue(placed && flake(h, cave), "the feature should lay flint on the cave's floor, there is "
			+ h.getBlockState(cave));
		h.assertTrue(h.getBlockState(p(1, top - 3, 2)).isAir() && h.getBlockState(p(3, top - 7, 2)).isAir()
			&& h.getBlockState(cave.above()).isAir(), "and nowhere else");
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
}
