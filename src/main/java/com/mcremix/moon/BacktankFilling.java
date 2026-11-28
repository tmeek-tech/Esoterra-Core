package com.mcremix.moon;

import com.mcremix.McRemix;
import com.mcremix.fluids.Chemical;
import com.mcremix.registry.ModFluids;
import com.simibubi.create.content.equipment.armor.BacktankItem;
import com.simibubi.create.content.equipment.armor.BacktankUtil;

import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandlerItem;

/**
 * A backtank can be filled with oxygen or air by a Spout, as a bottle is, on a depot or a belt: where there is no air
 * to squeeze (the moon) it is the only way to charge one. A bucket's worth is a plain backtank's whole load, 900
 * seconds of breath; it takes only what it has room for, and gives none back.
 */
@Mod.EventBusSubscriber(modid = McRemix.ID)
public class BacktankFilling {
	/** Seconds of breath in a mB of gas. */
	public static final float AIR_PER_MB = 0.9f;

	@SubscribeEvent
	public static void attach(AttachCapabilitiesEvent<ItemStack> event) {
		if (event.getObject().getItem() instanceof BacktankItem)
			event.addCapability(McRemix.asResource("breathable_fill"), new Tank(event.getObject()));
	}

	/** Whether this can be breathed from a backtank: oxygen or air, squeezed or not. */
	public static boolean breathable(FluidStack stack) {
		if (stack.isEmpty())
			return false;
		Fluid fluid = stack.getFluid();
		for (Chemical gas : new Chemical[] { Chemical.OXYGEN, Chemical.COMPRESSED_OXYGEN, Chemical.AIR,
			Chemical.COMPRESSED_AIR })
			if (fluid.isSame(ModFluids.chemical(gas).source().get()))
				return true;
		return false;
	}

	static class Tank implements IFluidHandlerItem, ICapabilityProvider {
		private final ItemStack container;
		private final LazyOptional<IFluidHandlerItem> holder = LazyOptional.of(() -> this);

		Tank(ItemStack container) {
			this.container = container;
		}

		@Override
		public <T> LazyOptional<T> getCapability(Capability<T> cap, Direction side) {
			return ForgeCapabilities.FLUID_HANDLER_ITEM.orEmpty(cap, holder);
		}

		@Override
		public ItemStack getContainer() {
			return container;
		}

		@Override
		public int getTanks() {
			return 1;
		}

		@Override
		public FluidStack getFluidInTank(int tank) {
			int mb = Math.round(BacktankUtil.getAir(container) / AIR_PER_MB);
			return mb <= 0 ? FluidStack.EMPTY
				: new FluidStack(ModFluids.chemical(Chemical.OXYGEN).source().get(), mb);
		}

		@Override
		public int getTankCapacity(int tank) {
			return Math.round(BacktankUtil.maxAir(container) / AIR_PER_MB);
		}

		@Override
		public boolean isFluidValid(int tank, FluidStack stack) {
			return breathable(stack);
		}

		@Override
		public int fill(FluidStack resource, FluidAction action) {
			if (!breathable(resource) || container.getCount() != 1)
				return 0;
			float max = BacktankUtil.maxAir(container), air = BacktankUtil.getAir(container);
			int mb = Math.min(resource.getAmount(), (int) Math.ceil((max - air) / AIR_PER_MB));
			if (mb <= 0)
				return 0;
			if (action.execute())
				container.getOrCreateTag().putFloat("Air", Math.min(max, air + mb * AIR_PER_MB));
			return mb;
		}

		@Override
		public FluidStack drain(FluidStack resource, FluidAction action) {
			return FluidStack.EMPTY;
		}

		@Override
		public FluidStack drain(int maxDrain, FluidAction action) {
			return FluidStack.EMPTY;
		}
	}
}
