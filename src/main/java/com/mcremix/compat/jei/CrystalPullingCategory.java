package com.mcremix.compat.jei;

import java.util.ArrayList;
import java.util.List;

import org.apache.commons.lang3.mutable.MutableInt;
import org.joml.Matrix4f;

import com.mcremix.McRemix;
import com.mcremix.client.CrystalPullerRenderer;
import com.mcremix.client.ModPartialModels;
import com.mcremix.registry.ModRefineryUses;
import com.mcremix.registry.ModSilicon;
import com.mcremix.silicon.CrystalPullerBlock;
import com.mcremix.silicon.CrystalPullerHeadBlock;
import com.mcremix.silicon.CrystalPullingRecipe;
import com.simibubi.create.content.processing.recipe.ProcessingOutput;
import com.simibubi.create.foundation.fluid.FluidIngredient;
import com.simibubi.create.foundation.item.ItemHelper;

import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.IRecipeSlotBuilder;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.AbstractRecipeCategory;
import net.createmod.catnip.animation.AnimationTickHolder;
import net.createmod.catnip.data.Pair;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.state.BlockState;

/**
 * What a Crystal Puller grows (0.116.0): its charge and the gas it is drawn under on the left, the boule on the right,
 * and the puller in the middle over a superheated blaze burner, the crucible glowing through its viewport and the
 * crystal rising up the pull chamber's window on its turning seed, over and over, the melt sinking as it goes. The bar
 * says how fast it may turn at most, the heat and how long a pull takes at that speed; the crucible's slot says it is
 * used up, and the gas's that it flows over the melt. A carbon crucible (0.125.0) glows the duller orange of a Hot
 * pull, and comes out again beside the boule at the chance it goes back in for the next charge.
 */
public class CrystalPullingCategory extends AbstractRecipeCategory<CrystalPullingRecipe> {
	public static final RecipeType<CrystalPullingRecipe> TYPE =
		RecipeType.create(McRemix.ID, "crystal_pulling", CrystalPullingRecipe.class);

	/** One pull on the page, in ticks: the crystal drawn up, then held a moment before it starts again. */
	private static final int CYCLE = 160, HOLD = 36;
	/** Its seed turns at the 16 RPM it is drawn at: 4.8 degrees a tick. */
	private static final float TURN = 16 * 360 / 60f / 20f;
	private static final float PX = 1 / 16f;

	public CrystalPullingCategory(IGuiHelper gui) {
		super(TYPE, Component.translatable("esoterra_core.jei.crystal_pulling"),
			gui.createDrawableItemStack(ModSilicon.CRYSTAL_PULLER.asStack()), Page.WIDTH, Page.HEIGHT);
	}

	@Override
	public void setRecipe(IRecipeLayoutBuilder builder, CrystalPullingRecipe recipe, IFocusGroup focuses) {
		Component cracks = Component.translatable("esoterra_core.jei.crystal_pulling.crucible"),
			eaten = Component.translatable("esoterra_core.jei.crystal_pulling.crucible_eaten");
		List<ProcessingOutput> kept = recipe.kept();
		List<Pair<Ingredient, MutableInt>> items = ItemHelper.condenseIngredients(recipe.getIngredients());
		int n = Page.inputCount(recipe), i = 0;
		for (Pair<Ingredient, MutableInt> item : items) {
			List<ItemStack> stacks = new ArrayList<>();
			for (ItemStack stack : item.getFirst().getItems())
				stacks.add(stack.copyWithCount(item.getSecond().getValue()));
			IRecipeSlotBuilder slot = Page.input(builder, i++, n).addItemStacks(stacks);
			if (item.getFirst().test(ModSilicon.QUARTZ_CRUCIBLE.asStack()))
				slot.addRichTooltipCallback((view, tooltip) -> tooltip.add(cracks));
			// silicon carbide takes its carbon out of the crucible, so none comes back (0.166.0)
			else if (kept.isEmpty() && item.getFirst().test(ModRefineryUses.CARBON_CRUCIBLE.asStack()))
				slot.addRichTooltipCallback((view, tooltip) -> tooltip.add(eaten));
		}
		FluidIngredient gas = recipe.gas();
		if (gas != null) {
			Component flows = Component.translatable("esoterra_core.jei.crystal_pulling.gas");
			Page.fluid(Page.input(builder, i, n), gas).addRichTooltipCallback((view, tooltip) -> tooltip.add(flows));
		}
		int outputs = 1 + kept.size();
		Page.output(builder, 0, outputs, 1).addItemStack(recipe.boule());
		// what goes back in for the next charge, at its chance: a carbon crucible
		for (int k = 0; k < kept.size(); k++) {
			ProcessingOutput back = kept.get(k);
			Component again = Component.translatable("esoterra_core.jei.crystal_pulling.crucible_kept",
				Math.round(back.getChance() * 100));
			Page.output(builder, 1 + k, outputs, back.getChance()).addItemStack(back.getStack())
				.addRichTooltipCallback((view, tooltip) -> tooltip.add(again));
		}
		Page.heatSources(builder, recipe.heat());
	}

	@Override
	public void draw(CrystalPullingRecipe recipe, IRecipeSlotsView slots, GuiGraphics graphics, double mouseX,
		double mouseY) {
		Page.arrow(graphics, 1 + recipe.kept().size());
		Page.raisedGlow(graphics);
		float time = AnimationTickHolder.getRenderTime();
		float pull = Mth.clamp(time % CYCLE / (CYCLE - HOLD), 0, 1);
		float angle = (float) Math.toRadians(time * TURN % 360);
		BlockState furnace = ModSilicon.CRYSTAL_PULLER.getDefaultState().setValue(CrystalPullerBlock.FACING,
			Direction.SOUTH).setValue(CrystalPullerBlock.LIT, true);
		BlockState head = ModSilicon.CRYSTAL_PULLER_HEAD.getDefaultState().setValue(CrystalPullerHeadBlock.FACING,
			Direction.SOUTH);
		Scene scene = Scene.open(graphics);
		double y = Scene.ABOVE;
		scene.block(furnace, y);
		scene.block(head, y - 1);
		// inside, as the puller's renderer draws it: the glowing crucible, its melt sinking as the crystal takes it
		scene.part(CrystalPullerRenderer.crucible(recipe, true), new Matrix4f(), y);
		float top = CrystalPullerRenderer.MELT_FULL
			- (CrystalPullerRenderer.MELT_FULL - CrystalPullerRenderer.MELT_LOW) * pull;
		scene.part(ModPartialModels.CRYSTAL_PULLER_MELT, new Matrix4f().translate(0, top, 0), y);
		int tint = CrystalPullerRenderer.tint(recipe.boule());
		float length = CrystalPullerRenderer.LENGTH * pull, crown = CrystalPullerRenderer.CROWN;
		float crownFoot = top + Math.max(0, length - crown);
		float body = crownFoot - top;
		if (body > 0)
			scene.part(ModPartialModels.CRYSTAL_PULLER_BOULE,
				turned(angle).translate(0, top, 0).scale(1, body / (16 * PX), 1), y, tint);
		if (pull > 0)
			scene.part(ModPartialModels.CRYSTAL_PULLER_CROWN, turned(angle).translate(0, crownFoot, 0), y, tint);
		float seedFoot = pull > 0 ? crownFoot + crown : top;
		seed(scene, ModPartialModels.CRYSTAL_PULLER_SEED, seedFoot, angle, y);
		scene.close();
		Scene.heat(graphics, recipe.heat(), Scene.MACHINE);
		Page.bar(graphics, false, conditions(recipe), null, true);
	}

	/** The seed rod from the pull head down to {@code foot}. */
	private static void seed(Scene scene, PartialModel rod, float foot, float angle, double y) {
		float length = CrystalPullerRenderer.HEAD - foot;
		if (length > 0)
			scene.part(rod, turned(angle).translate(0, foot, 0).scale(1, length, 1), y);
	}

	/** Turned about the puller's upright middle, as the seed turns with the shaft. */
	private static Matrix4f turned(float angle) {
		return new Matrix4f().translate(.5f, 0, .5f).rotateY(angle).translate(-.5f, 0, -.5f);
	}

	/** "Up to 16 RPM · Blazing · 60s": the most it may turn, the heat it needs and how long a pull takes at that. */
	static Component conditions(CrystalPullingRecipe recipe) {
		return Component.translatable("esoterra_core.jei.crystal_pulling.conditions", recipe.maxSpeed(),
			JeiText.heat(recipe.heat()), JeiText.seconds(Math.max(1, recipe.getProcessingDuration())));
	}

	@Override
	public void getTooltip(ITooltipBuilder tooltip, CrystalPullingRecipe recipe, IRecipeSlotsView slots, double mouseX,
		double mouseY) {
		if (!Page.overBar(mouseX, mouseY) || mouseX >= Page.BAR_SLOT_X)
			return;
		tooltip.add(Component.translatable("esoterra_core.jei.crystal_pulling.speed", recipe.maxSpeed()));
		tooltip.add(Component.translatable("esoterra_core.jei.crystal_pulling.heat", JeiText.heat(recipe.heat())));
	}
}
