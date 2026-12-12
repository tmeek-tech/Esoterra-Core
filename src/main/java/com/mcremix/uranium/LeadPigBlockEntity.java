package com.mcremix.uranium;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;

/**
 * What a Lead Pig holds: one stack, saved under {@code Item}, which goes with the pig into its item when it is broken
 * (its loot table copies it to {@code BlockEntityTag}) and back out when it is set down.
 */
public class LeadPigBlockEntity extends BlockEntity {
	public static final String ITEM = "Item";

	private final ItemStackHandler slot = new ItemStackHandler(1) {
		@Override
		protected void onContentsChanged(int index) {
			setChanged();
			if (level != null && !level.isClientSide)
				level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
		}
	};
	private LazyOptional<IItemHandler> capability = LazyOptional.of(() -> slot);

	public LeadPigBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	public ItemStackHandler slot() {
		return slot;
	}

	public ItemStack held() {
		return slot.getStackInSlot(0);
	}

	@Override
	protected void saveAdditional(CompoundTag tag) {
		super.saveAdditional(tag);
		if (!held().isEmpty())
			tag.put(ITEM, held().save(new CompoundTag()));
	}

	@Override
	public void load(CompoundTag tag) {
		super.load(tag);
		slot.setStackInSlot(0, tag.contains(ITEM) ? ItemStack.of(tag.getCompound(ITEM)) : ItemStack.EMPTY);
	}

	@Override
	public CompoundTag getUpdateTag() {
		return saveWithoutMetadata();
	}

	@Nullable
	@Override
	public Packet<ClientGamePacketListener> getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}

	@Override
	public <T> @Nonnull LazyOptional<T> getCapability(@Nonnull Capability<T> cap, @Nullable Direction side) {
		if (cap == ForgeCapabilities.ITEM_HANDLER)
			return capability.cast();
		return super.getCapability(cap, side);
	}

	@Override
	public void invalidateCaps() {
		super.invalidateCaps();
		capability.invalidate();
	}

	@Override
	public void reviveCaps() {
		super.reviveCaps();
		capability = LazyOptional.of(() -> slot);
	}
}
