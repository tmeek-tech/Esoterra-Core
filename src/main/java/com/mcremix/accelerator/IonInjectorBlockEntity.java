package com.mcremix.accelerator;

import java.util.List;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

import com.mcremix.element.Element;
import com.mcremix.element.Elements;
import com.mcremix.element.PeriodicTable;
import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidUtil;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.templates.FluidTank;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.items.IItemHandler;

/**
 * The ion injector at work (0.135.0): its ion source burns whatever is fed it of the beam's element, as a furnace burns
 * fuel, any pure form of it, a nugget's worth or a millibucket of its gas making {@link CyclotronBlockEntity#BEAM_PER_UNIT}
 * ticks of beam (card 135's pick), when the magnet under it asks. Fed by hand, funnel or pipe on either of its blocks.
 * While the beam runs its window glows in the beam's colour (card 153's pick).
 */
public class IonInjectorBlockEntity extends SmartBlockEntity implements IHaveGoggleInformation, FormedHeart {
	/** mB of a beam's fluid the ion source holds. */
	public static final int FEED_TANK = 1000;

	private ItemStack feed = ItemStack.EMPTY;
	private final FluidTank feedTank = new FluidTank(FEED_TANK, this::feeds) {
		@Override
		protected void onContentsChanged() {
			changed();
		}
	};
	/** The element burning, and ticks of beam left of it. */
	@Nullable
	private Element burning;
	private int beamLeft;
	/** The cyclotron magnet it stands on, as it last said, and the beam's colour while it runs, 0 when it doesn't. */
	@Nullable
	private BlockPos cyclotron;
	private long claimedUntil, glowUntil;
	private int glow;
	private boolean contentsChanged;

	private final LazyOptional<IItemHandler> items = LazyOptional.of(Slot::new);
	private final LazyOptional<IFluidHandler> fluids = LazyOptional.of(() -> new Tank());

	public IonInjectorBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	@Override
	public void addBehaviours(List<BlockEntityBehaviour> behaviours) {}

	public ItemStack feed() {
		return feed;
	}

	public FluidStack feedFluid() {
		return feedTank.getFluid();
	}

	@Nullable
	public Element burning() {
		return beamLeft > 0 ? burning : null;
	}

	public int beamLeft() {
		return beamLeft;
	}

	/** The beam burning goes to waste, as another element is fed that pairs where it does not. */
	void quench() {
		beamLeft = 0;
		burning = null;
		changed();
	}

	/** The element of what is in it, its slot first, then its tank. */
	@Nullable
	public Element fedElement() {
		Element element = CyclotronBlockEntity.itemElement(feed);
		if (element != null)
			return element;
		return feedTank.isEmpty() ? null : Elements.index().of(feedTank.getFluid().getFluid());
	}

	/** The element of the beam it would make now: what is burning, or else what it is fed. */
	@Nullable
	public Element beam() {
		return beamLeft > 0 && burning != null ? burning : fedElement();
	}

	/** Ticks of beam its feed makes, what is burning with it. */
	public long beamTicks() {
		long ticks = beamLeft;
		Element fed = fedElement();
		if (fed != null && (burning == null || beamLeft <= 0 || fed.equals(burning))) {
			if (fed.equals(CyclotronBlockEntity.itemElement(feed)))
				ticks += (long) CyclotronBlockEntity.units(feed) * feed.getCount() * CyclotronBlockEntity.BEAM_PER_UNIT;
			// the tank only while it holds the same element: another waits until the slot's runs out, for its own pair
			if (!feedTank.isEmpty() && fed.equals(Elements.index().of(feedTank.getFluid().getFluid())))
				ticks += (long) (feedTank.getFluidAmount() / CyclotronBlockEntity.mbPerUnit(feedTank.getFluid()))
					* CyclotronBlockEntity.BEAM_PER_UNIT;
		}
		return ticks;
	}

	/** Takes a unit of feed when the beam has run out of the last; false if there is none. */
	boolean burn(Element beam) {
		if (beamLeft > 0 && beam.equals(burning))
			return true;
		if (beam.equals(CyclotronBlockEntity.itemElement(feed))) {
			beamLeft = CyclotronBlockEntity.units(feed) * CyclotronBlockEntity.BEAM_PER_UNIT;
			feed.shrink(1);
			if (feed.isEmpty())
				feed = ItemStack.EMPTY;
		} else if (!feedTank.isEmpty() && beam.equals(Elements.index().of(feedTank.getFluid().getFluid()))) {
			int mb = CyclotronBlockEntity.mbPerUnit(feedTank.getFluid());
			if (feedTank.getFluidAmount() < mb)
				return false;
			feedTank.drain(mb, IFluidHandler.FluidAction.EXECUTE);
			beamLeft = CyclotronBlockEntity.BEAM_PER_UNIT;
		} else
			return false;
		burning = beam;
		changed();
		return true;
	}

	/** A tick of beam spent; a second's worth sent to clients, for the goggles' beam left to count down. */
	void spend() {
		if (beamLeft > 0)
			beamLeft--;
		setChanged();
		if (beamLeft % 20 == 0)
			contentsChanged = true;
	}

	/** Whether the ion source takes this fluid: any beam's element as a fluid, but liquid helium, which cools. */
	private boolean feeds(FluidStack stack) {
		if (stack.isEmpty() || CyclotronBlockEntity.isLiquidHelium(stack))
			return false;
		return AcceleratingRecipe.isBeam(level, Elements.index().of(stack.getFluid()));
	}

	public boolean isFeed(ItemStack stack) {
		return AcceleratingRecipe.isBeam(level, CyclotronBlockEntity.itemElement(stack));
	}

	// ------------------------------------------------------------------------------------------------ its magnet

	/** A magnet at {@code from} claims it, and while its beam runs, has its window glow {@code colour} (0: dark). */
	void claim(BlockPos from, int colour) {
		if (level == null)
			return;
		long now = level.getGameTime();
		// a new claim is sent to clients at once, for goggles on the part to read its magnet, glowing or not
		if (!from.equals(cyclotron))
			changed();
		cyclotron = from.immutable();
		claimedUntil = now + RfCavityBlockEntity.CLAIM_HOLDS;
		if (colour != 0)
			glowUntil = now + RfCavityBlockEntity.ASK_HOLDS;
		glow(colour);
	}

	@Nullable
	public BlockPos cyclotron() {
		return cyclotron;
	}

	/** The beam's colour its window glows while it runs, or 0. */
	public int glow() {
		return glow;
	}

	private void glow(int colour) {
		if (glow == colour)
			return;
		glow = colour;
		if (getBlockState().getValue(FormedPartBlock.LIT) != (colour != 0))
			level.setBlock(worldPosition, getBlockState().setValue(FormedPartBlock.LIT, colour != 0),
				Block.UPDATE_CLIENTS);
		changed();
	}

	@Override
	public void tick() {
		super.tick();
		if (level == null)
			return;
		if (level.isClientSide) {
			DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.mcremix.client.CyclotronEffects.tickInjector(this));
			return;
		}
		long now = level.getGameTime();
		if (glow != 0 && now > glowUntil)
			glow(0);
		if (cyclotron != null && now > claimedUntil) {
			cyclotron = null;
			changed();
		}
		if (contentsChanged) {
			contentsChanged = false;
			sendData();
		}
	}

	/** The middle of its window, in the world. */
	public Vec3 window() {
		Direction facing = getBlockState().getValue(FormedPartBlock.FACING);
		Vec3 local = IonInjectorLayout.INJECTOR.turn(IonInjectorLayout.WINDOW_X, IonInjectorLayout.WINDOW_Y,
			IonInjectorLayout.WINDOW_Z - 0.2, facing);
		return Vec3.atLowerCornerOf(worldPosition.below()).add(local);
	}

	private void changed() {
		setChanged();
		contentsChanged = true;
	}

	// ------------------------------------------------------------------------------------------------ hands

	/**
	 * A bucket or other container pours a beam's gas or melt in; the beam's element goes into its slot; an empty hand
	 * takes the slot's feed out.
	 */
	@Override
	public InteractionResult use(Player player, InteractionHand hand) {
		if (level == null)
			return InteractionResult.PASS;
		ItemStack held = player.getItemInHand(hand);
		if (held.isEmpty()) {
			if (feed.isEmpty())
				return InteractionResult.PASS;
			if (!level.isClientSide) {
				give(player, feed);
				feed = ItemStack.EMPTY;
				level.playSound(null, worldPosition, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.5f, 1f);
				changed();
			}
			return InteractionResult.sidedSuccess(level.isClientSide);
		}
		if (!isFeed(held) && FluidUtil.getFluidHandler(held).isPresent()) {
			if (!level.isClientSide)
				FluidUtil.interactWithFluidHandler(player, hand, fluids.orElseThrow(IllegalStateException::new));
			return InteractionResult.sidedSuccess(level.isClientSide);
		}
		if (!isFeed(held) || !feed.isEmpty() && !ItemStack.isSameItemSameTags(feed, held))
			return InteractionResult.PASS;
		int room = Math.min(held.getMaxStackSize(), 64) - feed.getCount();
		if (room <= 0)
			return InteractionResult.PASS;
		if (!level.isClientSide) {
			ItemStack moved = held.split(room);
			if (feed.isEmpty())
				feed = moved;
			else
				feed.grow(moved.getCount());
			level.playSound(null, worldPosition, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.5f, 0.8f);
			changed();
		}
		return InteractionResult.sidedSuccess(level.isClientSide);
	}

	static void give(Player player, ItemStack stack) {
		if (!player.getInventory().add(stack))
			player.drop(stack, false);
	}

	// ------------------------------------------------------------------------------------------------ handlers

	public IFluidHandler fluids() {
		return fluids.orElseThrow(IllegalStateException::new);
	}

	@Override
	public <T> LazyOptional<T> formedCapability(Capability<T> cap, @Nullable Direction side) {
		if (cap == ForgeCapabilities.ITEM_HANDLER)
			return items.cast();
		if (cap == ForgeCapabilities.FLUID_HANDLER)
			return fluids.cast();
		return LazyOptional.empty();
	}

	@Nonnull
	@Override
	public <T> LazyOptional<T> getCapability(@Nonnull Capability<T> cap, @Nullable Direction side) {
		LazyOptional<T> found = formedCapability(cap, side);
		return found.isPresent() ? found : super.getCapability(cap, side);
	}

	@Override
	public void invalidateCaps() {
		super.invalidateCaps();
		items.invalidate();
		fluids.invalidate();
	}

	/** Its one slot, the feed: in only. */
	private class Slot implements IItemHandler {
		@Override
		public int getSlots() {
			return 1;
		}

		@Override
		public ItemStack getStackInSlot(int slot) {
			return feed;
		}

		@Override
		public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
			if (stack.isEmpty() || !isFeed(stack) || !feed.isEmpty() && !ItemStack.isSameItemSameTags(feed, stack))
				return stack;
			int room = Math.min(64, stack.getMaxStackSize()) - feed.getCount();
			if (room <= 0)
				return stack;
			int moved = Math.min(room, stack.getCount());
			if (!simulate) {
				feed = feed.isEmpty() ? stack.copyWithCount(moved) : feed.copyWithCount(feed.getCount() + moved);
				changed();
			}
			return moved == stack.getCount() ? ItemStack.EMPTY : stack.copyWithCount(stack.getCount() - moved);
		}

		@Override
		public ItemStack extractItem(int slot, int amount, boolean simulate) {
			return ItemStack.EMPTY;
		}

		@Override
		public int getSlotLimit(int slot) {
			return 64;
		}

		@Override
		public boolean isItemValid(int slot, ItemStack stack) {
			return isFeed(stack);
		}
	}

	/** Its tank: a beam's gas or melt in, nothing out. */
	private class Tank implements IFluidHandler {
		@Override
		public int getTanks() {
			return 1;
		}

		@Nonnull
		@Override
		public FluidStack getFluidInTank(int tank) {
			return feedTank.getFluid();
		}

		@Override
		public int getTankCapacity(int tank) {
			return FEED_TANK;
		}

		@Override
		public boolean isFluidValid(int tank, @Nonnull FluidStack stack) {
			return feedTank.isFluidValid(stack);
		}

		@Override
		public int fill(FluidStack resource, FluidAction action) {
			return feedTank.fill(resource, action);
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
	}

	// ------------------------------------------------------------------------------------------------ goggles

	@Override
	public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
		tooltip.add(CyclotronBlockEntity.line(Component.translatable("esoterra_core.goggles.ion_injector")));
		Element beam = beam();
		if (beam == null)
			tooltip.add(CyclotronBlockEntity.line(Component.translatable("esoterra_core.goggles.ion_injector.empty")
				.withStyle(ChatFormatting.GOLD)));
		else
			tooltip.add(CyclotronBlockEntity.line(Component.translatable("esoterra_core.goggles.cyclotron.beam",
				beam.displayName(), CyclotronBlockEntity.time(beamTicks())).withStyle(ChatFormatting.GRAY)));
		if (cyclotron == null)
			tooltip.add(CyclotronBlockEntity.line(Component.translatable("esoterra_core.goggles.ion_injector.alone")
				.withStyle(ChatFormatting.GOLD)));
		else if (level != null && level.getBlockEntity(cyclotron) instanceof CyclotronBlockEntity magnet)
			magnet.addStatusLine(tooltip);
		return true;
	}

	// ------------------------------------------------------------------------------------------------ saving

	@Override
	protected void write(CompoundTag tag, boolean clientPacket) {
		super.write(tag, clientPacket);
		tag.put("Feed", feed.save(new CompoundTag()));
		tag.put("FeedTank", feedTank.writeToNBT(new CompoundTag()));
		tag.putInt("Burning", burning == null ? 0 : burning.number());
		tag.putInt("BeamLeft", beamLeft);
		tag.putInt("Glow", glow);
		if (cyclotron != null)
			tag.put("Cyclotron", NbtUtils.writeBlockPos(cyclotron));
	}

	@Override
	protected void read(CompoundTag tag, boolean clientPacket) {
		super.read(tag, clientPacket);
		feed = ItemStack.of(tag.getCompound("Feed"));
		feedTank.readFromNBT(tag.getCompound("FeedTank"));
		int number = tag.getInt("Burning");
		burning = number <= 0 ? null : PeriodicTable.get(number);
		beamLeft = tag.getInt("BeamLeft");
		glow = tag.getInt("Glow");
		cyclotron = tag.contains("Cyclotron") ? NbtUtils.readBlockPos(tag.getCompound("Cyclotron")) : null;
	}

	/** What it holds goes when it does. */
	@Override
	public void destroy() {
		super.destroy();
		if (level == null || level.isClientSide || feed.isEmpty())
			return;
		Containers.dropItemStack(level, worldPosition.getX() + 0.5, worldPosition.getY() + 0.5,
			worldPosition.getZ() + 0.5, feed.copy());
		feed = ItemStack.EMPTY;
	}
}
