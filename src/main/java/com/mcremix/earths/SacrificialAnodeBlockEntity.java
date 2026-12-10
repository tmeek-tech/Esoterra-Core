package com.mcremix.earths;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A sacrificial anode's reach ({@link SacrificialAnodes}): every few seconds it walks the iron and steel joined to the
 * block it is bolted to, out to its metal's reach, and keeps the blocks it found, so that a block about to rust only has
 * to ask whether an anode near it has it. Goggles show how many blocks it keeps bright.
 */
public class SacrificialAnodeBlockEntity extends SmartBlockEntity implements IHaveGoggleInformation {
	/** Ticks between its walks along the metal, so it sees a build change within a few seconds. */
	public static final int WALK_TICKS = 100;
	/** The most blocks it walks, however much iron there is: a solid block of steel 16 across is more than it needs. */
	public static final int MOST = 4096;

	/** The iron and steel it keeps from rusting, found on its last walk (server only). */
	private Set<BlockPos> covered = Set.of();
	/** How many blocks it covers, and whether it is bolted to iron or steel at all, for the goggles. */
	private int count;
	private boolean onIron;
	private int walkIn;

	public SacrificialAnodeBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	@Override
	public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
	}

	@Override
	public void initialize() {
		super.initialize();
		if (level instanceof ServerLevel server) {
			SacrificialAnodes.add(server, this);
			walkIn = 0;
		}
	}

	@Override
	public void tick() {
		super.tick();
		if (!(level instanceof ServerLevel))
			return;
		if (--walkIn <= 0) {
			// spread over the ticks by where it stands, so a build's anodes don't all walk at once
			walkIn = WALK_TICKS + (int) (Math.floorMod(worldPosition.asLong(), 20));
			walk();
		}
	}

	@Override
	public void invalidate() {
		super.invalidate();
		if (level instanceof ServerLevel server)
			SacrificialAnodes.remove(server, this);
	}

	@Override
	public void onChunkUnloaded() {
		super.onChunkUnloaded();
		if (level instanceof ServerLevel server)
			SacrificialAnodes.remove(server, this);
	}

	public AnodeMetal metal() {
		return getBlockState().getBlock() instanceof SacrificialAnodeBlock anode ? anode.metal : AnodeMetal.ZINC;
	}

	/** Whether it keeps the iron at {@code pos} from rusting, as its last walk found. */
	public boolean covers(BlockPos pos) {
		return covered.contains(pos);
	}

	/** The blocks it keeps bright. */
	public int count() {
		return count;
	}

	/**
	 * Walks the iron and steel joined to the block it is bolted to, out to its reach, and keeps what it finds: every
	 * block of it no more than {@link AnodeMetal#reach} steps from that block, each step to a block beside the last.
	 */
	public void walk() {
		if (level == null)
			return;
		BlockState state = getBlockState();
		if (!(state.getBlock() instanceof SacrificialAnodeBlock))
			return;
		BlockPos mount = SacrificialAnodeBlock.mount(state, worldPosition);
		Set<BlockPos> found = new HashSet<>();
		boolean iron = SacrificialAnodes.conducts(level.getBlockState(mount));
		if (iron) {
			int reach = metal().reach;
			ArrayDeque<BlockPos> next = new ArrayDeque<>();
			ArrayDeque<Integer> steps = new ArrayDeque<>();
			found.add(mount);
			next.add(mount);
			steps.add(0);
			while (!next.isEmpty() && found.size() < MOST) {
				BlockPos at = next.poll();
				int step = steps.poll();
				if (step >= reach)
					continue;
				for (Direction side : Direction.values()) {
					BlockPos beside = at.relative(side);
					if (found.contains(beside) || !level.isLoaded(beside)
						|| !SacrificialAnodes.conducts(level.getBlockState(beside)))
						continue;
					found.add(beside);
					next.add(beside);
					steps.add(step + 1);
				}
			}
		}
		covered = found;
		if (found.size() != count || iron != onIron) {
			count = found.size();
			onIron = iron;
			sendData();
		}
	}

	/** It took a step of rust in place of iron it covers: that may eat it a look further, or away altogether. */
	public void absorb(RandomSource random) {
		if (level instanceof ServerLevel server && getBlockState().getBlock() instanceof SacrificialAnodeBlock anode)
			anode.wear(server, worldPosition, getBlockState(), random);
	}

	@Override
	protected void write(CompoundTag tag, boolean clientPacket) {
		super.write(tag, clientPacket);
		if (clientPacket) {
			tag.putInt("Covered", count);
			tag.putBoolean("OnIron", onIron);
		}
	}

	@Override
	protected void read(CompoundTag tag, boolean clientPacket) {
		super.read(tag, clientPacket);
		if (clientPacket) {
			count = tag.getInt("Covered");
			onIron = tag.getBoolean("OnIron");
		}
	}

	@Override
	public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
		tooltip.add(line(getBlockState().getBlock().getName()));
		if (!onIron)
			tooltip.add(line(Component.translatable("esoterra_core.goggles.anode.not_on_iron")
				.withStyle(ChatFormatting.RED)));
		else
			tooltip.add(line(Component.translatable("esoterra_core.goggles.anode.covers", count, metal().reach)
				.withStyle(ChatFormatting.GRAY)));
		int wear = getBlockState().hasProperty(SacrificialAnodeBlock.WEAR)
			? getBlockState().getValue(SacrificialAnodeBlock.WEAR) : 0;
		tooltip.add(line(Component.translatable("esoterra_core.goggles.anode.wear." + wear)
			.withStyle(wear >= 3 ? ChatFormatting.GOLD : ChatFormatting.GRAY)));
		return true;
	}

	private static Component line(Component text) {
		return Component.literal("    ").append(text);
	}
}
