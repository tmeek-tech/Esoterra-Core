package com.mcremix.gametest;

import static com.mcremix.gametest.GT.p;

import java.util.ArrayList;
import java.util.List;

import com.mcremix.McRemix;
import com.mcremix.assembly.Blueprint;
import com.mcremix.crucible.CrucibleBlockEntity;
import com.mcremix.fluids.Chemical;
import com.mcremix.fluids.MoltenMetal;
import com.mcremix.heat.HeatLevel;
import com.mcremix.kiln.FireByFriction;
import com.mcremix.kiln.KilnBlockEntity;
import com.mcremix.kiln.KilnProcessing;
import com.mcremix.oven.BeehiveOven;
import com.mcremix.oven.BeehiveOvenBlock;
import com.mcremix.oven.BeehiveOvenBlockEntity;
import com.mcremix.oven.BeehiveOvenBlockEntity.SlotState;
import com.mcremix.registry.ModBlocks;
import com.mcremix.registry.ModItems;
import com.mcremix.registry.ModOres;
import com.mcremix.registry.ModOven;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.processing.basin.BasinBlockEntity;
import com.simibubi.create.content.processing.basin.BasinRecipe;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.items.IItemHandler;

/**
 * 0.112.0 (Taran: "Can you add a beehive oven for smelting anything above hot?", then "Can you also make it a
 * multiblock?"): thirty-two Bricks round a hollow chamber form a beehive oven, whose brickwork warms slowly from its
 * fire and holds its heat; sixteen pieces fire side by side on its floor; coal cokes in it on its own gas with the fire
 * out; its top heats a crucible, basin or boiler; and the stone Furnace's own fire goes no hotter than Hot.
 */
@GameTestHolder(McRemix.ID)
@PrefixGameTestTemplate(false)
public class BeehiveOvenTests {

	// ------------------------------------------------------------------------------------------------ helpers

	/** Sets a whole oven down formed, its lowest north-west corner at {@code origin} and its door facing {@code facing}. */
	static BeehiveOvenBlockEntity oven(GameTestHelper h, BlockPos origin, Direction facing) {
		BlockPos core = ModOven.OVEN.get().build(h.getLevel(), h.absolutePos(origin), facing);
		if (h.getLevel().getBlockEntity(core) instanceof BeehiveOvenBlockEntity oven && oven.isCore())
			return oven;
		h.fail("no oven formed", origin);
		return null;
	}

	/** Sets how hot an oven's brickwork is, as if it had been fired up for a while. */
	static void bricks(BeehiveOvenBlockEntity oven, float celsius) {
		CompoundTag tag = oven.saveWithoutMetadata();
		tag.putFloat("Bricks", celsius);
		oven.load(tag);
	}

	/** An oven burning Coal Coke, its brickwork already at {@code celsius}. */
	static BeehiveOvenBlockEntity fired(GameTestHelper h, BlockPos origin, Direction facing, float celsius) {
		BeehiveOvenBlockEntity oven = oven(h, origin, facing);
		h.assertTrue(oven.insertFuel(new ItemStack(ModItems.COAL_COKE.get(), 8)).isEmpty(), "coke should go in the firebox");
		h.assertTrue(oven.light(), "an oven with coke in its firebox should light");
		bricks(oven, celsius);
		return oven;
	}

	/** Where one of the parts of an oven at {@code origin} is. */
	static BlockPos part(BlockPos origin, int part, Direction facing) {
		return BeehiveOven.BLUEPRINT.at(origin, part, facing);
	}

	/** How many of {@code item} wait in its tray, as a funnel at its footing sees them. */
	static int trayCount(BeehiveOvenBlockEntity oven, Item item) {
		IItemHandler tray = oven.partCapability(ForgeCapabilities.ITEM_HANDLER, 0).orElseThrow(IllegalStateException::new);
		int n = 0;
		for (int i = 0; i < tray.getSlots(); i++)
			if (tray.getStackInSlot(i).is(item))
				n += tray.getStackInSlot(i).getCount();
		return n;
	}

	static String goggles(BeehiveOvenBlockEntity oven) {
		List<Component> lines = new ArrayList<>();
		oven.addToGoggleTooltip(lines, false);
		return Keys.of(lines);
	}

	/** How many of {@code item} lie loose about an oven at {@code origin}. */
	static int loose(GameTestHelper h, BlockPos origin, Item item) {
		AABB round = new AABB(h.absolutePos(origin)).expandTowards(BeehiveOven.WIDTH, BeehiveOven.HEIGHT, BeehiveOven.WIDTH)
			.inflate(2);
		int count = 0;
		for (ItemEntity entity : h.getLevel().getEntitiesOfClass(ItemEntity.class, round))
			if (entity.getItem().is(item))
				count += entity.getItem().getCount();
		return count;
	}

	// ------------------------------------------------------------------------------------------------ building

	/**
	 * Thirty-two Fire Bricks round a hollow middle (vanilla's Bricks until 0.112.0), a gap in the front of the second
	 * course for the door: the last one set down forms the oven, facing the way its door gap does whichever way its
	 * builder looks.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 20)
	public static void thirtyTwoFireBricksFormAnOvenFacingItsDoor(GameTestHelper h) {
		Blueprint blueprint = BeehiveOven.BLUEPRINT;
		int bricks = 0;
		for (int part = 0; part < blueprint.parts(); part++)
			if (!blueprint.open(part))
				bricks++;
		h.assertTrue(bricks == 32, "an oven should take 32 Fire Bricks, takes " + bricks);
		h.assertTrue(blueprint.bill().equals(java.util.Map.of(ModOven.FIRE_BRICKS.get(), 32)),
			"an oven should be built of Fire Bricks alone, takes " + blueprint.bill());
		BlockPos at = p(5, 2, 5);
		AssemblyTests.lay(h, blueprint, at, Direction.EAST, 0);
		AssemblyTests.assertNotFormed(h, blueprint, at, Direction.EAST);
		// its builder looks south, across it: it faces east all the same, where its door is
		TestPlayer player = GT.player(h, p(6, 2, 2));
		AssemblyTests.place(h, player, part(at, 0, Direction.EAST), ModOven.FIRE_BRICKS.get());
		h.runAfterDelay(1, () -> {
			AssemblyTests.assertFormed(h, blueprint, at, Direction.EAST);
			h.assertTrue(BeehiveOvenBlock.ovenAt(h.getLevel(), h.absolutePos(part(at, BeehiveOven.CROWN, Direction.EAST)))
				!= null, "the formed oven should have a heart");
			h.succeed();
		});
	}

	/** Broken anywhere, it comes back apart into its Fire Bricks, and what it held drops: its charge and its fuel. */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 20)
	public static void brokenItComesApartAndDropsWhatItHeld(GameTestHelper h) {
		BlockPos at = p(5, 2, 5);
		BeehiveOvenBlockEntity oven = oven(h, at, Direction.SOUTH);
		h.assertTrue(oven.insertIntoChamber(new ItemStack(Items.RAW_IRON, 3)).isEmpty(), "raw iron should go in");
		h.assertTrue(oven.insertFuel(new ItemStack(ModItems.COAL_COKE.get(), 2)).isEmpty(), "coke should go in");
		BlockPos broken = part(at, BeehiveOven.part(0, 3, 2), Direction.SOUTH);
		h.getLevel().destroyBlock(h.absolutePos(broken), true);
		h.runAfterDelay(1, () -> {
			AssemblyTests.assertTakenApart(h, BeehiveOven.BLUEPRINT, at, Direction.SOUTH, broken);
			int iron = loose(h, at, Items.RAW_IRON), coke = loose(h, at, ModItems.COAL_COKE.get()),
				brick = loose(h, at, ModOven.FIRE_BRICKS.get().asItem());
			h.assertTrue(iron == 3 && coke == 2 && brick == 1, "taken apart, it should drop its 3 raw iron, 2 coke and "
				+ "the brick broken out of it: " + iron + " iron, " + coke + " coke, " + brick + " Fire Bricks");
			h.succeed();
		});
	}

	/**
	 * What it is built of (0.113.0, Taran's card: "Fire bricks, a new block"): Fire Clay breaks into four balls, or
	 * whole to Silk Touch, and digs fastest with a shovel; a ball fires at Hot into a Fire Brick, so a Furnace makes
	 * them; four bricks make a block of Fire Bricks, which a pickaxe mines and which make stairs, slabs and walls as
	 * vanilla's bricks do, by hand or on a stonecutter.
	 */
	@GameTest(template = GT.PLATFORM)
	public static void fireClayFiresHotIntoFireBricks(GameTestHelper h) {
		var level = h.getLevel();
		BlockPos at = h.absolutePos(p(2, 2, 2));
		BlockState clay = ModOven.FIRE_CLAY.getDefaultState();
		List<ItemStack> balls = Block.getDrops(clay, level, at, null, null, ItemStack.EMPTY);
		h.assertTrue(balls.size() == 1 && balls.get(0).is(ModOven.FIRE_CLAY_BALL.get()) && balls.get(0).getCount() == 4,
			"fire clay should break into four balls, drops " + balls);
		ItemStack silk = new ItemStack(Items.IRON_SHOVEL);
		silk.enchant(Enchantments.SILK_TOUCH, 1);
		List<ItemStack> whole = Block.getDrops(clay, level, at, null, null, silk);
		h.assertTrue(whole.size() == 1 && whole.get(0).is(ModOven.FIRE_CLAY.get().asItem()),
			"fire clay should come up whole to Silk Touch, drops " + whole);
		h.assertTrue(clay.is(BlockTags.MINEABLE_WITH_SHOVEL), "fire clay should dig fastest with a shovel");
		Item ball = ModOven.FIRE_CLAY_BALL.get(), brick = ModOven.FIRE_BRICK.get();
		h.assertTrue(GT.craftInInventory(h, ball, ball, ball, ball).is(ModOven.FIRE_CLAY.get().asItem()),
			"four balls should pack back into fire clay");
		var fired = KilnProcessing.find(level, new ItemStack(ball));
		h.assertTrue(fired.isPresent() && fired.get().result().is(brick) && fired.get().minHeat() == HeatLevel.HOT,
			"a fire clay ball should fire at Hot into a Fire Brick, fires into "
				+ fired.map(f -> f.result() + " at " + f.minHeat()).orElse("nothing"));
		ItemStack bricks = GT.craftInInventory(h, brick, brick, brick, brick);
		h.assertTrue(bricks.is(ModOven.FIRE_BRICKS.get().asItem()) && bricks.getCount() == 1,
			"four Fire Bricks should make a block of them, make " + bricks);
		BlockState block = ModOven.FIRE_BRICKS.getDefaultState();
		h.assertTrue(block.is(BlockTags.MINEABLE_WITH_PICKAXE) && block.requiresCorrectToolForDrops(),
			"Fire Bricks should want a pickaxe, as Bricks do");
		Item b = ModOven.FIRE_BRICKS.get().asItem();
		ItemStack stairs = GT.craft(h, b, null, null, b, b, null, b, b, b),
			slab = GT.craft(h, b, b, b), wall = GT.craft(h, b, b, b, b, b, b);
		h.assertTrue(stairs.is(ModOven.FIRE_BRICK_STAIRS.get().asItem()) && stairs.getCount() == 4
			&& slab.is(ModOven.FIRE_BRICK_SLAB.get().asItem()) && slab.getCount() == 6
			&& wall.is(ModOven.FIRE_BRICK_WALL.get().asItem()) && wall.getCount() == 6,
			"Fire Bricks should make stairs, slabs and walls as Bricks do: " + stairs + ", " + slab + ", " + wall);
		h.assertTrue(ModOven.FIRE_BRICK_STAIRS.getDefaultState().is(BlockTags.STAIRS)
			&& ModOven.FIRE_BRICK_SLAB.getDefaultState().is(BlockTags.SLABS)
			&& ModOven.FIRE_BRICK_WALL.getDefaultState().is(BlockTags.WALLS), "they should be stairs, slabs and walls");
		var cut = level.getRecipeManager().getRecipesFor(RecipeType.STONECUTTING, new SimpleContainer(new ItemStack(b)),
			level);
		h.assertTrue(cut.size() == 3, "a stonecutter should cut Fire Bricks three ways, cuts " + cut.size());
		h.succeed();
	}

	// ------------------------------------------------------------------------------------------------ heat

	/**
	 * Its brickwork warms slowly from a fire, about 200 °C every half minute, so a new oven takes a while to come up to
	 * Searing; raw iron waits in it till then, and fires once it is.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 200)
	public static void itsBrickworkWarmsSlowlyFromAFire(GameTestHelper h) {
		BeehiveOvenBlockEntity oven = oven(h, p(5, 2, 5), Direction.NORTH);
		h.assertTrue(oven.insertIntoChamber(new ItemStack(Items.RAW_IRON)).isEmpty(), "raw iron should go in");
		h.assertTrue(oven.insertFuel(new ItemStack(ModItems.COAL_COKE.get(), 4)).isEmpty(), "coke should go in");
		h.assertTrue(oven.light(), "the oven should light");
		h.startSequence()
			.thenExecuteAfter(100, () -> {
				float celsius = oven.bricks();
				h.assertTrue(celsius > 45 && celsius < 65,
					"after five seconds of a coke fire its brickwork should be about 55 °C, is " + celsius);
				h.assertTrue(oven.getHeat() == HeatLevel.COLD, "a new oven should still be Cold, is " + oven.getHeat());
				h.assertTrue(oven.getSlotState(0) == SlotState.TOO_COLD, "the iron should wait, " + oven.getSlotState(0));
				String keys = goggles(oven);
				h.assertTrue(keys.contains("[esoterra_core.goggles.beehive_oven.heating]"),
					"goggles should say how soon it warms a level: " + keys);
				bricks(oven, 590);
			})
			.thenExecuteAfter(40, () -> {
				h.assertTrue(oven.getHeat() == HeatLevel.SEARING, "past 600 °C it should be Searing, is "
					+ oven.getHeat() + " at " + oven.bricks() + " °C");
				h.assertTrue(oven.getSlotState(0) == SlotState.FIRING, "the iron should fire, " + oven.getSlotState(0));
			})
			.thenSucceed();
	}

	/**
	 * Put out, its brickwork stays hot for a long while: a Searing oven is still Searing five seconds after a shovel puts
	 * its fire out, and the iron in it fires on. The shovel leaves its fuel in.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 200)
	public static void putOutItStaysHotAndFiresOn(GameTestHelper h) {
		BeehiveOvenBlockEntity oven = fired(h, p(5, 2, 5), Direction.NORTH, 1000);
		h.assertTrue(oven.insertIntoChamber(new ItemStack(Items.RAW_IRON)).isEmpty(), "raw iron should go in");
		h.startSequence()
			.thenExecuteAfter(2, () -> {
				h.assertTrue(oven.getHeat() == HeatLevel.SEARING, "a fired oven should be Searing, is " + oven.getHeat());
				h.assertTrue(oven.douse(), "a shovel should put the fire out");
				h.assertTrue(oven.getFuelItem().getCount() == 7, "putting it out should leave the coke not yet burning, "
					+ "has " + oven.getFuelItem());
			})
			.thenExecuteAfter(100, () -> {
				float celsius = oven.bricks();
				h.assertFalse(oven.isLit(), "it should stay out");
				h.assertTrue(oven.getHeat() == HeatLevel.SEARING && celsius > 900 && celsius < 990,
					"five seconds after its fire went out its brickwork should still be Searing, about 960 °C: "
						+ oven.getHeat() + " at " + celsius + " °C");
				h.assertTrue(oven.getSlotState(0) == SlotState.FIRING, "the iron should fire on, " + oven.getSlotState(0));
				String keys = goggles(oven);
				h.assertTrue(keys.contains("[esoterra_core.goggles.beehive_oven.cooling]"),
					"goggles should say how long it keeps its heat: " + keys);
			})
			.thenSucceed();
	}

	/**
	 * A blaze burner under its hearth heats its chamber as through a Furnace, superheated to Blazing, which doubles
	 * iron; its brickwork is not warmed by it, so it is not turned up, and its top gets the burner's heat as it is.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 100)
	public static void aBlazeBurnerUnderItsHearthHeatsItThrough(GameTestHelper h) {
		BlockPos at = p(5, 2, 5);
		BeehiveOvenBlockEntity oven = oven(h, at, Direction.NORTH);
		KilnTests.fedBurner(h, part(at, BeehiveOven.HEARTH, Direction.NORTH).below(),
			new ItemStack(AllItems.BLAZE_CAKE.get()));
		CrucibleBlockEntity crucible = CrucibleTests.crucible(h, part(at, BeehiveOven.part(0, 3, 0), Direction.NORTH)
			.above(), Direction.NORTH);
		h.runAtTickTime(20, () -> {
			h.assertTrue(oven.getHeat() == HeatLevel.BLAZING, "a superheated burner under it should make it Blazing, is "
				+ oven.getHeat());
			h.assertTrue(oven.bricks() < 30, "heat from below should not warm its brickwork: " + oven.bricks() + " °C");
			h.assertTrue(crucible.getHeat() == HeatLevel.BLAZING, "a crucible on its top should be Blazing too, is "
				+ crucible.getHeat());
			h.assertTrue(oven.basinHeat() == BlazeBurnerBlock.HeatLevel.SEETHING,
				"a basin on its chimney mouth would be superheated, as on the burner: " + oven.basinHeat());
			h.succeed();
		});
	}

	/**
	 * A Bellows blowing into its footing fans its fire a level hotter and warms its brickwork twice as fast; one blowing
	 * into its wall does nothing, and says where the air goes in.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 100)
	public static void aBellowsFansItThroughItsFooting(GameTestHelper h) {
		BlockPos at = p(4, 2, 5);
		BeehiveOvenBlockEntity oven = oven(h, at, Direction.NORTH);
		h.assertTrue(oven.insertFuel(new ItemStack(Items.CHARCOAL, 4)).isEmpty(), "charcoal should go in");
		h.assertTrue(oven.light(), "the oven should light");
		BlockPos footing = part(at, BeehiveOven.part(2, 0, 1), Direction.NORTH).east(),
			wall = part(at, BeehiveOven.part(2, 1, 1), Direction.NORTH).east();
		BellowsTests.bellows(h, footing, Direction.WEST, 32);
		BellowsTests.bellows(h, wall, Direction.WEST, 32);
		float[] before = new float[1];
		h.startSequence()
			.thenExecuteAfter(20, () -> before[0] = oven.bricks())
			.thenExecuteAfter(40, () -> {
				float rise = oven.bricks() - before[0];
				h.assertTrue(oven.isBoostedByBellows(), "a bellows at its footing should fan its fire");
				h.assertTrue(rise > 26 && rise < 30, "fanned, its brickwork should warm 0.7 °C a tick, 28 °C in two seconds;"
					+ " warmed " + rise);
				String keys = goggles(oven);
				h.assertTrue(keys.contains("[esoterra_core.goggles.beehive_oven.fanned_hotter]"),
					"goggles should say the fanned charcoal burns a level hotter: " + keys);
				BellowsTests.expectEffect(h, footing, "fanning");
				BellowsTests.expectEffect(h, wall, "oven_wall");
			})
			.thenSucceed();
	}

	/**
	 * Hot blast piped into its footing (0.142.0) fans its Coal Coke fire a level hotter, to Blazing, which a bellows never
	 * does: its brickwork warms twice as fast toward 1,400 °C on no more coke than it burns unfanned. It takes 16 mB a
	 * tick, no more over a second however much a pump pushes, and none while its fire is out, so a stove's pipe backs
	 * up. Once the hot blast stops it is Searing's fire again.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 200)
	public static void hotBlastInItsFootingFansItsCokeFireToBlazing(GameTestHelper h) {
		BlockPos at = p(4, 2, 5), coldAt = p(10, 2, 5);
		BeehiveOvenBlockEntity oven = fired(h, at, Direction.NORTH, 1170);
		BeehiveOvenBlockEntity cold = oven(h, coldAt, Direction.NORTH);
		h.assertTrue(cold.insertFuel(new ItemStack(ModItems.COAL_COKE.get(), 4)).isEmpty(), "coke should go in");
		BlockPos footing = part(at, BeehiveOven.part(2, 0, 1), Direction.NORTH);
		IFluidHandler tuyere = h.getBlockEntity(footing).getCapability(ForgeCapabilities.FLUID_HANDLER, Direction.EAST)
			.orElseThrow(() -> new IllegalStateException("a pipe should reach its fire at its footing"));
		IFluidHandler coldTuyere = h.getBlockEntity(part(coldAt, BeehiveOven.part(2, 0, 1), Direction.NORTH))
			.getCapability(ForgeCapabilities.FLUID_HANDLER, Direction.EAST).orElseThrow(IllegalStateException::new);
		h.assertTrue(coldTuyere.fill(Chemical.HOT_BLAST.stack(16), FluidAction.EXECUTE) == 0,
			"an oven not lit should take no hot blast");
		h.assertTrue(tuyere.fill(CoolingTests.water(100), FluidAction.EXECUTE) == 0, "nor anything but hot blast");
		h.assertTrue(h.getBlockEntity(part(at, BeehiveOven.part(2, 1, 1), Direction.NORTH))
				.getCapability(ForgeCapabilities.FLUID_HANDLER, Direction.EAST).resolve().isEmpty(),
			"a pipe should not join its wall above the footing");
		// a pump pushing 64 mB a tick, as one at 128 RPM does
		boolean[] blowing = { false };
		int[] taken = new int[1];
		h.onEachTick(() -> {
			if (!blowing[0])
				return;
			int took = tuyere.fill(Chemical.HOT_BLAST.stack(64), FluidAction.EXECUTE);
			if (h.getTick() > 25 && h.getTick() <= 65)
				taken[0] += took;
		});
		float[] before = new float[1];
		int[] burnt = new int[1];
		h.startSequence()
			// its fire takes its first coke on its first tick
			.thenExecuteAfter(1, () -> {
				h.assertTrue(tuyere.fill(Chemical.HOT_BLAST.stack(1000), FluidAction.SIMULATE) == 16 * 20,
					"offered a bucket at once, it should take a second's worth, 320 mB");
				blowing[0] = true;
			})
			.thenExecuteAfter(25, () -> {
				before[0] = oven.bricks();
				burnt[0] = oven.saveWithoutMetadata().getInt("BurnTime");
			})
			.thenExecuteAfter(20, () -> {
				h.assertTrue(oven.isHotBlasted() && !oven.isBoostedByBellows(), "hot blast should fan its fire");
				float rise = oven.bricks() - before[0];
				h.assertTrue(rise > 13 && rise < 15, "fanned, its brickwork should warm 0.7 °C a tick, 14 °C in a second;"
					+ " warmed " + rise);
				int used = burnt[0] - oven.saveWithoutMetadata().getInt("BurnTime");
				h.assertTrue(used == BeehiveOvenBlockEntity.BURN_RATE * 20, "on no more coke than unfanned: "
					+ BeehiveOvenBlockEntity.BURN_RATE * 20 + " of its burn time a second, used " + used);
				String keys = goggles(oven);
				h.assertTrue(keys.contains("[esoterra_core.goggles.beehive_oven.hot_blast][esoterra_core.heat.blazing]"),
					"goggles should say hot blast fans it to Blazing: " + keys);
			})
			.thenExecuteAfter(20, () -> h.assertTrue(Math.abs(taken[0] - 40 * 16) <= 64, "pushed 64 mB a tick, it should "
				+ "take only 16, about 640 mB in 40 ticks; took " + taken[0]))
			.thenWaitUntil(() -> h.assertTrue(oven.getHeat() == HeatLevel.BLAZING,
				"waiting for its brickwork to pass 1,200 °C: " + oven.bricks()))
			.thenExecute(() -> blowing[0] = false)
			.thenExecuteAfter(25, () -> {
				h.assertFalse(oven.isHotBlasted(), "a second after the hot blast stops it should be Searing's fire again");
				float was = oven.bricks();
				h.runAfterDelay(5, () -> h.assertTrue(oven.bricks() < was, "and its brickwork should cool: "
					+ oven.bricks() + " after " + was));
			})
			.thenExecuteAfter(6, () -> {})
			.thenSucceed();
	}

	// ------------------------------------------------------------------------------------------------ work

	/** Twenty raw iron go in spread over its floor, sixteen side by side, and the sixteen fire into blooms at once. */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 400)
	public static void sixteenPiecesFireSideBySide(GameTestHelper h) {
		BeehiveOvenBlockEntity oven = fired(h, p(5, 2, 5), Direction.WEST, 1000);
		h.assertTrue(oven.insertIntoChamber(new ItemStack(Items.RAW_IRON, 20)).isEmpty(), "twenty raw iron should go in");
		List<String> wrong = new ArrayList<>();
		for (int slot = 0; slot < BeehiveOvenBlockEntity.CHAMBER_SLOTS; slot++)
			if (oven.getChamberItem(slot).getCount() != (slot < 4 ? 2 : 1))
				wrong.add(slot + ": " + oven.getChamberItem(slot));
		h.assertTrue(wrong.isEmpty(), "the iron should spread one to a place before any doubles up: " + wrong);
		h.runAtTickTime(310, () -> {
			int blooms = trayCount(oven, ModItems.IRON_BLOOM.get());
			h.assertTrue(blooms == 16, "sixteen blooms should be done together after 15 s at Searing, " + blooms + " are");
			h.succeed();
		});
	}

	/**
	 * Automation reaches the oven at its parts: a hopper on its chimney mouth charges the chamber, one at its firebox
	 * feeds the fire without lighting it, and what is done goes down into a chest under its footing. Nothing is pulled
	 * back out of the chamber.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 500)
	public static void hoppersChargeItAndAChestUnderItTakesWhatIsDone(GameTestHelper h) {
		BlockPos at = p(5, 2, 5);
		Direction facing = Direction.NORTH;
		BeehiveOvenBlockEntity oven = oven(h, at, facing);
		// fired a while ago: Searing still, with the fire out
		bricks(oven, 1000);
		BlockPos top = part(at, BeehiveOven.CROWN, facing).above();
		h.setBlock(top, Blocks.HOPPER.defaultBlockState().setValue(HopperBlock.FACING, Direction.DOWN));
		((HopperBlockEntity) h.getBlockEntity(top)).setItem(0, new ItemStack(Items.RAW_IRON, 4));
		BlockPos front = part(at, BeehiveOven.FIREBOX, facing).relative(facing);
		h.setBlock(front, Blocks.HOPPER.defaultBlockState().setValue(HopperBlock.FACING, facing.getOpposite()));
		((HopperBlockEntity) h.getBlockEntity(front)).setItem(0, new ItemStack(Items.COAL, 4));
		BlockPos under = part(at, 0, facing).below();
		h.setBlock(under, Blocks.CHEST);
		IItemHandler chamber = oven.partCapability(ForgeCapabilities.ITEM_HANDLER, BeehiveOven.DOOR)
			.orElseThrow(IllegalStateException::new);
		h.startSequence()
			.thenWaitUntil(() -> {
				int charged = 0;
				for (int slot = 0; slot < BeehiveOvenBlockEntity.CHAMBER_SLOTS; slot++)
					charged += oven.getChamberItem(slot).is(Items.RAW_IRON) ? oven.getChamberItem(slot).getCount() : 0;
				h.assertTrue(charged + trayCount(oven, ModItems.IRON_BLOOM.get()) == 4,
					"the hopper on its chimney mouth should charge four raw iron, " + charged + " are in");
				h.assertTrue(oven.getFuelItem().is(Items.COAL) && oven.getFuelItem().getCount() == 4,
					"the hopper at its firebox should feed it four coal: " + oven.getFuelItem());
			})
			.thenExecute(() -> {
				h.assertFalse(oven.isLit(), "a hopper feeding it fuel should not light it");
				h.assertTrue(chamber.extractItem(0, 4, false).isEmpty(), "nothing should be pulled out of its chamber");
			})
			.thenWaitUntil(() -> {
				ChestBlockEntity chest = (ChestBlockEntity) h.getBlockEntity(under);
				int blooms = 0;
				for (int i = 0; i < chest.getContainerSize(); i++)
					blooms += chest.getItem(i).is(ModItems.IRON_BLOOM.get()) ? chest.getItem(i).getCount() : 0;
				h.assertTrue(blooms == 4, "the chest under its footing should get four blooms, has " + blooms);
			})
			.thenExecute(() -> h.assertFalse(oven.hasOutput(), "nothing done should be left in it"))
			.thenSucceed();
	}

	/**
	 * Coal charged into a Hot oven with its fire out cokes on its own gas, which burns inside and keeps the brickwork
	 * Hot; the tar burns away, nothing is kept. With the coal all coked, the gas is gone.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 600)
	public static void coalCokesOnItsOwnGasWithTheFireOut(GameTestHelper h) {
		BlockPos at = p(5, 2, 5);
		BeehiveOvenBlockEntity oven = oven(h, at, Direction.NORTH);
		bricks(oven, 560);
		h.assertTrue(oven.insertIntoChamber(new ItemStack(Items.COAL, 16)).isEmpty(), "sixteen coal should go in");
		float[] coolest = { Float.MAX_VALUE };
		h.onEachTick(() -> {
			if (oven.gas() != HeatLevel.COLD)
				coolest[0] = Math.min(coolest[0], oven.bricks());
		});
		h.startSequence()
			.thenExecuteAfter(20, () -> {
				h.assertFalse(oven.isLit(), "it has no fire");
				h.assertTrue(oven.gas() == HeatLevel.HOT, "coking coal should give off a gas that keeps it Hot, "
					+ oven.gas());
				h.assertTrue(goggles(oven).contains("[esoterra_core.goggles.beehive_oven.gas]"),
					"goggles should say its charge's gas keeps it hot: " + goggles(oven));
			})
			.thenWaitUntil(() -> h.assertTrue(trayCount(oven, ModItems.COAL_COKE.get()) == 16, "waiting for 16 coke"))
			.thenExecute(() -> {
				h.assertTrue(coolest[0] > 555, "its gas should keep the brickwork Hot, at 560 °C: it fell to "
					+ coolest[0] + " °C");
				// its footing takes hot blast (0.142.0), but holds none of it, and no part holds anything else
				for (int part = 0; part < BeehiveOven.PARTS; part++) {
					BlockEntity be = h.getLevel().getBlockEntity(h.absolutePos(part(at, part, Direction.NORTH)));
					IFluidHandler fluids = be == null ? null
						: be.getCapability(ForgeCapabilities.FLUID_HANDLER).resolve().orElse(null);
					if (fluids == null)
						continue;
					for (int tank = 0; tank < fluids.getTanks(); tank++)
						h.assertTrue(fluids.getFluidInTank(tank).isEmpty(),
							"an oven keeps none of the tar: part " + part + " holds " + fluids.getFluidInTank(tank));
					h.assertTrue(fluids.drain(1000, FluidAction.SIMULATE).isEmpty(),
						"an oven keeps none of the tar: part " + part + " gives up fluid");
				}
			})
			.thenExecuteAfter(2, () -> h.assertTrue(oven.gas() == HeatLevel.COLD,
				"with the coal coked there should be no gas, " + oven.gas()))
			.thenSucceed();
	}

	/**
	 * Its top heats what stands on it as hot as its chamber: a crucible anywhere on it, and on its chimney mouth a basin
	 * or a boiler, as a fed Blaze Burner would at Searing; at Hot it only warms them.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 320)
	public static void itsTopHeatsACrucibleABasinAndABoiler(GameTestHelper h) {
		BlockPos searingAt = p(0, 2, 0), hotAt = p(5, 2, 0), boilerAt = p(10, 2, 0), hotBoilerAt = p(5, 2, 6);
		BeehiveOvenBlockEntity searing = fired(h, searingAt, Direction.NORTH, 1000);
		// out, and cooling from Searing through Hot
		BeehiveOvenBlockEntity hot = oven(h, hotAt, Direction.NORTH);
		bricks(hot, 500);
		BeehiveOvenBlockEntity boiling = fired(h, boilerAt, Direction.NORTH, 1000);
		BeehiveOvenBlockEntity simmering = oven(h, hotBoilerAt, Direction.NORTH);
		bricks(simmering, 500);

		// a crucible on a corner of each of the first two, with a malachite (copper, Searing) and a cassiterite (tin)
		CrucibleBlockEntity onSearing = CrucibleTests.crucible(h,
			part(searingAt, BeehiveOven.part(0, 3, 0), Direction.NORTH).above(), Direction.WEST);
		CrucibleBlockEntity onHot = CrucibleTests.crucible(h,
			part(hotAt, BeehiveOven.part(0, 3, 0), Direction.NORTH).above(), Direction.WEST);
		for (CrucibleBlockEntity crucible : List.of(onSearing, onHot)) {
			h.assertTrue(crucible.insert(ModOres.MALACHITE.asStack(), false).isEmpty(), "malachite should go in");
			h.assertTrue(crucible.insert(ModOres.CASSITERITE.asStack(), false).isEmpty(), "cassiterite should go in");
		}
		// a basin with a honey block on the chimney mouth of each, and a boiler on the other two
		BasinBlockEntity basinSearing = KilnBasinTests.basinOn(h, part(searingAt, BeehiveOven.CROWN, Direction.NORTH),
			true);
		BasinBlockEntity basinHot = KilnBasinTests.basinOn(h, part(hotAt, BeehiveOven.CROWN, Direction.NORTH), true);
		BoilerTests.boilerOn(h, part(boilerAt, BeehiveOven.CROWN, Direction.NORTH), true);
		BoilerTests.boilerOn(h, part(hotBoilerAt, BeehiveOven.CROWN, Direction.NORTH), true);

		h.startSequence()
			.thenExecuteAfter(40, () -> {
				Recipe<?> honey = KilnBasinTests.honey(h);
				List<String> wrong = new ArrayList<>();
				if (onSearing.getHeat() != HeatLevel.SEARING || onHot.getHeat() != HeatLevel.HOT)
					wrong.add("crucibles should be as hot as the ovens under them: " + onSearing.getHeat() + " and "
						+ onHot.getHeat());
				if (searing.basinHeat() != BlazeBurnerBlock.HeatLevel.KINDLED || !BasinRecipe.match(basinSearing, honey))
					wrong.add("a Searing oven should heat its basin, gives " + searing.basinHeat());
				if (hot.basinHeat() != BlazeBurnerBlock.HeatLevel.SMOULDERING || BasinRecipe.match(basinHot, honey))
					wrong.add("a Hot oven should only warm its basin, gives " + hot.basinHeat());
				String boiled = BoilerTests.boilerHeat(BoilerTests.tank(h, part(boilerAt, BeehiveOven.CROWN,
					Direction.NORTH).above()));
				String simmered = BoilerTests.boilerHeat(BoilerTests.tank(h, part(hotBoilerAt, BeehiveOven.CROWN,
					Direction.NORTH).above()));
				if (!boiled.equals("1") || !simmered.equals("passive"))
					wrong.add("a Searing oven should boil its boiler at 1 and a Hot one keep it simmering: " + boiled
						+ " and " + simmered);
				String keys = goggles(simmering);
				if (!keys.contains("[esoterra_core.goggles.boiler.hint_oven]"))
					wrong.add("a Hot oven's goggles should say what would boil its boiler: " + keys);
				h.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
			})
			.thenExecuteAfter(240, () -> {
				h.assertTrue(CrucibleTests.metal(onSearing, MoltenMetal.COPPER) == MoltenMetal.INGOT
					&& CrucibleTests.metal(onSearing, MoltenMetal.TIN) == MoltenMetal.INGOT,
					"on a Searing oven, the malachite and cassiterite should melt into an ingot each of copper and tin,"
						+ " not " + CrucibleTests.metal(onSearing, MoltenMetal.COPPER) + " and "
						+ CrucibleTests.metal(onSearing, MoltenMetal.TIN));
				h.assertTrue(CrucibleTests.metal(onHot, MoltenMetal.COPPER) == 0,
					"on a Hot oven the copper should wait for Searing");
			})
			.thenSucceed();
	}

	/**
	 * Clicked, it takes things where they go: fuel at its firebox; at its walls what it can fire into its chamber, and
	 * fuel it cannot fire into its firebox; sneaking takes them back, the charge first, the fuel last.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 20)
	public static void clicksLoadItsChamberAndFirebox(GameTestHelper h) {
		BlockPos at = p(5, 2, 5);
		BeehiveOvenBlockEntity oven = oven(h, at, Direction.NORTH);
		TestPlayer player = GT.player(h, p(6, 2, 2));
		BlockPos firebox = part(at, BeehiveOven.FIREBOX, Direction.NORTH), wall = part(at, BeehiveOven.part(0, 1, 0),
			Direction.NORTH);
		GT.click(h, player, firebox, Direction.NORTH, 0.5, new ItemStack(Items.COAL, 5));
		GT.click(h, player, wall, Direction.NORTH, 0.5, new ItemStack(Items.COAL, 3));
		GT.click(h, player, wall, Direction.NORTH, 0.5, new ItemStack(Items.CHARCOAL, 2));
		h.assertTrue(oven.getFuelItem().is(Items.COAL) && oven.getFuelItem().getCount() == 5,
			"coal clicked on the firebox should go in it as fuel: " + oven.getFuelItem());
		int coal = 0;
		for (int slot = 0; slot < BeehiveOvenBlockEntity.CHAMBER_SLOTS; slot++)
			if (oven.getChamberItem(slot).is(Items.COAL))
				coal += oven.getChamberItem(slot).getCount();
		h.assertTrue(coal == 3, "coal clicked on a wall should go in the chamber to coke, " + coal + " did");
		h.assertTrue(player.getMainHandItem().is(Items.CHARCOAL) && player.getMainHandItem().getCount() == 2,
			"charcoal, which it can't fire, can't go in a firebox already holding coal: " + player.getMainHandItem());

		// an empty hand on the last hotbar slot, so what is taken back goes to the first and stays
		player.getInventory().selected = 8;
		player.setShiftKeyDown(true);
		for (int i = 0; i < 4; i++)
			GT.click(h, player, wall, Direction.NORTH, 0.5, ItemStack.EMPTY);
		player.setShiftKeyDown(false);
		h.assertTrue(GT.count(player, Items.COAL) == 8, "sneaking should take back the three coal in the chamber and "
			+ "then the five in the firebox: " + GT.count(player, Items.COAL));
		h.succeed();
	}

	// ------------------------------------------------------------------------------------------------ the Furnace

	/**
	 * The stone Furnace's own fire goes no hotter than Hot, Coal Coke's or charcoal's fanned by a Bellows: Searing work
	 * waits in it. Heat from under it still passes up as hot as it is.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 60)
	public static void aFurnacesOwnFireGoesNoHotterThanHot(GameTestHelper h) {
		BlockPos coke = p(2, 2, 2), fanned = p(6, 2, 2), overBurner = p(10, 3, 2);
		for (BlockPos k : new BlockPos[] { coke, fanned, overBurner })
			h.setBlock(k, ModBlocks.KILN.getDefaultState());
		KilnTests.fedBurner(h, overBurner.below(), new ItemStack(Items.COAL));
		BellowsTests.bellows(h, fanned.east(), Direction.WEST, 32);
		for (BlockPos k : new BlockPos[] { coke, fanned, overBurner })
			KilnTests.kiln(h, k).insertIntoChamber(new ItemStack(Items.RAW_IRON));
		KilnTests.lit(h, coke, new ItemStack(ModItems.COAL_COKE.get(), 2));
		KilnTests.lit(h, fanned, new ItemStack(Items.CHARCOAL, 2));
		h.runAtTickTime(20, () -> {
			List<String> wrong = new ArrayList<>();
			if (KilnTests.kiln(h, coke).getHeat() != HeatLevel.HOT)
				wrong.add("coke should burn a Furnace Hot, " + KilnTests.kiln(h, coke).getHeat());
			if (KilnTests.kiln(h, fanned).getHeat() != HeatLevel.HOT || KilnTests.kiln(h, fanned).isBoostedByBellows())
				wrong.add("a Bellows should not fan charcoal past Hot, " + KilnTests.kiln(h, fanned).getHeat());
			if (KilnTests.kiln(h, coke).getSlotState(0) != KilnBlockEntity.SlotState.TOO_COLD)
				wrong.add("raw iron should wait in the coke Furnace, " + KilnTests.kiln(h, coke).getSlotState(0));
			if (KilnTests.kiln(h, overBurner).getHeat() != HeatLevel.SEARING)
				wrong.add("a fed blaze burner under a Furnace should make it Searing, "
					+ KilnTests.kiln(h, overBurner).getHeat());
			if (KilnTests.kiln(h, overBurner).getSlotState(0) != KilnBlockEntity.SlotState.FIRING)
				wrong.add("raw iron over the burner should fire, " + KilnTests.kiln(h, overBurner).getSlotState(0));
			BellowsTests.expectEffect(h, fanned.east(), "max_heat");
			h.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
			h.succeed();
		});
	}

	// ------------------------------------------------------------------------------------------------ lit by a stick

	/**
	 * 0.148.0 (Taran: "Can you make it so that you can light a beehive oven with a stick?"): a stick held to any part of
	 * an unlit oven with fuel in it, not only its firebox, rubs it alight after three seconds and is used up; the rest of
	 * the hold puts no sticks in after it.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 200)
	public static void aStickRubbedAnywhereOnAnOvenLightsIt(GameTestHelper h) {
		BlockPos at = p(3, 2, 4);
		BeehiveOvenBlockEntity oven = oven(h, at, Direction.NORTH);
		h.assertTrue(oven.insertFuel(new ItemStack(ModItems.COAL_COKE.get(), 8)).isEmpty(), "coke should go in the firebox");
		BlockPos wall = part(at, 0, Direction.NORTH), door = part(at, BeehiveOven.DOOR, Direction.NORTH);
		TestPlayer player = GT.player(h, p(4, 2, 1));
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK, 16));
		int start = 5, end = start + FireByFriction.RUB_TICKS;
		// a second on the door, then on round to the wall beside it: still one oven, so the rubbing goes on
		FireByFrictionTests.hold(h, player, door, start, start + 20);
		FireByFrictionTests.hold(h, player, wall, start + 24, end + 12);
		h.runAtTickTime(end - 1, () -> {
			h.assertFalse(oven.isLit(), "rubbed for just short of three seconds, it shouldn't have caught yet");
			h.assertTrue(player.getMainHandItem().getCount() == 16, "no stick should go in or be used up while rubbing, held "
				+ player.getMainHandItem());
		});
		h.runAtTickTime(end + 14, () -> {
			h.assertTrue(oven.isLit(), "three seconds of rubbing anywhere on it should light it");
			h.assertTrue(player.getMainHandItem().getCount() == 15, "lighting it should use up one stick and the rest of the "
				+ "hold none, held " + player.getMainHandItem());
			h.assertTrue(oven.getFuelItem().is(ModItems.COAL_COKE.get()), "no stick should have followed in as fuel, firebox "
				+ oven.getFuelItem());
			h.succeed();
		});
	}

	/**
	 * A stick held to an oven with nothing in its firebox only smokes: it never catches, and the sticks in hand stay
	 * there rather than going in as fuel, as a handful once did.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 200)
	public static void aStickOnAnEmptyOvenOnlySmokes(GameTestHelper h) {
		BlockPos at = p(3, 2, 4);
		BeehiveOvenBlockEntity oven = oven(h, at, Direction.NORTH);
		TestPlayer player = GT.player(h, p(4, 2, 1));
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK, 16));
		FireByFrictionTests.hold(h, player, part(at, BeehiveOven.FIREBOX, Direction.NORTH), 5, 5 + FireByFriction.RUB_TICKS + 30);
		h.runAtTickTime(5 + FireByFriction.RUB_TICKS + 34, () -> {
			h.assertFalse(oven.isLit(), "with no fuel it shouldn't light");
			h.assertTrue(player.getMainHandItem().getCount() == 16 && oven.getFuelItem().isEmpty(),
				"the sticks should stay in hand, held " + player.getMainHandItem() + ", firebox " + oven.getFuelItem());
			h.succeed();
		});
	}
}
