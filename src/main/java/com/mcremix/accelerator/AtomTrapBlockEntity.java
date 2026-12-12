package com.mcremix.accelerator;

import java.util.List;

import javax.annotation.Nullable;

import com.mcremix.element.Element;
import com.mcremix.element.PeriodicTable;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** What an Atom Trap set down holds: one atom of an element, or nothing. */
public class AtomTrapBlockEntity extends SmartBlockEntity {
	/** The atom's element's number, or 0 for an empty trap. */
	private int element;

	public AtomTrapBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	@Override
	public void addBehaviours(List<BlockEntityBehaviour> behaviours) {}

	@Nullable
	public Element element() {
		return element <= 0 ? null : PeriodicTable.get(element);
	}

	public void setElement(@Nullable Element element) {
		this.element = element == null ? 0 : element.number();
		setChanged();
		if (level != null && !level.isClientSide)
			sendData();
	}

	@Override
	protected void write(CompoundTag tag, boolean clientPacket) {
		super.write(tag, clientPacket);
		tag.putInt("Element", element);
	}

	@Override
	protected void read(CompoundTag tag, boolean clientPacket) {
		super.read(tag, clientPacket);
		element = tag.getInt("Element");
	}
}
