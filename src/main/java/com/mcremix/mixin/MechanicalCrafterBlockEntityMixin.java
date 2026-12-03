package com.mcremix.mixin;

import java.util.Collection;
import java.util.List;
import java.util.function.Consumer;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mcremix.food.KeepBottleRecipe;
import com.simibubi.create.content.kinetics.crafter.MechanicalCrafterBlockEntity;
import com.simibubi.create.content.kinetics.crafter.MechanicalCraftingInventory;
import com.simibubi.create.content.kinetics.crafter.RecipeGridHandler;
import com.simibubi.create.infrastructure.config.AllConfigs;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * Create's Mechanical Crafter gives back only what each item leaves of itself, as a bucket leaves a bucket, never what
 * a recipe hands back of its own: so flour and a water bottle kneaded into dough in crafters keep the bottle as at a
 * crafting table ({@link KeepBottleRecipe}), set out with the dough.
 */
@Mixin(value = MechanicalCrafterBlockEntity.class, remap = false)
public abstract class MechanicalCrafterBlockEntityMixin {
	@Shadow
	protected RecipeGridHandler.GroupedItems groupedItems;

	@WrapOperation(method = "tick", at = @At(value = "INVOKE",
		target = "Ljava/util/Collection;forEach(Ljava/util/function/Consumer;)V"))
	private void esoterra_core$recipeRemainders(Collection<ItemStack> grid, Consumer<ItemStack> remainders,
		Operation<Void> original, @Local(name = "containers") List<ItemStack> containers) {
		original.call(grid, remainders);
		Level level = ((BlockEntity) (Object) this).getLevel();
		if (level == null || !AllConfigs.server().recipes.allowRegularCraftingInCrafter.get())
			return;
		MechanicalCraftingInventory inventory = new MechanicalCraftingInventory(groupedItems);
		if (level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, inventory, level).orElse(null) instanceof KeepBottleRecipe)
			for (ItemStack stack : grid)
				if (KeepBottleRecipe.givesBack(stack))
					containers.add(KeepBottleRecipe.bottle());
	}
}
