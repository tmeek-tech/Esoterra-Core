package com.mcremix.lab;

import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

import com.mcremix.fluids.Chemical;
import com.mcremix.fluids.FluidHeat;
import com.mcremix.fluids.WildWater;
import com.mcremix.heat.HeatLevel;
import com.mcremix.registry.ModItems;

import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BucketPickup;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fluids.FluidActionResult;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidUtil;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandlerItem;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * A flask (Taran, 2026-11-30: flasks held with what is in them): a stoppered glass flask for up to a bucket of one
 * liquid, any amount of it, so the part-bucket cuts a bucket can't lift can be carried from piece to piece. Used on lab
 * glass, a basin, a tank or anything else that holds fluids, a flask holding something pours in what fits; if nothing
 * fits, or it holds nothing, it takes up to its fill: from a cow receiver, the cut in the flask on the side clicked,
 * whole; from other glassware, what a bucket would, in the same order. Create's spouts fill it and item drains empty it.
 * Empty, it scoops a source of a liquid up out of the world, a bucket of it, as a bucket does (Taran, 2026-11-30); it
 * never pours into the world. It is lab glass: no gas, nothing past Hot. Clicked onto an empty lab bench it stands in it,
 * holding what it holds ({@link FlaskBlock}), and an empty hand lifts it back out. Sneak and use it on nothing that holds
 * fluids to tip it out. Holding something, it stacks no more than a bucket does.
 */
public class FlaskItem extends BlockItem {
	public static final int CAPACITY = 1000;
	public static final int STACK = 16;
	private static final String FLUID = "Fluid";
	@Nullable
	private String descriptionId;

	public FlaskItem(Block block, Properties properties) {
		super(block, properties.stacksTo(STACK));
	}

	/** Named as the item it was before it stood in benches, not as its block. */
	@Override
	public String getDescriptionId() {
		if (descriptionId == null)
			descriptionId = Util.makeDescriptionId("item", ForgeRegistries.ITEMS.getKey(this));
		return descriptionId;
	}

	/** What a flask holds, or nothing. */
	public static FluidStack contents(ItemStack stack) {
		CompoundTag tag = stack.getTag();
		return tag != null && tag.contains(FLUID, Tag.TAG_COMPOUND)
			? FluidStack.loadFluidStackFromNBT(tag.getCompound(FLUID)) : FluidStack.EMPTY;
	}

	/** Fills a flask with {@code fluid}, or empties it: an empty flask keeps no tag, so it stacks with new ones. */
	public static void setContents(ItemStack stack, FluidStack fluid) {
		if (fluid.isEmpty())
			stack.removeTagKey(FLUID);
		else
			stack.getOrCreateTag().put(FLUID, fluid.writeToNBT(new CompoundTag()));
	}

	/** A flask holding {@code fluid}. */
	public static ItemStack of(FluidStack fluid) {
		ItemStack stack = ModItems.FLASK.asStack();
		setContents(stack, fluid);
		return stack;
	}

	/** Whether a flask holds {@code fluid}: a liquid, no hotter than Hot, as lab glass takes. */
	public static boolean takes(FluidStack fluid) {
		return !fluid.isEmpty() && !Chemical.isGas(fluid) && HeatLevel.HOT.isAtLeast(FluidHeat.of(fluid));
	}

	@Override
	public int getMaxStackSize(ItemStack stack) {
		return contents(stack).isEmpty() ? STACK : 1;
	}

	@Override
	public Component getName(ItemStack stack) {
		FluidStack fluid = contents(stack);
		return fluid.isEmpty() ? super.getName(stack)
			: Component.translatable(getDescriptionId() + ".filled", fluid.getDisplayName());
	}

	@Override
	public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
		FluidStack fluid = contents(stack);
		tooltip.add((fluid.isEmpty() ? Component.translatable("mcremix.flask.empty", CAPACITY)
			: Component.translatable("mcremix.flask.holds", fluid.getDisplayName(), fluid.getAmount(), CAPACITY))
			.withStyle(ChatFormatting.GRAY));
	}

	// ------------------------------------------------------------------------------------------------ by hand

	/**
	 * Pours what the flask in {@code hand} holds into {@code handler}, as much as it takes, and says whether any went;
	 * false for anything but a flask holding something.
	 */
	public static boolean pour(Player player, InteractionHand hand, IFluidHandler handler) {
		ItemStack held = player.getItemInHand(hand);
		if (!(held.getItem() instanceof FlaskItem) || contents(held).isEmpty())
			return false;
		return player.getCapability(ForgeCapabilities.ITEM_HANDLER).map(inventory -> {
			FluidActionResult result = FluidUtil.tryEmptyContainerAndStow(held, handler, inventory, Integer.MAX_VALUE,
				player, true);
			if (!result.isSuccess())
				return false;
			player.setItemInHand(hand, result.getResult());
			return true;
		}).orElse(false);
	}

	/** A flask used on {@code handler}: it pours in what fits, or failing that, takes up to its fill. */
	public static boolean pourOrTake(Player player, InteractionHand hand, IFluidHandler handler) {
		return pour(player, hand, handler) || FluidUtil.interactWithFluidHandler(player, hand, handler);
	}

	/**
	 * Used on anything holding fluids but lab glass, a flask holding something pours before the block has its turn, so a
	 * basin or tank takes what fits, as lab glass does, rather than as it handles buckets (Create's take a container's
	 * whole fill or none, and failing that fill it). Nothing poured, the block takes from it by its own rules, as an item
	 * drain, which takes nothing in by pipe, still empties it whole. Lab glass handles a flask itself
	 * ({@link LabGlass#useContainer}, a cow receiver its flasks).
	 */
	@Override
	public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
		Player player = context.getPlayer();
		Level level = context.getLevel();
		if (player == null || level.isClientSide
			|| level.getBlockState(context.getClickedPos()).getBlock() instanceof LabGlassBlock)
			return InteractionResult.PASS;
		return target(context).filter(handler -> pour(player, context.getHand(), handler)).isPresent()
			? InteractionResult.SUCCESS : InteractionResult.PASS;
	}

	/**
	 * Used on anything holding fluids that did not take it itself, or sneaking on lab glass: it pours or takes through
	 * the side clicked, as a pipe there would. Nothing it can do there tips it out: that takes nothing in reach. Clicked
	 * onto an empty lab bench, it goes into it; on anything else it passes, so an empty one can scoop up the water the
	 * click went through ({@link #use}).
	 */
	@Override
	public InteractionResult useOn(UseOnContext context) {
		Player player = context.getPlayer();
		Optional<IFluidHandler> target = target(context);
		if (target.isEmpty())
			return intoBench(context) ? super.useOn(context) : InteractionResult.PASS;
		if (player == null)
			return InteractionResult.PASS;
		if (context.getLevel().isClientSide)
			return InteractionResult.SUCCESS;
		return pourOrTake(player, context.getHand(), target.get()) ? InteractionResult.CONSUME : InteractionResult.FAIL;
	}

	/** Whether a flask used here goes into an empty lab bench: the one clicked, or the one off the side clicked. */
	private static boolean intoBench(UseOnContext context) {
		BlockPos at = new BlockPlaceContext(context).getClickedPos();
		return context.getLevel().getBlockState(at).getBlock() instanceof LabBenchBlock;
	}

	/** Set into a bench, it holds what the flask held. */
	@Override
	protected boolean updateCustomBlockEntityTag(BlockPos pos, Level level, @Nullable Player player, ItemStack stack,
		BlockState state) {
		FluidStack fluid = contents(stack);
		if (fluid.isEmpty() || !(level.getBlockEntity(pos) instanceof FlaskBlockEntity flask))
			return false;
		flask.setFluid(fluid);
		return true;
	}

	/** What holds fluids through the side clicked, if anything does. */
	private static Optional<IFluidHandler> target(UseOnContext context) {
		BlockEntity be = context.getLevel().getBlockEntity(context.getClickedPos());
		return be == null ? Optional.empty()
			: be.getCapability(ForgeCapabilities.FLUID_HANDLER, context.getClickedFace()).resolve();
	}

	/**
	 * Used on nothing that holds fluids: empty, it scoops up the liquid it is pointed at; sneaking, a flask holding
	 * something is tipped out, splashing at the player's feet.
	 */
	@Override
	public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (contents(stack).isEmpty())
			return scoop(level, player, hand, stack);
		if (!player.isShiftKeyDown())
			return InteractionResultHolder.pass(stack);
		if (level instanceof ServerLevel server) {
			Vec3 at = player.getEyePosition().add(player.getLookAngle().scale(0.6)).subtract(0, 0.4, 0);
			server.sendParticles(ParticleTypes.SPLASH, at.x, at.y, at.z, 12, 0.15, 0.1, 0.15, 0.05);
			level.playSound(null, player.blockPosition(), SoundEvents.BUCKET_EMPTY, SoundSource.PLAYERS, 0.6f, 1.4f);
			if (!player.getAbilities().instabuild)
				setContents(stack, FluidStack.EMPTY);
		}
		return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
	}

	/**
	 * An empty flask, one off its stack, scoops up a source of liquid it is pointed at, a bucket of it, as a bucket does
	 * (Taran, 2026-11-30: "Flasks should also be able to pick up fluids like a bucket"): water out of a waterlogged block
	 * too, salt water from the sea and cold water where it snows ({@link WildWater}), lava, which is Hot, and nothing a
	 * flask doesn't hold, as molten metal.
	 */
	private InteractionResultHolder<ItemStack> scoop(Level level, Player player, InteractionHand hand, ItemStack stack) {
		BlockHitResult hit = getPlayerPOVHitResult(level, player, ClipContext.Fluid.SOURCE_ONLY);
		if (hit.getType() != HitResult.Type.BLOCK)
			return InteractionResultHolder.pass(stack);
		BlockPos pos = hit.getBlockPos();
		Direction side = hit.getDirection();
		BlockState state = level.getBlockState(pos);
		FluidState source = level.getFluidState(pos);
		// a liquid with no bucket of its own would be taken away with nothing to show for it
		if (!source.isSource() || source.getType().getBucket() == Items.AIR
			|| !(state.getBlock() instanceof BucketPickup pickup))
			return InteractionResultHolder.pass(stack);
		FluidStack fluid = WildWater.drawn(level, pos, new FluidStack(source.getType(), CAPACITY));
		if (!takes(fluid))
			return InteractionResultHolder.pass(stack);
		if (!level.mayInteract(player, pos) || !player.mayUseItemAt(pos.relative(side), side, stack))
			return InteractionResultHolder.fail(stack);
		if (pickup.pickupBlock(level, pos, state).isEmpty())
			return InteractionResultHolder.pass(stack);
		pickup.getPickupSound(state).ifPresent(sound -> player.playSound(sound, 1, 1));
		player.awardStat(Stats.ITEM_USED.get(this));
		level.gameEvent(player, GameEvent.FLUID_PICKUP, pos);
		return InteractionResultHolder.sidedSuccess(ItemUtils.createFilledResult(stack, player, of(fluid)),
			level.isClientSide);
	}

	// ------------------------------------------------------------------------------------------------ as a container

	@Override
	public ICapabilityProvider initCapabilities(ItemStack stack, @Nullable CompoundTag nbt) {
		return new Handler(stack);
	}

	/**
	 * The flask as a fluid container, one tank of {@link #CAPACITY}. A stack of empty flasks is filled one at a time:
	 * Forge and Create each split one off first, and a stack of several is never changed at once, or each would be
	 * filled.
	 */
	private static class Handler implements IFluidHandlerItem, ICapabilityProvider {
		private final ItemStack container;
		private final LazyOptional<IFluidHandlerItem> holder = LazyOptional.of(() -> this);

		Handler(ItemStack container) {
			this.container = container;
		}

		@Nonnull
		@Override
		public ItemStack getContainer() {
			return container;
		}

		@Override
		public int getTanks() {
			return 1;
		}

		@Nonnull
		@Override
		public FluidStack getFluidInTank(int tank) {
			return contents(container);
		}

		@Override
		public int getTankCapacity(int tank) {
			return CAPACITY;
		}

		@Override
		public boolean isFluidValid(int tank, @Nonnull FluidStack stack) {
			return takes(stack);
		}

		@Override
		public int fill(FluidStack resource, FluidAction action) {
			if (action.execute() && container.getCount() != 1 || !takes(resource))
				return 0;
			FluidStack held = contents(container);
			if (!held.isEmpty() && !held.isFluidEqual(resource))
				return 0;
			int amount = Math.min(resource.getAmount(), CAPACITY - held.getAmount());
			if (amount <= 0)
				return 0;
			if (action.execute())
				setContents(container, new FluidStack(resource, held.getAmount() + amount));
			return amount;
		}

		@Nonnull
		@Override
		public FluidStack drain(FluidStack resource, FluidAction action) {
			if (resource.isEmpty() || !resource.isFluidEqual(contents(container)))
				return FluidStack.EMPTY;
			return drain(resource.getAmount(), action);
		}

		@Nonnull
		@Override
		public FluidStack drain(int maxDrain, FluidAction action) {
			FluidStack held = contents(container);
			if (action.execute() && container.getCount() != 1 || held.isEmpty() || maxDrain <= 0)
				return FluidStack.EMPTY;
			int amount = Math.min(maxDrain, held.getAmount());
			if (action.execute())
				setContents(container, amount == held.getAmount() ? FluidStack.EMPTY
					: new FluidStack(held, held.getAmount() - amount));
			return new FluidStack(held, amount);
		}

		@Nonnull
		@Override
		public <T> LazyOptional<T> getCapability(@Nonnull Capability<T> cap, @Nullable Direction side) {
			return ForgeCapabilities.FLUID_HANDLER_ITEM.orEmpty(cap, holder);
		}
	}

	// ------------------------------------------------------------------------------------------------ client

	/** Drawn as a glass flask with what it holds inside, as deep as its share of a bucket. */
	@Override
	@OnlyIn(Dist.CLIENT)
	public void initializeClient(Consumer<IClientItemExtensions> consumer) {
		consumer.accept(com.mcremix.client.LabGlassItemRenderer.extensions(this));
	}
}
