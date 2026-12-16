package com.mcremix.gametest;

import static com.mcremix.gametest.GT.p;

import java.util.List;
import java.util.Map;

import com.mcremix.McRemix;
import com.mcremix.kiln.FireByFriction;
import com.mcremix.kiln.KilnBlock;
import com.mcremix.kiln.KilnBlockEntity;
import com.mcremix.registry.ModBlocks;
import com.mcremix.village.RuinProcessor;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.animal.Cat;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate.StructureBlockInfo;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate.StructureEntityInfo;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Villages darker and more primitive (0.144.0, Taran's ask of 2026-12-14): this mod's Furnace where a village had a
 * furnace, smoker or blast furnace, a third of them with a little charcoal; lanterns placed unlit and lit with a stick,
 * flint and steel or a fire charge, put out with a shovel, and generated unlit; no cats in villages.
 */
@GameTestHolder(McRemix.ID)
@PrefixGameTestTemplate(false)
public class DarkVillageTests {
	static final String[] FURNACE_HOUSES = { "village/plains/houses/plains_weaponsmith_1",
		"village/plains/houses/plains_butcher_shop_1", "village/plains/houses/plains_armorer_house_1" };
	static final String LAMP_POST = "village/snowy/snowy_lamp_post_01";

	static StructureBlockInfo process(GameTestHelper h, BlockPos at, BlockState state) {
		StructureBlockInfo info = new StructureBlockInfo(at, state, null);
		return RuinProcessor.OTHER.process(h.getLevel(), at, at, info, info, new StructurePlaceSettings(), null);
	}

	/**
	 * A furnace, smoker or blast furnace in a village is a Furnace facing the same way, cold; about a third have one to
	 * three charcoal in the firebox, the rest nothing.
	 */
	@GameTest(template = GT.PLATFORM)
	public static void villageFurnacesAreFurnacesSomeWithCharcoal(GameTestHelper h) {
		int withCharcoal = 0, total = 0;
		BlockState[] cold = { Blocks.FURNACE.defaultBlockState(), Blocks.SMOKER.defaultBlockState(),
			Blocks.BLAST_FURNACE.defaultBlockState() };
		for (int i = 0; i < 300; i++) {
			BlockPos at = h.absolutePos(p(i % 20, 2, i / 20));
			BlockState vanilla = cold[i % 3].setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST);
			StructureBlockInfo out = process(h, at, vanilla);
			h.assertTrue(out.state().is(ModBlocks.KILN.get()), "a village " + vanilla + " should be a Furnace: " + out.state());
			h.assertTrue(out.state().getValue(KilnBlock.FACING) == Direction.EAST && !out.state().getValue(KilnBlock.LIT),
				"a village Furnace should face as the furnace did, unlit: " + out.state());
			total++;
			if (out.nbt() == null)
				continue;
			withCharcoal++;
			CompoundTag item = out.nbt().getCompound("Firebox").getList("Items", 10).getCompound(0);
			int count = item.getByte("Count");
			h.assertTrue("minecraft:charcoal".equals(item.getString("id")) && count >= 1 && count <= 3,
				"what's left in a village Furnace should be one to three charcoal: " + out.nbt());
		}
		float share = withCharcoal / (float) total;
		h.assertTrue(share > .25f && share < .42f, "about a third should have charcoal left, " + share + " do");
		h.succeed();
	}

	/**
	 * Village houses with a furnace, a smoker and a blast furnace, placed as a village places them, have none of those
	 * left, only Furnaces (or nothing, where salvage was taken). Each Furnace's chimney is up only with room above it,
	 * and its charcoal, if any, is in its firebox.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 100)
	public static void villageHousesPlaceFurnaces(GameTestHelper h) {
		int furnaces = 0;
		for (String house : FURNACE_HOUSES) {
			BlockPos at = h.absolutePos(p(2, 2, 2));
			BoundingBox box = RuinTests.placePiece(h, house, at);
			Map<String, Integer> census = RuinTests.census(h, box);
			McRemix.LOGGER.info("[gametest] {}: {}", house, census);
			for (String cold : new String[] { "furnace", "smoker", "blast_furnace" })
				h.assertTrue(RuinTests.count(census, cold) == 0, house + " shouldn't keep a " + cold + ": " + census);
			for (BlockPos pos : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())) {
				BlockState state = h.getLevel().getBlockState(pos);
				if (!state.is(ModBlocks.KILN.get()))
					continue;
				furnaces++;
				BlockPos above = pos.above();
				boolean clear = KilnBlock.chimneyClear(h.getLevel(), above, h.getLevel().getBlockState(above),
					state.getValue(KilnBlock.FACING));
				h.assertTrue(state.getValue(KilnBlock.CHIMNEY) == clear,
					"a village Furnace's chimney at " + pos + " should be " + clear + ", under " + h.getLevel().getBlockState(above));
				h.assertTrue(h.getLevel().getBlockEntity(pos) instanceof KilnBlockEntity kiln && !kiln.isLit()
					&& (kiln.getFuelItem().isEmpty() || kiln.getFuelItem().is(Items.CHARCOAL)),
					"a village Furnace should be a cold Furnace with nothing but charcoal in it, at " + pos);
			}
			RuinTests.clear(h, box.inflatedBy(2), box.minY());
		}
		McRemix.LOGGER.info("[gametest] {} Furnaces left in the three houses", furnaces);
		h.succeed();
	}

	/** A village's lanterns are unlit or gone, never lit, as a lamp post shows. */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 100)
	public static void villageLanternsAreUnlit(GameTestHelper h) {
		int unlit = 0;
		for (int i = 0; i < 100; i++) {
			BlockState out = process(h, h.absolutePos(p(i % 10, 2, i / 10)),
				(i % 2 == 0 ? Blocks.LANTERN : Blocks.SOUL_LANTERN).defaultBlockState().setValue(LanternBlock.HANGING, true)).state();
			h.assertFalse(out.is(Blocks.LANTERN) || out.is(Blocks.SOUL_LANTERN), "a village lantern should never be lit: " + out);
			if (!out.isAir()) {
				unlit++;
				h.assertTrue(out.is(i % 2 == 0 ? ModBlocks.UNLIT_LANTERN.get() : ModBlocks.UNLIT_SOUL_LANTERN.get())
					&& out.getValue(LanternBlock.HANGING), "a lantern left should be the same lantern unlit, hanging: " + out);
			}
		}
		h.assertTrue(unlit > 30 && unlit < 70, "about half the lanterns should be left, unlit: " + unlit);
		BoundingBox post = RuinTests.placePiece(h, LAMP_POST, h.absolutePos(p(6, 2, 6)));
		Map<String, Integer> census = RuinTests.census(h, post);
		h.assertTrue(RuinTests.count(census, "lantern") == 0, "the lamp post's lanterns shouldn't be lit: " + census);
		h.succeed();
	}

	/**
	 * A ruin keeps no bed, wool or carpet (moss carpet stays), and every door it keeps has rotted and hangs open: about
	 * half the doors are gone, the rest rotted, never sound (0.150.0, Taran 2026-12-16).
	 */
	@GameTest(template = GT.PLATFORM)
	public static void ruinsKeepNoClothAndOnlyRottedDoors(GameTestHelper h) {
		BlockState[] cloth = { Blocks.RED_BED.defaultBlockState(), Blocks.WHITE_WOOL.defaultBlockState(),
			Blocks.BLUE_CARPET.defaultBlockState() };
		int gone = 0, rotted = 0;
		for (int i = 0; i < 200; i++) {
			BlockPos at = h.absolutePos(p(i % 20, 2, i / 20));
			for (BlockState state : cloth) {
				BlockState out = ruin(h, at, state);
				h.assertTrue(out.isAir(), "a ruin's " + state + " should be gone: " + out);
			}
			h.assertTrue(ruin(h, at, Blocks.MOSS_CARPET.defaultBlockState()).is(Blocks.MOSS_CARPET),
				"moss carpet is no cloth and should stay");
			BlockState door = ruin(h, at, Blocks.SPRUCE_DOOR.defaultBlockState());
			if (door.isAir()) {
				gone++;
				continue;
			}
			h.assertTrue(door.is(BuiltInRegistries.BLOCK.get(new ResourceLocation(McRemix.ID, "rotted_spruce_door")))
				&& door.getValue(DoorBlock.OPEN), "a door a ruin keeps should be rotted and open: " + door);
			rotted++;
		}
		h.assertTrue(gone > 70 && rotted > 70, "about half the doors should be gone and the rest rotted: " + gone + " gone, "
			+ rotted + " rotted");
		h.succeed();
	}

	/** What a ruin makes of one block outside its houses (which never burns), its rolls seeded by {@code at}. */
	static BlockState ruin(GameTestHelper h, BlockPos at, BlockState state) {
		StructureBlockInfo info = new StructureBlockInfo(at, state, null);
		return RuinProcessor.OTHER.process(h.getLevel(), at, at, info, info, new StructurePlaceSettings(), null).state();
	}

	/** A village's cats are left out: its cat pieces place none. */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 100)
	public static void villagesPlaceNoCats(GameTestHelper h) {
		CompoundTag cat = new CompoundTag();
		cat.putString("id", "minecraft:cat");
		StructureEntityInfo info = new StructureEntityInfo(Vec3.ZERO, BlockPos.ZERO, cat);
		h.assertTrue(RuinProcessor.OTHER.processEntity(h.getLevel(), BlockPos.ZERO, info, info, new StructurePlaceSettings(),
			null) == null, "the ruin processor should leave a cat out");
		RuinTests.placePiece(h, "village/common/animals/cat_tabby", h.absolutePos(p(4, 2, 4)));
		RuinTests.placePiece(h, "village/common/animals/cat_black", h.absolutePos(p(10, 2, 10)));
		h.runAtTickTime(5, () -> {
			int cats = h.getLevel().getEntitiesOfClass(Cat.class,
				new AABB(h.absolutePos(p(0, 1, 0)), h.absolutePos(p(16, 10, 16)))).size();
			h.assertTrue(cats == 0, "village cat pieces should place no cats, found " + cats);
			h.succeed();
		});
	}

	/**
	 * A lantern and a soul lantern go down unlit, standing or hanging, and give no light. Flint and steel lights one
	 * (and wears), a fire charge the other (and is used up), and a shovel puts a lit one out again. Broken, an unlit
	 * lantern gives back the lantern.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 100)
	public static void lanternsGoDownUnlitAndAreLitAndPutOut(GameTestHelper h) {
		BlockPos standing = p(3, 2, 4), hanging = p(6, 3, 4);
		h.setBlock(hanging.above(), Blocks.STONE);
		TestPlayer player = GT.player(h, p(4, 2, 2));
		GT.click(h, player, standing.below(), Direction.UP, 0, new ItemStack(Items.LANTERN));
		GT.click(h, player, hanging.above(), Direction.DOWN, 0, new ItemStack(Items.SOUL_LANTERN));
		BlockState a = h.getBlockState(standing), b = h.getBlockState(hanging);
		h.assertTrue(a.is(ModBlocks.UNLIT_LANTERN.get()) && !a.getValue(LanternBlock.HANGING),
			"a lantern should go down unlit: " + a);
		h.assertTrue(b.is(ModBlocks.UNLIT_SOUL_LANTERN.get()) && b.getValue(LanternBlock.HANGING),
			"a soul lantern hung from a ceiling should go down unlit and hanging: " + b);
		h.assertTrue(a.getLightEmission() == 0 && b.getLightEmission() == 0, "an unlit lantern should give no light");

		ItemStack flint = new ItemStack(Items.FLINT_AND_STEEL);
		GT.click(h, player, standing, Direction.NORTH, .3, flint);
		h.assertTrue(h.getBlockState(standing).is(Blocks.LANTERN), "flint and steel should light it: " + h.getBlockState(standing));
		h.assertTrue(player.getMainHandItem().getDamageValue() == 1, "lighting it should wear the flint and steel");
		GT.click(h, player, hanging, Direction.NORTH, .5, new ItemStack(Items.FIRE_CHARGE, 2));
		BlockState soul = h.getBlockState(hanging);
		h.assertTrue(soul.is(Blocks.SOUL_LANTERN) && soul.getValue(LanternBlock.HANGING),
			"a fire charge should light the soul lantern, still hanging: " + soul);
		h.assertTrue(player.getMainHandItem().getCount() == 1, "lighting it should use up a fire charge");

		GT.click(h, player, standing, Direction.NORTH, .3, new ItemStack(Items.IRON_SHOVEL));
		h.assertTrue(h.getBlockState(standing).is(ModBlocks.UNLIT_LANTERN.get()),
			"a shovel should put a lit lantern out: " + h.getBlockState(standing));

		List<ItemStack> drops = GT.breakWith(h, standing, new ItemStack(Items.IRON_PICKAXE));
		h.assertTrue(drops.size() == 1 && drops.get(0).is(Items.LANTERN), "an unlit lantern should drop a lantern: " + drops);
		h.succeed();
	}

	/**
	 * A stick held to an unlit lantern rubs it alight after three seconds, using up the stick; a waterlogged one doesn't
	 * catch.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 200)
	public static void aStickRubsALanternAlight(GameTestHelper h) {
		BlockPos dry = p(3, 2, 4), wet = p(6, 2, 4);
		h.setBlock(dry, ModBlocks.UNLIT_LANTERN.getDefaultState());
		h.setBlock(wet, ModBlocks.UNLIT_LANTERN.getDefaultState().setValue(LanternBlock.WATERLOGGED, true));
		TestPlayer onDry = GT.player(h, p(3, 2, 2)), onWet = GT.player(h, p(6, 2, 2));
		onDry.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK, 3));
		onWet.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK, 3));
		int start = 5, end = start + FireByFriction.RUB_TICKS;
		FireByFrictionTests.hold(h, onDry, dry, start, end + 8);
		FireByFrictionTests.hold(h, onWet, wet, start, end + 8);
		h.runAtTickTime(end - 1, () -> h.assertTrue(h.getBlockState(dry).is(ModBlocks.UNLIT_LANTERN.get()),
			"just short of three seconds' rubbing it shouldn't have caught yet"));
		h.runAtTickTime(end + 10, () -> {
			h.assertTrue(h.getBlockState(dry).is(Blocks.LANTERN), "three seconds of rubbing should light it: "
				+ h.getBlockState(dry));
			h.assertTrue(onDry.getMainHandItem().getCount() == 2, "lighting it should use up one stick, held "
				+ onDry.getMainHandItem());
			h.assertTrue(h.getBlockState(wet).is(ModBlocks.UNLIT_LANTERN.get()), "a waterlogged lantern shouldn't catch");
			h.assertTrue(onWet.getMainHandItem().getCount() == 3, "rubbing a waterlogged lantern should use no stick");
			h.succeed();
		});
	}
}
