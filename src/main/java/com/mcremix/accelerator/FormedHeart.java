package com.mcremix.accelerator;

import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.util.LazyOptional;

/**
 * The block entity at the heart of one of the cyclotron's formed multiblocks (0.135.0): what every block of it hands
 * on, so a pipe, funnel, hand or pair of goggles on any of them reaches it.
 */
public interface FormedHeart {
	/** What its blocks offer pipes and funnels. */
	<T> LazyOptional<T> formedCapability(Capability<T> cap, @Nullable Direction side);

	boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking);

	/** A hand on any of its blocks. */
	InteractionResult use(Player player, InteractionHand hand);
}
