package com.mcremix.kiln;

import com.mcremix.McRemix;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.entity.CampfireBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.event.level.SleepFinishedTimeEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Campfires burn out (Taran, 2026-12-17: "make campfires go out after about half a Minecraft day and sleeping puts out
 * campfires"). A lit campfire, soul or not, burns {@link #BURN_TICKS} (half a day) from when it was lit, then goes out
 * on its own, keeping whatever is cooking on it. A log on a lit one adds {@link #LOG_TICKS} (a quarter day), up to
 * {@link #MOST_BANKED} still to burn. Sleeping through the night puts out every campfire lit before it, loaded or not:
 * one in a chunk that wasn't loaded goes out when it next is. A campfire built into a village or any other structure
 * generates cold (Taran's card), as its lanterns do. A Bellows blowing on one burns it twice as fast ({@link #blown}), as it cooks twice as fast.
 * <p>
 * The clock is game time, which runs on whether a chunk is loaded or not, so a campfire left behind has burnt out when
 * its owner comes back. The burning itself is kept by {@link com.mcremix.mixin.CampfireBlockEntityMixin}.
 */
@Mod.EventBusSubscriber(modid = McRemix.ID)
public final class CampfireBurnout {
	/** Half a Minecraft day. */
	public static final int BURN_TICKS = 12000;
	/** What a log adds: a quarter day. */
	public static final int LOG_TICKS = 6000;
	/** The most a campfire can have still to burn: a full day. */
	public static final int MOST_BANKED = 24000;
	/** A campfire's clock while it is unlit, or lit and not yet ticked since. */
	public static final long UNSET = Long.MIN_VALUE;

	private CampfireBurnout() {}

	/** What a campfire block entity keeps of its burning, added by its mixin. */
	public interface Burning {
		/** The game time it was lit, or {@link #UNSET} while unlit or not yet ticked since. */
		long esoterra_core$litAt();

		/** The game time it burns out, or {@link #UNSET} while unlit. */
		long esoterra_core$burnsOutAt();

		void esoterra_core$setBurning(long litAt, long burnsOutAt);
	}

	/** {@code state} cold if it is a lit campfire, as the world generates it; otherwise {@code state} itself. */
	public static BlockState cold(BlockState state) {
		return state.getBlock() instanceof CampfireBlock && state.getValue(CampfireBlock.LIT)
			? state.setValue(CampfireBlock.LIT, false) : state;
	}

	/** One lit tick of {@code campfire}, before it cooks: true if it has burnt out, and then it is out. */
	public static boolean burnTick(Level level, BlockPos pos, BlockState state, CampfireBlockEntity campfire) {
		if (!(level instanceof ServerLevel server) || !(campfire instanceof Burning burning))
			return false;
		BlockState current = level.getBlockState(pos);
		if (!current.hasProperty(CampfireBlock.LIT) || !current.getValue(CampfireBlock.LIT))
			return true; // gone out already this tick
		long now = level.getGameTime();
		if (burning.esoterra_core$litAt() == UNSET) {
			burning.esoterra_core$setBurning(now, now + BURN_TICKS);
			campfire.setChanged();
			return false;
		}
		if (now < burning.esoterra_core$burnsOutAt() && burning.esoterra_core$litAt() >= Sleeps.of(server).lastSleep)
			return false;
		burnOut(server, pos, state);
		return true;
	}

	/** One unlit tick: whatever lights it next starts a fresh half day. */
	public static void coldTick(CampfireBlockEntity campfire) {
		if (campfire instanceof Burning burning && burning.esoterra_core$litAt() != UNSET) {
			burning.esoterra_core$setBurning(UNSET, UNSET);
			campfire.setChanged();
		}
	}

	/** A Bellows' extra tick of {@code campfire}: it burns down a tick more. */
	public static void blown(CampfireBlockEntity campfire) {
		if (campfire instanceof Burning burning && burning.esoterra_core$burnsOutAt() != UNSET) {
			burning.esoterra_core$setBurning(burning.esoterra_core$litAt(), burning.esoterra_core$burnsOutAt() - 1);
			campfire.setChanged();
		}
	}

	/** Ticks {@code campfire} still has to burn, or -1 if it isn't burning (or hasn't ticked since being lit). */
	public static long ticksLeft(Level level, CampfireBlockEntity campfire) {
		if (!(campfire instanceof Burning burning) || burning.esoterra_core$burnsOutAt() == UNSET)
			return -1;
		return Math.max(0, burning.esoterra_core$burnsOutAt() - level.getGameTime());
	}

	/** It goes out quietly, its food staying on it, as a fire does that has burnt its wood. */
	private static void burnOut(ServerLevel level, BlockPos pos, BlockState state) {
		level.setBlock(pos, state.setValue(CampfireBlock.LIT, false), Block.UPDATE_ALL);
		level.gameEvent(null, GameEvent.BLOCK_CHANGE, pos);
		level.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.25f, 1.4f);
		level.sendParticles(ParticleTypes.SMOKE, pos.getX() + .5, pos.getY() + .4, pos.getZ() + .5, 8, .2, .1, .2, .01);
	}

	/**
	 * A log used on a lit campfire, by hand or from a Deployer: it adds a quarter day, up to a full day still to burn,
	 * and is used up. Null if this isn't a log on a lit campfire, so the campfire's own use goes on.
	 */
	public static InteractionResult addLog(BlockState state, Level level, BlockPos pos, Player player,
		InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (!state.getValue(CampfireBlock.LIT) || !stack.is(ItemTags.LOGS_THAT_BURN))
			return null;
		if (level.isClientSide)
			return InteractionResult.SUCCESS;
		if (!(level.getBlockEntity(pos) instanceof CampfireBlockEntity campfire)
			|| !(campfire instanceof Burning burning))
			return null;
		long now = level.getGameTime();
		long litAt = burning.esoterra_core$litAt() == UNSET ? now : burning.esoterra_core$litAt();
		long out = burning.esoterra_core$burnsOutAt() == UNSET ? now + BURN_TICKS
			: burning.esoterra_core$burnsOutAt();
		if (out - now > MOST_BANKED - LOG_TICKS)
			return InteractionResult.CONSUME; // as much wood as it will take
		burning.esoterra_core$setBurning(litAt, out + LOG_TICKS);
		campfire.setChanged();
		if (!player.getAbilities().instabuild)
			stack.shrink(1);
		level.playSound(null, pos, SoundEvents.WOOD_PLACE, SoundSource.BLOCKS, 0.8f, 0.9f);
		level.playSound(null, pos, SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 0.25f, 1.6f);
		if (level instanceof ServerLevel server)
			server.sendParticles(ParticleTypes.FLAME, pos.getX() + .5, pos.getY() + .5, pos.getZ() + .5, 6, .2, .1, .2,
				.01);
		level.gameEvent(player, GameEvent.BLOCK_CHANGE, pos);
		return InteractionResult.CONSUME;
	}

	/** A night slept through puts out every campfire lit before it. */
	@SubscribeEvent(priority = EventPriority.LOWEST)
	public static void onSleepFinished(SleepFinishedTimeEvent event) {
		if (event.getLevel() instanceof ServerLevel level)
			Sleeps.of(level).slept(level.getGameTime());
	}

	/** When a night was last slept through, kept with the overworld, game time being one clock for every dimension. */
	public static final class Sleeps extends SavedData {
		public static final String NAME = McRemix.ID + "_sleeps";
		long lastSleep = Long.MIN_VALUE;

		public static Sleeps of(ServerLevel level) {
			return level.getServer().overworld().getDataStorage().computeIfAbsent(Sleeps::load, Sleeps::new, NAME);
		}

		/**
		 * Campfires lit before {@code time} are out. One lit the same tick as the night is slept counts as lit after
		 * it.
		 */
		public void slept(long time) {
			lastSleep = time;
			setDirty();
		}

		static Sleeps load(CompoundTag tag) {
			Sleeps sleeps = new Sleeps();
			if (tag.contains("last_sleep"))
				sleeps.lastSleep = tag.getLong("last_sleep");
			return sleeps;
		}

		@Override
		public CompoundTag save(CompoundTag tag) {
			tag.putLong("last_sleep", lastSleep);
			return tag;
		}
	}
}
