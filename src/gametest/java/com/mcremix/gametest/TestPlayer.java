package com.mcremix.gametest;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.mojang.authlib.GameProfile;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.stats.Stat;
import net.minecraftforge.common.util.FakePlayer;

/**
 * A survival-mode server player that is not in the world, and remembers the action-bar messages it was sent and the
 * stats it was given (which a fake player's game otherwise drops).
 */
public class TestPlayer extends FakePlayer {
	public final List<Component> actionBar = new ArrayList<>();
	public final Map<Stat<?>, Integer> stats = new HashMap<>();

	public TestPlayer(ServerLevel level) {
		super(level, new GameProfile(UUID.randomUUID(), "esoterra_core_test"));
	}

	@Override
	@SuppressWarnings("rawtypes") // as FakePlayer declares it
	public void awardStat(Stat stat, int amount) {
		stats.merge(stat, amount, Integer::sum);
	}

	@Override
	public void displayClientMessage(Component message, boolean actionBar) {
		if (actionBar)
			this.actionBar.add(message);
	}
}
