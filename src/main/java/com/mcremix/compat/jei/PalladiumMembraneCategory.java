package com.mcremix.compat.jei;

import com.mcremix.McRemix;
import com.mcremix.heat.HeatLevel;
import com.mcremix.platinum.PalladiumMembrane;
import com.mcremix.platinum.PalladiumMembraneBlock;
import com.mcremix.registry.ModPlatinum;

import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.AbstractRecipeCategory;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/**
 * The palladium membrane (0.126.0, card 49): what it parts, over heat. One page, as a heated basin's: the fuel gas in,
 * the membrane drawn over its fire in the middle, the hydrogen that comes through its foil and the methane left behind
 * out; along the bar, how hot and how fast, the faster rates and its ports and its one danger over it.
 */
public class PalladiumMembraneCategory extends AbstractRecipeCategory<PalladiumMembrane.Split> {
	public static final RecipeType<PalladiumMembrane.Split> TYPE =
		RecipeType.create(McRemix.ID, "palladium_membrane", PalladiumMembrane.Split.class);

	public PalladiumMembraneCategory(IGuiHelper gui) {
		super(TYPE, Component.translatable("esoterra_core.jei.palladium_membrane"),
			gui.createDrawableItemStack(new ItemStack(ModPlatinum.PALLADIUM_MEMBRANE.get())), Page.WIDTH, Page.HEIGHT);
	}

	@Override
	public void setRecipe(IRecipeLayoutBuilder builder, PalladiumMembrane.Split split, IFocusGroup focuses) {
		Component in = Component.translatable("esoterra_core.jei.palladium_membrane.in").withStyle(ChatFormatting.GOLD);
		Component top = Component.translatable("esoterra_core.jei.palladium_membrane.top")
			.withStyle(ChatFormatting.GOLD);
		Component ends = Component.translatable("esoterra_core.jei.palladium_membrane.ends")
			.withStyle(ChatFormatting.GOLD);
		Page.fluid(Page.input(builder, 0, 1), split.feed()).addRichTooltipCallback((view, tooltip) -> tooltip.add(in));
		Page.fluid(Page.output(builder, 0, 2, 1), split.through())
			.addRichTooltipCallback((view, tooltip) -> tooltip.add(top));
		Page.fluid(Page.output(builder, 1, 2, 1), split.left())
			.addRichTooltipCallback((view, tooltip) -> tooltip.add(ends));
		Page.heatSources(builder, split.heat());
	}

	@Override
	public void draw(PalladiumMembrane.Split split, IRecipeSlotsView slots, GuiGraphics graphics, double mouseX,
		double mouseY) {
		Page.arrow(graphics, 2);
		Page.ground(graphics, true);
		Scene scene = Scene.open(graphics);
		scene.block(ModPlatinum.PALLADIUM_MEMBRANE.getDefaultState()
			.setValue(PalladiumMembraneBlock.AXIS, Direction.Axis.X), Scene.MACHINE);
		scene.close();
		Scene.heat(graphics, split.heat());
		Page.bar(graphics, true, Component.translatable("esoterra_core.jei.palladium_membrane.rate",
			JeiText.heat(split.heat()), PalladiumMembrane.rate(split.heat())), null, true);
	}

	@Override
	public void getTooltip(ITooltipBuilder tooltip, PalladiumMembrane.Split split, IRecipeSlotsView slots,
		double mouseX, double mouseY) {
		if (!Page.overBar(mouseX, mouseY) || mouseX >= Page.BAR_SLOT_X)
			return;
		for (HeatLevel heat : HeatLevel.values())
			if (heat.isAtLeast(split.heat()))
				tooltip.add(Component.translatable("esoterra_core.jei.palladium_membrane.rates", JeiText.heat(heat),
					PalladiumMembrane.rate(heat)));
		tooltip.add(Component.translatable("esoterra_core.jei.palladium_membrane.ports"));
		tooltip.add(Component.translatable("esoterra_core.jei.palladium_membrane.cracks")
			.withStyle(ChatFormatting.RED));
	}
}
