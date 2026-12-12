package com.mcremix.gaslamp;

import java.util.List;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

import com.mcremix.McRemix;
import com.mcremix.gaslamp.GasLampBlock.Mantle;
import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.templates.FluidTank;

/**
 * A Gas Lamp's burner ({@link GasLampBlock}): the gas piped in through its stem, and its flame.
 * <p>
 * It burns any of {@link #GASES} (card 86's pick: fuel gas, methane, hydrogen or ethylene), a mB each
 * {@link #TICKS_PER_MB} ticks, lighting itself whenever it has gas and no redstone signal shuts its valve. A new mantle
 * over a lit burner burns away to its ash in {@link #BURN_OFF} ticks, smoking, as a real one does the first time it is
 * lit (card 87's pick). Gas comes in only through its stem: from below if it stands, from above if it hangs, so a
 * pipe is its post.
 */
public class GasLampBlockEntity extends SmartBlockEntity implements IHaveGoggleInformation {
	/** The gases it burns. */
	public static final TagKey<Fluid> GASES = FluidTags.create(McRemix.asResource("lamp_gases"));
	/** Gas its burner holds. */
	public static final int CAPACITY = 100;
	/** Ticks a mB of gas keeps it alight: a mB each 20 seconds. */
	public static final int TICKS_PER_MB = 400;
	/** Ticks a new mantle's cloth takes to burn away once lit. */
	public static final int BURN_OFF = 40;

	private final FluidTank gas = new FluidTank(CAPACITY, stack -> stack.getFluid().is(GASES)) {
		@Override
		protected void onContentsChanged() {
			setChanged();
		}
	};
	/** Its stem: pipes fill the burner through it, and nothing draws gas back out. */
	private final IFluidHandler inlet = new IFluidHandler() {
		@Override
		public int getTanks() {
			return 1;
		}

		@Nonnull
		@Override
		public FluidStack getFluidInTank(int tank) {
			return gas.getFluid();
		}

		@Override
		public int getTankCapacity(int tank) {
			return CAPACITY;
		}

		@Override
		public boolean isFluidValid(int tank, @Nonnull FluidStack stack) {
			return gas.isFluidValid(stack);
		}

		@Override
		public int fill(FluidStack resource, FluidAction action) {
			return gas.fill(resource, action);
		}

		@Nonnull
		@Override
		public FluidStack drain(FluidStack resource, FluidAction action) {
			return FluidStack.EMPTY;
		}

		@Nonnull
		@Override
		public FluidStack drain(int maxDrain, FluidAction action) {
			return FluidStack.EMPTY;
		}
	};
	private LazyOptional<IFluidHandler> stem = LazyOptional.of(() -> inlet);
	/** Ticks of flame left from the last mB it drew. */
	private int flameLeft;
	/** Ticks a new mantle has been alight. */
	private int burning;

	public GasLampBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	@Override
	public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
	}

	public FluidTank gas() {
		return gas;
	}

	@Override
	public void tick() {
		super.tick();
		if (level == null || level.isClientSide)
			return;
		BlockState state = getBlockState();
		if (!(state.getBlock() instanceof GasLampBlock))
			return;
		boolean lit = false;
		if (!level.hasNeighborSignal(worldPosition)) {
			if (flameLeft <= 0 && !gas.isEmpty()) {
				gas.drain(1, IFluidHandler.FluidAction.EXECUTE);
				flameLeft = TICKS_PER_MB;
				setChanged();
			}
			if (flameLeft > 0) {
				flameLeft--;
				lit = true;
			}
		}
		boolean wasLit = state.getValue(GasLampBlock.LIT);
		if (lit != wasLit) {
			state = state.setValue(GasLampBlock.LIT, lit);
			level.setBlock(worldPosition, state, 3);
			if (lit)
				level.playSound(null, worldPosition, SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 0.25f, 1.8f);
		}
		if (lit && state.getValue(GasLampBlock.MANTLE) == Mantle.NEW) {
			if (++burning >= BURN_OFF) {
				burning = 0;
				level.setBlock(worldPosition, state.setValue(GasLampBlock.MANTLE, Mantle.ASH), 3);
				level.playSound(null, worldPosition, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.2f, 1.9f);
			}
		} else
			burning = 0;
	}

	@Override
	protected void write(CompoundTag tag, boolean clientPacket) {
		super.write(tag, clientPacket);
		tag.put("Gas", gas.writeToNBT(new CompoundTag()));
		tag.putInt("FlameLeft", flameLeft);
		tag.putInt("Burning", burning);
	}

	@Override
	protected void read(CompoundTag tag, boolean clientPacket) {
		super.read(tag, clientPacket);
		gas.readFromNBT(tag.getCompound("Gas"));
		flameLeft = tag.getInt("FlameLeft");
		burning = tag.getInt("Burning");
	}

	@Override
	public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
		BlockState state = getBlockState();
		tooltip.add(line(state.getBlock().getName()));
		FluidStack held = gas.getFluid();
		if (held.isEmpty())
			tooltip.add(line(Component.translatable("esoterra_core.goggles.gas_lamp.empty")
				.withStyle(ChatFormatting.GOLD)));
		else
			tooltip.add(line(Component.translatable("esoterra_core.goggles.gas_lamp.gas", held.getDisplayName(),
				held.getAmount(), CAPACITY, held.getAmount() * TICKS_PER_MB / 1200).withStyle(ChatFormatting.GRAY)));
		if (state.hasProperty(GasLampBlock.LIT) && !state.getValue(GasLampBlock.LIT) && level != null
			&& level.hasNeighborSignal(worldPosition))
			tooltip.add(line(Component.translatable("esoterra_core.goggles.gas_lamp.shut")
				.withStyle(ChatFormatting.DARK_GRAY)));
		if (state.hasProperty(GasLampBlock.MANTLE))
			tooltip.add(line(Component.translatable("esoterra_core.goggles.gas_lamp.mantle_"
				+ state.getValue(GasLampBlock.MANTLE).getSerializedName()).withStyle(ChatFormatting.GRAY)));
		return true;
	}

	private static Component line(Component text) {
		return Component.literal("    ").append(text);
	}

	/** Gas comes in through its stem alone: its foot if it stands, its top if it hangs. */
	@Nonnull
	@Override
	public <T> LazyOptional<T> getCapability(@Nonnull Capability<T> cap, @Nullable Direction side) {
		if (cap == ForgeCapabilities.FLUID_HANDLER && side != null && side == stemSide()) {
			if (!stem.isPresent())
				stem = LazyOptional.of(() -> inlet);
			return stem.cast();
		}
		return super.getCapability(cap, side);
	}

	private Direction stemSide() {
		BlockState state = getBlockState();
		return state.hasProperty(GasLampBlock.HANGING) && state.getValue(GasLampBlock.HANGING) ? Direction.UP
			: Direction.DOWN;
	}

	@Override
	public void invalidateCaps() {
		super.invalidateCaps();
		stem.invalidate();
	}
}
