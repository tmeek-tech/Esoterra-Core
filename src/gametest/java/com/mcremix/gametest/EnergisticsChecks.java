package com.mcremix.gametest;

import static com.mcremix.gametest.GT.p;

import java.io.IOException;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.lang.reflect.Proxy;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mcremix.McRemix;
import com.mcremix.energistics.Energistics;
import com.mcremix.energistics.ResearcherTrades;
import com.mcremix.energistics.Retired;
import com.mcremix.energistics.SkyStone;
import com.mcremix.fluids.Chemical;
import com.mcremix.kiln.SteelFurnaceBlockEntity;
import com.mcremix.moon.Moon;
import com.mcremix.moon.MoonChunkGenerator;
import com.mcremix.moon.MoonTerrain;
import com.mcremix.moon.SkyStoneMeteorite;
import com.mcremix.ponder.EnergisticsPonderPlugin;
import com.mcremix.registry.ModMoon;
import com.simibubi.create.content.processing.recipe.ProcessingRecipe;

import appeng.server.services.compass.CompassService;
import net.createmod.ponder.api.registration.MultiSceneBuilder;
import net.createmod.ponder.api.registration.PonderSceneRegistrationHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestFunction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.npc.VillagerTrades;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * What only a game with Applied Energistics can check ({@link EnergisticsTests}): it names that mod's classes, so it is
 * loaded only where that mod is.
 */
final class EnergisticsChecks {
	private EnergisticsChecks() {}

	static Collection<TestFunction> all() {
		List<TestFunction> tests = new ArrayList<>();
		add(tests, "skystonemeteoriteswholeonthemoon", 400, EnergisticsChecks::aSkyStoneMeteoriteIsWholeOnTheMoon);
		add(tests, "nometeoritesintheoverworld", 20, EnergisticsChecks::noneFallInTheOverworld);
		add(tests, "researchersellsnothingfromthemoon", 20, EnergisticsChecks::theResearcherSellsNothingFromTheMoon);
		add(tests, "energisticsrecipesareours", 60, EnergisticsChecks::itsRecipesAreOurs);
		add(tests, "everythingofenergisticshasasource", 60, EnergisticsChecks::everythingOfItsCanBeHad);
		add(tests, "energisticswordsareours", 20, EnergisticsChecks::itsWordsAreOursWhereTheyDiffer);
		add(tests, "ponderteacheswhattheguidedid", 40, EnergisticsChecks::ponderTeachesWhatItsGuideDid);
		add(tests, "certusquartzgrowsonaseed", 900, EnergisticsChecks::certusQuartzGrowsOnASeed);
		NetworkChecks.addTo(tests);
		ChipChecks.addTo(tests);
		return tests;
	}

	static void add(List<TestFunction> tests, String name, int ticks, Consumer<GameTestHelper> test) {
		tests.add(new TestFunction("defaultBatch", name, McRemix.ID + ":" + GT.PLATFORM, ticks, 0, true, test));
	}

	/**
	 * A sky stone meteorite stands on the moon as its crater works it out to, every block of it in every chunk it reaches,
	 * in a pool of glass, and once it is there its cube is what the Meteorite Compass points to.
	 */
	private static void aSkyStoneMeteoriteIsWholeOnTheMoon(GameTestHelper h) {
		ServerLevel moon = h.getLevel().getServer().getLevel(Moon.LEVEL);
		h.assertTrue(moon != null, "the moon should be there");
		MoonTerrain terrain = ((MoonChunkGenerator) moon.getChunkSource().getGenerator())
			.terrain(moon.getChunkSource().randomState());
		SkyStoneMeteorite meteorite = EnergisticsTests.craters(terrain, 1500).stream().filter(SkyStoneMeteorite::holdsOne)
			.min(Comparator.comparingDouble(c -> Math.hypot(c.x(), c.z()))).map(c -> SkyStoneMeteorite.in(terrain, c)).orElse(null);
		h.assertTrue(meteorite != null, "a big crater within 1500 blocks should hold one");
		Set<ChunkPos> chunks = new HashSet<>();
		BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
		int looked = 0;
		for (SkyStoneMeteorite.Placed placed : meteorite.blocks()) {
			BlockState wanted = SkyStone.state(placed);
			if (wanted == null)
				continue;
			BlockState there = moon.getBlockState(at.set(placed.x(), placed.y(), placed.z()));
			h.assertTrue(there == wanted, "at " + at + " there should be " + wanted + ", is " + there);
			chunks.add(new ChunkPos(at));
			looked++;
		}
		h.assertTrue(looked > 200 && chunks.size() > 1, "it should be " + looked + " blocks in more than one chunk, lies in "
			+ chunks.size());
		int glass = 0, mx = (int) Math.floor(meteorite.x), mz = (int) Math.floor(meteorite.z);
		for (int x = mx - 25; x <= mx + 25; x++)
			for (int z = mz - 25; z <= mz + 25; z++)
				if (meteorite.melted(x, z) > 0 && moon.getBlockState(at.set(x, (int) Math.floor(terrain.height(x + .5, z + .5)), z))
					.is(ModMoon.IMPACT_GLASS.get()))
					glass++;
		h.assertTrue(glass >= 12, "glass should lie round it, does on " + glass + " blocks");
		ChunkPos cube = new ChunkPos(new BlockPos(mx, 0, mz));
		h.assertTrue(CompassService.getDirection(moon, cube, 174).spin(), "over the cube the compass should spin");
		var from = CompassService.getDirection(moon, new ChunkPos(cube.x + 1, cube.z), 174);
		h.assertTrue(from.hasResult() && !from.spin(), "a chunk away it should point to it: " + from);
		h.succeed();
	}

	/** Its own meteorites may be set down in no biome at all, so none fall in the Overworld, nor on the moon a second time. */
	private static void noneFallInTheOverworld(GameTestHelper h) {
		Structure structure = h.getLevel().registryAccess().registryOrThrow(Registries.STRUCTURE).get(Energistics.id("meteorite"));
		h.assertTrue(structure != null, "Applied Energistics should have its meteorite structure");
		h.assertTrue(structure.biomes().size() == 0, "it should be allowed in no biome, is in " + structure.biomes().size());
		h.succeed();
	}

	/**
	 * The Fluix Researcher sells nothing a meteorite holds, neither sells nor wants anything this mod does without, and has a
	 * trade left at every level.
	 */
	private static void theResearcherSellsNothingFromTheMoon(GameTestHelper h) {
		var profession = ForgeRegistries.VILLAGER_PROFESSIONS.getValue(Energistics.id(ResearcherTrades.PROFESSION));
		var levels = VillagerTrades.TRADES.get(profession);
		h.assertTrue(levels != null, "the Fluix Researcher should trade");
		for (int level = 1; level <= 5; level++) {
			var listings = levels.get(level);
			h.assertTrue(listings != null && listings.length > 0, "it should have a trade left at level " + level);
			for (VillagerTrades.ItemListing listing : listings) {
				MerchantOffer offer = listing.getOffer(null, RandomSource.create(1));
				String sold = id(offer.getResult()).toString();
				h.assertTrue(!Set.of("ae2:certus_quartz_crystal", "ae2:sky_stone_block", "ae2:fluix_crystal").contains(sold),
					"it sells " + sold);
				for (ItemStack traded : List.of(offer.getResult(), offer.getBaseCostA(), offer.getCostB()))
					h.assertTrue(!Retired.is(traded.getItem()), "it still deals in " + traded);
			}
		}
		h.succeed();
	}

	static ResourceLocation id(ItemStack stack) {
		return ForgeRegistries.ITEMS.getKey(stack.getItem());
	}

	/** Every recipe of theirs this mod ships, by its path, read straight out of the mod. */
	private static Map<String, JsonObject> shipped() {
		Path root = ModList.get().getModFileById(McRemix.ID).getFile().findResource("data", Energistics.ID, "recipes");
		Map<String, JsonObject> shipped = new TreeMap<>();
		try (Stream<Path> files = Files.walk(root)) {
			for (Path file : files.filter(f -> f.toString().endsWith(".json")).toList())
				shipped.put(root.relativize(file).toString().replace('\\', '/').replace(".json", ""), json(file));
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
		return shipped;
	}

	/**
	 * This mod's copies of its recipes win over its own, all of them read without a fault: each is there with what this mod
	 * makes it of, and each switched off is gone. Nothing makes any of what this mod does without, nor asks for it, and no
	 * recipe is left for the Inscriber.
	 */
	private static void itsRecipesAreOurs(GameTestHelper h) {
		var recipes = h.getLevel().getRecipeManager();
		Map<String, JsonObject> shipped = shipped();
		h.assertTrue(shipped.size() > 60, "there should be some sixty of them, are " + shipped.size());
		List<String> wrong = new ArrayList<>();
		shipped.forEach((path, json) -> {
			var there = recipes.byKey(Energistics.id(path));
			if (json.getAsJsonArray("conditions").get(0).getAsJsonObject().get("type").getAsString().equals("forge:false")) {
				if (there.isPresent())
					wrong.add(path + " should be gone");
				return;
			}
			if (there.isEmpty()) {
				wrong.add(path + " did not load");
				return;
			}
			for (Ingredient ingredient : there.get().getIngredients())
				if (!ingredient.isEmpty() && ingredient.getItems().length == 0)
					wrong.add(path + " takes something no game has: " + ingredient.toJson());
			if (json.has("key") && json.has("pattern")) { // what it takes is what our file says
				int asked = 0;
				for (var row : json.getAsJsonArray("pattern"))
					asked += row.getAsString().replace(" ", "").length();
				long taken = there.get().getIngredients().stream().filter(i -> !i.isEmpty()).count();
				if (asked != taken)
					wrong.add(path + " takes " + taken + " things, ours takes " + asked);
				for (var key : json.getAsJsonObject("key").entrySet()) {
					Ingredient wanted = Ingredient.fromJson(key.getValue());
					if (there.get().getIngredients().stream().noneMatch(i -> same(i, wanted)))
						wrong.add(path + " does not take " + key.getValue());
				}
			}
		});
		Set<Item> retired = new HashSet<>(Retired.items());
		for (Recipe<?> recipe : recipes.getRecipes()) {
			for (Item item : made(h, recipe))
				if (retired.contains(item))
					wrong.add(recipe.getId() + " makes " + item);
			for (Ingredient ingredient : recipe.getIngredients()) {
				ItemStack[] items = ingredient.getItems();
				if (items.length > 0 && Stream.of(items).allMatch(i -> retired.contains(i.getItem())))
					wrong.add(recipe.getId() + " asks for " + items[0]);
			}
			if (Energistics.id("inscriber").equals(ForgeRegistries.RECIPE_TYPES.getKey(recipe.getType())))
				wrong.add(recipe.getId() + " wants an Inscriber");
		}
		h.assertTrue(wrong.isEmpty(), wrong.size() + " wrong: " + wrong);
		h.succeed();
	}

	private static boolean same(Ingredient a, Ingredient b) {
		Set<Item> one = new HashSet<>(), other = new HashSet<>();
		for (ItemStack stack : a.getItems())
			one.add(stack.getItem());
		for (ItemStack stack : b.getItems())
			other.add(stack.getItem());
		return one.equals(other);
	}

	/** What a recipe can make. */
	static Set<Item> made(GameTestHelper h, Recipe<?> recipe) {
		Set<Item> made = new HashSet<>();
		try {
			if (recipe instanceof ProcessingRecipe<?> processing)
				processing.getRollableResults().forEach(o -> made.add(o.getStack().getItem()));
			ItemStack result = recipe.getResultItem(h.getLevel().registryAccess());
			if (result != null && !result.isEmpty())
				made.add(result.getItem());
		} catch (RuntimeException e) {
			// a special recipe that only knows what it makes from what is put in it
		}
		return made;
	}

	/** What the moon's meteorites hold, and what is broken out of them. */
	private static final Set<String> FROM_METEORITES = Set.of("sky_stone_block", "certus_quartz_crystal", "mysterious_cube",
		"small_quartz_bud", "medium_quartz_bud", "large_quartz_bud", "quartz_cluster", "flawless_budding_quartz");
	/**
	 * What its own machines and tools make with no recipe: the condenser's two, what a terminal writes a pattern on and a
	 * tunnel given its kind by hand. And what no one holds: blocks that are only a place for something, and the creative one.
	 */
	private static final Set<String> MADE_INSIDE = Set.of("matter_ball", "singularity", "crafting_pattern",
		"processing_pattern", "smithing_table_pattern", "stonecutting_pattern", "facade", "wrapped_generic_stack",
		"fe_p2p_tunnel", "fluid_p2p_tunnel", "item_p2p_tunnel", "light_p2p_tunnel", "redstone_p2p_tunnel", "cable_bus",
		"matrix_frame", "paint", "creative_item_cell");

	/**
	 * Everything of its a player can hold can be had: made by some recipe, dug out of a meteorite on the moon or made
	 * inside one of its own machines. All but what this mod does without, which can't be.
	 */
	private static void everythingOfItsCanBeHad(GameTestHelper h) {
		Set<Item> made = new HashSet<>();
		for (Recipe<?> recipe : h.getLevel().getRecipeManager().getRecipes())
			made.addAll(made(h, recipe));
		Set<String> sourceless = new TreeSet<>(), retired = new TreeSet<>();
		for (Item item : ForgeRegistries.ITEMS) {
			ResourceLocation id = ForgeRegistries.ITEMS.getKey(item);
			if (id.getNamespace().equals(Energistics.ID) && !made.contains(item) && !FROM_METEORITES.contains(id.getPath())
				&& !MADE_INSIDE.contains(id.getPath()) && !id.getPath().startsWith("debug_"))
				sourceless.add(id.getPath());
			if (Retired.is(item))
				retired.add(id.getPath());
		}
		Set<String> lost = new TreeSet<>(sourceless), back = new TreeSet<>(retired);
		lost.removeAll(retired);
		back.removeAll(sourceless);
		h.assertTrue(retired.size() == Retired.items().size() && retired.size() > 25, "retired should be " + Retired.items());
		h.assertTrue(lost.isEmpty() && back.isEmpty(), "nothing gives " + lost + ", and something still gives " + back);
		h.succeed();
	}

	private static Path its(String... path) {
		return ModList.get().getModFileById(Energistics.ID).getFile().findResource(path);
	}

	/** Every line of its this mod words anew (client/EnergisticsPack) is one it has, and says something else. */
	private static void itsWordsAreOursWhereTheyDiffer(GameTestHelper h) {
		JsonObject words = json(ModList.get().getModFileById(McRemix.ID).getFile()
			.findResource("resourcepacks", "energistics", "assets", "ae2", "lang", "en_us.json")),
			theirs = json(its("assets", "ae2", "lang", "en_us.json"));
		h.assertTrue(!words.keySet().isEmpty(), "there should be some");
		for (String line : words.keySet())
			h.assertTrue(theirs.has(line) && !theirs.get(line).equals(words.get(line)), "it has no such line to word anew: " + line);
		h.succeed();
	}

	/**
	 * What its guide had a page on and Ponder has no scene for: decoration, dusts, plain tools and what is only an ingredient.
	 */
	private static final Pattern PLAIN = Pattern.compile(".*_(stairs|slab|wall|bricks|pillar)|(cut|smooth|chiseled)_.*"
		+ "|.*sky_stone_(small_)?brick|(certus|nether)_quartz_(axe|hoe|shovel|pickaxe|sword|cutting_knife)|fluix_(axe|hoe|shovel"
		+ "|pickaxe|sword|upgrade_smithing_template)|ender_dust|sky_dust|sky_stone_chest|smooth_sky_stone_chest|fluix_block"
		+ "|fluix_pearl|quartz_glass|quartz_vibrant_glass|quartz_fixture|light_detector|not_so_mysterious_cube");

	/**
	 * Its guide book is gone and Ponder stands in for it (Taran: "remove the guide so that ponder replaces it"): all it had a
	 * page on has a scene, but for what is plain to see or was taken out with it, and every scene is on something there is.
	 */
	private static void ponderTeachesWhatItsGuideDid(GameTestHelper h) {
		Set<String> taught = new TreeSet<>();
		try (Stream<Path> pages = Files.walk(its("assets", "ae2", "ae2guide"))) {
			for (Path page : pages.filter(f -> f.toString().endsWith(".md") && !f.toString().contains("/_")).toList()) {
				boolean listed = false; // the front matter's item_ids, a line to each
				for (String line : Files.readAllLines(page)) {
					Matcher item = Pattern.compile("\\s*- ae2:(\\w+)\\s*").matcher(line);
					if (listed && item.matches())
						taught.add(item.group(1));
					else
						listed = line.startsWith("item_ids:");
				}
			}
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
		h.assertTrue(taught.size() > 200, "its guide should have pages on a couple of hundred things, has " + taught.size());

		Set<ResourceLocation> shown = new HashSet<>();
		new EnergisticsPonderPlugin().registerScenes(notingDown(shown));
		h.assertTrue(shown.size() > 200, "there should be scenes for a couple of hundred things, are " + shown.size());
		List<String> wrong = new ArrayList<>();
		for (ResourceLocation id : shown)
			if (!ForgeRegistries.ITEMS.containsKey(id))
				wrong.add("a scene for " + id + ", which isn't there");
			else if (Retired.is(ForgeRegistries.ITEMS.getValue(id)))
				wrong.add("a scene for " + id + ", which this mod does without");
		for (String item : taught)
			if (!shown.contains(Energistics.id(item)) && !PLAIN.matcher(item).matches()
				&& !Retired.is(ForgeRegistries.ITEMS.getValue(Energistics.id(item))))
				wrong.add("no scene for " + item);
		h.assertTrue(wrong.isEmpty(), wrong.size() + " wrong: " + wrong);
		h.succeed();
	}

	/**
	 * What Ponder hands a plugin to register scenes with, which only notes down what each scene is for: the real one is the
	 * client's.
	 */
	@SuppressWarnings("unchecked")
	private static PonderSceneRegistrationHelper<ResourceLocation> notingDown(Set<ResourceLocation> shown) {
		ClassLoader loader = EnergisticsChecks.class.getClassLoader();
		Object scenes = Proxy.newProxyInstance(loader, new Class<?>[] { MultiSceneBuilder.class }, (self, method, args) -> self);
		return (PonderSceneRegistrationHelper<ResourceLocation>) Proxy.newProxyInstance(loader,
			new Class<?>[] { PonderSceneRegistrationHelper.class }, (self, method, args) -> {
				if (!method.getName().equals("forComponents") || !(args[0] instanceof Object[] components))
					throw new UnsupportedOperationException(method.toString());
				for (Object component : components)
					shown.add((ResourceLocation) component);
				return scenes;
			});
	}

	private static JsonObject json(Path file) {
		try (Reader reader = Files.newBufferedReader(file)) {
			return JsonParser.parseReader(reader).getAsJsonObject();
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	/** Water glass run hot over a certus crystal in a Steel Furnace grows two more and gives the caustic soda back. */
	private static void certusQuartzGrowsOnASeed(GameTestHelper h) {
		Item crystal = ForgeRegistries.ITEMS.getValue(Energistics.id("certus_quartz_crystal"));
		// fuel gas at 2 mB a tick burns Searing (EarthsTests), which works twice as fast as Hot
		SteelFurnaceBlockEntity furnace = SteelFurnaceTests.fed(h, p(4, 2, 4), Chemical.FUEL_GAS.stack(2),
			Chemical.WATER_GLASS.stack(250));
		furnace.insertIntoChamber(new ItemStack(crystal));
		h.succeedWhen(() -> {
			ItemStack grown = ItemStack.EMPTY;
			var items = furnace.getCapability(ForgeCapabilities.ITEM_HANDLER, Direction.WEST)
				.orElseThrow(IllegalStateException::new);
			for (int slot = 0; slot < items.getSlots(); slot++) {
				ItemStack taken = items.extractItem(slot, 64, true);
				if (taken.is(crystal) && taken.getCount() > grown.getCount())
					grown = taken;
			}
			h.assertTrue(grown.getCount() == 2 && furnace.product(0).getFluid() == Chemical.CAUSTIC_SODA.fluid()
				&& furnace.product(0).getAmount() == 200, "waiting for two crystals and caustic soda: " + grown + ", "
					+ furnace.product(0).getAmount() + " of " + furnace.product(0).getDisplayName().getString() + ", "
					+ furnace.job() + " at " + furnace.getHeat());
			h.assertTrue(furnace.getChamberItem(0).is(crystal), "the seed should stay for the next");
		});
	}
}
