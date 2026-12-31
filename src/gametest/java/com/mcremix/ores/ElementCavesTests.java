package com.mcremix.ores;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;

import com.mcremix.McRemix;
import com.mcremix.compat.Leftovers;
import com.mcremix.fluids.Chemical;
import com.mcremix.gametest.GT;
import com.mcremix.heat.HeatLevel;
import com.mcremix.kiln.KilnProcessing;
import com.mcremix.ores.Formation.Spec;
import com.mcremix.radiation.Radiation;
import com.mcremix.radiation.Radioactivity;
import com.mcremix.registry.ModAir;
import com.mcremix.registry.ModHardMetals;
import com.mcremix.registry.ModOres;
import com.mcremix.registry.ModPlatinum;
import com.mcremix.registry.ModTags;
import com.mcremix.registry.ModUv;
import com.simibubi.create.content.processing.recipe.ProcessingRecipe;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SeaPickleBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Esoterra: Depths' caves of single elements (0.161.0): where they are, this mod's own ores of what they hold stay out of
 * the ground, its machines take the caves' rock and crystals as they are, and cobalt and the platinum metals come from
 * the caves' ores instead of out of leftovers; where they are not, everything is as it was. What does not need that mod is
 * held to both ways round. The rest is held to whichever way the tests run: ./gradlew runGameTestServer, and the same with
 * -Pcompanions -PexplorationRemix=&lt;that mod's jar>.
 */
@GameTestHolder(McRemix.ID)
@PrefixGameTestTemplate(false)
public class ElementCavesTests {
	/** What each of the caves' minerals goes by in recipes, and the blocks of theirs that count as it. */
	private static final Map<Mineral, List<String>> TAKEN = Map.of(
		Mineral.SPODUMENE, List.of("kunzite_crystal", "hiddenite_crystal", "spodumene_crystal", "large_kunzite_bud",
			"kunzite_cluster", "hiddenite_cluster"),
		Mineral.LEPIDOLITE, List.of("lepidolite", "lepidolite_books"),
		Mineral.POLLUCITE, List.of("pollucite"),
		Mineral.URANINITE, List.of("pitchblende", "reactor_pitchblende", "gummite"),
		Mineral.CHROMITE, List.of("chromitite"),
		Mineral.PENTLANDITE, List.of("pentlandite", "molten_pentlandite"));
	/** The recipe each goes into first. */
	private static final Map<Mineral, String> FIRST_STEP = Map.of(
		Mineral.SPODUMENE, "firing/roasted_spodumene", Mineral.LEPIDOLITE, "mixing/lepidolite_liquor",
		Mineral.POLLUCITE, "mixing/pollucite_liquor", Mineral.URANINITE, "mixing/uranium_liquor",
		Mineral.CHROMITE, "mixing/sodium_chromate", Mineral.PENTLANDITE, "firing/nickel_calcine");

	private static Block depths(String name) {
		ResourceLocation id = new ResourceLocation(ElementCaves.DEPTHS, name);
		if (!ForgeRegistries.BLOCKS.containsKey(id))
			throw new IllegalStateException("Esoterra: Depths should have a block " + name);
		return ForgeRegistries.BLOCKS.getValue(id);
	}

	/**
	 * With the caves, a world as deep as Esoterra: Depths' has none of this mod's own ore of what they hold, but for
	 * nothing else missing; without them every formation is drawn as before. Carnotite under the badlands, uranium's other
	 * ore, stays either way.
	 */
	@GameTest(template = GT.PLATFORM)
	public static void theOresOfWhatTheCavesHoldStayOutOfTheGround(GameTestHelper h) {
		Set<Formation> left = new HashSet<>();
		Set<Mineral> held = Set.copyOf(ElementCaves.MINERALS);
		for (Formation formation : Formation.values()) {
			Spec s = formation.spec;
			h.assertFalse(OreBodies.leftToCaves(s, false), formation + " should be drawn where there are no such caves");
			if (OreBodies.leftToCaves(s, true)) {
				left.add(formation);
				h.assertTrue(held.contains(s.mineral), formation + " is left out for " + s.mineral + ", which the caves "
					+ "don't hold");
				continue;
			}
			// a dike is still drawn, for its columbite: see below
			if (s.inElementCaves || !OreBodies.drawnIn(s, Formation.Galleries.BOTTOM, 319))
				continue;
			for (Mineral mineral : new Mineral[] { s.mineral, s.accessory, s.halo, s.cap, s.core, s.trace })
				h.assertFalse(mineral != null && held.contains(mineral), formation + " should hold no " + mineral
					+ " where the caves do");
		}
		h.assertTrue(left.equals(Set.of(Formation.CHROMITE_DEEP, Formation.PENTLANDITE_DEEP, Formation.URANINITE_DEEP)),
			"the deep chromite, nickel and pitchblende should be left to the caves and nothing else, are " + left);
		h.assertTrue(OreBodies.drawnIn(Formation.CARNOTITE.spec, Formation.Galleries.BOTTOM, 319)
			&& !OreBodies.leftToCaves(Formation.CARNOTITE.spec, true), "carnotite should stay under the badlands");
		h.succeed();
	}

	/**
	 * A pegmatite dike cuts the same rock with the caves or without, but with them the crystals the caves hold are not in
	 * it, only the odd black columbite, which they don't (0.169.0).
	 */
	@GameTest(template = GT.PLATFORM)
	public static void pegmatiteHoldsOnlyColumbiteWhereTheCavesHoldItsCrystals(GameTestHelper h) {
		Body dike = null;
		for (int i = 0; dike == null; i++)
			dike = Body.plan(Formation.PEGMATITE, 0x5EED0F0AEL, i, 0, 3, (x, z) -> true);
		BlockState granite = Blocks.GRANITE.defaultBlockState(), bare = ModOres.PEGMATITE.getDefaultState();
		for (int what : new int[] { Body.ROCK, Body.MAIN, Body.ACCESSORY, Body.CORE }) {
			h.assertTrue(dike.place(what, granite, true) == bare, "with the caves a dike should be bare pegmatite, is "
				+ dike.place(what, granite, true));
			h.assertTrue(dike.place(what, granite, false) == bare == (what == Body.ROCK), "without them its crystals "
				+ "should be in it, " + dike.place(what, granite, false));
			h.assertTrue(dike.place(what, Blocks.DIRT.defaultBlockState(), true) == null, "it should cut only rock");
		}
		BlockState columbite = Rocks.ore(Mineral.COLUMBITE, Host.PEGMATITE);
		for (boolean caves : new boolean[] { false, true })
			h.assertTrue(columbite != null && dike.place(Body.TRACE, granite, caves) == columbite,
				"its columbite should be in it " + (caves ? "with" : "without") + " the caves");
		h.succeed();
	}

	/**
	 * The first step of every route that starts from one of these minerals takes this mod's own of it as it always did,
	 * and, with the caves, each block of theirs that is made of it, straight from the wall.
	 */
	@GameTest(template = GT.PLATFORM)
	public static void theMachinesTakeTheCavesRockAndCrystals(GameTestHelper h) {
		h.assertTrue(FIRST_STEP.keySet().equals(Set.copyOf(ElementCaves.MINERALS))
			&& TAKEN.keySet().equals(FIRST_STEP.keySet()), "every mineral of the caves should be looked at here");
		for (Mineral mineral : ElementCaves.MINERALS) {
			String step = FIRST_STEP.get(mineral);
			Recipe<?> recipe = recipe(h, step);
			h.assertTrue(recipe != null, step + " should load");
			Item own = ForgeRegistries.ITEMS.getValue(new ResourceLocation(mineral.drop));
			h.assertTrue(takes(recipe, own), step + " should take this mod's own " + own);
			if (!ElementCaves.there())
				continue;
			for (String name : TAKEN.get(mineral))
				h.assertTrue(takes(recipe, depths(name).asItem()), step + " should take Esoterra: Depths' " + name);
			h.assertFalse(takes(recipe, depths("cleavelandite").asItem()), step + " should not take plain feldspar");
		}
		h.succeed();
	}

	/**
	 * Cobalt and the platinum metals each have one way in: without the caves, cobalt out of the residue that nodules and
	 * crude nickel leave and palladium out of crude platinum's liquor; with them, cobalt out of cobaltite roasted Hot,
	 * arsenic coming off it, and palladium out of the platinum reef, while a crude nugget goes straight to platinum's
	 * salt. Nothing this mod has a recipe for is left needing what has no source, and the reef's liquor goes on as the
	 * nugget's does.
	 */
	@GameTest(template = GT.PLATFORM)
	public static void cobaltAndThePlatinumMetalsHaveOneWayIn(GameTestHelper h) {
		boolean caves = ElementCaves.there();
		for (String without : List.of("mixing/manganese_liquor", "vat_mixing/nickel_carbonyl", "mixing/cobalt_liquor",
			"mixing/cobalt_carbonate", "firing/cobalt_oxide", "mixing/platinum_liquor"))
			h.assertTrue(recipe(h, without) != null == !caves, without + " should load only without the caves");
		for (String with : List.of("mixing/manganese_liquor_without_cobalt", "vat_mixing/nickel_carbonyl_without_cobalt",
			"firing/cobalt_oxide_from_cobaltite", "mixing/platinum_liquor_from_reef", "mixing/platinum_salt_from_nugget"))
			h.assertTrue(recipe(h, with) != null == caves, with + " should load only with the caves");

		Set<Item> gone = Set.copyOf(Leftovers.gone());
		h.assertTrue(gone.contains(ModHardMetals.COBALT_RESIDUE.get()) == caves
			&& gone.contains(ModHardMetals.CHROMITE.get()) == caves, "what has no source with the caves should be gone "
				+ "from the creative tabs and JEI, and only then");
		// (the crushing of this mod's own ores stays, for a block of one that somebody still has)
		Set<String> ores = ElementCaves.MINERALS.stream().map(m -> "crushing/" + m.id + "_ore")
			.collect(Collectors.toSet());
		List<String> stuck = new ArrayList<>();
		for (Recipe<?> recipe : h.getLevel().getRecipeManager().getRecipes())
			if (caves && recipe.getId().getNamespace().equals(McRemix.ID) && recipe.getIngredients().stream()
				.map(Ingredient::getItems).anyMatch(items -> items.length > 0 && Arrays.stream(items).allMatch(s ->
					gone.contains(s.getItem()) && ForgeRegistries.ITEMS.getKey(s.getItem()).getNamespace().equals(McRemix.ID))))
				stuck.add(recipe.getId().getPath());
		stuck.removeAll(ores);
		h.assertTrue(stuck.isEmpty(), "with the caves nothing should be left that only what is gone goes into: " + stuck);

		if (caves) {
			KilnProcessing roast = KilnProcessing.find(h.getLevel(), new ItemStack(depths("cobaltite_ore"))).orElseThrow();
			h.assertTrue(roast.result().is(ModHardMetals.COBALT_OXIDE.get()) && roast.minHeat() == HeatLevel.HOT
				&& roast.byproduct().isFluidEqual(Chemical.ARSENIC_FUMES.stack(1)) && roast.byproduct().getAmount() == 100,
				"cobaltite should roast Hot into cobalt oxide, its arsenic coming off as fumes");
			ProcessingRecipe<?> reef = (ProcessingRecipe<?>) recipe(h, "mixing/platinum_liquor_from_reef");
			h.assertTrue(takes(reef, depths("platinum_reef").asItem()) && gives(reef, Chemical.PLATINUM_LIQUOR.stack(250))
				&& reef.getRollableResults().size() == 1 && reef.getRollableResults().get(0).getChance() == .25f
				&& reef.getRollableResults().get(0).getStack().is(ModPlatinum.BLACK_RESIDUE.get()), "aqua regia should "
					+ "take the reef's metals up, leaving a black residue one time in four");
			ProcessingRecipe<?> nugget = (ProcessingRecipe<?>) recipe(h, "mixing/platinum_salt_from_nugget");
			h.assertTrue(takes(nugget, ModAir.PLATINUM_NUGGET.get()) && nugget.getFluidResults().isEmpty()
				&& nugget.getRollableResults().size() == 1
				&& nugget.getRollableResults().get(0).getStack().is(ModPlatinum.PLATINUM_SALT.get()),
				"a crude nugget should give platinum's salt and none of the other metals");
		}
		h.succeed();
	}

	/**
	 * A block named with some of its properties gives its own dose in just those states, and the block's in the rest:
	 * Depths' reactor ore, a thousand times what it gives asleep while it is awake. (The sea pickle is this test's own.)
	 */
	@GameTest(template = GT.PLATFORM)
	public static void aBlockCanBeRadioactiveInSomeOfItsStates(GameTestHelper h) {
		BlockState pickles = Blocks.SEA_PICKLE.defaultBlockState();
		for (int n = 1; n <= 4; n++)
			for (boolean wet : new boolean[] { true, false }) {
				float dose = Radioactivity.block(pickles.setValue(SeaPickleBlock.PICKLES, n)
					.setValue(BlockStateProperties.WATERLOGGED, wet));
				h.assertTrue(dose == (n == 4 && !wet ? 3f : .5f), n + (wet ? " wet" : " dry") + " pickles give " + dose);
			}
		h.assertTrue(Radioactivity.block(Blocks.KELP.defaultBlockState()) == 0, "nothing else should give any");
		if (ElementCaves.there()) {
			BlockState asleep = depths("reactor_pitchblende").defaultBlockState();
			BlockState awake = asleep.setValue((BooleanProperty) asleep.getBlock().getStateDefinition()
				.getProperty("awake"), true);
			h.assertTrue(Radioactivity.block(asleep) == .004f && Radioactivity.block(awake) == 4f, "the reactor ore "
				+ "should give 0.004 asleep and 4 awake, gives " + Radioactivity.block(asleep) + " and "
				+ Radioactivity.block(awake));
			float inRock = Radioactivity.block(Rocks.ore(Mineral.URANINITE, Host.DEEPSLATE));
			float solid = Radioactivity.block(depths("pitchblende").defaultBlockState());
			h.assertTrue(inRock > 0 && solid > inRock, "a block of solid pitchblende should give more than this mod's ore of "
				+ "it in rock, " + inRock + ", gives " + solid);
		}
		h.succeed();
	}

	/**
	 * With the caves, autunite grows on their pitchblende as it does round this mod's own veins: in patches, on rock, in
	 * the open, and nowhere the pitchblende isn't. Radon comes off the same rock, and Depths' Blacklight Cap gives off
	 * ultraviolet.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 200)
	public static void autuniteGrowsInTheCavesPitchblende(GameTestHelper h) {
		if (!ElementCaves.there()) {
			for (TagKey<Block> empty : List.of(ModTags.Blocks.GIVES_ULTRAVIOLET, ModTags.Blocks.AUTUNITE_GROWS_ON))
				h.assertTrue(ForgeRegistries.BLOCKS.tags().getTag(empty).isEmpty(), empty + " is for the caves");
			h.succeed();
			return;
		}
		h.assertTrue(depths("blacklight_cap").defaultBlockState().is(ModTags.Blocks.GIVES_ULTRAVIOLET),
			"the Blacklight Cap should give off ultraviolet");
		for (String seeps : List.of("pitchblende", "reactor_pitchblende", "gummite"))
			h.assertTrue(depths(seeps).defaultBlockState().is(Radiation.SEEPS_RADON), seeps + " should seep radon");

		// a chunk far from the tests, a hall of pitchblende in its lower half and one of deepslate above
		ServerLevel level = h.getLevel();
		ChunkPos chunk = new ChunkPos(h.absolutePos(BlockPos.ZERO).offset(-20000, 0, -20000));
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		int x0 = chunk.getMinBlockX(), z0 = chunk.getMinBlockZ();
		BlockState pitch = depths("pitchblende").defaultBlockState(), slate = Blocks.DEEPSLATE.defaultBlockState();
		for (int y = -48; y < -16; y++)
			for (int x = x0; x < x0 + 16; x++)
				for (int z = z0; z < z0 + 16; z++) {
					boolean pillar = (x & 3) == 0 && (z & 3) == 0, floor = (y & 7) == 0;
					level.setBlock(pos.set(x, y, z), pillar || floor ? y < -32 ? pitch : slate
						: Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
				}
		AutuniteCrusts.draw(level, level.getChunk(chunk.x, chunk.z), level.getSeed(), x0, z0);
		int crusts = 0, open = 0;
		for (int y = -48; y < -16; y++)
			for (int x = x0; x < x0 + 16; x++)
				for (int z = z0; z < z0 + 16; z++) {
					BlockState there = level.getBlockState(pos.set(x, y, z));
					if (!there.is(ModUv.AUTUNITE_CRUST.get())) {
						open += there.isAir() && y < -32 ? 1 : 0;
						continue;
					}
					crusts++;
					boolean beside = false;
					for (Direction side : Direction.values())
						beside |= level.getBlockState(pos.set(x, y, z).move(side)).is(pitch.getBlock());
					h.assertTrue(beside, "autunite at " + x + " " + y + " " + z + " should have pitchblende beside it");
				}
		h.assertTrue(crusts > 40 && crusts < open, "autunite should grow in patches in the pitchblende hall, on "
			+ crusts + " of its " + (crusts + open) + " open blocks");
		h.succeed();
	}

	/** With the caves, every ore block of what they hold is out of the creative tabs, in whatever rock, and no other is. */
	@GameTest(template = GT.PLATFORM)
	public static void whatTheCavesReplaceIsHiddenWhole(GameTestHelper h) {
		Set<Item> gone = Set.copyOf(Leftovers.gone());
		Map<String, Boolean> wrong = new TreeMap<>();
		for (Mineral mineral : Mineral.values())
			for (Host host : mineral.hosts) {
				boolean hidden = gone.contains(ModOres.ore(mineral, host).asItem());
				if (hidden != (ElementCaves.there() && ElementCaves.MINERALS.contains(mineral)))
					wrong.put(mineral.blockId(host), hidden);
			}
		h.assertTrue(wrong.isEmpty(), "just the ores of what the caves hold should be left out of the tabs: " + wrong);
		h.succeed();
	}

	private static Recipe<?> recipe(GameTestHelper h, String path) {
		RecipeManager recipes = h.getLevel().getRecipeManager();
		return recipes.byKey(McRemix.asResource(path)).orElse(null);
	}

	private static boolean takes(Recipe<?> recipe, Item item) {
		return recipe.getIngredients().stream().anyMatch(i -> i.test(new ItemStack(item)));
	}

	private static boolean gives(ProcessingRecipe<?> recipe, FluidStack fluid) {
		return recipe.getFluidResults().stream().anyMatch(f -> f.isFluidStackIdentical(fluid));
	}
}
