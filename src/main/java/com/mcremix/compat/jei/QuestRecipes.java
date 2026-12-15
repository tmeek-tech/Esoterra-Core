package com.mcremix.compat.jei;

import dev.ftb.mods.ftbquests.FTBQuests;
import dev.ftb.mods.ftbquests.integration.RecipeModHelper;
import dev.ftb.mods.ftbquests.quest.QuestObjectBase;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.recipe.IFocus;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.world.item.ItemStack;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;

/**
 * Clicking an item task in the FTB Quests book opens the item's recipes in JEI (0.149.0, Taran 2026-12-15). FTB Quests
 * only talks to JEI through a RecipeModHelper, which on its own it never has: FTB XMod Compat is what normally sets one.
 * Without it every item task opens the "Valid items" screen, whose items do nothing when clicked. So when that mod is
 * absent this sets a helper of its own: a task with one valid item jumps straight to its recipes, and a task taking
 * several (a tag) still opens the picker, where each item now opens its recipes. An item nothing makes shows its uses.
 * Loaded only when FTB Quests is, from RemixJeiPlugin.onRuntimeAvailable.
 */
final class QuestRecipes implements RecipeModHelper {
	private static final Logger LOG = LoggerFactory.getLogger("esoterra_core");
	private static IJeiRuntime runtime;

	static void install(IJeiRuntime jei) {
		runtime = jei;
		if (FTBQuests.getRecipeModHelper().isRecipeModAvailable())
			return; // set already (FTB XMod Compat, or this, on a resource reload)
		try {
			FTBQuests.setRecipeModHelper(new QuestRecipes());
		} catch (IllegalStateException e) {
			LOG.info("FTB Quests already has a recipe helper; quest clicks are left to it");
		}
	}

	@Override
	public void showRecipes(ItemStack stack) {
		if (runtime == null || stack.isEmpty())
			return;
		var focuses = runtime.getJeiHelpers().getFocusFactory();
		IFocus<ItemStack> made = focuses.createFocus(RecipeIngredientRole.OUTPUT, VanillaTypes.ITEM_STACK, stack);
		boolean hasRecipes = runtime.getRecipeManager().createRecipeCategoryLookup()
			.limitFocus(List.of(made)).get().findAny().isPresent();
		runtime.getRecipesGui().show(hasRecipes ? made
			: focuses.createFocus(RecipeIngredientRole.INPUT, VanillaTypes.ITEM_STACK, stack));
	}

	@Override
	public boolean isRecipeModAvailable() {
		return runtime != null;
	}

	@Override
	public void refreshAll(Components components) {
	}

	@Override
	public void refreshRecipes(QuestObjectBase object) {
	}

	@Override
	public String getHelperName() {
		return "Esoterra: Core (JEI)";
	}
}
