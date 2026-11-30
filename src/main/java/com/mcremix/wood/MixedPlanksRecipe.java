package com.mcremix.wood;

import com.google.gson.JsonObject;
import com.mcremix.registry.ModRecipes;
import com.mcremix.registry.ModTags;

import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.level.Level;

/**
 * Vanilla's chest and crafting table, which are oak's, made from planks of any wood but those with a chest and table of
 * their own: oak's, another mod's, or planks of more than one wood together. Eight or four planks of one of those woods
 * make its own instead, by its own recipe, so the two never both fit a grid. Written as
 * {@code mcremix:crafting_shaped_mixed_planks}, otherwise as vanilla's shaped recipes: the key is what JEI and the recipe
 * book show and place (the planks without a chest of their own, {@code mcremix:planks_with_own_chests}), and every one
 * of its places takes any planks when the grid is matched.
 */
public class MixedPlanksRecipe extends ShapedRecipe {
	/** The same shape with any planks in each of its places, which the grid is matched against. */
	private final ShapedRecipe anyPlanks;

	public MixedPlanksRecipe(ShapedRecipe shown) {
		super(shown.getId(), shown.getGroup(), shown.category(), shown.getWidth(), shown.getHeight(),
			shown.getIngredients(), shown.getResultItem(RegistryAccess.EMPTY), shown.showNotification());
		NonNullList<Ingredient> planks = NonNullList.withSize(shown.getIngredients().size(), Ingredient.EMPTY);
		for (int i = 0; i < planks.size(); i++)
			if (!shown.getIngredients().get(i).isEmpty())
				planks.set(i, Ingredient.of(ItemTags.PLANKS));
		anyPlanks = new ShapedRecipe(shown.getId(), shown.getGroup(), shown.category(), shown.getWidth(),
			shown.getHeight(), planks, shown.getResultItem(RegistryAccess.EMPTY), shown.showNotification());
	}

	@Override
	public boolean matches(CraftingContainer grid, Level level) {
		return anyPlanks.matches(grid, level) && !allOneWoodWithItsOwn(grid);
	}

	/** Whether every plank in the grid is of one wood, and that wood has a chest and crafting table of its own. */
	public static boolean allOneWoodWithItsOwn(CraftingContainer grid) {
		Item only = null;
		for (int i = 0; i < grid.getContainerSize(); i++) {
			ItemStack stack = grid.getItem(i);
			if (stack.isEmpty())
				continue;
			if (only == null)
				only = stack.getItem();
			else if (only != stack.getItem())
				return false;
		}
		return only != null && new ItemStack(only).is(ModTags.Items.PLANKS_WITH_OWN_CHESTS);
	}

	@Override
	public RecipeSerializer<?> getSerializer() {
		return ModRecipes.MIXED_PLANKS_SERIALIZER.get();
	}

	public static class Serializer implements RecipeSerializer<MixedPlanksRecipe> {
		@Override
		public MixedPlanksRecipe fromJson(ResourceLocation id, JsonObject json) {
			return new MixedPlanksRecipe(RecipeSerializer.SHAPED_RECIPE.fromJson(id, json));
		}

		@Override
		public MixedPlanksRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buffer) {
			return new MixedPlanksRecipe(RecipeSerializer.SHAPED_RECIPE.fromNetwork(id, buffer));
		}

		@Override
		public void toNetwork(FriendlyByteBuf buffer, MixedPlanksRecipe recipe) {
			RecipeSerializer.SHAPED_RECIPE.toNetwork(buffer, recipe);
		}
	}
}
