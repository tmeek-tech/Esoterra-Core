package com.mcremix.uv;

import javax.annotation.Nullable;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A UV Lamp in hand (0.158.0): using it switches it on and off, whatever it is pointed at, since in a cave that is
 * nearly always a wall. Sneaking and using it on a block sets it down instead, lit if it was lit. In either hand it
 * lights what its holder looks at, for everyone near to see (client/uv).
 */
public class UvLampItem extends BlockItem {
	private static final String LIT = "Lit", SINCE = "LitSince";

	public UvLampItem(Block block, Properties properties) {
		super(block, properties);
	}

	public static boolean isLit(ItemStack stack) {
		CompoundTag tag = stack.getTag();
		return tag != null && stack.getItem() instanceof UvLampItem && tag.getBoolean(LIT);
	}

	/** The game time a lit lamp was switched on at, for the flicker its vapour strikes with. */
	public static long litSince(ItemStack stack) {
		CompoundTag tag = stack.getTag();
		return tag == null ? 0 : tag.getLong(SINCE);
	}

	public static void setLit(ItemStack stack, boolean lit, long time) {
		if (lit) {
			CompoundTag tag = stack.getOrCreateTag();
			tag.putBoolean(LIT, true);
			tag.putLong(SINCE, time);
		} else {
			stack.removeTagKey(LIT);
			stack.removeTagKey(SINCE);
		}
	}

	/** The lit lamp someone holds, in either hand, or null. */
	@Nullable
	public static ItemStack litIn(LivingEntity holder) {
		for (InteractionHand hand : InteractionHand.values()) {
			ItemStack held = holder.getItemInHand(hand);
			if (isLit(held))
				return held;
		}
		return null;
	}

	@Override
	public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
		ItemStack lamp = player.getItemInHand(hand);
		boolean on = !isLit(lamp);
		if (!level.isClientSide) {
			setLit(lamp, on, level.getGameTime());
			click(level, player.getX(), player.getEyeY(), player.getZ(), on, SoundSource.PLAYERS);
		}
		return InteractionResultHolder.sidedSuccess(lamp, level.isClientSide);
	}

	static void click(Level level, double x, double y, double z, boolean on, SoundSource source) {
		level.playSound(null, x, y, z, SoundEvents.LEVER_CLICK, source, 0.3f, on ? 1.3f : 1.1f);
	}

	@Override
	public InteractionResult useOn(UseOnContext context) {
		Player player = context.getPlayer();
		if (player != null && !player.isShiftKeyDown())
			return InteractionResult.PASS;
		return super.useOn(context);
	}

	@Nullable
	@Override
	protected BlockState getPlacementState(BlockPlaceContext context) {
		BlockState state = super.getPlacementState(context);
		return state != null && isLit(context.getItemInHand()) ? state.setValue(UvLampBlock.LIT, true) : state;
	}

	/** Switching it on or off is no new item, so the hand holding it does not dip. */
	@Override
	public boolean shouldCauseReequipAnimation(ItemStack old, ItemStack now, boolean slotChanged) {
		return slotChanged || !now.is(old.getItem());
	}
}
