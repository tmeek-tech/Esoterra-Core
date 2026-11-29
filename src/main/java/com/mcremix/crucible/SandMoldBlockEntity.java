package com.mcremix.crucible;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

import com.mcremix.fluids.MoltenMetal;
import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;

/**
 * What a sand mold set down holds. It keeps the mold as the item it was, so it fills, sets and breaks out by the same
 * rules as one in the hand or on a depot ({@link SandMoldItem}): one metal, poured in from above until full; full, it
 * steams for two seconds as the metal sets, then the sand falls away and the casting is left lying where the mold was.
 */
public class SandMoldBlockEntity extends SmartBlockEntity implements IHaveGoggleInformation {
	/** The keys of a mold's metal, the same on the item and here, so mining it keeps them (its loot table copies them). */
	private static final String[] KEYS = { "Metal", "Amount", "Cooling" };
	/** How long after the last metal came in the runner still shows it running, in ticks. */
	private static final int RUNNING = 10;

	/** The mold, as an item, with its metal on it. */
	private ItemStack mold = ItemStack.EMPTY;
	/** The game time metal last came in, for the client to draw it running down the runner. */
	private long lastPoured = Long.MIN_VALUE / 2;
	private final LazyOptional<IFluidHandler> inlet = LazyOptional.of(Inlet::new);

	public SandMoldBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	@Override
	public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
	}

	private SandMoldItem item() {
		return ((SandMoldBlock) getBlockState().getBlock()).item();
	}

	/** The mold as an item, with its metal; empty-handed molds have no tag, so they stack with new ones. */
	public ItemStack mold() {
		if (mold.isEmpty())
			mold = new ItemStack(item());
		return mold;
	}

	/** Takes on what a mold set down from the hand held. */
	public void setMold(ItemStack stack) {
		mold = new ItemStack(item());
		copy(stack.getTag(), mold);
		notifyUpdate();
	}

	private static void copy(@Nullable CompoundTag from, ItemStack into) {
		if (from == null)
			return;
		for (String key : KEYS)
			if (from.contains(key))
				into.getOrCreateTag().put(key, from.get(key).copy());
	}

	@Nullable
	public MoltenMetal metal() {
		return SandMoldItem.metal(mold());
	}

	public int amount() {
		return SandMoldItem.amount(mold());
	}

	public int capacity() {
		return item().capacity;
	}

	public boolean setting() {
		return SandMoldItem.cooling(mold()) > 0;
	}

	/** Pours metal in; returns how much it took. */
	public int fill(MoltenMetal metal, int amount, boolean simulate) {
		if (setting())
			return 0;
		if (simulate)
			return item().fill(mold().copy(), metal, amount);
		int taken = item().fill(mold(), metal, amount);
		if (taken > 0) {
			lastPoured = level == null ? 0 : level.getGameTime();
			notifyUpdate();
		}
		return taken;
	}

	/** Whether metal is coming in now, running down the runner. */
	public boolean pouredInto() {
		return level != null && level.getGameTime() - lastPoured < RUNNING;
	}

	@Override
	public void tick() {
		super.tick();
		if (level == null || !setting())
			return;
		if (level.isClientSide) {
			// it steams as it sets
			if (level.random.nextInt(4) == 0) {
				Vec3 at = hollowTop();
				level.addParticle(ParticleTypes.SMOKE, at.x + (level.random.nextDouble() - .5) * .3, at.y,
					at.z + (level.random.nextDouble() - .5) * .3, 0, .03, 0);
			}
			SandMoldItem.cool(mold());
			return;
		}
		if (SandMoldItem.cool(mold()))
			breakOut();
		else
			setChanged();
	}

	/** The middle of the top of its hollow, in the world. */
	private Vec3 hollowTop() {
		SandMoldBlock block = (SandMoldBlock) getBlockState().getBlock();
		float[] h = block.hollow;
		Vec3 middle = new Vec3((h[0] + h[3]) / 32 - .5, h[4] / 16, (h[2] + h[5]) / 32 - .5);
		Direction facing = getBlockState().getValue(SandMoldBlock.FACING);
		for (Direction d = Direction.NORTH; d != facing; d = d.getClockWise())
			middle = new Vec3(-middle.z, middle.y, middle.x);
		return Vec3.atBottomCenterOf(worldPosition).add(middle);
	}

	/** The metal has set: the sand falls away and leaves the casting, and the sand, where the mold was. */
	private void breakOut() {
		List<ItemStack> out = item().breakOut(mold());
		Vec3 at = hollowTop();
		level.removeBlock(worldPosition, false);
		level.levelEvent(2001, worldPosition, Block.getId(Blocks.SAND.defaultBlockState()));
		SandMoldItem.hiss(level, at);
		for (ItemStack stack : out)
			Block.popResource(level, worldPosition, stack);
	}

	@Override
	protected void write(CompoundTag tag, boolean clientPacket) {
		super.write(tag, clientPacket);
		if (mold.hasTag())
			for (String key : KEYS)
				if (mold.getTag().contains(key))
					tag.put(key, mold.getTag().get(key).copy());
		if (clientPacket)
			tag.putLong("Poured", lastPoured);
	}

	@Override
	protected void read(CompoundTag tag, boolean clientPacket) {
		super.read(tag, clientPacket);
		if (clientPacket)
			lastPoured = tag.getLong("Poured");
		mold = ItemStack.EMPTY;
		if (getBlockState().getBlock() instanceof SandMoldBlock) {
			mold = new ItemStack(item());
			copy(tag, mold);
		}
	}

	@Nonnull
	@Override
	public <T> LazyOptional<T> getCapability(@Nonnull Capability<T> cap, @Nullable Direction side) {
		if (cap == ForgeCapabilities.FLUID_HANDLER && (side == null || side == Direction.UP))
			return inlet.cast();
		return super.getCapability(cap, side);
	}

	@Override
	public void invalidate() {
		super.invalidate();
		inlet.invalidate();
	}

	/** Goggles say what it holds, as the mold's tooltip does. */
	@Override
	public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
		tooltip.add(Component.literal("    ").append(getBlockState().getBlock().getName()));
		List<Component> lines = new ArrayList<>();
		item().appendHoverText(mold(), level, lines, TooltipFlag.NORMAL);
		for (Component line : lines)
			tooltip.add(Component.literal("    ").append(line));
		return true;
	}

	/** Takes molten metal from above, one metal, until full; nothing comes back out. */
	private class Inlet implements IFluidHandler {
		@Override
		public int getTanks() {
			return 1;
		}

		@Override
		public @Nonnull FluidStack getFluidInTank(int tank) {
			MoltenMetal metal = metal();
			return metal == null ? FluidStack.EMPTY : metal.stack(amount());
		}

		@Override
		public int getTankCapacity(int tank) {
			return capacity();
		}

		@Override
		public boolean isFluidValid(int tank, @Nonnull FluidStack stack) {
			return MoltenMetal.of(stack) != null;
		}

		@Override
		public int fill(FluidStack resource, FluidAction action) {
			MoltenMetal metal = MoltenMetal.of(resource);
			return metal == null ? 0 : SandMoldBlockEntity.this.fill(metal, resource.getAmount(), action.simulate());
		}

		@Override
		public @Nonnull FluidStack drain(FluidStack resource, FluidAction action) {
			return FluidStack.EMPTY;
		}

		@Override
		public @Nonnull FluidStack drain(int maxDrain, FluidAction action) {
			return FluidStack.EMPTY;
		}
	}
}
