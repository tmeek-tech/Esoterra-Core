package com.mcremix.moon;

import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;

import com.mcremix.McRemix;
import com.mcremix.kiln.SteelFurnaceBlockEntity;

import it.unimi.dsi.fastutil.longs.LongLinkedOpenHashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.FireChargeItem;
import net.minecraft.world.item.FlintAndSteelItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AbstractCandleBlock;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.RedstoneTorchBlock;
import net.minecraft.world.level.block.RedstoneWallTorchBlock;
import net.minecraft.world.level.block.TntBlock;
import net.minecraft.world.level.block.TorchBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingBreatheEvent;
import net.minecraftforge.event.entity.living.LivingDrownEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * What living on the moon is like (the design, "Gravity" and "Vacuum"):
 * <ul>
 * <li>A sixth of Earth's gravity: you fall six times slower, jump about three times as high and are hurt by a fall
 * as from a sixth of its height. Items, arrows and falling blocks fall slower too (their mixins).</li>
 * <li>No air. Create's diving helmet draws on a worn backtank as it does under water, unchanged: this only says there
 * is nothing to breathe, before Create's own handler runs. Without one you run out of breath as if drowning, with no
 * bubbles, and the vacuum hurts you.</li>
 * <li>Nothing burns: torches, lanterns and lit jack o'lanterns won't place, a campfire is placed out, flint and steel
 * and fire charges strike nothing (but a Steel Furnace, which can be fed oxygen, and TNT, which carries its own),
 * fire goes out at once (BlockStateBaseMixin) and anything burning stops. Whatever is set down burning some other
 * way, lit by a dispenser or a burning arrow or landed by a rocket, goes out or drops at the end of the tick.</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = McRemix.ID)
public class MoonRules {
	private static final UUID GRAVITY_ID = UUID.fromString("8a3d6f2e-5c1b-4e7a-9f20-6b4c1d3e5a71");
	private static final AttributeModifier MOON_GRAVITY = new AttributeModifier(GRAVITY_ID, "Moon gravity",
		Moon.GRAVITY - 1, AttributeModifier.Operation.MULTIPLY_TOTAL);
	/** A jump's push on the moon against on Earth: three times as high, not five, in a heavy suit. */
	public static final double JUMP = 0.87;

	/**
	 * The moon's biome source learns the world's seed as the world loads, so a biome looked up where nothing is
	 * generated yet (as /locate does) lies where the ground will have it, from the first tick.
	 */
	@SubscribeEvent
	public static void load(LevelEvent.Load event) {
		if (event.getLevel() instanceof ServerLevel level
			&& level.getChunkSource().getGenerator() instanceof MoonChunkGenerator moon)
			moon.terrain(level.getChunkSource().randomState());
	}

	@SubscribeEvent(priority = EventPriority.HIGH)
	public static void noAir(LivingBreatheEvent event) {
		LivingEntity entity = event.getEntity();
		if (!Moon.is(entity.level()) || !needsAir(entity))
			return;
		// Create's diving helmet, next, lets a wearer breathe from a backtank with air in it
		event.setCanBreathe(false);
	}

	/** Whether this needs air at all: not the undead or the creative. */
	public static boolean needsAir(LivingEntity entity) {
		if (entity.canBreatheUnderwater())
			return false;
		return !(entity instanceof Player player && player.getAbilities().invulnerable);
	}

	/** Out of breath in a vacuum: no bubbles, and the vacuum, not water, does the harm. */
	@SubscribeEvent
	public static void suffocate(LivingDrownEvent event) {
		LivingEntity entity = event.getEntity();
		if (!Moon.is(entity.level()))
			return;
		event.setCanceled(true);
		if (!event.isDrowning())
			return;
		entity.setAirSupply(0);
		if (!entity.level().isClientSide)
			entity.hurt(Moon.vacuum(entity.level()), event.getDamageAmount());
	}

	@SubscribeEvent
	public static void tick(LivingEvent.LivingTickEvent event) {
		LivingEntity entity = event.getEntity();
		boolean moon = Moon.is(entity.level());
		AttributeInstance gravity = entity.getAttribute(ForgeMod.ENTITY_GRAVITY.get());
		if (gravity != null) {
			boolean pulled = gravity.getModifier(GRAVITY_ID) != null;
			if (moon && !pulled)
				gravity.addTransientModifier(MOON_GRAVITY);
			else if (!moon && pulled)
				gravity.removeModifier(GRAVITY_ID);
		}
		if (moon && entity.isOnFire() && !entity.isInLava())
			entity.clearFire();
	}

	@SubscribeEvent
	public static void jump(LivingEvent.LivingJumpEvent event) {
		LivingEntity entity = event.getEntity();
		if (!Moon.is(entity.level()))
			return;
		Vec3 motion = entity.getDeltaMovement();
		entity.setDeltaMovement(motion.x, motion.y * JUMP, motion.z);
	}

	@SubscribeEvent
	public static void fall(LivingFallEvent event) {
		if (Moon.is(event.getEntity().level()))
			event.setDistance(event.getDistance() * (float) Moon.GRAVITY);
	}

	/** Whether this burns with a flame, which won't on the moon. Redstone torches don't burn. */
	public static boolean flame(BlockState state) {
		if (state.getBlock() instanceof RedstoneTorchBlock || state.getBlock() instanceof RedstoneWallTorchBlock)
			return false;
		return state.getBlock() instanceof TorchBlock || state.getBlock() instanceof LanternBlock
			|| state.getBlock() instanceof BaseFireBlock || state.is(Blocks.JACK_O_LANTERN);
	}

	/** Where something was just set down burning, in each moon level, to be put out at the end of the tick. */
	private static final Map<ServerLevel, LongLinkedOpenHashSet> BURNING = new WeakHashMap<>();

	/** Whether this is burning: a torch, lantern or lit jack o'lantern, or a lit campfire or candle. Fire goes by itself. */
	static boolean burning(BlockState state) {
		if (state.getBlock() instanceof BaseFireBlock)
			return false;
		return flame(state) || (state.getBlock() instanceof CampfireBlock || state.getBlock() instanceof AbstractCandleBlock)
			&& state.hasProperty(BlockStateProperties.LIT) && state.getValue(BlockStateProperties.LIT);
	}

	/**
	 * A block was set down, however it got there (BlockStateBaseMixin): by a dispenser's flint and steel, a burning arrow
	 * or fireball, a rocket landing, a schematic. On the moon, burning, it is put out at the end of the tick, once
	 * whatever set it down is done with it: a campfire or candle goes out, a torch, lantern or jack o'lantern drops
	 * (0.46.1: only one placed or lit by hand was stopped).
	 */
	public static void placed(Level level, BlockPos pos, BlockState state) {
		if (level instanceof ServerLevel server && Moon.is(server) && burning(state))
			BURNING.computeIfAbsent(server, l -> new LongLinkedOpenHashSet()).add(pos.asLong());
	}

	@SubscribeEvent
	public static void putOut(TickEvent.LevelTickEvent event) {
		if (event.phase != TickEvent.Phase.END || !(event.level instanceof ServerLevel level))
			return;
		LongLinkedOpenHashSet queue = BURNING.get(level);
		if (queue == null || queue.isEmpty())
			return;
		long[] batch = queue.toLongArray();
		queue.clear();
		for (long at : batch) {
			BlockPos pos = BlockPos.of(at);
			BlockState state = level.isLoaded(pos) ? level.getBlockState(pos) : null;
			if (state == null || !burning(state))
				continue;
			if (flame(state))
				level.destroyBlock(pos, true);
			else
				level.setBlockAndUpdate(pos, state.setValue(BlockStateProperties.LIT, false));
		}
	}

	@SubscribeEvent
	public static void place(BlockEvent.EntityPlaceEvent event) {
		if (!(event.getLevel() instanceof Level level) || !Moon.is(level))
			return;
		BlockState state = event.getPlacedBlock();
		if (flame(state)) {
			event.setCanceled(true);
			tell(event.getEntity());
			return;
		}
		if ((state.getBlock() instanceof CampfireBlock || state.getBlock() instanceof AbstractCandleBlock)
			&& state.hasProperty(BlockStateProperties.LIT) && state.getValue(BlockStateProperties.LIT))
			level.setBlock(event.getPos(), state.setValue(BlockStateProperties.LIT, false), 3);
	}

	@SubscribeEvent
	public static void strike(PlayerInteractEvent.RightClickBlock event) {
		Level level = event.getLevel();
		if (!Moon.is(level))
			return;
		ItemStack held = event.getItemStack();
		if (!(held.getItem() instanceof FlintAndSteelItem) && !(held.getItem() instanceof FireChargeItem))
			return;
		BlockState state = level.getBlockState(event.getPos());
		if (state.getBlock() instanceof TntBlock || level.getBlockEntity(event.getPos()) instanceof SteelFurnaceBlockEntity)
			return;
		event.setCanceled(true);
		event.setCancellationResult(InteractionResult.FAIL);
		if (!level.isClientSide)
			tell(event.getEntity());
	}

	private static void tell(Entity entity) {
		if (entity instanceof Player player)
			player.displayClientMessage(Component.translatable("mcremix.moon.no_fire"), true);
	}
}
