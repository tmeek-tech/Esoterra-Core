package com.mcremix.rocket;

import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.items.wrapper.RecipeWrapper;

/** A cargo hold's goods, held by its core and reached from every part (0.47.0). */
public class RocketCargoBlockEntity extends RocketPartBlockEntity {
	private final ItemStackHandler items = new ItemStackHandler(RocketPlan.CARGO_SLOTS) {
		@Override
		protected void onContentsChanged(int slot) {
			setChanged();
		}
	};
	private LazyOptional<IItemHandler> handler = LazyOptional.of(() -> items);

	public RocketCargoBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	/** How many items the hold holds, from any part. */
	public int itemCount() {
		RocketCargoBlockEntity core = core(RocketCargoBlockEntity.class);
		if (core == null)
			return 0;
		int count = 0;
		for (int slot = 0; slot < core.items.getSlots(); slot++)
			count += core.items.getStackInSlot(slot).getCount();
		return count;
	}

	/**
	 * The hold as a chest's inventory, for {@code player} while they are near it. Forge's wrapper holds no item a slot
	 * (its stack limit is 0, which sends a shift-click round forever) and marks nothing changed, so both are set here.
	 */
	public Container container(Player player) {
		return new RecipeWrapper(items) {
			@Override
			public int getMaxStackSize() {
				return Container.LARGE_MAX_STACK_SIZE;
			}

			@Override
			public ItemStack removeItem(int slot, int count) {
				ItemStack taken = super.removeItem(slot, count);
				if (!taken.isEmpty())
					setChanged();
				return taken;
			}

			@Override
			public void setChanged() {
				RocketCargoBlockEntity.this.setChanged();
			}

			@Override
			public boolean stillValid(Player who) {
				return !isRemoved() && who.distanceToSqr(worldPosition.getX() + .5, worldPosition.getY() + .5,
					worldPosition.getZ() + .5) < 64;
			}
		};
	}

	void spill() {
		if (level == null)
			return;
		for (int slot = 0; slot < items.getSlots(); slot++)
			Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(),
				items.getStackInSlot(slot).copy());
		for (int slot = 0; slot < items.getSlots(); slot++)
			items.setStackInSlot(slot, ItemStack.EMPTY);
	}

	@Override
	public <T> LazyOptional<T> getCapability(Capability<T> cap, @Nullable Direction side) {
		if (cap == ForgeCapabilities.ITEM_HANDLER) {
			if (isCore())
				return handler.cast();
			RocketCargoBlockEntity core = core(RocketCargoBlockEntity.class);
			if (core != null)
				return core.getCapability(cap, side);
		}
		return super.getCapability(cap, side);
	}

	@Override
	public void invalidateCaps() {
		super.invalidateCaps();
		handler.invalidate();
	}

	@Override
	public void reviveCaps() {
		super.reviveCaps();
		handler = LazyOptional.of(() -> items);
	}

	@Override
	protected void write(CompoundTag tag, boolean clientPacket) {
		super.write(tag, clientPacket);
		if (isCore() && !clientPacket)
			tag.put("Items", items.serializeNBT());
	}

	@Override
	protected void read(CompoundTag tag, boolean clientPacket) {
		super.read(tag, clientPacket);
		if (tag.contains("Items"))
			items.deserializeNBT(tag.getCompound("Items"));
	}

	@Override
	protected void addSectionTooltip(List<Component> tooltip) {
		tooltip.add(RocketSurvey.line(Component.translatable("esoterra_core.goggles.rocket.hold")
			.withStyle(ChatFormatting.GRAY)));
	}
}
