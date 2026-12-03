package com.mcremix.kiln;

import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.BooleanSupplier;

import com.mcremix.McRemix;
import com.mcremix.moon.Moon;
import com.mcremix.registry.ModTags;
import com.simibubi.create.content.kinetics.deployer.DeployerFakePlayer;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Fire by friction (Taran, 2026-12-01: "Let players light campfires and furnaces with sticks before flint and steel").
 * A player holding use with a stick ({@code #esoterra_core:fire_sticks}) on an unlit campfire, or on a Furnace or Steel
 * Furnace with fuel in it to catch, rubs it: smoke rises, thicker as it goes, and after {@link #RUB_TICKS} of rubbing
 * it catches and the stick is used up. Letting go for longer than {@link #GAP}, or rubbing something else, starts it
 * over. Flint and steel and fire charges still light at once, and they are what a Deployer lights with: a Deployer
 * only pushes now and then, so it never rubs.
 * <p>
 * Campfires are rubbed here, before the campfire's own use; a Furnace in {@link KilnBlock#use}, where a stick is
 * otherwise fuel. New campfires go down unlit (Taran's card, CampfireBlockMixin), so each is lit this way or with
 * flint and steel. A campfire doesn't catch on the moon, where nothing burns ({@link Moon}), and a Furnace catches
 * wherever flint and steel would light it ({@link KilnBlockEntity#canLight()}): a Steel Furnace fed oxygen there too.
 */
@Mod.EventBusSubscriber(modid = McRemix.ID)
public class FireByFriction {
	/** How long a stick has to be rubbed to light a fire: three seconds. */
	public static final int RUB_TICKS = 60;
	/** Holding use rubs every 4 ticks: a longer gap than this means it was let go, and rubbing starts over. */
	public static final int GAP = 10;

	/** What each player is rubbing: where, since when, the last rub, and whether it has caught. */
	private static final Map<Player, Rubbing> RUBBING = new WeakHashMap<>();

	private record Rubbing(ResourceKey<Level> dimension, BlockPos pos, long since, long last, boolean caught) {
		boolean on(Level level, BlockPos at) {
			return dimension == level.dimension() && pos.equals(at);
		}
	}

	public static boolean isFireStick(ItemStack stack) {
		return stack.is(ModTags.Items.FIRE_STICKS);
	}

	/**
	 * Whether this player rubs a stick on a fire: not while sneaking, which takes things back out of a Furnace, and not
	 * a Deployer.
	 */
	public static boolean canRub(Player player) {
		return !player.isSecondaryUseActive() && !(player instanceof DeployerFakePlayer);
	}

	@SubscribeEvent
	public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
		Player player = event.getEntity();
		if (!isFireStick(event.getItemStack()) || !canRub(player))
			return;
		Level level = event.getLevel();
		BlockPos pos = event.getPos();
		if (!CampfireBlock.canLight(level.getBlockState(pos)) || Moon.isAirless(level))
			return;
		event.setCanceled(true);
		event.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide));
		if (level instanceof ServerLevel server)
			rub(player, event.getHand(), server, pos, event.getHitVec().getLocation(),
				() -> lightCampfire(player, server, pos));
	}

	private static boolean lightCampfire(Player player, ServerLevel level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		if (!CampfireBlock.canLight(state))
			return false;
		level.setBlock(pos, state.setValue(BlockStateProperties.LIT, true), Block.UPDATE_ALL_IMMEDIATE);
		level.gameEvent(player, GameEvent.BLOCK_CHANGE, pos);
		level.playSound(null, pos, SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 0.5f, 0.8f);
		return true;
	}

	/**
	 * Whether this click is part of the same hold of use that has just lit the fire at {@code pos}. It does nothing
	 * more, so the sticks still in hand don't go on into a Furnace's firebox as fuel.
	 */
	public static boolean stillHeldAfterLighting(Player player, Level level, BlockPos pos) {
		Rubbing rubbing = RUBBING.get(player);
		long now = level.getGameTime();
		if (rubbing == null || !rubbing.caught() || !rubbing.on(level, pos) || now - rubbing.last() > GAP)
			return false;
		RUBBING.put(player, new Rubbing(rubbing.dimension(), rubbing.pos(), rubbing.since(), now, true));
		return true;
	}

	/**
	 * One rub of the stick in {@code player}'s {@code hand} on the fire at {@code pos}, at the point clicked. Smoke
	 * rises from it, thicker the longer it has been rubbed. Once it has been rubbed for {@link #RUB_TICKS} without a
	 * break, {@code light} lights it and the stick is used up. True if it caught.
	 */
	public static boolean rub(Player player, InteractionHand hand, ServerLevel level, BlockPos pos, Vec3 at,
		BooleanSupplier light) {
		long now = level.getGameTime();
		Rubbing before = RUBBING.get(player);
		boolean going = before != null && !before.caught() && before.on(level, pos) && now - before.last() <= GAP;
		long since = going ? before.since() : now;
		float heat = Math.min(1, (now - since) / (float) RUB_TICKS);
		// from just off the face rubbed, so none of it is hidden inside the block
		Vec3 out = at.subtract(Vec3.atCenterOf(pos));
		Vec3 smoke = out.lengthSqr() < 1e-6 ? at : at.add(out.normalize().scale(.06));
		level.sendParticles(ParticleTypes.SMOKE, smoke.x, smoke.y, smoke.z, 1 + Math.round(heat * 3), .04, .02, .04, .005);
		if (heat > .5f && level.random.nextFloat() < heat - .3f)
			level.sendParticles(ParticleTypes.SMALL_FLAME, smoke.x, smoke.y, smoke.z, 1, .03, .01, .03, .002);
		level.playSound(null, pos, SoundEvents.BRUSH_GENERIC, SoundSource.PLAYERS, .4f, 1.2f + heat * .5f);

		if (now - since < RUB_TICKS || !light.getAsBoolean()) {
			RUBBING.put(player, new Rubbing(level.dimension(), pos.immutable(), since, now, false));
			return false;
		}
		RUBBING.put(player, new Rubbing(level.dimension(), pos.immutable(), since, now, true));
		if (!player.getAbilities().instabuild)
			player.getItemInHand(hand).shrink(1);
		level.sendParticles(ParticleTypes.FLAME, smoke.x, smoke.y, smoke.z, 5, .05, .03, .05, .01);
		return true;
	}
}
