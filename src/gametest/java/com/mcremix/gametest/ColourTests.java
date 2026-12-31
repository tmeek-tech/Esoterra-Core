package com.mcremix.gametest;

import static com.mcremix.gametest.GT.p;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import com.mcremix.McRemix;
import com.mcremix.colour.ColourBlocks;
import com.mcremix.colour.Colours;
import com.mcremix.colour.NewColour;
import com.mcremix.mixin.DispenserBlockAccessor;
import com.mcremix.registry.ModBlocks;
import com.mcremix.registry.ModCreativeTab;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.foundation.utility.DyeHelper;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.DyeableLeatherItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CandleCakeBlock;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.ShulkerBoxBlock;
import net.minecraft.world.level.block.entity.BannerBlockEntity;
import net.minecraft.world.level.block.entity.BannerPattern;
import net.minecraft.world.level.block.entity.BannerPatterns;
import net.minecraft.world.level.block.entity.BedBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.ShulkerBoxBlockEntity;
import net.minecraft.world.level.block.entity.SignText;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.saveddata.maps.MapBanner;
import net.minecraft.world.level.saveddata.maps.MapDecoration;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

@GameTestHolder(McRemix.ID)
@PrefixGameTestTemplate(false)
public class ColourTests {
	private static final String[] CREATE_DYED = {"seat", "sail", "valve_handle", "toolbox", "postbox", "table_cloth",
		"nixie_tube"};

	private static ColourBlocks.ColourSet plum() {
		return ColourBlocks.of(NewColour.PLUM);
	}

	/** The sixteen colours come after vanilla's sixteen and are found by id, name and firework colour, as vanilla's are. */
	@GameTest(template = GT.PLATFORM)
	public static void theNewColoursJoinVanillasList(GameTestHelper h) {
		h.assertTrue(DyeColor.values().length == 32, "DyeColor has " + DyeColor.values().length + " colours");
		for (NewColour c : NewColour.values()) {
			DyeColor d = c.dye();
			h.assertTrue(d.getName().equals(c.id), c.id + " is " + d.getName());
			h.assertTrue(DyeColor.byName(c.id, null) == d, c.id + " is not found by name");
			h.assertTrue(DyeColor.byFireworkColor(c.firework) == d, c.id + " is not found by firework colour");
			h.assertTrue(DyeColor.CODEC.byName(c.id) == d, c.id + " is not in the codec");
			h.assertTrue(DyeColor.valueOf(c.name()) == d, c.id + " is not found by valueOf");
			h.assertTrue(DyeItem.byColor(d) == ColourBlocks.of(c).dye.get(), c.id + "'s dye is not its DyeItem");
		}
		h.assertTrue(DyeColor.byId(3) == DyeColor.LIGHT_BLUE, "vanilla's ids moved");
		h.succeed();
	}

	/** Create makes its dyed blocks for every colour there is, so it has the new ones as well. */
	@GameTest(template = GT.PLATFORM)
	public static void createHasItsDyedBlocksInTheNewColours(GameTestHelper h) {
		for (String part : CREATE_DYED)
			for (NewColour c : NewColour.values()) {
				ResourceLocation id = new ResourceLocation("create", c.id + "_" + part);
				h.assertTrue(ForgeRegistries.BLOCKS.containsKey(id), id + " is not registered");
			}
		h.assertTrue(AllBlocks.SEATS.get(NewColour.MINT.dye()).get() == ForgeRegistries.BLOCKS
			.getValue(new ResourceLocation("create", "mint_seat")), "Create's seat list has no mint seat");
		h.assertTrue(DyeHelper.getDyeColors(NewColour.MINT.dye()).getFirst() == NewColour.MINT.diffuse,
			"Create has no colours for mint");
		// dyeing a seat, as Create's recipes do for vanilla's colours
		ItemStack seat = GT.craft(h, plum().dye.get(), AllBlocks.SEATS.get(DyeColor.WHITE).get());
		h.assertTrue(seat.is(AllBlocks.SEATS.get(NewColour.PLUM.dye()).get().asItem()), "a white seat dyed plum is " + seat);
		// on a contraption or a train a shulker box is storage, as Create lists vanilla's
		TagKey<Block> mounted = BlockTags.create(new ResourceLocation("create", "simple_mounted_storage"));
		for (NewColour c : NewColour.values())
			h.assertTrue(ColourBlocks.of(c).shulkerBox.get().defaultBlockState().is(mounted),
				"a " + c.id + " shulker box is not storage on a contraption");
		h.succeed();
	}

	/**
	 * Pale shades mix from their dye and white, two at a time, as pink does, and orchid from plum and pink, as magenta
	 * from purple and pink. The first four dyes were creative only until the distillation build's stage 5 (Taran,
	 * 2026-11-15); since 0.35.0 each comes from the dye works, and only from there. The 0.58.0 four each come from one
	 * thing the mod already makes: ochre milled from bog iron and fired into sienna, teal aired from copper in vinegar
	 * and forest green mixed from naphthol. (The stains off a crystal pocket's outcrop, 0.170.0, are a little of some of
	 * these colours too.)
	 */
	@GameTest(template = GT.PLATFORM)
	public static void paleShadesMixWithWhiteAndTheBaseDyesComeFromOneRecipeEach(GameTestHelper h) {
		Map<NewColour, NewColour> pale = Map.of(NewColour.PLUM, NewColour.LILAC, NewColour.INDIGO, NewColour.PERIWINKLE,
			NewColour.MALACHITE_GREEN, NewColour.MINT, NewColour.OCHRE, NewColour.TAN, NewColour.SIENNA, NewColour.CORAL,
			NewColour.TEAL, NewColour.AQUA, NewColour.FOREST_GREEN, NewColour.SAGE);
		pale.forEach((base, shade) -> {
			ItemStack made = GT.craft(h, ColourBlocks.of(base).dye.get(), Items.WHITE_DYE);
			h.assertTrue(made.is(ColourBlocks.of(shade).dye.get()) && made.getCount() == 2,
				base.id + " and white dye make " + made);
		});
		ItemStack orchid = GT.craft(h, plum().dye.get(), Items.PINK_DYE);
		h.assertTrue(orchid.is(ColourBlocks.of(NewColour.ORCHID).dye.get()) && orchid.getCount() == 2,
			"plum and pink dye make " + orchid);
		ItemStack maroon = GT.craft(h, ColourBlocks.of(NewColour.MAROON).dye.get(), Items.WHITE_DYE);
		h.assertTrue(maroon.isEmpty(), "maroon and white dye make " + maroon + ", but maroon has no pale shade since 0.58.0");
		Map<NewColour, String> works = Map.of(NewColour.PLUM, "mixing/plum_dye", NewColour.INDIGO, "airing/indigo_melt",
			NewColour.MALACHITE_GREEN, "mixing/malachite_green_dye", NewColour.MAROON, "mixing/maroon_dye",
			NewColour.OCHRE, "milling/ochre_dye", NewColour.SIENNA, "firing/sienna_dye", NewColour.TEAL, "airing/teal_dye",
			NewColour.FOREST_GREEN, "mixing/forest_green_dye");
		works.forEach((c, id) -> {
			Item dye = ColourBlocks.of(c).dye.get();
			List<ResourceLocation> from = h.getLevel().getRecipeManager().getRecipes().stream()
				.filter(r -> r.getResultItem(h.getLevel().registryAccess()).is(dye)).map(r -> r.getId())
				.filter(made -> !made.getPath().endsWith("_from_antimony_ochre")).toList();
			h.assertTrue(from.equals(List.of(McRemix.asResource(id))), c.id + " dye should come from " + id
				+ " alone, comes from " + from);
		});
		h.succeed();
	}

	/** Wool takes any colour and gives it up again, vanilla's and ours alike, and the rest are made as vanilla's are. */
	@GameTest(template = GT.PLATFORM)
	public static void woolAndTheRestAreDyedAndMadeAsVanillasAre(GameTestHelper h) {
		Item plumDye = plum().dye.get();
		ItemStack wool = GT.craft(h, plumDye, Items.WHITE_WOOL);
		h.assertTrue(wool.is(plum().wool.get().asItem()), "white wool dyed plum is " + wool);
		ItemStack red = GT.craft(h, Items.RED_DYE, plum().wool.get());
		h.assertTrue(red.is(Items.RED_WOOL), "plum wool dyed red is " + red);
		ItemStack fromRed = GT.craft(h, plumDye, Items.RED_WOOL);
		h.assertTrue(fromRed.is(plum().wool.get().asItem()), "red wool dyed plum is " + fromRed);
		ItemStack mint = GT.craft(h, ColourBlocks.of(NewColour.MINT).dye.get(), plum().wool.get());
		h.assertTrue(mint.is(ColourBlocks.of(NewColour.MINT).wool.get().asItem()), "plum wool dyed mint is " + mint);
		ItemStack carpet = GT.craft(h, plum().wool.get(), plum().wool.get());
		h.assertTrue(carpet.is(plum().carpet.get().asItem()) && carpet.getCount() == 3, "two plum wool make " + carpet);
		Block glass = Blocks.GLASS;
		ItemStack stained = GT.craft(h, glass, glass, glass, glass, plumDye, glass, glass, glass, glass);
		h.assertTrue(stained.is(plum().stainedGlass.get().asItem()) && stained.getCount() == 8, "glass and plum dye make " + stained);
		ItemStack candle = GT.craft(h, Items.CANDLE, plumDye);
		h.assertTrue(candle.is(plum().candle.get().asItem()), "a candle dyed plum is " + candle);
		Block w = plum().wool.get();
		ItemStack banner = GT.craft(h, w, w, w, w, w, w, null, Items.STICK, null);
		h.assertTrue(banner.is(plum().banner.get().asItem()), "plum wool and a stick make " + banner);
		ItemStack bed = GT.craft(h, w, w, w, Blocks.OAK_PLANKS, Blocks.OAK_PLANKS, Blocks.OAK_PLANKS);
		h.assertTrue(bed.is(plum().bed.get().asItem()), "plum wool and planks make " + bed);
		ItemStack box = GT.craft(h, Items.SHULKER_BOX, plumDye);
		h.assertTrue(box.is(plum().shulkerBox.get().asItem()), "a shulker box dyed plum is " + box);
		h.assertTrue(ShulkerBoxBlock.getBlockByColor(NewColour.PLUM.dye()) == plum().shulkerBox.get(),
			"no plum shulker box by colour");
		// terracotta glazes in a furnace, as vanilla's does
		var glazing = h.getLevel().getRecipeManager().getAllRecipesFor(RecipeType.SMELTING).stream()
			.filter(r -> r.getResultItem(h.getLevel().registryAccess()).is(plum().glazedTerracotta.get().asItem()))
			.findFirst();
		h.assertTrue(glazing.isPresent(), "plum terracotta does not glaze");
		h.assertTrue(CandleCakeBlock.byCandle(plum().candle.get()).is(plum().candleCake.get()),
			"a cake takes no plum candle");
		h.succeed();
	}

	/**
	 * Beds, banners and shulker boxes in the new colours keep their block entities, as vanilla's do, and the block
	 * entities count them as their own (vanilla's types list their sixteen blocks; BlockEntityTypeMixin), so they tick
	 * and are drawn.
	 */
	@GameTest(template = GT.PLATFORM)
	public static void bedsBannersAndShulkerBoxesKeepTheirBlockEntities(GameTestHelper h) {
		for (NewColour c : NewColour.values()) {
			ColourBlocks.ColourSet s = ColourBlocks.of(c);
			h.assertTrue(BlockEntityType.BED.isValid(s.bed.get().defaultBlockState()), c.id + "'s bed is not a bed's");
			h.assertTrue(BlockEntityType.BANNER.isValid(s.banner.get().defaultBlockState()), c.id + "'s banner is not a banner's");
			h.assertTrue(BlockEntityType.BANNER.isValid(s.wallBanner.get().defaultBlockState()),
				c.id + "'s wall banner is not a banner's");
			h.assertTrue(BlockEntityType.SHULKER_BOX.isValid(s.shulkerBox.get().defaultBlockState()),
				c.id + "'s shulker box is not a shulker box's");
		}
		BlockPos foot = p(4, 2, 4);
		BlockState bed = plum().bed.get().defaultBlockState().setValue(BedBlock.FACING, Direction.NORTH);
		h.setBlock(foot, bed);
		h.setBlock(foot.north(), bed.setValue(BedBlock.PART, BedPart.HEAD));
		h.assertTrue(h.getBlockEntity(foot) instanceof BedBlockEntity b && b.getColor() == NewColour.PLUM.dye(),
			"a plum bed has no bed block entity");
		BlockPos banner = p(6, 2, 4);
		h.setBlock(banner, plum().banner.get());
		h.assertTrue(h.getBlockEntity(banner) instanceof BannerBlockEntity b && b.getBaseColor() == NewColour.PLUM.dye(),
			"a plum banner has no banner block entity");
		BlockPos box = p(8, 2, 4);
		h.setBlock(box, plum().shulkerBox.get());
		h.assertTrue(h.getBlockEntity(box) instanceof ShulkerBoxBlockEntity b && b.getColor() == NewColour.PLUM.dye(),
			"a plum shulker box has no shulker box block entity");
		h.succeed();
	}

	/** Plum concrete powder sets beside water, and plum wool burns, as vanilla's do. */
	@GameTest(template = GT.PLATFORM)
	public static void concretePowderSetsAndWoolBurns(GameTestHelper h) {
		BlockPos powder = p(4, 2, 4);
		h.setBlock(powder, plum().concretePowder.get());
		h.setBlock(powder.east(), Blocks.WATER);
		BlockState wool = plum().wool.get().defaultBlockState();
		h.assertTrue(wool.getFlammability(h.getLevel(), h.absolutePos(p(6, 2, 4)), Direction.UP) == 60,
			"plum wool does not burn as wool does");
		h.succeedWhen(() -> GT.assertIs(h, powder, plum().concrete.get()));
	}

	/**
	 * A sheep dyed one of the new colours keeps it, saved and loaded, with or without its fleece, is sheared for that
	 * colour's wool, and goes back to a vanilla colour cleanly.
	 */
	@GameTest(template = GT.PLATFORM)
	public static void aSheepTakesTheNewColoursFromDye(GameTestHelper h) {
		Player player = h.makeMockSurvivalPlayer();
		AABB around = new AABB(h.absolutePos(p(4, 2, 4))).inflate(4);
		for (NewColour c : NewColour.values()) {
			Sheep sheep = h.spawn(EntityType.SHEEP, p(4, 2, 4));
			ItemStack dye = new ItemStack(ColourBlocks.of(c).dye.get());
			dye.interactLivingEntity(player, sheep, InteractionHand.MAIN_HAND);
			h.assertTrue(sheep.getColor() == c.dye() && dye.isEmpty(), "a sheep dyed " + c.id + " is " + sheep.getColor());
			h.assertFalse(sheep.isSheared(), "dyeing a sheep " + c.id + " sheared it");
			Sheep loaded = reload(h, sheep);
			h.assertTrue(loaded.getColor() == c.dye() && !loaded.isSheared(), "a " + c.id + " sheep loads as " + loaded.getColor());
			h.assertTrue(loaded.getDefaultLootTable().equals(McRemix.asResource("entities/sheep/" + c.id)),
				"a " + c.id + " sheep's loot table is " + loaded.getDefaultLootTable());
			loaded.shear(SoundSource.PLAYERS);
			h.assertTrue(loaded.isSheared() && loaded.getColor() == c.dye(), "shearing a " + c.id + " sheep made it " + loaded.getColor());
			Item wool = ColourBlocks.of(c).wool.get().asItem();
			h.assertTrue(h.getLevel().getEntitiesOfClass(ItemEntity.class, around).stream().anyMatch(i -> i.getItem().is(wool)),
				"shearing a " + c.id + " sheep gave no " + c.id + " wool");
			Sheep shorn = reload(h, loaded);
			h.assertTrue(shorn.isSheared() && shorn.getColor() == c.dye(), "a shorn " + c.id + " sheep loads as " + shorn.getColor());
			h.assertTrue(shorn.getDefaultLootTable().equals(EntityType.SHEEP.getDefaultLootTable()),
				"a shorn " + c.id + " sheep would drop wool");
			h.getLevel().getEntitiesOfClass(ItemEntity.class, around).forEach(ItemEntity::discard);
			if (c == NewColour.SAGE) { // the last, id 31: every bit SheepMixin packs is set
				shorn.setColor(DyeColor.RED);
				h.assertTrue(shorn.getColor() == DyeColor.RED && shorn.isSheared(), "dyed red again it is " + shorn.getColor());
			}
			sheep.discard();
			loaded.discard();
			shorn.discard();
		}
		h.succeed();
	}

	/** A sheep saved and loaded again, as a world does. */
	private static Sheep reload(GameTestHelper h, Sheep sheep) {
		CompoundTag saved = new CompoundTag();
		sheep.saveWithoutId(saved);
		saved.remove("UUID");
		Sheep loaded = h.spawn(EntityType.SHEEP, p(6, 2, 4));
		loaded.load(saved);
		return loaded;
	}

	/** The new stained glass is glass: nothing spawns on it, it carries no redstone, and it neither suffocates nor blinds. */
	@GameTest(template = GT.PLATFORM)
	public static void theNewStainedGlassIsGlass(GameTestHelper h) {
		BlockPos at = p(4, 2, 4);
		BlockPos abs = h.absolutePos(at);
		for (NewColour c : NewColour.values()) {
			BlockState glass = ColourBlocks.of(c).stainedGlass.get().defaultBlockState();
			h.setBlock(at, glass);
			h.assertFalse(glass.isValidSpawn(h.getLevel(), abs, EntityType.ZOMBIE), "zombies spawn on " + c.id + " glass");
			h.assertFalse(glass.isRedstoneConductor(h.getLevel(), abs), c.id + " glass carries redstone");
			h.assertFalse(glass.isSuffocating(h.getLevel(), abs), c.id + " glass suffocates");
			h.assertFalse(glass.isViewBlocking(h.getLevel(), abs), c.id + " glass blocks the view");
		}
		h.succeed();
	}

	/** Villagers take the new beds as homes, as they take any of vanilla's, and the beds show their colour on maps. */
	@GameTest(template = GT.PLATFORM)
	public static void villagersTakeTheNewBedsAsHomes(GameTestHelper h) {
		for (NewColour c : NewColour.values()) {
			BlockState head = ColourBlocks.of(c).bed.get().defaultBlockState().setValue(BedBlock.PART, BedPart.HEAD);
			h.assertTrue(PoiTypes.forState(head).filter(t -> t.is(PoiTypes.HOME)).isPresent(), "a " + c.id + " bed is no home");
			h.assertTrue(PoiTypes.hasPoi(head), "a " + c.id + " bed's head is not looked for as a point of interest");
			h.assertFalse(PoiTypes.forState(head.setValue(BedBlock.PART, BedPart.FOOT)).isPresent(),
				"the foot of a " + c.id + " bed is a point of interest");
		}
		BlockPos foot = p(4, 2, 4);
		BlockState bed = plum().bed.get().defaultBlockState().setValue(BedBlock.FACING, Direction.NORTH);
		h.setBlock(foot, bed);
		h.setBlock(foot.north(), bed.setValue(BedBlock.PART, BedPart.HEAD));
		BlockPos head = h.absolutePos(foot.north());
		MapColor footColour = h.getLevel().getBlockState(h.absolutePos(foot)).getMapColor(h.getLevel(), h.absolutePos(foot));
		h.assertTrue(footColour == NewColour.PLUM.mapColor, "a plum bed shows on maps as " + footColour.id);
		h.assertTrue(h.getLevel().getBlockState(head).getMapColor(h.getLevel(), head) == MapColor.WOOL,
			"a plum bed's pillow is not wool on maps");
		h.succeedWhen(() -> h.assertTrue(h.getLevel().getPoiManager().existsAtPosition(PoiTypes.HOME, head),
			"a placed plum bed is no villager's home"));
	}

	/** A water cauldron washes the new banners and shulker boxes, and a dispenser puts the new carpets on llamas. */
	@GameTest(template = GT.PLATFORM)
	public static void cauldronsAndDispensersTakeTheNewColours(GameTestHelper h) {
		BlockPos cauldron = p(4, 2, 4);
		h.setBlock(cauldron, Blocks.WATER_CAULDRON.defaultBlockState().setValue(LayeredCauldronBlock.LEVEL, 3));
		Player player = h.makeMockSurvivalPlayer();
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(plum().shulkerBox.get()));
		h.useBlock(cauldron, player);
		h.assertTrue(player.getMainHandItem().is(Items.SHULKER_BOX), "washing a plum shulker box left " + player.getMainHandItem());
		ItemStack banner = new ItemStack(plum().banner.get());
		CompoundTag patterns = new CompoundTag();
		patterns.put("Patterns", new BannerPattern.Builder().addPattern(BannerPatterns.STRIPE_TOP, DyeColor.WHITE).toListTag());
		BlockItem.setBlockEntityData(banner, BlockEntityType.BANNER, patterns);
		player.setItemInHand(InteractionHand.MAIN_HAND, banner);
		h.useBlock(cauldron, player);
		ItemStack washed = player.getMainHandItem();
		h.assertTrue(washed.is(plum().banner.get().asItem()) && BannerBlockEntity.getPatternCount(washed) == 0,
			"washing a plum banner left " + washed + " " + washed.getTag());
		DispenserBlockAccessor dispenser = (DispenserBlockAccessor) Blocks.DISPENSER;
		var vanilla = dispenser.esoterra_core$getDispenseMethod(new ItemStack(Items.PURPLE_CARPET));
		for (NewColour c : NewColour.values())
			h.assertTrue(dispenser.esoterra_core$getDispenseMethod(new ItemStack(ColourBlocks.of(c).carpet.get())) == vanilla,
				"a dispenser does not put " + c.id + " carpet on a llama");
		h.succeed();
	}

	/**
	 * The recipe book has the new colours' recipes where it has vanilla's and Create's, unlocked as theirs are, and
	 * vanilla's own dyeing recipes, written again to take the new colours, stay in the building tab.
	 */
	@GameTest(template = GT.PLATFORM)
	public static void theRecipeBookHasTheNewColoursAsItHasVanillas(GameTestHelper h) {
		var recipes = h.getLevel().getRecipeManager();
		for (String id : List.of("minecraft:dye_red_wool", "minecraft:dye_red_carpet", "minecraft:dye_red_bed",
			"esoterra_core:dye_plum_wool", "esoterra_core:dye_plum_carpet", "esoterra_core:dye_plum_bed")) {
			var recipe = recipes.byKey(new ResourceLocation(id)).orElse(null);
			h.assertTrue(recipe instanceof CraftingRecipe crafting && crafting.category() == CraftingBookCategory.BUILDING,
				id + " is not in the recipe book's building tab");
		}
		var advancements = h.getLevel().getServer().getAdvancements();
		for (String id : List.of("esoterra_core:recipes/building_blocks/plum_stained_glass",
			"esoterra_core:recipes/building_blocks/dye_plum_wool", "esoterra_core:recipes/decorations/plum_bed",
			"esoterra_core:recipes/misc/lilac_dye", "esoterra_core:recipes/misc/orchid_dye", "esoterra_core:recipes/misc/sage_dye",
			"create:recipes/building_blocks/crafting/kinetics/plum_seat",
			"create:recipes/misc/crafting/kinetics/plum_valve_handle_from_other_valve_handle"))
			h.assertTrue(advancements.getAdvancement(new ResourceLocation(id)) != null, id + " does not unlock its recipe");
		h.succeed();
	}

	/**
	 * The new colours' things are in vanilla's tabs only (Taran, 2026-11-30), every colour's beside the one it is
	 * nearest: blocks in Colored Blocks, beds, banners, candles and shulker boxes in Functional Blocks as well, dyes in
	 * Ingredients, all in the search tab, and none in this mod's own tab. JEI lists what the tabs list.
	 */
	@GameTest(template = GT.PLATFORM)
	public static void theNewColoursAreInVanillasTabsAmongVanillasColours(GameTestHelper h) {
		var params = new CreativeModeTab.ItemDisplayParameters(h.getLevel().enabledFeatures(), true,
			h.getLevel().registryAccess());
		Map<ResourceKey<CreativeModeTab>, List<String>> tabs = Map.of(
			CreativeModeTabs.COLORED_BLOCKS, List.of("wool", "carpet", "terracotta", "concrete", "concrete_powder",
				"glazed_terracotta", "stained_glass", "stained_glass_pane", "shulker_box", "bed", "candle", "banner"),
			CreativeModeTabs.FUNCTIONAL_BLOCKS, List.of("shulker_box", "bed", "candle", "banner"),
			CreativeModeTabs.INGREDIENTS, List.of("dye"));
		h.assertTrue(Colours.TAB_ORDER.size() == DyeColor.values().length && Set.copyOf(Colours.TAB_ORDER).size()
			== Colours.TAB_ORDER.size(), "the tabs' order does not list every colour once: " + Colours.TAB_ORDER);
		tabs.forEach((key, kinds) -> {
			CreativeModeTab tab = BuiltInRegistries.CREATIVE_MODE_TAB.getOrThrow(key);
			tab.buildContents(params);
			List<Item> shown = tab.getDisplayItems().stream().map(ItemStack::getItem).toList();
			Set<Item> searched = tab.getSearchTabDisplayItems().stream().map(ItemStack::getItem).collect(Collectors.toSet());
			for (String kind : kinds) {
				int last = -1;
				String before = null;
				for (String colour : Colours.TAB_ORDER) {
					boolean ours = NewColour.of(DyeColor.byName(colour, DyeColor.WHITE)) != null;
					ResourceLocation id = new ResourceLocation(ours ? McRemix.ID : "minecraft", colour + "_" + kind);
					Item item = ForgeRegistries.ITEMS.getValue(id);
					int at = shown.indexOf(item);
					h.assertTrue(at > last, key.location() + " lists " + id + (at < 0 ? " nowhere" : " before " + before));
					h.assertTrue(!ours || searched.contains(item), id + " is not in the search tab");
					last = at;
					before = colour;
				}
			}
		});
		CreativeModeTab main = ModCreativeTab.MAIN.get();
		main.buildContents(params);
		Set<Item> mods = main.getDisplayItems().stream().map(ItemStack::getItem).collect(Collectors.toSet());
		h.assertTrue(mods.contains(ModBlocks.KILN.get().asItem()), "the mod's tab has no kiln");
		for (NewColour c : NewColour.values())
			for (ItemLike thing : ColourBlocks.of(c).items())
				h.assertFalse(mods.contains(thing.asItem()), "the mod's tab lists " + thing.asItem());
		h.succeed();
	}

	/** Collars, leather, sign text and map banners take the new colours as they take vanilla's. */
	@GameTest(template = GT.PLATFORM)
	public static void collarsLeatherSignsAndMapsTakeTheNewColours(GameTestHelper h) {
		Wolf wolf = h.spawn(EntityType.WOLF, p(4, 2, 4));
		wolf.setCollarColor(NewColour.INDIGO.dye());
		CompoundTag saved = new CompoundTag();
		wolf.saveWithoutId(saved);
		saved.remove("UUID");
		Wolf loaded = h.spawn(EntityType.WOLF, p(6, 2, 4));
		loaded.load(saved);
		h.assertTrue(loaded.getCollarColor() == NewColour.INDIGO.dye(), "an indigo collar loads as " + loaded.getCollarColor());
		ItemStack boots = DyeableLeatherItem.dyeArmor(new ItemStack(Items.LEATHER_BOOTS),
			List.of((DyeItem) ColourBlocks.of(NewColour.ORCHID).dye.get()));
		int colour = ((DyeableLeatherItem) Items.LEATHER_BOOTS).getColor(boots);
		h.assertTrue(near(colour, NewColour.ORCHID.diffuse), "orchid leather is " + Integer.toHexString(colour));
		SignText text = new SignText().setColor(NewColour.MINT.dye());
		SignText back = SignText.DIRECT_CODEC.parse(NbtOps.INSTANCE,
			SignText.DIRECT_CODEC.encodeStart(NbtOps.INSTANCE, text).result().orElseThrow()).result().orElseThrow();
		h.assertTrue(back.getColor() == NewColour.MINT.dye(), "mint sign text comes back " + back.getColor());
		MapDecoration.Type flag = new MapBanner(BlockPos.ZERO, NewColour.PLUM.dye(), null).getDecoration();
		h.assertTrue(flag == MapDecoration.Type.BANNER_PURPLE, "a plum banner shows on maps as " + flag);
		h.succeed();
	}

	/** Vanilla works a dye's colour out in floats, so it can come out a step off. */
	private static boolean near(int a, int b) {
		for (int shift = 0; shift <= 16; shift += 8)
			if (Math.abs(((a >> shift) & 255) - ((b >> shift) & 255)) > 2)
				return false;
		return true;
	}
}
