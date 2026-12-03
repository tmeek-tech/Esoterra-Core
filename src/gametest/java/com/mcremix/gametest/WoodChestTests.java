package com.mcremix.gametest;

import static com.mcremix.gametest.GT.p;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

import com.mcremix.McRemix;
import com.mcremix.kinetics.WoodSpecies;
import com.mcremix.registry.ModCreativeTab;
import com.mcremix.registry.ModTags;
import com.mcremix.registry.ModWoodBlocks;
import com.mcremix.registry.ModWoodBlocks.Kind;
import com.mcremix.wood.WoodBarrelBlock;
import com.mcremix.wood.WoodChestBlock;
import com.mcremix.wood.WoodCraftingTableBlock;
import com.mcremix.wood.WoodTrappedChestBlock;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;

import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.critereon.InventoryChangeTrigger;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.CatSitOnBlockGoal;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.entity.animal.Cat;
import net.minecraft.world.entity.animal.horse.AbstractChestedHorse;
import net.minecraft.world.entity.animal.horse.Donkey;
import net.minecraft.world.entity.animal.horse.Llama;
import net.minecraft.world.entity.animal.horse.Mule;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.DispenserBlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * A chest, a trapped chest and a crafting table in every wood (0.67.0), and a barrel (0.75.0): each wood's own planks
 * make its own, vanilla's wood's and mixed planks vanilla's, and each works in every way vanilla's does.
 */
@GameTestHolder(McRemix.ID)
@PrefixGameTestTemplate(false)
public class WoodChestTests {

	static Block of(Kind kind, WoodSpecies wood) {
		return ModWoodBlocks.get(kind, wood);
	}

	static TagKey<Item> forgeItems(String path) {
		return ItemTags.create(new ResourceLocation("forge", path));
	}

	static TagKey<Block> forgeBlocks(String path) {
		return BlockTags.create(new ResourceLocation("forge", path));
	}

	@GameTest(template = GT.PLATFORM)
	public static void everyWoodHasItsOwnChestTrappedChestTableAndBarrel(GameTestHelper h) {
		BlockPos pos = h.absolutePos(p(2, 2, 2));
		TagKey<Block> mounted = BlockTags.create(new ResourceLocation("create", "chest_mounted_storage"));
		TagKey<Block> simplyMounted = BlockTags.create(new ResourceLocation("create", "simple_mounted_storage"));
		TagKey<Item> anyChest = ItemTags.create(McRemix.asResource("wooden_chests"));
		List<String> wrong = new ArrayList<>();
		for (WoodSpecies wood : WoodSpecies.values()) {
			BlockState planks = wood.planks.get().defaultBlockState();
			for (Kind kind : Kind.values()) {
				Block block = of(kind, wood);
				String name = kind.id(wood);
				BlockState state = block.defaultBlockState();
				BlockState vanilla = kind.vanilla().defaultBlockState();
				ItemStack stack = new ItemStack(block);
				if (wood != kind.vanillaWood) {
					Class<?> type = switch (kind) {
						case CHEST -> WoodChestBlock.class;
						case TRAPPED_CHEST -> WoodTrappedChestBlock.class;
						case CRAFTING_TABLE -> WoodCraftingTableBlock.class;
						case BARREL -> WoodBarrelBlock.class;
					};
					if (!type.isInstance(block))
						wrong.add(name + " is " + block);
					if (stack.isEmpty() || !(stack.getItem() instanceof BlockItem))
						wrong.add(name + " has no item");
					if (state.getSoundType() != planks.getSoundType())
						wrong.add(name + " does not sound like its planks");
					if (state.getMapColor(h.getLevel(), pos) != planks.getMapColor(h.getLevel(), pos))
						wrong.add(name + " is not its planks' colour on maps");
					if (state.getDestroySpeed(h.getLevel(), pos) != vanilla.getDestroySpeed(h.getLevel(), pos))
						wrong.add(name + " is not as hard as vanilla's");
					if (state.ignitedByLava() == wood.fireproof)
						wrong.add(name + (wood.fireproof ? " is" : " is not") + " set alight by lava");
					int burns = ForgeHooks.getBurnTime(stack, RecipeType.SMELTING);
					if (burns != (wood.fireproof ? 0 : 300))
						wrong.add(name + " burns in a furnace for " + burns + " ticks");
				}
				// none of vanilla's catches fire from fire nearby
				if (state.isFlammable(h.getLevel(), pos, Direction.UP)
					|| vanilla.isFlammable(h.getLevel(), pos, Direction.UP))
					wrong.add(name + " catches fire");
				if (!state.is(BlockTags.MINEABLE_WITH_AXE))
					wrong.add(name + " is not cut with an axe");
				if (kind == Kind.CRAFTING_TABLE) {
					if (!stack.is(ModTags.Items.CRAFTING_TABLES))
						wrong.add(name + " is not in esoterra_core:crafting_tables");
					continue;
				}
				if (kind == Kind.BARREL) {
					if (!stack.is(forgeItems("barrels/wooden")) || !state.is(forgeBlocks("barrels/wooden")))
						wrong.add(name + " is not in forge:barrels/wooden");
					if (!stack.is(ModTags.Items.WOODEN_BARRELS))
						wrong.add(name + " is not in esoterra_core:wooden_barrels");
					if (!state.is(simplyMounted))
						wrong.add(name + " is not carried on Create's contraptions");
					if (!state.is(BlockTags.GUARDED_BY_PIGLINS))
						wrong.add(name + " is not guarded by piglins");
					if (!BlockEntityType.BARREL.isValid(state) || BlockEntityType.CHEST.isValid(state))
						wrong.add(name + " takes the wrong block entity");
					if (!block.getStateDefinition().getPossibleStates().stream().allMatch(any -> PoiTypes.hasPoi(any)
						&& PoiTypes.forState(any).filter(poi -> poi.is(PoiTypes.FISHERMAN)).isPresent()))
						wrong.add(name + " is not a fisherman's workplace");
					continue;
				}
				if (!stack.is(forgeItems("chests/wooden")) || !state.is(forgeBlocks("chests/wooden")))
					wrong.add(name + " is not in forge:chests/wooden");
				if ((kind == Kind.TRAPPED_CHEST) != (stack.is(forgeItems("chests/trapped"))
					&& state.is(forgeBlocks("chests/trapped"))))
					wrong.add(name + (kind == Kind.TRAPPED_CHEST ? " is not" : " is") + " in forge:chests/trapped");
				if ((kind == Kind.CHEST) != stack.is(anyChest))
					wrong.add(name + (kind == Kind.CHEST ? " is not" : " is") + " in esoterra_core:wooden_chests");
				if (!state.is(mounted))
					wrong.add(name + " is not carried on Create's contraptions");
				if (!state.is(BlockTags.GUARDED_BY_PIGLINS))
					wrong.add(name + " is not guarded by piglins");
				// vanilla's block entity, of its kind
				BlockEntityType<?> own = kind == Kind.CHEST ? BlockEntityType.CHEST : BlockEntityType.TRAPPED_CHEST;
				BlockEntityType<?> other = kind == Kind.CHEST ? BlockEntityType.TRAPPED_CHEST : BlockEntityType.CHEST;
				if (!own.isValid(state) || other.isValid(state))
					wrong.add(name + " takes the wrong block entity");
			}
			if (new ItemStack(wood.planks.get()).is(ModTags.Items.PLANKS_WITH_OWN_CHESTS) == (wood == WoodSpecies.OAK))
				wrong.add(wood.id + " planks " + (wood == WoodSpecies.OAK ? "are" : "are not")
					+ " in esoterra_core:planks_with_own_chests");
			if (new ItemStack(wood.planks.get()).is(ModTags.Items.PLANKS_WITH_OWN_BARRELS)
				== (wood == WoodSpecies.SPRUCE))
				wrong.add(wood.id + " planks " + (wood == WoodSpecies.SPRUCE ? "are" : "are not")
					+ " in esoterra_core:planks_with_own_barrels");
		}
		h.assertTrue(ModWoodBlocks.items().size() == 40, "there should be 40 new blocks, not "
			+ ModWoodBlocks.items().size());
		h.assertTrue(wrong.isEmpty(), "chests, crafting tables and barrels: " + wrong);
		h.succeed();
	}

	static void expect(List<String> wrong, String what, List<ItemStack> made, ItemLike result, int count) {
		if (made.size() != 1 || !made.get(0).is(result.asItem()) || made.get(0).getCount() != count)
			wrong.add(what + " made " + made + ", not " + count + " " + result.asItem());
	}

	static void expect(List<String> wrong, String what, List<ItemStack> made, ItemLike result) {
		expect(wrong, what, made, result, 1);
	}

	/**
	 * A wood's own planks make its own chest and table and only those, its chest with a tripwire hook its trapped chest,
	 * and its planks and slabs its barrel; oak planks (spruce for a barrel), and planks of two woods, make vanilla's; and
	 * whatever takes vanilla's chest, table or barrel takes any wood's.
	 */
	@GameTest(template = GT.PLATFORM)
	public static void eachWoodsPlanksMakeItsOwnAndMixedPlanksVanillas(GameTestHelper h) {
		List<String> wrong = new ArrayList<>();
		for (WoodSpecies wood : WoodSpecies.values()) {
			Block w = wood.planks.get();
			Block chest = of(Kind.CHEST, wood), table = of(Kind.CRAFTING_TABLE, wood);
			expect(wrong, "eight " + wood.id + " planks", GT.craftAll(h, 3, w, w, w, w, null, w, w, w, w), chest);
			expect(wrong, "four " + wood.id + " planks", GT.craftAll(h, 2, w, w, w, w), table);
			expect(wrong, "four " + wood.id + " planks at a table", GT.craftAll(h, 3, null, w, w, null, w, w), table);
			expect(wrong, "a " + wood.id + " chest and a tripwire hook",
				GT.craftAll(h, 3, chest, Items.TRIPWIRE_HOOK), of(Kind.TRAPPED_CHEST, wood));
			Block slab = wood.slab.get();
			expect(wrong, "six " + wood.id + " planks and two of its slabs",
				GT.craftAll(h, 3, w, slab, w, w, null, w, w, slab, w), of(Kind.BARREL, wood));
		}
		Block s = Blocks.SPRUCE_PLANKS, b = Blocks.BIRCH_PLANKS, o = Blocks.OAK_PLANKS;
		expect(wrong, "seven spruce planks and a birch", GT.craftAll(h, 3, s, s, s, s, null, s, s, s, b), Blocks.CHEST);
		expect(wrong, "spruce and oak planks", GT.craftAll(h, 3, o, s, s, s, null, s, s, s, s), Blocks.CHEST);
		expect(wrong, "three spruce planks and a birch", GT.craftAll(h, 2, s, b, s, s), Blocks.CRAFTING_TABLE);
		Block ss = Blocks.SPRUCE_SLAB, bs = Blocks.BIRCH_SLAB;
		expect(wrong, "oak planks and spruce slabs", GT.craftAll(h, 3, o, ss, o, o, null, o, o, ss, o), Blocks.BARREL);
		expect(wrong, "birch planks, a birch slab and a spruce one",
			GT.craftAll(h, 3, b, bs, b, b, null, b, b, ss, b), Blocks.BARREL);
		Item postbox = BuiltInRegistries.ITEM.get(new ResourceLocation("create", "red_postbox"));
		expect(wrong, "red dye, a cherry barrel and andesite alloy", GT.craftAll(h, 3, null, Items.RED_DYE, null, null,
			of(Kind.BARREL, WoodSpecies.CHERRY), null, null, AllItems.ANDESITE_ALLOY.get(), null), postbox);
		var aqua = h.getLevel().getRecipeManager().byKey(new ResourceLocation("create", "crafting/logistics/aqua_postbox"))
			.orElseThrow();
		if (aqua.getIngredients().stream().noneMatch(i -> i.test(new ItemStack(of(Kind.BARREL, WoodSpecies.OAK)))))
			wrong.add("an aqua postbox does not take an oak barrel");
		Block acacia = of(Kind.CHEST, WoodSpecies.ACACIA), cherry = of(Kind.CHEST, WoodSpecies.CHERRY);
		Block warped = of(Kind.CRAFTING_TABLE, WoodSpecies.WARPED);
		Item iron = Items.IRON_INGOT;
		expect(wrong, "a hopper's iron round an acacia chest",
			GT.craftAll(h, 3, iron, null, iron, iron, acacia, iron, null, iron), Blocks.HOPPER);
		expect(wrong, "a minecart and a cherry chest", GT.craftAll(h, 3, Items.MINECART, cherry), Items.CHEST_MINECART);
		expect(wrong, "shulker shells round an acacia chest",
			GT.craftAll(h, 3, null, Items.SHULKER_SHELL, null, null, acacia, null, null, Items.SHULKER_SHELL),
			Blocks.SHULKER_BOX);
		expect(wrong, "a spruce boat and a cherry chest", GT.craftAll(h, 3, Items.SPRUCE_BOAT, cherry),
			Items.SPRUCE_CHEST_BOAT);
		expect(wrong, "a bamboo raft and an acacia chest", GT.craftAll(h, 3, Items.BAMBOO_RAFT, acacia),
			Items.BAMBOO_CHEST_RAFT);
		expect(wrong, "a painting and a warped crafting table", GT.craftAll(h, 3, Items.PAINTING, warped),
			AllItems.CRAFTING_BLUEPRINT.get());
		expect(wrong, "a mechanical crafter's parts on a warped crafting table",
			GT.craftAll(h, 3, null, AllItems.ELECTRON_TUBE.get(), null, null, AllBlocks.BRASS_CASING.get(), null,
				null, warped), AllBlocks.MECHANICAL_CRAFTER.get(), 3);
		h.assertTrue(wrong.isEmpty(), "crafting: " + wrong);
		// JEI and the recipe book show vanilla's chest as made from planks with no chest of their own
		var vanilla = h.getLevel().getRecipeManager().byKey(new ResourceLocation("chest")).orElseThrow();
		Ingredient shown = vanilla.getIngredients().get(0);
		h.assertTrue(shown.test(new ItemStack(Items.OAK_PLANKS)) && !shown.test(new ItemStack(Items.SPRUCE_PLANKS)),
			"vanilla's chest should show oak planks, not spruce");
		var barrel = h.getLevel().getRecipeManager().byKey(new ResourceLocation("barrel")).orElseThrow();
		Ingredient planks = barrel.getIngredients().get(0), slabs = barrel.getIngredients().get(1);
		h.assertTrue(planks.test(new ItemStack(Items.SPRUCE_PLANKS)) && !planks.test(new ItemStack(Items.OAK_PLANKS))
			&& slabs.test(new ItemStack(Items.SPRUCE_SLAB)) && !slabs.test(new ItemStack(Items.OAK_SLAB)),
			"vanilla's barrel should show spruce planks and slabs, not oak");
		var advancements = h.getLevel().getServer().getAdvancements();
		for (String id : List.of("recipes/decorations/spruce_chest", "recipes/decorations/warped_crafting_table",
			"recipes/redstone/birch_trapped_chest", "recipes/decorations/oak_barrel"))
			h.assertTrue(advancements.getAdvancement(McRemix.asResource(id)) != null, id + " does not unlock its recipe");
		h.succeed();
	}

	/** Places a chest as a player would, standing north of it and facing south, so it faces north. */
	static void place(GameTestHelper h, BlockPos rel, Block chest) {
		chest.asItem().useOn(PatinaTests.use(h, rel.below(), new ItemStack(chest)));
	}

	static ChestType type(GameTestHelper h, BlockPos rel) {
		return h.getBlockState(rel).getValue(ChestBlock.TYPE);
	}

	/** Two chests of one wood set side by side make a double chest; chests of two woods stay single. */
	@GameTest(template = GT.PLATFORM)
	public static void chestsJoinOnlyChestsOfTheirOwnWood(GameTestHelper h) {
		Block spruce = of(Kind.CHEST, WoodSpecies.SPRUCE), birch = of(Kind.CHEST, WoodSpecies.BIRCH);
		BlockPos a = p(1, 2, 2), b = p(2, 2, 2), c = p(3, 2, 2), d = p(4, 2, 2);
		place(h, a, spruce);
		place(h, b, spruce);
		place(h, c, birch);
		place(h, d, Blocks.CHEST);
		h.assertTrue(h.getBlockState(a).is(spruce) && h.getBlockState(b).is(spruce) && h.getBlockState(c).is(birch)
			&& h.getBlockState(d).is(Blocks.CHEST), "the chests were not all placed");
		h.assertTrue(type(h, a) != ChestType.SINGLE && type(h, b) == type(h, a).getOpposite(),
			"two spruce chests side by side are " + type(h, a) + " and " + type(h, b));
		h.assertTrue(type(h, c) == ChestType.SINGLE && type(h, d) == ChestType.SINGLE,
			"a birch chest beside a spruce one and vanilla's beside it should stay single");
		BlockState state = h.getBlockState(a);
		Container both = ChestBlock.getContainer((ChestBlock) state.getBlock(), state, h.getLevel(), h.absolutePos(a),
			true);
		h.assertTrue(both != null && both.getContainerSize() == 54, "the double spruce chest holds "
			+ (both == null ? "nothing" : both.getContainerSize() + " stacks"));
		h.succeed();
	}

	/** A hopper fills a double chest of any wood, as it does vanilla's. */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 100)
	public static void aHopperFillsADoubleChestOfAnyWood(GameTestHelper h) {
		Block chest = of(Kind.CHEST, WoodSpecies.JUNGLE);
		BlockState left = chest.defaultBlockState().setValue(ChestBlock.FACING, Direction.NORTH)
			.setValue(ChestBlock.TYPE, ChestType.LEFT);
		h.setBlock(p(2, 2, 2), left);
		h.setBlock(p(3, 2, 2), left.setValue(ChestBlock.TYPE, ChestType.RIGHT));
		h.setBlock(p(3, 3, 2), Blocks.HOPPER.defaultBlockState().setValue(HopperBlock.FACING, Direction.DOWN));
		((HopperBlockEntity) h.getBlockEntity(p(3, 3, 2))).setItem(0, new ItemStack(Items.DIAMOND, 3));
		h.succeedWhen(() -> {
			BlockState state = h.getBlockState(p(2, 2, 2));
			Container both = ChestBlock.getContainer((ChestBlock) state.getBlock(), state, h.getLevel(),
				h.absolutePos(p(2, 2, 2)), true);
			h.assertTrue(both != null && both.countItem(Items.DIAMOND) == 3, "the hopper has not emptied into the chest");
		});
	}

	/** A trapped chest of any wood opens as a chest and gives a signal while it is open. */
	@GameTest(template = GT.PLATFORM)
	public static void aTrappedChestOfAnyWoodSignalsWhileOpen(GameTestHelper h) {
		BlockPos chest = p(2, 2, 2);
		h.setBlock(chest, of(Kind.TRAPPED_CHEST, WoodSpecies.MANGROVE));
		BlockState state = h.getBlockState(chest);
		BlockPos at = h.absolutePos(chest);
		h.assertTrue(state.getSignal(h.getLevel(), at, Direction.NORTH) == 0, "a shut trapped chest gives a signal");
		TestPlayer player = GT.player(h, p(2, 2, 3));
		h.useBlock(chest, player);
		h.assertTrue(player.containerMenu instanceof ChestMenu menu && menu.getRowCount() == 3,
			"using a mangrove trapped chest opened " + player.containerMenu);
		h.assertTrue(h.getBlockState(chest).getSignal(h.getLevel(), at, Direction.NORTH) > 0,
			"an open mangrove trapped chest gives no signal");
		player.closeContainer();
		h.succeed();
	}

	/**
	 * A crafting table of any wood opens vanilla's crafting menu, which crafts in it and stays open while the player is
	 * in reach of the table and it is there.
	 */
	@GameTest(template = GT.PLATFORM)
	public static void aCraftingTableOfAnyWoodCraftsAndKeepsItsMenuOpen(GameTestHelper h) {
		BlockPos table = p(2, 2, 2);
		h.setBlock(table, of(Kind.CRAFTING_TABLE, WoodSpecies.CHERRY));
		TestPlayer player = GT.player(h, p(2, 2, 3));
		h.useBlock(table, player);
		h.assertTrue(player.containerMenu instanceof CraftingMenu, "using a cherry crafting table opened "
			+ player.containerMenu);
		CraftingMenu menu = (CraftingMenu) player.containerMenu;
		h.assertTrue(menu.stillValid(player), "the menu of a cherry crafting table closes at once");
		for (int slot : new int[] { 1, 2, 3, 4, 6, 7, 8, 9 })
			menu.getSlot(slot).set(new ItemStack(Items.CHERRY_PLANKS));
		h.assertTrue(menu.getSlot(0).getItem().is(of(Kind.CHEST, WoodSpecies.CHERRY).asItem()),
			"eight cherry planks at a cherry crafting table make " + menu.getSlot(0).getItem());
		for (int slot = 1; slot <= 9; slot++)
			menu.getSlot(slot).set(ItemStack.EMPTY);
		player.moveTo(h.absoluteVec(Vec3.atBottomCenterOf(p(2, 2, 30))));
		h.assertFalse(menu.stillValid(player), "the menu of a cherry crafting table stays open from far off");
		player.moveTo(h.absoluteVec(Vec3.atBottomCenterOf(p(2, 2, 3))));
		h.setBlock(table, Blocks.AIR);
		h.assertFalse(menu.stillValid(player), "the menu stays open once the cherry crafting table is gone");
		h.succeed();
	}

	/** Broken, a chest keeps the name it was given, and a crafting table leaves itself. */
	@GameTest(template = GT.PLATFORM)
	public static void aChestOfAnyWoodKeepsItsNameWhenBroken(GameTestHelper h) {
		BlockPos chest = p(2, 2, 2), table = p(4, 2, 2);
		Block jungle = of(Kind.CHEST, WoodSpecies.JUNGLE), crimson = of(Kind.CRAFTING_TABLE, WoodSpecies.CRIMSON);
		h.setBlock(chest, jungle);
		h.setBlock(table, crimson);
		h.assertTrue(h.getBlockEntity(chest) instanceof ChestBlockEntity be && be.getType() == BlockEntityType.CHEST,
			"a jungle chest has no chest block entity");
		((ChestBlockEntity) h.getBlockEntity(chest)).setCustomName(Component.literal("Loot"));
		((ChestBlockEntity) h.getBlockEntity(chest)).setItem(0, new ItemStack(Items.APPLE));
		GT.reload(h, chest);
		h.assertTrue(((ChestBlockEntity) h.getBlockEntity(chest)).getItem(0).is(Items.APPLE),
			"a jungle chest loses what it holds when loaded again");
		List<ItemStack> drops = Block.getDrops(h.getBlockState(chest), h.getLevel(), h.absolutePos(chest),
			h.getBlockEntity(chest));
		h.assertTrue(drops.size() == 1 && drops.get(0).is(jungle.asItem())
			&& drops.get(0).getHoverName().getString().equals("Loot"), "a named jungle chest leaves " + drops);
		drops = Block.getDrops(h.getBlockState(table), h.getLevel(), h.absolutePos(table), null);
		h.assertTrue(drops.size() == 1 && drops.get(0).is(crimson.asItem()), "a crimson crafting table leaves " + drops);
		h.succeed();
	}

	/**
	 * A barrel of any wood holds things in vanilla's barrel block entity and is a fisherman's workplace where it stands;
	 * used, it opens its menu and shows itself open until shut; named and broken, it keeps its name and leaves what it
	 * held; a hopper over it fills it.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 100)
	public static void aBarrelOfAnyWoodHoldsThingsAndOpens(GameTestHelper h) {
		BlockPos barrel = p(2, 2, 2), named = p(5, 2, 2);
		Block oak = of(Kind.BARREL, WoodSpecies.OAK), warped = of(Kind.BARREL, WoodSpecies.WARPED);
		h.setBlock(barrel, oak.defaultBlockState().setValue(BarrelBlock.FACING, Direction.UP));
		h.assertTrue(h.getBlockEntity(barrel) instanceof BarrelBlockEntity be && be.getType() == BlockEntityType.BARREL,
			"an oak barrel has no barrel block entity");
		h.assertTrue(h.getLevel().getPoiManager().getType(h.absolutePos(barrel))
			.filter(poi -> poi.is(PoiTypes.FISHERMAN)).isPresent(), "an oak barrel set down is no fisherman's workplace");
		TestPlayer player = GT.player(h, p(2, 2, 3));
		h.useBlock(barrel, player);
		h.assertTrue(player.containerMenu instanceof ChestMenu menu && menu.getRowCount() == 3,
			"using an oak barrel opened " + player.containerMenu);
		h.assertTrue(h.getBlockState(barrel).getValue(BarrelBlock.OPEN), "an oak barrel in use is not shown open");
		player.closeContainer();
		h.assertFalse(h.getBlockState(barrel).getValue(BarrelBlock.OPEN), "an oak barrel is shown open once shut");
		h.setBlock(named, warped);
		BarrelBlockEntity be = (BarrelBlockEntity) h.getBlockEntity(named);
		be.setCustomName(Component.literal("Bait"));
		be.setItem(0, new ItemStack(Items.COD, 5));
		GT.reload(h, named);
		h.assertTrue(((BarrelBlockEntity) h.getBlockEntity(named)).getItem(0).is(Items.COD),
			"a warped barrel loses what it holds when loaded again");
		List<ItemStack> drops = Block.getDrops(h.getBlockState(named), h.getLevel(), h.absolutePos(named),
			h.getBlockEntity(named));
		h.assertTrue(drops.size() == 1 && drops.get(0).is(warped.asItem())
			&& drops.get(0).getHoverName().getString().equals("Bait"), "a named warped barrel leaves " + drops);
		h.setBlock(barrel.above(), Blocks.HOPPER.defaultBlockState().setValue(HopperBlock.FACING, Direction.DOWN));
		((HopperBlockEntity) h.getBlockEntity(barrel.above())).setItem(0, new ItemStack(Items.DIAMOND, 2));
		h.succeedWhen(() -> h.assertTrue(((BarrelBlockEntity) h.getBlockEntity(barrel)).countItem(Items.DIAMOND) == 2,
			"the hopper has not emptied into the oak barrel"));
	}

	/** Cats sit on a shut chest of any wood, as on vanilla's, and not on a trapped chest or a crafting table. */
	@GameTest(template = GT.PLATFORM)
	public static void catsSitOnAChestOfAnyWood(GameTestHelper h) {
		Cat cat = h.spawn(EntityType.CAT, p(1, 2, 1));
		CatSitOnBlockGoal goal = new CatSitOnBlockGoal(cat, 0.8);
		List<String> wrong = new ArrayList<>();
		check(h, goal, p(2, 2, 3), of(Kind.CHEST, WoodSpecies.DARK_OAK), true, wrong);
		check(h, goal, p(3, 2, 3), Blocks.CHEST, true, wrong);
		check(h, goal, p(4, 2, 3), of(Kind.TRAPPED_CHEST, WoodSpecies.DARK_OAK), false, wrong);
		check(h, goal, p(5, 2, 3), of(Kind.CRAFTING_TABLE, WoodSpecies.DARK_OAK), false, wrong);
		h.assertTrue(wrong.isEmpty(), "cats: " + wrong);
		h.succeed();
	}

	static void check(GameTestHelper h, CatSitOnBlockGoal goal, BlockPos rel, Block block, boolean sits,
		List<String> wrong) {
		h.setBlock(rel, block);
		try {
			Method valid = CatSitOnBlockGoal.class.getDeclaredMethod("isValidTarget", LevelReader.class, BlockPos.class);
			valid.setAccessible(true);
			if ((boolean) valid.invoke(goal, h.getLevel(), h.absolutePos(rel)) != sits)
				wrong.add("a cat " + (sits ? "won't sit" : "sits") + " on " + block.getDescriptionId());
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException("can't ask a cat where it sits", e);
		}
	}

	/**
	 * Getting a crafting table of any wood is the game's first advancement, as getting vanilla's is, and brings Create's
	 * crafting blueprint, which takes any wood's, to the recipe book.
	 */
	@GameTest(template = GT.PLATFORM)
	public static void aCraftingTableOfAnyWoodIsTheFirstAdvancementAndBringsTheBlueprint(GameTestHelper h) {
		TestPlayer player = GT.player(h, p(1, 2, 1));
		for (String[] advancement : new String[][] { { "minecraft", "story/root", "crafting_table" },
			{ "create", "recipes/misc/crafting/appliances/crafting_blueprint", "has_item" } }) {
			Advancement got = h.getLevel().getServer().getAdvancements()
				.getAdvancement(new ResourceLocation(advancement[0], advancement[1]));
			var trigger = (InventoryChangeTrigger.TriggerInstance) got.getCriteria().get(advancement[2]).getTrigger();
			for (WoodSpecies wood : WoodSpecies.values())
				h.assertTrue(trigger.matches(player.getInventory(), new ItemStack(of(Kind.CRAFTING_TABLE, wood)), 0, 0, 1),
					"getting a " + wood.id + " crafting table does not meet " + got.getId());
			h.assertFalse(trigger.matches(player.getInventory(), new ItemStack(Items.OAK_PLANKS), 0, 0, 1),
				"getting oak planks meets " + got.getId());
		}
		h.succeed();
	}

	/**
	 * A wood's chest fits a tame donkey, mule or llama from the hand, as vanilla's does, and from a dispenser in front of
	 * one, which drops it with nothing there; an untamed one only takes offence, and a trapped chest fits none.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 100)
	public static void aChestOfAnyWoodFitsADonkeyMuleOrLlama(GameTestHelper h) {
		TestPlayer player = GT.player(h, p(6, 2, 2));
		Donkey donkey = animal(h, EntityType.DONKEY, p(2, 2, 4), true);
		Mule mule = animal(h, EntityType.MULE, p(6, 2, 4), false);
		Llama llama = animal(h, EntityType.LLAMA, p(10, 2, 4), true);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(of(Kind.CHEST, WoodSpecies.SPRUCE), 2));
		h.assertTrue(player.interactOn(donkey, InteractionHand.MAIN_HAND).consumesAction() && donkey.hasChest(),
			"a spruce chest did not fit a tame donkey");
		h.assertTrue(player.getMainHandItem().getCount() == 1 && !player.isPassenger(),
			"fitting a spruce chest left " + player.getMainHandItem() + (player.isPassenger() ? ", riding" : ""));
		player.interactOn(mule, InteractionHand.MAIN_HAND);
		h.assertTrue(!mule.hasChest() && player.getMainHandItem().getCount() == 1,
			"a spruce chest fitted an untamed mule");
		ItemStack trapped = new ItemStack(of(Kind.TRAPPED_CHEST, WoodSpecies.BIRCH));
		h.assertFalse(trapped.interactLivingEntity(player, llama, InteractionHand.MAIN_HAND).consumesAction()
			|| llama.hasChest(), "a birch trapped chest fitted a tame llama");
		// a dispenser fits one to the tame llama in front of it, and drops one with nothing in front
		Llama inFront = animal(h, EntityType.LLAMA, p(2, 2, 9), true);
		BlockPos fits = p(2, 2, 8), drops = p(10, 2, 8);
		for (BlockPos at : new BlockPos[] { fits, drops }) {
			h.setBlock(at, Blocks.DISPENSER.defaultBlockState().setValue(DispenserBlock.FACING, Direction.SOUTH));
			((DispenserBlockEntity) h.getBlockEntity(at)).setItem(0, new ItemStack(of(Kind.CHEST, WoodSpecies.ACACIA), 2));
			h.setBlock(at.north(), Blocks.REDSTONE_BLOCK);
		}
		Item acacia = of(Kind.CHEST, WoodSpecies.ACACIA).asItem();
		h.succeedWhen(() -> {
			h.assertTrue(inFront.hasChest(), "a dispenser did not fit an acacia chest to the tame llama in front");
			h.assertItemEntityPresent(acacia, drops.south(), 2);
			for (BlockPos at : new BlockPos[] { fits, drops })
				h.assertTrue(((DispenserBlockEntity) h.getBlockEntity(at)).getItem(0).getCount() == 1,
					"the dispenser at " + at + " holds " + ((DispenserBlockEntity) h.getBlockEntity(at)).getItem(0));
		});
	}

	static <T extends AbstractChestedHorse> T animal(GameTestHelper h, EntityType<T> type, BlockPos at, boolean tame) {
		T animal = h.spawn(type, at);
		animal.setNoAi(true);
		animal.setTamed(tame);
		return animal;
	}

	/**
	 * In the creative tabs each wood's are beside vanilla's, in WoodSpecies' order: tables after the crafting table and
	 * chests after the chest in Functional Blocks, and chests after the chest and trapped chests after the trapped chest
	 * in Redstone Blocks; none is in this mod's own tab.
	 */
	@GameTest(template = GT.PLATFORM)
	public static void eachWoodsAreBesideVanillasInTheCreativeTabs(GameTestHelper h) {
		var params = new CreativeModeTab.ItemDisplayParameters(h.getLevel().enabledFeatures(), true,
			h.getLevel().registryAccess());
		besideVanillas(h, params, CreativeModeTabs.FUNCTIONAL_BLOCKS, Kind.CRAFTING_TABLE);
		besideVanillas(h, params, CreativeModeTabs.FUNCTIONAL_BLOCKS, Kind.CHEST);
		besideVanillas(h, params, CreativeModeTabs.REDSTONE_BLOCKS, Kind.CHEST);
		besideVanillas(h, params, CreativeModeTabs.REDSTONE_BLOCKS, Kind.TRAPPED_CHEST);
		besideVanillas(h, params, CreativeModeTabs.FUNCTIONAL_BLOCKS, Kind.BARREL);
		CreativeModeTab main = ModCreativeTab.MAIN.get();
		main.buildContents(params);
		for (BlockItem item : ModWoodBlocks.items())
			h.assertFalse(main.getDisplayItems().stream().anyMatch(stack -> stack.is(item)), "the mod's tab lists " + item);
		h.succeed();
	}

	static void besideVanillas(GameTestHelper h, CreativeModeTab.ItemDisplayParameters params,
		ResourceKey<CreativeModeTab> key, Kind kind) {
		CreativeModeTab tab = BuiltInRegistries.CREATIVE_MODE_TAB.getOrThrow(key);
		tab.buildContents(params);
		List<Item> shown = tab.getDisplayItems().stream().map(ItemStack::getItem).toList();
		int at = shown.indexOf(kind.vanilla().asItem());
		h.assertTrue(at >= 0, key.location() + " has no " + kind.vanilla());
		for (WoodSpecies wood : kind.woods())
			h.assertTrue(shown.indexOf(of(kind, wood).asItem()) == ++at,
				key.location() + " does not list " + of(kind, wood) + " in its place after vanilla's");
	}
}
