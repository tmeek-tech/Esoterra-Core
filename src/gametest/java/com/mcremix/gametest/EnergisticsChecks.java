package com.mcremix.gametest;

import static com.mcremix.gametest.GT.p;

import java.io.IOException;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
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
import com.mcremix.energistics.SkyStone;
import com.mcremix.fluids.Chemical;
import com.mcremix.kiln.SteelFurnaceBlockEntity;
import com.mcremix.moon.Moon;
import com.mcremix.moon.MoonChunkGenerator;
import com.mcremix.moon.MoonTerrain;
import com.mcremix.moon.SkyStoneMeteorite;
import com.mcremix.registry.ModMoon;
import com.simibubi.create.content.processing.recipe.ProcessingRecipe;

import appeng.api.features.P2PTunnelAttunement;
import appeng.blockentity.misc.VibrationChamberBlockEntity;
import appeng.blockentity.networking.EnergyCellBlockEntity;
import appeng.server.services.compass.CompassService;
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
import net.minecraft.world.item.Items;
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
		add(tests, "energisticsguideistruehere", 60, EnergisticsChecks::itsGuideIsTrueHere);
		add(tests, "certusquartzgrowsonaseed", 900, EnergisticsChecks::certusQuartzGrowsOnASeed);
		add(tests, "deviceconnectorpowersanetwork", 200, EnergisticsChecks::aDeviceConnectorPowersANetwork);
		add(tests, "vibrationchamberneedsair", 200, EnergisticsChecks::aVibrationChamberNeedsAir);
		add(tests, "tunnelstaketheirkindfromourpipes", 20, EnergisticsChecks::tunnelsTakeTheirKindFromOurPipes);
		return tests;
	}

	private static void add(List<TestFunction> tests, String name, int ticks, Consumer<GameTestHelper> test) {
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

	/** The Fluix Researcher sells nothing a meteorite holds, wants no silicon, and has a trade left at every level. */
	private static void theResearcherSellsNothingFromTheMoon(GameTestHelper h) {
		var profession = ForgeRegistries.VILLAGER_PROFESSIONS.getValue(Energistics.id(ResearcherTrades.PROFESSION));
		var levels = VillagerTrades.TRADES.get(profession);
		h.assertTrue(levels != null, "the Fluix Researcher should trade");
		for (int level = 1; level <= 5; level++) {
			var listings = levels.get(level);
			h.assertTrue(listings != null && listings.length > 0, "it should have a trade left at level " + level);
			for (VillagerTrades.ItemListing listing : listings) {
				MerchantOffer offer = listing.getOffer(null, RandomSource.create(1));
				String sold = id(offer.getResult()).toString(), wanted = id(offer.getBaseCostA()).toString();
				h.assertTrue(!sold.endsWith("_press") && !sold.equals("ae2:certus_quartz_crystal")
					&& !sold.equals("ae2:sky_stone_block") && !sold.equals("ae2:fluix_crystal"), "it sells " + sold);
				h.assertTrue(!wanted.equals("ae2:silicon"), "nothing makes the silicon it asks for");
			}
		}
		h.succeed();
	}

	private static ResourceLocation id(ItemStack stack) {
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
	 * makes it of, and each switched off is gone. Nothing makes its silicon, and nothing asks for it.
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
		Item silicon = ForgeRegistries.ITEMS.getValue(Energistics.id("silicon"));
		for (Recipe<?> recipe : recipes.getRecipes()) {
			if (made(h, recipe).contains(silicon))
				wrong.add(recipe.getId() + " makes silicon");
			for (Ingredient ingredient : recipe.getIngredients()) {
				ItemStack[] items = ingredient.getItems();
				if (items.length > 0 && Stream.of(items).allMatch(i -> i.is(silicon)))
					wrong.add(recipe.getId() + " asks for silicon");
			}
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
	private static Set<Item> made(GameTestHelper h, Recipe<?> recipe) {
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
		"small_quartz_bud", "medium_quartz_bud", "large_quartz_bud", "quartz_cluster", "flawless_budding_quartz",
		"silicon_press", "logic_processor_press", "calculation_processor_press", "engineering_processor_press");
	/**
	 * What its own machines and tools make with no recipe: the condenser's two, what a terminal writes a pattern on, a
	 * tunnel given its kind by hand and the press a cutting knife names. And what no one holds: blocks that are only a place
	 * for something, and the creative ones.
	 */
	private static final Set<String> MADE_INSIDE = Set.of("matter_ball", "singularity", "crafting_pattern",
		"processing_pattern", "smithing_table_pattern", "stonecutting_pattern", "facade", "wrapped_generic_stack",
		"fe_p2p_tunnel", "fluid_p2p_tunnel", "item_p2p_tunnel", "light_p2p_tunnel", "redstone_p2p_tunnel", "name_press",
		"cable_bus", "matrix_frame", "paint", "creative_energy_cell", "creative_fluid_cell", "creative_item_cell");

	/**
	 * Everything of its a player can hold can be had: made by some recipe, dug out of a meteorite on the moon or made
	 * inside one of its own machines. All but its silicon.
	 */
	private static void everythingOfItsCanBeHad(GameTestHelper h) {
		Set<Item> made = new HashSet<>();
		for (Recipe<?> recipe : h.getLevel().getRecipeManager().getRecipes())
			made.addAll(made(h, recipe));
		Set<String> sourceless = new TreeSet<>();
		for (Item item : ForgeRegistries.ITEMS) {
			ResourceLocation id = ForgeRegistries.ITEMS.getKey(item);
			if (id.getNamespace().equals(Energistics.ID) && !made.contains(item) && !FROM_METEORITES.contains(id.getPath())
				&& !MADE_INSIDE.contains(id.getPath()) && !id.getPath().startsWith("debug_"))
				sourceless.add(id.getPath());
		}
		h.assertTrue(sourceless.equals(Set.of("silicon")), "nothing gives " + sourceless);
		h.succeed();
	}

	/** What a page of that mod's guide names: a thing by its id, and another page or a picture by where it is. */
	private static final Pattern NAMED = Pattern.compile("<(\\w+) id=\"([^\"]+)\"|\\bicon: (\\S+)|^- (\\w+:\\S+)$", Pattern.MULTILINE),
		LINKED = Pattern.compile("\\]\\((?!http)([^)#]+)|src=\"([^\"]+)\"|\\bparent: (\\S+)");

	/**
	 * Its guide, as it reads with this mod's pages laid over its own (client/EnergisticsPack): each page of this mod's takes
	 * the place of one of its, every recipe a page shows is there to be shown, and whatever a page of this mod's names or
	 * links to exists. So does every line of its this mod words anew.
	 */
	private static void itsGuideIsTrueHere(GameTestHelper h) {
		Path mine = ModList.get().getModFileById(McRemix.ID).getFile().findResource("resourcepacks", "energistics", "assets", "ae2"),
			its = ModList.get().getModFileById(Energistics.ID).getFile().findResource("assets", "ae2");
		Map<String, String> ours = pages(mine.resolve("ae2guide")), all = pages(its.resolve("ae2guide"));
		h.assertTrue(ours.size() >= 9 && all.size() > 80, "there should be pages, are " + ours.size() + " over " + all.size());
		Set<Item> shown = new HashSet<>();
		for (Recipe<?> recipe : h.getLevel().getRecipeManager().getRecipes())
			if (Set.of("minecraft", Energistics.ID).contains(ForgeRegistries.RECIPE_TYPES.getKey(recipe.getType()).getNamespace()))
				shown.addAll(made(h, recipe));
		List<String> wrong = new ArrayList<>();
		ours.forEach((page, text) -> {
			if (all.put(page, text) == null)
				wrong.add(page + " takes no page's place");
			Matcher link = LINKED.matcher(text);
			while (link.find()) {
				String to = Stream.of(1, 2, 3).map(link::group).filter(Objects::nonNull).findFirst().get();
				String at = (link.group(3) != null ? Path.of(to) : Path.of(page).resolveSibling(to)).normalize().toString()
					.replace('\\', '/');
				if (!Files.exists(its.resolve("ae2guide").resolve(at)))
					wrong.add(page + " links to " + at + ", which isn't there");
			}
		});
		all.forEach((page, text) -> {
			Matcher name = NAMED.matcher(text);
			while (name.find()) {
				String named = Stream.of(2, 3, 4).map(name::group).filter(Objects::nonNull).findFirst().get();
				ResourceLocation id = named.contains(":") ? new ResourceLocation(named) : Energistics.id(named);
				if ("RecipeFor".equals(name.group(1)) && !shown.contains(ForgeRegistries.ITEMS.getValue(id)))
					wrong.add(page + " shows a recipe for " + id + ", which has none it can show");
				else if (ours.containsKey(page) && !ForgeRegistries.ITEMS.containsKey(id) && !"Recipe".equals(name.group(1)))
					wrong.add(page + " names " + id + ", which isn't there");
				if ("Recipe".equals(name.group(1)) && h.getLevel().getRecipeManager().byKey(id).isEmpty())
					wrong.add(page + " shows " + id + ", which is gone");
			}
		});
		JsonObject words = json(mine.resolve("lang").resolve("en_us.json")), theirs = json(its.resolve("lang").resolve("en_us.json"));
		for (String line : words.keySet())
			if (!theirs.has(line) || theirs.get(line).equals(words.get(line)))
				wrong.add("it has no such line to word anew: " + line);
		h.assertTrue(wrong.isEmpty(), wrong.size() + " wrong: " + wrong);
		h.succeed();
	}

	/** The English pages of a guide, by where they are in it. */
	private static Map<String, String> pages(Path root) {
		Map<String, String> pages = new TreeMap<>();
		try (Stream<Path> files = Files.walk(root)) {
			for (Path file : files.filter(f -> f.toString().endsWith(".md")).toList()) {
				String page = root.relativize(file).toString().replace('\\', '/');
				if (!page.startsWith("_")) // another language's
					pages.put(page, Files.readString(file));
			}
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
		return pages;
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

	/**
	 * A Device Connector on an Energy Acceptor turns Power Grid's current into a network's power: at 28 V an energy cell
	 * beside it fills. (Power Grid's FE Inverter goes the other way, out of a network.)
	 */
	private static void aDeviceConnectorPowersANetwork(GameTestHelper h) {
		BlockPos acceptor = p(3, 2, 4), cell = acceptor.north();
		h.setBlock(acceptor, Energistics.block("energy_acceptor"));
		h.setBlock(cell, Energistics.block("energy_cell"));
		ElectricPumpTests.wiredUp(h, acceptor, acceptor.east(5), 28);
		h.succeedWhen(() -> {
			var grid = ((EnergyCellBlockEntity) h.getBlockEntity(cell)).getMainNode().getGrid();
			h.assertTrue(grid != null, "waiting for the network");
			double stored = grid.getEnergyService().getStoredPower();
			h.assertTrue(stored > 500, "waiting for its power, has " + stored);
		});
	}

	/** Coal burns in its Vibration Chamber on Earth, and on the moon, where nothing does, it stays coal. */
	private static void aVibrationChamberNeedsAir(GameTestHelper h) {
		ServerLevel moon = h.getLevel().getServer().getLevel(Moon.LEVEL);
		h.assertTrue(moon != null, "the moon should be there");
		BlockPos here = p(4, 2, 4), there = MoonTests.above(h, moon);
		h.setBlock(here, Energistics.block("vibration_chamber"));
		moon.setBlockAndUpdate(there, Energistics.block("vibration_chamber").defaultBlockState());
		var lit = (VibrationChamberBlockEntity) h.getBlockEntity(here);
		var out = (VibrationChamberBlockEntity) moon.getBlockEntity(there);
		lit.getInternalInventory().setItemDirect(0, new ItemStack(Items.COAL, 4));
		out.getInternalInventory().setItemDirect(0, new ItemStack(Items.COAL, 4));
		h.startSequence()
			.thenWaitUntil(() -> h.assertTrue(lit.getRemainingFuelTicks() > 0 && out.getMainNode().isReady(),
				"waiting for the one on Earth to light and the one on the moon to start: " + lit.getRemainingFuelTicks()))
			.thenExecuteAfter(40, () -> {
				ItemStack left = out.getInternalInventory().getStackInSlot(0).copy();
				double burning = out.getRemainingFuelTicks();
				MoonTests.leave(moon, there);
				h.assertTrue(left.is(Items.COAL) && left.getCount() == 4 && burning <= 0,
					"nothing should burn on the moon, " + left + " is left and " + burning + " burning");
			})
			.thenSucceed();
	}

	/** A P2P Tunnel touched with a pipe, a funnel or a Device Connector carries what those do. */
	private static void tunnelsTakeTheirKindFromOurPipes(GameTestHelper h) {
		Map.of("create:fluid_pipe", "fluid", "esoterra_core:steel_fluid_pipe", "fluid", "esoterra_core:pvc_pipe", "fluid",
			"powergrid:device_connector", "fe", "create:andesite_funnel", "item", "create:chute", "item").forEach((touched, kind) -> {
				ItemStack with = new ItemStack(ForgeRegistries.ITEMS.getValue(new ResourceLocation(touched)));
				h.assertTrue(!with.isEmpty(), "there should be " + touched);
				ItemStack tunnel = P2PTunnelAttunement.getTunnelPartByTriggerItem(with);
				h.assertTrue(id(tunnel).equals(Energistics.id(kind + "_p2p_tunnel")), touched + " makes it " + tunnel);
			});
		h.succeed();
	}
}
