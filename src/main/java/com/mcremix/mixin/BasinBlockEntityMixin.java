package com.mcremix.mixin;

import java.util.List;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.mcremix.electrolysis.BasinSettling;
import com.mcremix.electrolysis.BasinVent;
import com.mcremix.fluids.DiazoSalts;
import com.mcremix.kiln.KilnBlockEntity;
import com.mcremix.oven.BeehiveOven;
import com.mcremix.oven.BeehiveOvenBlockEntity;
import com.mcremix.polonium.PoloniumHeaterBlock;
import com.mcremix.polonium.PoloniumHeaterBlockEntity;
import com.simibubi.create.content.processing.basin.BasinBlockEntity;
import com.simibubi.create.content.processing.basin.BasinRecipe;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fluids.capability.IFluidHandler;

/**
 * A kiln under a basin heats it by its own fire, as a blaze burner would ({@link KilnBlockEntity#basinHeat()}).
 * Create reads a basin's heat from the block state underneath, and a kiln's state only shows how hot its chamber is,
 * which counts heat from below that a basin must not get twice.
 * <p>
 * And a basin left cool with nothing working it settles what will settle and ferments what will ferment, a batch at a
 * time, and one left over heat boils down what will boil down ({@link BasinSettling}).
 * <p>
 * A basin is open, so gas piped into it goes off into the air rather than staying ({@link BasinVent}).
 * <p>
 * A diazo salt in it breaks down unless kept cold, and at once over heat ({@link DiazoSalts#basin}).
 */
@Mixin(value = BasinBlockEntity.class, remap = false)
public abstract class BasinBlockEntityMixin {
	@Shadow
	protected LazyOptional<IFluidHandler> fluidCapability;

	@Unique
	private BasinVent esoterra_core$vent;
	@Unique
	private BasinRecipe esoterra_core$standing;
	@Unique
	private int esoterra_core$settled;
	@Unique
	private int esoterra_core$recheck;

	@Inject(method = "getHeatLevel", at = @At("HEAD"), cancellable = true)
	private void esoterra_core$kilnHeat(CallbackInfoReturnable<BlazeBurnerBlock.HeatLevel> cir) {
		BlockEntity self = (BlockEntity) (Object) this;
		Level level = self.getLevel();
		if (level == null)
			return;
		BlockEntity below = level.getBlockEntity(self.getBlockPos().below());
		if (below instanceof KilnBlockEntity kiln)
			cir.setReturnValue(kiln.basinHeat());
		// a beehive oven heats a basin on its chimney mouth by its own heat, as a Furnace does (0.112.0)
		else if (below instanceof BeehiveOvenBlockEntity part && part.part() == BeehiveOven.CROWN) {
			BeehiveOvenBlockEntity oven = part.core();
			cir.setReturnValue(oven == null ? BlazeBurnerBlock.HeatLevel.NONE : oven.basinHeat());
		}
		// a polonium heater heats a basin as a fire of its heat would (0.133.0): Searing as a fed blaze burner
		else if (below instanceof PoloniumHeaterBlockEntity heater
			&& heater.getBlockState().hasProperty(PoloniumHeaterBlock.HEAT))
			cir.setReturnValue(KilnBlockEntity.basinHeatOf(heater.getBlockState().getValue(PoloniumHeaterBlock.HEAT)));
	}

	// called from the constructor, before the basin's own fields are set, so the vent finds its tanks only when used
	@Inject(method = "addBehaviours", at = @At("TAIL"))
	private void esoterra_core$open(List<BlockEntityBehaviour> behaviours, CallbackInfo ci) {
		LazyOptional<IFluidHandler> closed = fluidCapability;
		BasinVent vent = esoterra_core$vent = new BasinVent((BasinBlockEntity) (Object) this, closed);
		fluidCapability = LazyOptional.of(() -> vent);
	}

	// at every return: the basin's tick returns early on most ticks, when its contents have not changed
	@Inject(method = "tick", at = @At("RETURN"))
	private void esoterra_core$settle(CallbackInfo ci) {
		BasinBlockEntity self = (BasinBlockEntity) (Object) this;
		Level level = self.getLevel();
		if (level == null || level.isClientSide)
			return;
		if (level.getGameTime() % 20 == 0)
			esoterra_core$vent.tick();
		DiazoSalts.basin((ServerLevel) level, self);
		if (--esoterra_core$recheck <= 0) {
			esoterra_core$recheck = 20;
			BasinRecipe found = BasinSettling.find(self);
			// a boiling that turns dry as the basin fills (0.122.0) is the same batch, and carries on
			if (found == null || esoterra_core$standing == null || !found.getId().equals(esoterra_core$standing.getId()))
				esoterra_core$settled = 0;
			esoterra_core$standing = found;
		}
		if (esoterra_core$standing == null || ++esoterra_core$settled < Math.max(1, esoterra_core$standing.getProcessingDuration()))
			return;
		esoterra_core$settled = 0;
		BasinRecipe.apply(self, esoterra_core$standing);
		esoterra_core$recheck = 0;
	}
}
