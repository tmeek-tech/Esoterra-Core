package com.mcremix.wood;

import java.util.ArrayList;
import java.util.List;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonSyntaxException;
import com.mcremix.kinetics.WoodSpecies;
import com.mcremix.registry.ModRecipes;
import com.mcremix.registry.ModTags;

import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.level.Level;

/**
 * Vanilla's chest, crafting table and barrel, which are oak's and spruce's, made from planks (and a barrel's slabs) of
 * any wood but those with one of their own: vanilla's wood's, another mod's, or more than one wood together. A wood
 * with its own makes its own instead, by its own recipe, from its planks (and slabs) all alike, so the two never both
 * fit a grid. Written as {@code esoterra_core:crafting_shaped_mixed_planks}, otherwise as vanilla's shaped recipes: the key is
 * what JEI and the recipe book show and place (the planks without one of their own), {@code takes} gives the tag each of
 * the key's letters takes when the grid is matched ({@code minecraft:planks} unless it says otherwise; a barrel's slabs
 * {@code minecraft:wooden_slabs}), and {@code own} the planks of the woods with their own ({@code
 * esoterra_core:planks_with_own_chests} unless it says otherwise).
 */
public class MixedPlanksRecipe extends ShapedRecipe {
	/** The same shape with what each place takes when the grid is matched, which the grid is matched against. */
	private final ShapedRecipe anyWood;
	private final List<TagKey<Item>> takes;
	private final TagKey<Item> own;

	public MixedPlanksRecipe(ShapedRecipe shown, List<TagKey<Item>> takes, TagKey<Item> own) {
		super(shown.getId(), shown.getGroup(), shown.category(), shown.getWidth(), shown.getHeight(),
			shown.getIngredients(), shown.getResultItem(RegistryAccess.EMPTY), shown.showNotification());
		this.takes = takes;
		this.own = own;
		NonNullList<Ingredient> any = NonNullList.withSize(takes.size(), Ingredient.EMPTY);
		for (int i = 0; i < any.size(); i++)
			if (takes.get(i) != null)
				any.set(i, Ingredient.of(takes.get(i)));
		anyWood = new ShapedRecipe(shown.getId(), shown.getGroup(), shown.category(), shown.getWidth(),
			shown.getHeight(), any, shown.getResultItem(RegistryAccess.EMPTY), shown.showNotification());
	}

	@Override
	public boolean matches(CraftingContainer grid, Level level) {
		return anyWood.matches(grid, level) && !allOneWoodWithItsOwn(grid, own);
	}

	/**
	 * Whether every item in the grid is the planks or slab of one wood, and that wood's planks are in {@code own}: it has
	 * one of its own.
	 */
	public static boolean allOneWoodWithItsOwn(CraftingContainer grid, TagKey<Item> own) {
		WoodSpecies only = null;
		for (int i = 0; i < grid.getContainerSize(); i++) {
			ItemStack stack = grid.getItem(i);
			if (stack.isEmpty())
				continue;
			WoodSpecies wood = woodOf(stack.getItem());
			if (wood == null || only != null && wood != only)
				return false;
			only = wood;
		}
		return only != null && new ItemStack(only.planks.get()).is(own);
	}

	/** The wood an item is the planks or slab of, or null. */
	static WoodSpecies woodOf(Item item) {
		for (WoodSpecies wood : WoodSpecies.values())
			if (item == wood.planks.get().asItem() || item == wood.slab.get().asItem())
				return wood;
		return null;
	}

	@Override
	public RecipeSerializer<?> getSerializer() {
		return ModRecipes.MIXED_PLANKS_SERIALIZER.get();
	}

	public static class Serializer implements RecipeSerializer<MixedPlanksRecipe> {
		@Override
		public MixedPlanksRecipe fromJson(ResourceLocation id, JsonObject json) {
			ShapedRecipe shown = RecipeSerializer.SHAPED_RECIPE.fromJson(id, json);
			JsonObject byKey = GsonHelper.getAsJsonObject(json, "takes", new JsonObject());
			JsonArray pattern = GsonHelper.getAsJsonArray(json, "pattern");
			if (pattern.size() != shown.getHeight())
				throw new JsonSyntaxException("A mixed planks recipe's pattern has no empty rows or columns");
			List<TagKey<Item>> takes = new ArrayList<>();
			for (int y = 0; y < pattern.size(); y++) {
				String row = GsonHelper.convertToString(pattern.get(y), "pattern[" + y + "]");
				if (row.length() != shown.getWidth())
					throw new JsonSyntaxException("A mixed planks recipe's pattern has no empty rows or columns");
				for (char key : row.toCharArray())
					takes.add(key == ' ' ? null : ItemTags.create(new ResourceLocation(
						GsonHelper.getAsString(byKey, String.valueOf(key), "minecraft:planks"))));
			}
			TagKey<Item> own = json.has("own")
				? ItemTags.create(new ResourceLocation(GsonHelper.getAsString(json, "own")))
				: ModTags.Items.PLANKS_WITH_OWN_CHESTS;
			return new MixedPlanksRecipe(shown, takes, own);
		}

		@Override
		public MixedPlanksRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buffer) {
			ShapedRecipe shown = RecipeSerializer.SHAPED_RECIPE.fromNetwork(id, buffer);
			List<TagKey<Item>> takes = buffer.readList(b -> b.readBoolean() ? ItemTags.create(b.readResourceLocation())
				: null);
			return new MixedPlanksRecipe(shown, takes, ItemTags.create(buffer.readResourceLocation()));
		}

		@Override
		public void toNetwork(FriendlyByteBuf buffer, MixedPlanksRecipe recipe) {
			RecipeSerializer.SHAPED_RECIPE.toNetwork(buffer, recipe);
			buffer.writeCollection(recipe.takes, (b, tag) -> {
				b.writeBoolean(tag != null);
				if (tag != null)
					b.writeResourceLocation(tag.location());
			});
			buffer.writeResourceLocation(recipe.own.location());
		}
	}
}
