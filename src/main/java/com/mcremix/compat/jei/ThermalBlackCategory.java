package com.mcremix.compat.jei;

import java.util.Arrays;
import java.util.List;

import com.mcremix.McRemix;
import com.mcremix.blastfurnace.HotBlastStoveBlockEntity;
import com.mcremix.blastfurnace.HotBlastStoveBlockEntity.Gas;
import com.mcremix.fluids.Chemical;
import com.mcremix.registry.ModItems;

import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.AbstractRecipeCategory;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * One page per gas a shut hot blast stove cracks (0.142.0, the thermal black process): a bucket of it into hydrogen and
 * carbon black, with the stove drawn whole and unlit, its burner and air shut by the redstone signal into its plinth.
 */
public class ThermalBlackCategory extends AbstractRecipeCategory<Gas> {
	public static final RecipeType<Gas> TYPE = RecipeType.create(McRemix.ID, "thermal_black", Gas.class);
	/** mB of gas each page shows cracking. */
	private static final int CRACKED = 1000;

	public ThermalBlackCategory(IGuiHelper gui) {
		super(TYPE, Component.translatable("esoterra_core.jei.thermal_black"),
			gui.createDrawableItemStack(ModItems.CARBON_BLACK.asStack()), Page.WIDTH, Page.HEIGHT);
	}

	static List<Gas> all() {
		return Arrays.stream(Gas.values()).filter(gas -> gas.cracks).toList();
	}

	@Override
	public void setRecipe(IRecipeLayoutBuilder builder, Gas gas, IFocusGroup focuses) {
		Page.fluid(Page.input(builder, 0, 2), gas.chemical.stack(CRACKED));
		Component shut = Component.translatable("esoterra_core.jei.thermal_black.shut");
		Page.input(builder, 1, 2).addItemStack(new ItemStack(Items.REDSTONE_TORCH))
			.addRichTooltipCallback((view, tooltip) -> tooltip.add(shut));
		Page.fluid(Page.output(builder, 0, 2, 1),
				Chemical.HYDROGEN.stack(CRACKED * HotBlastStoveBlockEntity.HYDROGEN_PER_GAS))
			.addRichTooltipCallback((view, tooltip) -> tooltip.add(
				Component.translatable("esoterra_core.jei.thermal_black.hydrogen")));
		Page.output(builder, 1, 2, 1).addItemStack(
			ModItems.CARBON_BLACK.asStack(CRACKED / HotBlastStoveBlockEntity.GAS_PER_CARBON_BLACK));
	}

	@Override
	public void draw(Gas gas, IRecipeSlotsView slots, GuiGraphics graphics, double mouseX, double mouseY) {
		Page.arrow(graphics, 2);
		HotBlastStoveCategory.drawStove(graphics, false);
		Page.bar(graphics, false, Component.translatable("esoterra_core.jei.thermal_black.bar",
			Math.round(HotBlastStoveBlockEntity.CRACKS_FROM)), null, false);
	}

	@Override
	public void getTooltip(ITooltipBuilder tooltip, Gas gas, IRecipeSlotsView slots, double mouseX, double mouseY) {
		if (!Page.overBar(mouseX, mouseY))
			return;
		tooltip.add(Component.translatable("esoterra_core.jei.thermal_black.rate", HotBlastStoveBlockEntity.CRACK_RATE,
			JeiText.decimal(HotBlastStoveBlockEntity.CRACK_COOLING)));
	}
}
