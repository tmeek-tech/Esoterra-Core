package com.mcremix.gametest;

import static com.mcremix.gametest.GT.p;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import com.mcremix.McRemix;
import com.mcremix.crucible.CrucibleBlockEntity;
import com.mcremix.fluids.MoltenMetal;
import com.mcremix.heat.HeatLevel;
import com.mcremix.registry.ModBlocks;
import com.mcremix.registry.ModItems;
import com.mcremix.registry.ModMetals;
import com.mcremix.registry.ModOres;
import com.mcremix.registry.ModRecipes;
import com.simibubi.create.AllItems;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Section 129 of BUILD_NOTES (0.92.0, Taran: "Turn all ingot smelting recipes into crucible melting and casting recipes,
 * except for blister steel and bronze"): no fire makes an ingot but the bronze mix's, a Furnace heats a crucible on it,
 * and the hand crank that tips one takes stone (Taran), so metal is poured before there is iron.
 */
@GameTestHolder(McRemix.ID)
@PrefixGameTestTemplate(false)
public class CastingTests {

	/**
	 * Every recipe a fire works (smelting, which the Furnace and Create's fans also do, blasting, smoking, a campfire's
	 * and the Furnace's own firing) gives no metal ingot but bronze, from the bronze mix; bricks still fire. Blister steel
	 * is no ingot: the press beats it into steel.
	 */
	@GameTest(template = GT.PLATFORM)
	public static void noFireMakesAnIngotButBronze(GameTestHelper h) {
		var ingots = ItemTags.create(new ResourceLocation("forge", "ingots"));
		Set<RecipeType<?>> fires = Set.of(RecipeType.SMELTING, RecipeType.BLASTING, RecipeType.SMOKING,
			RecipeType.CAMPFIRE_COOKING, ModRecipes.FIRING_TYPE.get());
		List<String> wrong = new ArrayList<>();
		int bronze = 0;
		for (Recipe<?> recipe : h.getLevel().getRecipeManager().getRecipes()) {
			if (!fires.contains(recipe.getType()))
				continue;
			ItemStack made = recipe.getResultItem(h.getLevel().registryAccess());
			if (made.is(ModMetals.BRONZE_INGOT.get()) && recipe.getIngredients().size() == 1
				&& recipe.getIngredients().get(0).test(ModMetals.BRONZE_MIX.asStack()))
				bronze++;
			// bricks are in forge:ingots too, but no metal
			else if (made.is(ingots) && !made.is(Items.BRICK) && !made.is(Items.NETHER_BRICK))
				wrong.add(recipe.getId() + " makes " + made);
		}
		h.assertTrue(wrong.isEmpty(), "every ingot but bronze should be cast, not fired: " + wrong);
		h.assertTrue(bronze == 1, "the bronze mix should still fire into bronze, " + bronze + " recipes do");
		h.succeed();
	}

	/**
	 * Three Furnaces, a crucible on each with a malachite and a cassiterite in it. A Furnace's own fire goes no hotter
	 * than Hot (0.112.0), so over Coal Coke only the cassiterite melts, into tin: copper wants Searing, a Beehive Oven's
	 * (BeehiveOvenTests) or a fed Blaze Burner's under the Furnace, which melts both; a Furnace never lit melts nothing.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 320)
	public static void aFurnaceHeatsTheCrucibleOnItAsHotAsItBurns(GameTestHelper h) {
		BlockPos coke = p(2, 2, 3), burner = p(7, 3, 3), cold = p(12, 2, 3);
		for (BlockPos kiln : new BlockPos[] { coke, burner, cold })
			h.setBlock(kiln, ModBlocks.KILN.getDefaultState());
		KilnTests.fedBurner(h, burner.below(), new ItemStack(Items.COAL));
		CrucibleBlockEntity onCoke = CrucibleTests.crucible(h, coke.above(), Direction.SOUTH);
		CrucibleBlockEntity onBurner = CrucibleTests.crucible(h, burner.above(), Direction.SOUTH);
		CrucibleBlockEntity onCold = CrucibleTests.crucible(h, cold.above(), Direction.SOUTH);
		KilnTests.lit(h, coke, new ItemStack(ModItems.COAL_COKE.get(), 4));
		KilnTests.kiln(h, cold).insertFuel(new ItemStack(ModItems.COAL_COKE.get(), 4));
		for (CrucibleBlockEntity crucible : List.of(onCoke, onBurner, onCold)) {
			h.assertTrue(crucible.insert(ModOres.MALACHITE.asStack(), false).isEmpty(), "malachite should go in");
			h.assertTrue(crucible.insert(ModOres.CASSITERITE.asStack(), false).isEmpty(), "cassiterite should go in");
		}
		h.runAtTickTime(20, () -> {
			HeatLevel hot = CrucibleBlockEntity.heatUnder(h.getLevel(), h.absolutePos(coke.above()));
			HeatLevel searing = CrucibleBlockEntity.heatUnder(h.getLevel(), h.absolutePos(burner.above()));
			h.assertTrue(hot == HeatLevel.HOT && searing == HeatLevel.SEARING,
				"a crucible should be as hot as the Furnace under it: coke " + hot + ", over a burner " + searing);
		});
		h.runAtTickTime(280, () -> {
			h.assertTrue(CrucibleTests.metal(onBurner, MoltenMetal.COPPER) == MoltenMetal.INGOT
				&& CrucibleTests.metal(onBurner, MoltenMetal.TIN) == MoltenMetal.INGOT,
				"over a burner, the malachite and cassiterite should melt into an ingot each of copper and tin, not "
					+ CrucibleTests.metal(onBurner, MoltenMetal.COPPER) + " and "
					+ CrucibleTests.metal(onBurner, MoltenMetal.TIN));
			h.assertTrue(CrucibleTests.metal(onCoke, MoltenMetal.TIN) == MoltenMetal.INGOT
				&& CrucibleTests.metal(onCoke, MoltenMetal.COPPER) == 0,
				"over coke, only the cassiterite should melt: copper wants Searing");
			h.assertTrue(onCold.stored() == 0, "an unlit Furnace should melt nothing");
			h.succeed();
		});
	}

	/** The hand crank takes stone where Create's takes andesite alloy, so it comes before iron or zinc (Taran). */
	@GameTest(template = GT.PLATFORM)
	public static void theHandCrankTakesStone(GameTestHelper h) {
		Recipe<?> crank = h.getLevel().getRecipeManager()
			.byKey(new ResourceLocation("create", "crafting/kinetics/hand_crank")).orElse(null);
		h.assertTrue(crank != null, "the hand crank should be craftable");
		h.assertTrue(PowerGridRecipeTests.takes(crank, new ItemStack(Items.STONE))
			&& PowerGridRecipeTests.takes(crank, new ItemStack(Items.ANDESITE))
			&& PowerGridRecipeTests.takes(crank, new ItemStack(Items.OAK_PLANKS)),
			"the hand crank should take planks and stone");
		h.assertFalse(PowerGridRecipeTests.takes(crank, AllItems.ANDESITE_ALLOY.asStack()),
			"the hand crank should not take andesite alloy");
		h.succeed();
	}
}
