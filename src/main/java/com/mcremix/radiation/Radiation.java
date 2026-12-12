package com.mcremix.radiation;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

import javax.annotation.Nullable;

import com.mcremix.McRemix;
import com.mcremix.registry.ModUranium;
import com.mcremix.uranium.LeadPigBlockEntity;
import com.mcremix.pile.FuelChannelBlockEntity;
import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.Container;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.ContainerEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.items.IItemHandler;

/**
 * Radiation (0.131.0, the element goal's ninth stage). Everything radioactive near a player gives them a dose a second
 * ({@link Radioactivity}): what they carry in full, and everything else falling off with the square of its distance in
 * blocks and cut by each block between (card 91), lead to a fiftieth, water to a quarter, stone, brick and metal
 * (whatever a pickaxe mines) by half, and earth, wood, glass and the rest by a fifth. Air and whatever is not a full
 * block let it by. Radon breathed in a cloud of it adds its own ({@link #inhale}), and so does the still air of
 * a cave within a few blocks of bare uranium ore, which nothing clears (card 93, Taran's pick, {@link #RADON}).
 *
 * <p>It builds up in them as powder snow's cold does, only slower (Taran, 2026-12-12): a haze creeping in from the edges
 * of their sight ({@link com.mcremix.client.RadiationOverlay}), built by the dose and settling by half every minute and
 * a half, so it never fills from what it cannot outpace: a radium bead in a pocket fills it in about three minutes, a
 * vein of pitchblende only clouds the edges. Fully built up it hurts them half a heart a second, through any armour,
 * until they get away. Death clears it.
 *
 * <p>A Radiation Counter clicks a thousand times a second for each dose a second where it is, on top of a third of a
 * click a second from the rock and the sky (ten times that on the moon): a counter clicking past about 770 times a
 * second, near the right of its dial, means whoever stays there fills up.
 */
@Mod.EventBusSubscriber(modid = McRemix.ID)
public final class Radiation {
	/** Clicks a second on a counter for each dose a second where it is. */
	public static final double CLICKS_PER_DOSE = 1000;
	/** Clicks a second with nothing radioactive near: the rock's own and the sky's rays. */
	public static final double BACKGROUND = 0.3;
	/** On the moon, with no air overhead to stop the sky's rays, ten times that. */
	public static final double MOON_BACKGROUND = 3;
	/** How much it builds up when full: the haze at its thickest, and hurting. */
	public static final double FULL = 100;
	/** Seconds for half of what has built up to settle again (card 102). */
	public static final double SETTLE = 90;
	/** What is left of it after a second. */
	public static final double FADE = Math.pow(0.5, 1 / SETTLE);
	/** How much a second of a dose a second builds up: so it fills from a steady 0.77 or more. */
	public static final double GAIN = 1;
	/** Health a second it costs while full. */
	public static final float HURTS = 1;
	/** What a Lead Pig lets out of what it holds (card 92). */
	public static final double LEAD_PIG = 0.01;
	/** How far away entities and block entities are counted, in blocks: at that distance a source gives a 256th. */
	public static final double REACH = 16;
	/** How far away radioactive blocks are counted. */
	public static final int BLOCK_REACH = 10;
	/** The most item slots read of any one inventory, so a vast storage network costs nothing. */
	static final int MOST_SLOTS = 256;

	/**
	 * Blocks whose radon seeps into still air beside them, the sky never reaching it: a cave's, a cellar's. Within
	 * {@link #RADON_REACH} blocks it gives whoever breathes it {@link #RADON} times what the block itself gives a block
	 * away, however much stands between (card 93).
	 */
	public static final TagKey<Block> SEEPS_RADON = TagKey.create(Registries.BLOCK, McRemix.asResource("seeps_radon"));
	public static final double RADON = 2.5, RADON_REACH = 4;

	/** Lead, which stops all but a fiftieth: its blocks and Lead Pigs. */
	public static final TagKey<Block> LEAD = TagKey.create(Registries.BLOCK, McRemix.asResource("lead_shielding"));
	public static final double LEAD_STOPS = 0.02, WATER_STOPS = 0.25, ROCK_STOPS = 0.5, SOFT_STOPS = 0.8;

	static final String BUILT_UP = McRemix.ID + ":radiation";
	/** Radon breathed in since each player's last second, as a dose a second. */
	private static final Map<Player, Double> INHALED = Collections.synchronizedMap(new WeakHashMap<>());

	private Radiation() {}

	// ------------------------------------------------------------------ each player, once a second

	@SubscribeEvent
	public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
		if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)
			|| !(player.level() instanceof ServerLevel level))
			return;
		// spread over the second, a player at a time
		if ((player.tickCount + player.getId()) % 20 != 0)
			return;
		double rate = rateAt(level, centre(player), player) + takeInhaled(player);
		double built = expose(player, rate);
		RadiationNetwork.send(player, (float) rate, (float) (built / FULL));
	}

	/** Where a player takes their dose: their chest. */
	public static Vec3 centre(Entity e) {
		return e.position().add(0, e.getBbHeight() * 0.55, 0);
	}

	/**
	 * A second of a dose of {@code rate}: what has built up settles a little and builds by it, up to full, which hurts.
	 * Returns how much has built up now.
	 */
	public static double expose(Player player, double rate) {
		if (player.isCreative() || player.isSpectator())
			rate = 0;
		double built = Math.min(FULL, builtUp(player) * FADE + rate * GAIN);
		if (built < 0.05)
			built = 0;
		setBuiltUp(player, built);
		if (built >= FULL && player.isAlive())
			player.hurt(damage(player.level()), HURTS);
		return built;
	}

	/** How much radiation has built up in a player, 0 to {@link #FULL}. */
	public static double builtUp(Player player) {
		return player.getPersistentData().getDouble(BUILT_UP);
	}

	public static void setBuiltUp(Player player, double built) {
		player.getPersistentData().putDouble(BUILT_UP, Mth.clamp(built, 0, FULL));
	}

	/** Radon breathed in this second, as a dose a second ({@link com.mcremix.fluids.RadonCloud}). */
	public static void inhale(Player player, double rate) {
		INHALED.merge(player, rate, Double::sum);
	}

	private static double takeInhaled(Player player) {
		Double rate = INHALED.remove(player);
		return rate == null ? 0 : rate;
	}

	/** Radiation's damage, which no armour stops. */
	public static DamageSource damage(Level level) {
		return new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE)
			.getHolderOrThrow(ModUranium.RADIATION_DAMAGE));
	}

	// ------------------------------------------------------------------ the dose a second somewhere

	/**
	 * The dose a second at {@code at}, from everything radioactive in reach: what {@code self} carries, if anything,
	 * in full; entities and what they carry, block entities and what they hold, and radioactive blocks, each by the
	 * square of its distance and cut by what lies between.
	 */
	public static double rateAt(ServerLevel level, Vec3 at, @Nullable Entity self) {
		double rate = 0;
		if (self instanceof Player player)
			rate += carried(player.getInventory());
		AABB reach = new AABB(at, at).inflate(REACH);
		for (Entity e : level.getEntities((Entity) null, reach, e -> e != self && e.isAlive())) {
			double activity = carriedBy(e);
			if (activity > 0)
				rate += from(level, centre(e), at, activity);
		}
		rate += held(level, at);
		rate += blocks(level, at, caveAir(level, at, self));
		return rate;
	}

	/** Whether the air at {@code at} is still enough to hold radon, and breathed: under no sky, and not under water. */
	static boolean caveAir(ServerLevel level, Vec3 at, @Nullable Entity self) {
		if (self instanceof LivingEntity living && living.isUnderWater())
			return false;
		return !level.canSeeSky(BlockPos.containing(at));
	}

	/** What an inventory holds, all of it. */
	static double carried(Container inventory) {
		double activity = 0;
		int slots = Math.min(inventory.getContainerSize(), MOST_SLOTS);
		for (int i = 0; i < slots; i++)
			activity += Radioactivity.of(inventory.getItem(i));
		return activity;
	}

	static double carried(IItemHandler inventory) {
		double activity = 0;
		int slots = Math.min(inventory.getSlots(), MOST_SLOTS);
		for (int i = 0; i < slots; i++)
			activity += Radioactivity.of(inventory.getStackInSlot(i));
		return activity;
	}

	/** What an entity is or carries: a dropped stack, a player's pockets, a cart's chest, a framed item. */
	static double carriedBy(Entity e) {
		if (e instanceof ItemEntity item)
			return Radioactivity.of(item.getItem());
		if (e instanceof Player player)
			return player.isSpectator() ? 0 : carried(player.getInventory());
		if (e instanceof ContainerEntity && e instanceof Container container)
			return carried(container);
		if (e instanceof ItemFrame frame)
			return Radioactivity.of(frame.getItem());
		return 0;
	}

	/** Everything the block entities in reach hold: their items and their fluids, each inventory once. */
	static double held(ServerLevel level, Vec3 at) {
		double rate = 0;
		Set<Object> seen = Collections.newSetFromMap(new IdentityHashMap<>());
		int minX = SectionPos.blockToSectionCoord(at.x - REACH), maxX = SectionPos.blockToSectionCoord(at.x + REACH);
		int minZ = SectionPos.blockToSectionCoord(at.z - REACH), maxZ = SectionPos.blockToSectionCoord(at.z + REACH);
		double reach2 = REACH * REACH;
		for (int cx = minX; cx <= maxX; cx++)
			for (int cz = minZ; cz <= maxZ; cz++) {
				LevelChunk chunk = level.getChunkSource().getChunkNow(cx, cz);
				if (chunk == null)
					continue;
				for (BlockEntity be : chunk.getBlockEntities().values()) {
					if (be.isRemoved())
						continue;
					BlockEntity source = be;
					Vec3 centre = Vec3.atCenterOf(be.getBlockPos());
					if (be instanceof FluidTankBlockEntity tank) {
						// a tank of many blocks holds its fluid all through it, its middle the place it gives from
						FluidTankBlockEntity controller = tank.getControllerBE();
						if (controller == null || !seen.add(controller))
							continue;
						source = controller;
						BlockPos base = controller.getBlockPos();
						centre = new Vec3(base.getX() + controller.getWidth() / 2.0,
							base.getY() + controller.getHeight() / 2.0, base.getZ() + controller.getWidth() / 2.0);
					}
					if (centre.distanceToSqr(at) > reach2)
						continue;
					double activity = holds(source, seen);
					if (activity > 0)
						rate += from(level, centre, at, activity);
				}
			}
		return rate;
	}

	/** What one block entity holds, each of its inventories only if no other block entity has given it already. */
	public static double holds(BlockEntity be, Set<Object> seen) {
		if (be instanceof LeadPigBlockEntity pig)
			return Radioactivity.of(pig.held()) * LEAD_PIG;
		// a fuel channel by what it holds as burnt as it is, and a running pile's own radiation where it is (0.132.0)
		if (be instanceof FuelChannelBlockEntity channel)
			return channel.radioactivity();
		if (be instanceof Radiating radiating)
			return radiating.radioactivity();
		double activity = 0;
		if (be instanceof Container container) {
			if (seen.add(container))
				activity += carried(container);
		} else {
			IItemHandler items = be.getCapability(ForgeCapabilities.ITEM_HANDLER).resolve().orElse(null);
			if (items != null && seen.add(items))
				activity += carried(items);
		}
		IFluidHandler fluids = be.getCapability(ForgeCapabilities.FLUID_HANDLER).resolve().orElse(null);
		if (fluids != null && seen.add(fluids))
			for (int i = 0; i < Math.min(fluids.getTanks(), MOST_SLOTS); i++)
				activity += Radioactivity.of(fluids.getFluidInTank(i));
		return activity;
	}

	/** Every radioactive block in reach, and the radon of bare ore close by if the air there holds it. */
	static double blocks(ServerLevel level, Vec3 at, boolean caveAir) {
		double rate = 0;
		BlockPos centre = BlockPos.containing(at);
		int r = BLOCK_REACH;
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		for (int sx = SectionPos.blockToSectionCoord(centre.getX() - r); sx <= SectionPos.blockToSectionCoord(centre.getX() + r); sx++)
			for (int sz = SectionPos.blockToSectionCoord(centre.getZ() - r); sz <= SectionPos.blockToSectionCoord(centre.getZ() + r); sz++) {
				LevelChunk chunk = level.getChunkSource().getChunkNow(sx, sz);
				if (chunk == null)
					continue;
				for (int sy = SectionPos.blockToSectionCoord(centre.getY() - r); sy <= SectionPos.blockToSectionCoord(centre.getY() + r); sy++) {
					int index = chunk.getSectionIndexFromSectionY(sy);
					if (index < 0 || index >= chunk.getSectionsCount())
						continue;
					LevelChunkSection section = chunk.getSection(index);
					if (section.hasOnlyAir() || !section.maybeHas(Radioactivity::radioactive))
						continue;
					int x0 = Math.max(sx << 4, centre.getX() - r), x1 = Math.min((sx << 4) + 15, centre.getX() + r);
					int y0 = Math.max(sy << 4, centre.getY() - r), y1 = Math.min((sy << 4) + 15, centre.getY() + r);
					int z0 = Math.max(sz << 4, centre.getZ() - r), z1 = Math.min((sz << 4) + 15, centre.getZ() + r);
					for (int x = x0; x <= x1; x++)
						for (int y = y0; y <= y1; y++)
							for (int z = z0; z <= z1; z++) {
								BlockState state = section.getBlockState(x & 15, y & 15, z & 15);
								float activity = Radioactivity.block(state);
								if (activity <= 0)
									continue;
								pos.set(x, y, z);
								Vec3 from = Vec3.atCenterOf(pos);
								double d2 = from.distanceToSqr(at);
								if (d2 > r * r)
									continue;
								rate += from(level, from, at, activity);
								if (caveAir && d2 <= RADON_REACH * RADON_REACH && state.is(SEEPS_RADON) && bare(level, pos))
									rate += activity * RADON;
							}
				}
			}
		return rate;
	}

	/** Whether a block has air beside it for its radon to seep into. */
	static boolean bare(BlockGetter level, BlockPos pos) {
		for (Direction side : Direction.values())
			if (level.getBlockState(pos.relative(side)).isAir())
				return true;
		return false;
	}

	/** What {@code activity} at {@code from} gives at {@code to}: by the square of the distance, and what lies between. */
	public static double from(BlockGetter level, Vec3 from, Vec3 to, double activity) {
		double d2 = Math.max(1, from.distanceToSqr(to));
		return activity / d2 * shielding(level, from, to);
	}

	// ------------------------------------------------------------------ shielding

	/**
	 * What gets through between two points: each block the line passes through, but the ones they are in, cuts it
	 * ({@link #stops}).
	 */
	public static double shielding(BlockGetter level, Vec3 from, Vec3 to) {
		double dx = to.x - from.x, dy = to.y - from.y, dz = to.z - from.z;
		int x = Mth.floor(from.x), y = Mth.floor(from.y), z = Mth.floor(from.z);
		int ex = Mth.floor(to.x), ey = Mth.floor(to.y), ez = Mth.floor(to.z);
		int stepX = dx > 0 ? 1 : dx < 0 ? -1 : 0, stepY = dy > 0 ? 1 : dy < 0 ? -1 : 0, stepZ = dz > 0 ? 1 : dz < 0 ? -1 : 0;
		// how far along the line, from 0 to 1, each next block boundary is, and how far apart they are
		double deltaX = stepX == 0 ? Double.MAX_VALUE : Math.abs(1 / dx);
		double deltaY = stepY == 0 ? Double.MAX_VALUE : Math.abs(1 / dy);
		double deltaZ = stepZ == 0 ? Double.MAX_VALUE : Math.abs(1 / dz);
		double maxX = stepX == 0 ? Double.MAX_VALUE : (stepX > 0 ? x + 1 - from.x : from.x - x) * deltaX;
		double maxY = stepY == 0 ? Double.MAX_VALUE : (stepY > 0 ? y + 1 - from.y : from.y - y) * deltaY;
		double maxZ = stepZ == 0 ? Double.MAX_VALUE : (stepZ > 0 ? z + 1 - from.z : from.z - z) * deltaZ;
		double through = 1;
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		for (int steps = 0; steps < 256; steps++) {
			if (maxX < maxY && maxX < maxZ) {
				if (maxX > 1)
					break;
				x += stepX;
				maxX += deltaX;
			} else if (maxY < maxZ) {
				if (maxY > 1)
					break;
				y += stepY;
				maxY += deltaY;
			} else {
				if (maxZ > 1)
					break;
				z += stepZ;
				maxZ += deltaZ;
			}
			if (x == ex && y == ey && z == ez)
				break;
			through *= stops(level, pos.set(x, y, z));
			if (through < 1e-6)
				return 0;
		}
		return through;
	}

	/** What one block lets through (card 91). */
	public static double stops(BlockGetter level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		if (state.isAir())
			return 1;
		if (state.is(LEAD))
			return LEAD_STOPS;
		if (!state.isCollisionShapeFullBlock(level, pos))
			return state.getFluidState().is(FluidTags.WATER) ? WATER_STOPS : 1;
		if (state.is(BlockTags.MINEABLE_WITH_PICKAXE))
			return ROCK_STOPS;
		return SOFT_STOPS;
	}

	/** Whether a stack is a Lead Pig, whose contents give a hundredth of what they would. */
	public static boolean isLeadPig(ItemStack stack) {
		return stack.is(ModUranium.LEAD_PIG.get().asItem());
	}

}
