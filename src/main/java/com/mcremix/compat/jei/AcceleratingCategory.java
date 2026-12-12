package com.mcremix.compat.jei;

import java.util.ArrayList;
import java.util.List;

import com.mcremix.McRemix;
import com.mcremix.accelerator.AcceleratingRecipe;
import com.mcremix.accelerator.CyclotronBlockEntity;
import com.mcremix.element.Element;
import com.mcremix.fluids.Chemical;
import com.mcremix.registry.ModAccelerator;
import com.mojang.blaze3d.vertex.PoseStack;

import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.AbstractRecipeCategory;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * The cyclotron (0.134.0): what a beam of one element makes of a target wheel coated with another, an atom at a time,
 * each caught in an empty Atom Trap ({@link AcceleratingRecipe}). The beam's element in, as items and as fluids; the
 * wheel and an empty trap beside it; the trapped atom out. The cyclotron is drawn as its item draws it, copper
 * or superconducting as the beam needs, and the bar gives the minutes of beam an atom takes, and the coils it needs.
 */
public class AcceleratingCategory extends AbstractRecipeCategory<AcceleratingRecipe> {
	public static final RecipeType<AcceleratingRecipe> TYPE = RecipeType.create(McRemix.ID, "accelerating",
		AcceleratingRecipe.class);
	/** Where the cyclotron is drawn, its item four times a slot's size. */
	private static final float MACHINE_X = 62, MACHINE_Y = 8, MACHINE_SCALE = 4;

	public AcceleratingCategory(IGuiHelper gui) {
		super(TYPE, Component.translatable("esoterra_core.jei.accelerating"),
			gui.createDrawableItemStack(ModAccelerator.CYCLOTRON_ITEM.asStack()), Page.WIDTH, Page.HEIGHT);
	}

	/**
	 * The beam's element as fluids, as much of each as makes a unit of beam: a millibucket of a gas, ten of a melt; but
	 * liquid helium, which the cyclotron takes to cool its coils.
	 */
	private static List<FluidStack> fluids(AcceleratingRecipe recipe) {
		List<FluidStack> fluids = new ArrayList<>();
		var tags = ForgeRegistries.FLUIDS.tags();
		if (tags == null)
			return fluids;
		int mb = recipe.beam().state() == Element.State.GAS ? 1 : 10;
		for (Fluid fluid : tags.getTag(recipe.beam().fluidTag()))
			if (fluid.isSource(fluid.defaultFluidState()) && !fluid.isSame(Chemical.LIQUID_HELIUM.fluid()))
				fluids.add(new FluidStack(fluid, mb));
		return fluids;
	}

	/**
	 * The beam's element as the ion source takes it by hand or funnel: any pure form but a bucket, which pours in as a
	 * fluid instead (and liquid helium's into the cryostat).
	 */
	private static List<ItemStack> items(AcceleratingRecipe recipe) {
		List<ItemStack> items = new ArrayList<>();
		for (ItemStack stack : recipe.getIngredients().get(0).getItems())
			if (CyclotronBlockEntity.itemElement(stack) != null)
				items.add(stack);
		return items;
	}

	@Override
	public void setRecipe(IRecipeLayoutBuilder builder, AcceleratingRecipe recipe, IFocusGroup focuses) {
		List<FluidStack> fluids = fluids(recipe);
		int n = fluids.isEmpty() ? 3 : 4, i = 0;
		Page.input(builder, i++, n).addItemStacks(items(recipe));
		if (!fluids.isEmpty()) {
			var slot = Page.fluid(Page.input(builder, i++, n));
			for (FluidStack fluid : fluids)
				slot.addFluidStack(fluid.getFluid(), fluid.getAmount());
		}
		Page.input(builder, i++, n).addIngredients(recipe.getIngredients().get(1));
		Page.input(builder, i, n).addIngredients(recipe.getIngredients().get(2));
		Page.output(builder, 0, 1, 1).addItemStack(recipe.result());
	}

	@Override
	public void draw(AcceleratingRecipe recipe, IRecipeSlotsView slots, GuiGraphics graphics, double mouseX,
		double mouseY) {
		Page.arrow(graphics, 1);
		Page.ground(graphics, false);
		// the whole cyclotron, as its item draws it, standing on the shadow
		ItemStack machine = recipe.superconducting() ? ModAccelerator.SUPERCONDUCTING_CYCLOTRON_ITEM.asStack()
			: ModAccelerator.CYCLOTRON_ITEM.asStack();
		PoseStack ms = graphics.pose();
		ms.pushPose();
		ms.translate(MACHINE_X, MACHINE_Y, 0);
		ms.scale(MACHINE_SCALE, MACHINE_SCALE, 1);
		graphics.renderItem(machine, 0, 0);
		ms.popPose();
		Page.bar(graphics, false, Component.translatable("esoterra_core.jei.accelerating.minutes",
			JeiText.decimal(recipe.minutes())), null, false);
	}

	@Override
	public void getTooltip(ITooltipBuilder tooltip, AcceleratingRecipe recipe, IRecipeSlotsView slots, double mouseX,
		double mouseY) {
		if (!Page.overBar(mouseX, mouseY))
			return;
		tooltip.add(Component.translatable(recipe.superconducting() ? "esoterra_core.jei.accelerating.superconducting"
			: "esoterra_core.jei.accelerating.copper").withStyle(recipe.superconducting() ? ChatFormatting.AQUA
			: ChatFormatting.GOLD));
		tooltip.add((recipe.superconducting()
			? Component.translatable("esoterra_core.jei.accelerating.power_heavy",
				JeiText.decimal(CyclotronBlockEntity.RF_HEAVY / 1000.0))
			: Component.translatable("esoterra_core.jei.accelerating.power_light",
				JeiText.decimal((CyclotronBlockEntity.RF_LIGHT + CyclotronBlockEntity.COPPER_COILS) / 1000.0),
				JeiText.decimal(CyclotronBlockEntity.RF_LIGHT / 1000.0))).withStyle(ChatFormatting.GRAY));
		tooltip.add(Component.translatable("esoterra_core.jei.accelerating.feed").withStyle(ChatFormatting.GRAY));
	}
}
