package com.mcremix.rocket;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import com.mojang.datafixers.util.Pair;
import com.simibubi.create.content.contraptions.AssemblyException;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundClearTitlesPacket;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;

/**
 * The nose's flight computer at work (0.47.0; 0.46.0's Flight Computer block). While anyone is near it sizes up its
 * rocket ({@link RocketSurvey}) for goggles every {@link #SURVEY_EVERY} ticks. Asked to launch, from a seat inside or by
 * redstone into the pad, it counts down from ten, big on the screen of everyone near (0.54.0), checking again twice a
 * second and stopping at the first thing wrong; it lights the bottom engine at three, and at zero lifts the stack off
 * its pad as one contraption ({@link RocketEntity}), its crew in their seats.
 */
public class RocketNoseBlockEntity extends RocketPartBlockEntity {
	public static final int COUNTDOWN = 200;
	public static final int IGNITION = 60;
	static final int SURVEY_EVERY = 40;
	static final double NEAR = 32;
	/** How near the count shows on screen. */
	static final double TITLE_NEAR = 48;

	@Nullable
	private RocketSurvey survey;
	private int countdown = -1;
	private boolean dirty;
	/**
	 * The engine parts this count lit, put out whatever becomes of the rocket before lift-off: an engine taken off the
	 * stack is in no new survey (0.46.1: one left burning for good, as free Blazing heat).
	 */
	private final List<BlockPos> lit = new ArrayList<>();

	public RocketNoseBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	@Nullable
	public RocketSurvey survey() {
		RocketNoseBlockEntity core = core(RocketNoseBlockEntity.class);
		return core == null ? null : core.survey;
	}

	public int countdown() {
		RocketNoseBlockEntity core = core(RocketNoseBlockEntity.class);
		return core == null ? -1 : core.countdown;
	}

	public Direction facing() {
		RocketSectionBlock<?> section = section();
		return section == null ? Direction.NORTH : section.facing(getBlockState());
	}

	public BlockPos origin() {
		RocketSectionBlock<?> section = section();
		return section == null ? worldPosition : section.origin(worldPosition, getBlockState());
	}

	/** Where its seats are in the world, the middle one first. */
	public List<BlockPos> seats() {
		BlockPos origin = origin();
		return RocketSection.seats(facing()).stream().map(origin::offset).toList();
	}

	@Override
	public void tick() {
		super.tick();
		if (level == null || !isCore())
			return;
		if (level.isClientSide) {
			if (countdown > 0)
				countdown--;
			DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.mcremix.client.RocketClient.noseTick(this));
			return;
		}
		if (!(level instanceof ServerLevel server))
			return;
		if (countdown >= 0) {
			count(server);
			return;
		}
		long now = server.getGameTime();
		if ((now + worldPosition.asLong()) % SURVEY_EVERY == 0 && server.getNearestPlayer(worldPosition.getX() + .5,
			worldPosition.getY() + .5, worldPosition.getZ() + .5, NEAR, false) != null) {
			survey(server);
			// an engine left lit by a count that never finished goes out
			if (survey != null)
				light(server, false);
		}
		if (dirty) {
			dirty = false;
			sendData();
		}
	}

	private void survey(ServerLevel server) {
		survey = RocketSurvey.of(server, worldPosition);
		dirty = true;
	}

	// ------------------------------------------------------------------------------------------------ boarding

	/**
	 * Any part of its rocket used: during the count, by anyone, holds it, as anyone at a pad can call a hold; from a
	 * seat inside, starts the count; from outside, takes whoever used it aboard, to a free seat. Whether it did
	 * anything.
	 */
	boolean used(Player player) {
		RocketNoseBlockEntity core = core(RocketNoseBlockEntity.class);
		if (core != this && core != null)
			return core.used(player);
		if (!(level instanceof ServerLevel server))
			return false;
		if (countdown >= 0) {
			abort(server, Component.translatable("esoterra_core.rocket.held"));
			return true;
		}
		if (seatedHere(player)) {
			requestLaunch(player);
			return true;
		}
		if (player.isPassenger())
			return false;
		BlockPos seat = freeSeat(server);
		if (seat == null) {
			player.displayClientMessage(Component.translatable("esoterra_core.rocket.full").withStyle(ChatFormatting.GOLD),
				true);
			return true;
		}
		RocketSeat.sitDown(server, seat, player);
		return true;
	}

	public boolean seatedHere(Entity entity) {
		return entity.getVehicle() instanceof RocketSeat seat && seats().contains(seat.blockPosition());
	}

	@Nullable
	private BlockPos freeSeat(ServerLevel server) {
		for (BlockPos seat : seats())
			if (server.getEntitiesOfClass(RocketSeat.class, new AABB(seat)).isEmpty())
				return seat;
		return null;
	}

	/** Who sits in it, by seat. */
	private List<Pair<Entity, Integer>> riders(ServerLevel server) {
		List<Pair<Entity, Integer>> riders = new ArrayList<>();
		List<BlockPos> seats = seats();
		for (int i = 0; i < seats.size(); i++)
			for (RocketSeat seat : server.getEntitiesOfClass(RocketSeat.class, new AABB(seats.get(i))))
				for (Entity rider : seat.getPassengers())
					riders.add(Pair.of(rider, i));
		return riders;
	}

	// ------------------------------------------------------------------------------------------------ launching

	/** Starts the count, if the rocket would go; {@code player} hears why not. */
	public void requestLaunch(@Nullable Player player) {
		RocketNoseBlockEntity core = core(RocketNoseBlockEntity.class);
		if (core != this && core != null) {
			core.requestLaunch(player);
			return;
		}
		if (!(level instanceof ServerLevel server) || countdown >= 0)
			return;
		survey(server);
		RocketSurvey.Problem problem = survey.firstBlocking();
		if (problem != null) {
			beep(server, 0.5f);
			if (player != null)
				player.displayClientMessage(problem.text().withStyle(ChatFormatting.GOLD), true);
			else
				tellNear(server, problem.text().withStyle(ChatFormatting.GOLD));
			return;
		}
		countdown = COUNTDOWN;
		title(server, Component.literal(String.valueOf(COUNTDOWN / 20)), null);
		beep(server, 1);
		dirty = true;
		sendData();
	}

	private void count(ServerLevel server) {
		countdown--;
		if (countdown % 10 == 0) {
			survey(server);
			RocketSurvey.Problem problem = survey.firstBlocking();
			if (problem != null) {
				abort(server, Component.translatable("esoterra_core.rocket.aborted", problem.text()));
				return;
			}
		}
		if (countdown == IGNITION)
			light(server, true);
		// its bell starts to glow a second before lift-off
		if (countdown == IGNITION - RocketEntity.HEAT_AT[0])
			glow(server, 1);
		if (countdown <= IGNITION && survey != null) {
			List<Vec3> mouths = new ArrayList<>();
			for (BlockPos nozzle : survey.nozzles)
				mouths.add(Vec3.atBottomCenterOf(nozzle));
			RocketExhaust.blast(server, null, mouths);
		}
		if (countdown > 0 && countdown % 20 == 0) {
			beep(server, countdown <= IGNITION ? 1.4f : 1);
			title(server, Component.literal(String.valueOf(countdown / 20)), countdown == IGNITION
				? Component.translatable("esoterra_core.rocket.ignition").withStyle(ChatFormatting.GOLD) : null);
			dirty = true;
		}
		if (countdown == 0)
			launch(server);
		else if (dirty) {
			dirty = false;
			sendData();
		}
	}

	private void abort(ServerLevel server, Component why) {
		countdown = -1;
		light(server, false);
		beep(server, 0.5f);
		for (ServerPlayer player : near(server))
			player.connection.send(new ClientboundClearTitlesPacket(false));
		tellNear(server, why.copy().withStyle(ChatFormatting.GOLD));
		dirty = false;
		sendData();
	}

	private void launch(ServerLevel server) {
		RocketSurvey survey = this.survey;
		countdown = -1;
		if (survey == null || survey.stack.engine() == null) {
			abort(server, Component.translatable("esoterra_core.rocket.held"));
			return;
		}
		List<Pair<Entity, Integer>> riders = riders(server);
		RocketContraption contraption = new RocketContraption();
		try {
			if (!contraption.assemble(server, survey.stack)) {
				abort(server, Component.translatable("esoterra_core.rocket.held"));
				return;
			}
		} catch (AssemblyException e) {
			abort(server, e.component);
			return;
		}
		title(server, Component.translatable("esoterra_core.rocket.lift_off").withStyle(ChatFormatting.AQUA), null);
		server.playSound(null, worldPosition, SoundEvents.GENERIC_EXPLODE, SoundSource.BLOCKS, 1.5f, 0.5f);
		// its engine goes up burning; its crew leave their seats on the ground for the same seats aloft
		lit.clear();
		for (Pair<Entity, Integer> rider : riders)
			rider.getFirst().removeVehicle();
		contraption.removeBlocksFromWorld(server, BlockPos.ZERO);
		RocketEntity rocket = RocketEntity.launch(server, contraption, survey);
		server.addFreshEntity(rocket);
		for (Pair<Entity, Integer> rider : riders)
			rocket.addSittingPassenger(rider.getFirst(), rider.getSecond());
	}

	/**
	 * Lights the rocket's bottom engine, the first stage's (an engine higher up lights as the stage under it drops
	 * away), or puts out the one it lit and any of the rocket's still burning.
	 */
	private void light(ServerLevel server, boolean on) {
		List<BlockPos> parts = new ArrayList<>(on ? List.of() : lit);
		if (survey != null) {
			if (on) {
				RocketStack.Section bottom = survey.stack.engine();
				if (bottom != null)
					parts.addAll(bottom.parts());
			} else
				for (RocketStack.Section section : survey.stack.of(RocketSection.Kind.ENGINE))
					parts.addAll(section.parts());
		}
		if (!on)
			lit.clear();
		for (BlockPos part : parts) {
			BlockState state = server.getBlockState(part);
			if (!RocketEngineBlock.isEngine(state))
				continue;
			if (state.getValue(RocketEngineBlock.LIT) != on || !on && state.getValue(RocketEngineBlock.HEAT) > 0)
				server.setBlock(part, RocketEngineBlock.lit(state, on), Block.UPDATE_ALL);
			if (on && !lit.contains(part))
				lit.add(part.immutable());
		}
		if (on)
			server.playSound(null, worldPosition, SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 2, 0.5f);
	}

	/** The bottom engine's bell, as hot as this, while it burns on the pad. */
	private void glow(ServerLevel server, int heat) {
		RocketStack.Section bottom = survey == null ? null : survey.stack.engine();
		if (bottom == null)
			return;
		BlockState state = server.getBlockState(bottom.core());
		if (RocketEngineBlock.isLit(state) && state.getValue(RocketEngineBlock.HEAT) != heat)
			server.setBlock(bottom.core(), state.setValue(RocketEngineBlock.HEAT, heat), Block.UPDATE_ALL);
	}

	/** Broken or wrenched off in the count, it leaves no engine it lit burning. */
	@Override
	public void remove() {
		super.remove();
		if (level instanceof ServerLevel server && !lit.isEmpty())
			light(server, false);
	}

	private void beep(ServerLevel server, float pitch) {
		server.playSound(null, worldPosition, SoundEvents.NOTE_BLOCK_BIT.get(), SoundSource.BLOCKS, 1, pitch);
	}

	private void tellNear(ServerLevel server, Component message) {
		for (ServerPlayer player : near(server))
			player.displayClientMessage(message, true);
	}

	/** Who can see the count: those near the rocket, and in it. */
	private List<ServerPlayer> near(ServerLevel server) {
		Vec3 here = Vec3.atCenterOf(worldPosition);
		return server.players().stream().filter(p -> p.position().closerThan(here, TITLE_NEAR)).toList();
	}

	/**
	 * The count, big on the screen of everyone near (0.54.0): each second's number, held a second, with ignition
	 * under the three, and lift-off.
	 */
	private void title(ServerLevel server, Component title, @Nullable Component subtitle) {
		for (ServerPlayer player : near(server)) {
			player.connection.send(new ClientboundSetTitlesAnimationPacket(0, 22, 6));
			player.connection.send(new ClientboundSetSubtitleTextPacket(subtitle == null ? Component.empty() : subtitle));
			player.connection.send(new ClientboundSetTitleTextPacket(title));
		}
	}

	// ------------------------------------------------------------------------------------------------ sync

	@Override
	protected void write(CompoundTag tag, boolean clientPacket) {
		super.write(tag, clientPacket);
		if (!clientPacket || !isCore())
			return;
		tag.putInt("Countdown", countdown);
		if (survey != null)
			tag.put("Survey", survey.write());
	}

	@Override
	protected void read(CompoundTag tag, boolean clientPacket) {
		super.read(tag, clientPacket);
		if (!clientPacket)
			return;
		countdown = tag.contains("Countdown") ? tag.getInt("Countdown") : -1;
		survey = tag.contains("Survey") ? RocketSurvey.read(tag.getCompound("Survey")) : null;
	}

	// ------------------------------------------------------------------------------------------------ goggles

	@Override
	public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
		RocketNoseBlockEntity core = core(RocketNoseBlockEntity.class);
		if (core == null)
			return false;
		tooltip.add(RocketSurvey.line(Component.translatable("esoterra_core.goggles.rocket.title")));
		if (core.countdown >= 0)
			tooltip.add(RocketSurvey.line(RocketSurvey.lang("counting", (core.countdown + 19) / 20)
				.withStyle(ChatFormatting.AQUA)));
		if (core.survey == null)
			tooltip.add(RocketSurvey.line(RocketSurvey.lang("surveying").withStyle(ChatFormatting.GRAY)));
		else
			core.survey.addToGoggles(tooltip, isPlayerSneaking);
		return true;
	}
}
