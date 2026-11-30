package com.mcremix.gametest;

import static com.mcremix.gametest.GT.p;

import java.util.ArrayDeque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.mcremix.McRemix;
import com.mcremix.registry.ModTags;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.crafter.MechanicalCrafterBlockEntity;
import com.simibubi.create.content.kinetics.crafter.MechanicalCraftingRecipe;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.RegistryAccess;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.Container;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * The rocket's sections made big on the Mechanical Crafter (0.71.2, Taran: "Can you make bigger recipes for rocket
 * parts using the mechanical crafter?"): each recipe a side view of its section, seven crafters wide and as tall as
 * the section, and nothing else makes one. What takes liquid oxygen or hydrogen is built of nothing that cracks in the
 * cold, as the parts themselves would.
 */
@GameTestHolder(McRemix.ID)
@PrefixGameTestTemplate(false)
public class RocketRecipeTests {
	/** Each section's recipe, rows tall: three a block of the section, near enough. */
	static final Map<String, Integer> TALL = new LinkedHashMap<>();

	static {
		TALL.put("rocket_decoupler", 3);
		TALL.put("rocket_kerosene_tank", 5);
		TALL.put("rocket_oxygen_tank", 5);
		TALL.put("rocket_hydrogen_tank", 5);
		TALL.put("rocket_cargo_hold", 5);
		TALL.put("rocket_engine", 7);
		TALL.put("rocket_nose", 9);
	}

	static Item item(String id) {
		return ForgeRegistries.ITEMS.getValue(id.contains(":") ? new net.minecraft.resources.ResourceLocation(id)
			: McRemix.asResource(id));
	}

	/** Whether any of {@code recipe}'s ingredients takes {@code item}. */
	static boolean takes(Recipe<?> recipe, Item item) {
		ItemStack stack = new ItemStack(item);
		return recipe.getIngredients().stream().anyMatch(ingredient -> ingredient.test(stack));
	}

	/** Whether any of {@code recipe}'s ingredients is a pipe, pump or tank that cracks carrying something cryogenic. */
	static boolean takesWhatCracksInTheCold(Recipe<?> recipe) {
		for (Ingredient ingredient : recipe.getIngredients())
			for (ItemStack stack : ingredient.getItems())
				if (stack.getItem() instanceof BlockItem block
					&& block.getBlock().defaultBlockState().is(ModTags.Blocks.CRACKS_IN_COLD))
					return true;
		return false;
	}

	@GameTest(template = GT.PLATFORM, timeoutTicks = 20)
	public static void rocketSectionsAreDrawnBigOnTheMechanicalCrafter(GameTestHelper h) {
		RecipeManager recipes = h.getLevel().getRecipeManager();
		RegistryAccess access = h.getLevel().registryAccess();
		Map<String, Recipe<?>> made = new LinkedHashMap<>();
		TALL.forEach((name, tall) -> {
			Recipe<?> recipe = recipes.byKey(McRemix.asResource("mechanical_crafting/" + name)).orElse(null);
			h.assertTrue(recipe instanceof MechanicalCraftingRecipe, name + " has no Mechanical Crafter recipe");
			MechanicalCraftingRecipe crafted = (MechanicalCraftingRecipe) recipe;
			h.assertTrue(crafted.getWidth() == 7 && crafted.getHeight() == tall, name + "'s recipe is "
				+ crafted.getWidth() + " by " + crafted.getHeight() + ", not 7 by " + tall);
			Item section = item(name);
			h.assertTrue(crafted.getResultItem(access).is(section), name + "'s recipe makes "
				+ crafted.getResultItem(access));
			// no crafting table, nor any other recipe, makes one smaller
			for (Recipe<?> other : recipes.getRecipes()) {
				ItemStack result;
				try {
					result = other.getResultItem(access);
				} catch (RuntimeException e) {
					continue; // a special recipe with no set result
				}
				if (other != recipe && result != null && result.is(section))
					h.fail(other.getId() + " makes " + name + " too");
			}
			made.put(name, recipe);
		});
		// kerosene runs through steel; liquid oxygen and hydrogen through aluminium, which the cold doesn't crack
		h.assertTrue(takesWhatCracksInTheCold(made.get("rocket_kerosene_tank")),
			"the kerosene tank should be steel inside");
		for (String cold : new String[] { "rocket_oxygen_tank", "rocket_hydrogen_tank" })
			h.assertFalse(takesWhatCracksInTheCold(made.get(cold)), cold + " takes something the cold cracks");
		// the engine has a pump for each: steel for the kerosene, aluminium for the oxygen, and a spark plug to light it
		Recipe<?> engine = made.get("rocket_engine");
		for (String part : new String[] { "steel_mechanical_pump", "aluminium_mechanical_pump", "spark_plug" })
			h.assertTrue(takes(engine, item(part)), "the engine has no " + part);
		// the nose seats three, behind portholes, under the circuit that does the sums and the screen that counts
		Recipe<?> nose = made.get("rocket_nose");
		h.assertTrue(nose.getIngredients().stream().filter(i -> i.test(new ItemStack(item("create:white_seat"))))
			.count() == 3, "the nose should seat three");
		for (String part : new String[] { "powergrid:integrated_circuit", "powergrid:crt", "minecraft:glass_pane" })
			h.assertTrue(takes(nose, item(part)), "the nose has no " + part);
		// the decoupler parts with a bang: its bolts are gunpowder
		h.assertTrue(takes(made.get("rocket_decoupler"), item("minecraft:gunpowder")), "the decoupler has no charges");
		h.succeed();
	}

	/**
	 * Lays {@code recipe} out on Mechanical Crafters standing in a wall facing north, its bottom row's west end at
	 * {@code x0}, {@code y0} and {@code z}: a crafter wherever the pattern has an item, every one passing its item on
	 * towards the middle of the bottom, whose crafter puts the section into a chest under it. Returns the last crafter.
	 * (With nothing under it, the last crafter drops the section out of its face with a random push, which can carry it
	 * a block and a half or off the platform's edge.)
	 */
	static BlockPos layOut(GameTestHelper h, MechanicalCraftingRecipe recipe, int x0, int y0, int z) {
		int wide = recipe.getWidth(), tall = recipe.getHeight();
		List<Ingredient> ingredients = recipe.getIngredients();
		boolean[][] cell = new boolean[tall][wide];
		for (int r = 0; r < tall; r++)
			for (int c = 0; c < wide; c++)
				cell[r][c] = !ingredients.get(r * wide + c).isEmpty();
		// the last crafter: the lowest in the middle column; the rest pass along the shortest way to it
		int rootC = wide / 2, rootR = tall - 1;
		while (!cell[rootR][rootC])
			rootR--;
		BlockPos root = p(x0 + rootC, y0 + tall - 1 - rootR, z);
		h.setBlock(root.below(), Blocks.CHEST);
		Direction[][] to = new Direction[tall][wide];
		to[rootR][rootC] = Direction.DOWN;
		ArrayDeque<int[]> queue = new ArrayDeque<>();
		queue.add(new int[] { rootR, rootC });
		while (!queue.isEmpty()) {
			int[] at = queue.poll();
			for (Direction step : new Direction[] { Direction.UP, Direction.DOWN, Direction.WEST, Direction.EAST }) {
				// the neighbour that way, in the pattern: up is a row before, east a column after
				int r = at[0] - step.getStepY(), c = at[1] + step.getStepX();
				if (r < 0 || r >= tall || c < 0 || c >= wide || !cell[r][c] || to[r][c] != null)
					continue;
				to[r][c] = step.getOpposite();
				queue.add(new int[] { r, c });
			}
		}
		for (int r = 0; r < tall; r++)
			for (int c = 0; c < wide; c++) {
				if (!cell[r][c])
					continue;
				h.assertTrue(to[r][c] != null, "the crafter at row " + r + ", column " + c + " reaches no other");
				BlockPos at = p(x0 + c, y0 + tall - 1 - r, z);
				h.setBlock(at, BreadTests.crafter(to[r][c]));
			}
		// powered from the west, a cogwheel beside the lowest crafter of the first column, a motor behind it, at brass's
		// top speed: a crafter spun faster grinds and breaks within a few seconds, perhaps before the section is made
		int powerR = tall - 1;
		while (!cell[powerR][0])
			powerR--;
		BlockPos cog = p(x0 - 1, y0 + tall - 1 - powerR, z);
		h.setBlock(cog, AllBlocks.COGWHEEL.getDefaultState().setValue(BlockStateProperties.AXIS, Direction.Axis.Z));
		GT.motor(h, cog.south(), Direction.NORTH, 96);
		return root;
	}

	/** Fills every crafter {@link #layOut} laid out with the first item its slot of {@code recipe} takes. */
	static void fill(GameTestHelper h, MechanicalCraftingRecipe recipe, int x0, int y0, int z) {
		int wide = recipe.getWidth(), tall = recipe.getHeight();
		for (int r = 0; r < tall; r++)
			for (int c = 0; c < wide; c++) {
				Ingredient ingredient = recipe.getIngredients().get(r * wide + c);
				if (ingredient.isEmpty())
					continue;
				ItemStack stack = ingredient.getItems()[0].copyWithCount(1);
				BlockPos at = p(x0 + c, y0 + tall - 1 - r, z);
				ItemStack left = ((MechanicalCrafterBlockEntity) h.getBlockEntity(at)).getInventory()
					.insertItem(0, stack, false);
				h.assertTrue(left.isEmpty(), "the crafter at row " + r + ", column " + c + " should take " + stack);
			}
	}

	/**
	 * Every section comes off a wall of real Mechanical Crafters laid out as its recipe is drawn, gaps at its edges and
	 * all (the engine's bell mouth, the tanks' and nose's rounded corners): seven walls side by side, filled and
	 * turning, each putting its section into the chest under it.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 1200)
	public static void everySectionComesOffAWallOfCrafters(GameTestHelper h) {
		RecipeManager recipes = h.getLevel().getRecipeManager();
		Map<String, BlockPos> last = new LinkedHashMap<>();
		Map<String, MechanicalCraftingRecipe> crafted = new LinkedHashMap<>();
		int z = 1;
		for (String name : TALL.keySet()) {
			MechanicalCraftingRecipe recipe = (MechanicalCraftingRecipe) recipes
				.byKey(McRemix.asResource("mechanical_crafting/" + name)).orElseThrow();
			crafted.put(name, recipe);
			last.put(name, layOut(h, recipe, 4, 3, z));
			z += 2;
		}
		h.startSequence()
			.thenExecuteAfter(5, () -> {
				int at = 1;
				for (MechanicalCraftingRecipe recipe : crafted.values()) {
					fill(h, recipe, 4, 3, at);
					at += 2;
				}
			})
			.thenWaitUntil(() -> last.forEach((name, root) -> {
				Item section = item(name);
				Container chest = (Container) h.getBlockEntity(root.below());
				int made = 0;
				for (int slot = 0; slot < chest.getContainerSize(); slot++)
					if (chest.getItem(slot).is(section))
						made += chest.getItem(slot).getCount();
				h.assertTrue(made == 1, "waiting for the crafters to put out the " + name + " (" + made + " so far)");
			}))
			.thenSucceed();
	}
}
