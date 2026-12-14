package com.mcremix.lantern;

import java.util.function.Supplier;

import com.mcremix.kiln.FireByFriction;
import com.mcremix.moon.Moon;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * A lantern that has not been lit (Taran, 2026-12-14): every lantern and soul lantern goes down as one of these, and
 * every one the world generates is one ({@link Lanterns}). It is the lantern in every way but its light. A stick rubbed
 * on it ({@link FireByFriction}), flint and steel or a fire charge lights it, turning it into the vanilla lantern it
 * stands for; a shovel puts that out again. It breaks into, and picks as, the lantern's own item.
 */
public class UnlitLanternBlock extends LanternBlock {
	private final Supplier<Block> lit;

	public UnlitLanternBlock(Properties properties, Supplier<Block> lit) {
		super(properties);
		this.lit = lit;
	}

	/** The vanilla lantern this is the unlit kind of. */
	public Block lit() {
		return lit.get();
	}

	@Override
	public ItemStack getCloneItemStack(BlockGetter level, BlockPos pos, BlockState state) {
		return new ItemStack(lit());
	}

	@Override
	public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
		BlockHitResult hit) {
		ItemStack held = player.getItemInHand(hand);
		boolean flint = held.is(Items.FLINT_AND_STEEL), charge = held.is(Items.FIRE_CHARGE);
		boolean stick = FireByFriction.isFireStick(held) && FireByFriction.canRub(player);
		if (!flint && !charge && !stick)
			return InteractionResult.PASS;
		// nothing catches under water or where there is no air
		if (!Lanterns.canLight(level, state))
			return InteractionResult.PASS;
		if (!(level instanceof ServerLevel server))
			return InteractionResult.SUCCESS;
		if (stick) {
			FireByFriction.rub(player, hand, server, pos, hit.getLocation(), () -> Lanterns.light(player, server, pos));
			return InteractionResult.CONSUME;
		}
		if (!Lanterns.light(player, server, pos))
			return InteractionResult.PASS;
		if (!player.getAbilities().instabuild) {
			if (flint)
				held.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(hand));
			else
				held.shrink(1);
		}
		return InteractionResult.CONSUME;
	}

	/** Whether {@code level} has no air for a flame, as on the moon. */
	static boolean airless(Level level) {
		return Moon.isAirless(level);
	}
}
