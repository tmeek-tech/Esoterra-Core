package com.mcremix.lantern;

import com.mcremix.McRemix;
import com.mcremix.config.RemixConfig;
import com.mcremix.registry.ModBlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraftforge.common.ToolActions;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Lanterns go down unlit and the world makes them unlit (Taran, 2026-12-14; config {@code unlitLanterns}): a player or
 * Deployer placing a lantern or soul lantern sets down its {@link UnlitLanternBlock} (LanternBlockMixin), and so does
 * every feature or structure that generates one (WorldGenRegionMixin, and RuinProcessor for village pieces placed by
 * command), Tectonic's river lanterns among them. A lit one is the vanilla block; a shovel puts it out (Taran's card).
 */
@Mod.EventBusSubscriber(modid = McRemix.ID)
public class Lanterns {

	public static boolean enabled() {
		return RemixConfig.get(RemixConfig.UNLIT_LANTERNS);
	}

	/** The unlit kind of a lit vanilla lantern or soul lantern, or null for anything else. */
	public static Block unlitOf(Block block) {
		if (block == Blocks.LANTERN)
			return ModBlocks.UNLIT_LANTERN.get();
		if (block == Blocks.SOUL_LANTERN)
			return ModBlocks.UNLIT_SOUL_LANTERN.get();
		return null;
	}

	/** {@code state} unlit, if it is a lit vanilla lantern; otherwise {@code state} itself. */
	public static BlockState unlit(BlockState state) {
		Block unlit = unlitOf(state.getBlock());
		return unlit == null ? state : unlit.withPropertiesOf(state);
	}

	/** Whether a flame can catch in this lantern: not under water, nor where there is no air. */
	public static boolean canLight(Level level, BlockState state) {
		return !state.getValue(LanternBlock.WATERLOGGED) && !UnlitLanternBlock.airless(level);
	}

	/** Lights the unlit lantern at {@code pos}; false if there is none there to light. */
	public static boolean light(Player player, ServerLevel level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		if (!(state.getBlock() instanceof UnlitLanternBlock unlit) || !canLight(level, state))
			return false;
		level.setBlock(pos, unlit.lit().withPropertiesOf(state), Block.UPDATE_ALL_IMMEDIATE);
		level.gameEvent(player, GameEvent.BLOCK_CHANGE, pos);
		level.playSound(null, pos, SoundEvents.FLINTANDSTEEL_USE, SoundSource.BLOCKS, 0.8f,
			level.random.nextFloat() * 0.4f + 0.8f);
		return true;
	}

	/** A shovel puts a lit lantern out, as it does a campfire or a Furnace. */
	@SubscribeEvent
	public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
		if (!enabled() || !event.getItemStack().canPerformAction(ToolActions.SHOVEL_DIG))
			return;
		Level level = event.getLevel();
		BlockPos pos = event.getPos();
		BlockState state = level.getBlockState(pos);
		BlockState out = unlit(state);
		if (out == state)
			return;
		event.setCanceled(true);
		event.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide));
		if (!(level instanceof ServerLevel server))
			return;
		server.setBlock(pos, out, Block.UPDATE_ALL_IMMEDIATE);
		server.gameEvent(event.getEntity(), GameEvent.BLOCK_CHANGE, pos);
		server.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.4f, 1.6f);
		boolean hanging = state.getValue(LanternBlock.HANGING);
		server.sendParticles(ParticleTypes.SMOKE, pos.getX() + .5, pos.getY() + (hanging ? .45 : .35), pos.getZ() + .5,
			4, .06, .05, .06, .005);
		Player player = event.getEntity();
		if (!player.getAbilities().instabuild)
			event.getItemStack().hurtAndBreak(1, player, p -> p.broadcastBreakEvent(event.getHand()));
	}
}
