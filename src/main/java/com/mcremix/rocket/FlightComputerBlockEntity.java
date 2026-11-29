package com.mcremix.rocket;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.content.contraptions.AssemblyException;
import com.simibubi.create.content.contraptions.actors.seat.SeatEntity;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;

/**
 * The Flight Computer at work. While anyone is near it sizes up its rocket ({@link RocketSurvey}) for its goggles every
 * {@link #SURVEY_EVERY} ticks. Asked to launch, by redstone or from a seat in the rocket, it counts down from ten,
 * checking again twice a second and stopping at the first thing wrong; it lights the engines at three, and at zero
 * assembles the rocket and lets it go ({@link RocketEntity}).
 */
public class FlightComputerBlockEntity extends SmartBlockEntity implements IHaveGoggleInformation {
	public static final int COUNTDOWN = 200;
	public static final int IGNITION = 60;
	static final int SURVEY_EVERY = 40;
	static final double NEAR = 32;

	@Nullable
	private RocketSurvey survey;
	private int countdown = -1;
	private boolean dirty;
	/**
	 * The engine halves this count lit, put out whatever becomes of the rocket before lift-off: an engine cut off from it
	 * is in no new survey (0.46.1: one left burning for good, as free Blazing heat).
	 */
	private final List<BlockPos> lit = new ArrayList<>();

	public FlightComputerBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	@Override
	public void addBehaviours(List<BlockEntityBehaviour> behaviours) {}

	@Nullable
	public RocketSurvey survey() {
		return survey;
	}

	public int countdown() {
		return countdown;
	}

	@Override
	public void tick() {
		super.tick();
		if (level == null)
			return;
		if (level.isClientSide) {
			if (countdown > 0)
				countdown--;
			DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
				() -> () -> com.mcremix.client.RocketClient.computerTick(this));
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
			// engines left lit by a count that never finished go out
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

	// ------------------------------------------------------------------------------------------------ launching

	/**
	 * Used: during the count, by anyone, holds it, as anyone at a pad can call a hold. Otherwise, from a seat in its
	 * rocket, starts the count, and from anywhere else, says how the rocket stands.
	 */
	void used(Player player) {
		if (!(level instanceof ServerLevel server))
			return;
		if (countdown >= 0) {
			abort(server, Component.translatable("mcremix.rocket.held"));
			return;
		}
		if (seatedHere(server, player)) {
			requestLaunch(player);
			return;
		}
		survey(server);
		RocketSurvey.Problem problem = survey.firstBlocking();
		player.displayClientMessage(problem != null
			? problem.text().withStyle(ChatFormatting.GOLD)
			: Component.translatable("mcremix.rocket.ready_to_board").withStyle(ChatFormatting.GREEN), true);
	}

	private boolean seatedHere(ServerLevel server, Player player) {
		if (!(player.getVehicle() instanceof SeatEntity seat))
			return false;
		RocketContraption rocket = new RocketContraption();
		try {
			rocket.searchMovedStructure(server, worldPosition, null);
		} catch (AssemblyException e) {
			return false;
		}
		BlockPos at = seat.blockPosition().subtract(worldPosition);
		return rocket.getSeats().contains(at);
	}

	/** Starts the count, if the rocket would go; {@code player} hears why not. */
	public void requestLaunch(@Nullable Player player) {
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
		tellNear(server, Component.translatable("mcremix.rocket.countdown", COUNTDOWN / 20)
			.withStyle(ChatFormatting.AQUA));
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
				abort(server, Component.translatable("mcremix.rocket.aborted", problem.text()));
				return;
			}
		}
		if (countdown == IGNITION) {
			light(server, true);
			tellNear(server, Component.translatable("mcremix.rocket.ignition").withStyle(ChatFormatting.AQUA));
		}
		if (countdown <= IGNITION && survey != null) {
			List<Vec3> mouths = new ArrayList<>();
			for (BlockPos nozzle : survey.nozzles)
				mouths.add(Vec3.atBottomCenterOf(nozzle));
			RocketExhaust.blast(server, null, mouths);
		}
		if (countdown > 0 && countdown % 20 == 0) {
			beep(server, countdown <= IGNITION ? 1.4f : 1);
			if (countdown > IGNITION)
				tellNear(server, Component.translatable("mcremix.rocket.countdown", countdown / 20)
					.withStyle(ChatFormatting.AQUA));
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
		tellNear(server, why.copy().withStyle(ChatFormatting.GOLD));
		dirty = false;
		sendData();
	}

	private void launch(ServerLevel server) {
		RocketSurvey survey = this.survey;
		countdown = -1;
		RocketContraption contraption = new RocketContraption();
		try {
			if (survey == null || !contraption.assemble(server, worldPosition)) {
				abort(server, Component.translatable("mcremix.rocket.held"));
				return;
			}
		} catch (AssemblyException e) {
			abort(server, e.component);
			return;
		}
		tellNear(server, Component.translatable("mcremix.rocket.lift_off").withStyle(ChatFormatting.AQUA));
		server.playSound(null, worldPosition, SoundEvents.GENERIC_EXPLODE, SoundSource.BLOCKS, 1.5f, 0.5f);
		// its engines go up burning
		lit.clear();
		contraption.removeBlocksFromWorld(server, BlockPos.ZERO);
		RocketEntity rocket = RocketEntity.launch(server, contraption, survey);
		server.addFreshEntity(rocket);
	}

	/** Lights every engine of the rocket, or puts out every one it lit and any of the rocket's still burning. */
	private void light(ServerLevel server, boolean on) {
		List<BlockPos> halves = new ArrayList<>(on ? List.of() : lit);
		if (survey != null)
			for (BlockPos nozzle : survey.nozzles) {
				halves.add(nozzle);
				halves.add(nozzle.above());
			}
		if (!on)
			lit.clear();
		for (BlockPos half : halves) {
			BlockState state = server.getBlockState(half);
			if (!RocketEngineBlock.isEngine(state))
				continue;
			if (state.getValue(RocketEngineBlock.LIT) != on)
				server.setBlock(half, state.setValue(RocketEngineBlock.LIT, on), Block.UPDATE_ALL);
			if (on && !lit.contains(half))
				lit.add(half.immutable());
		}
		if (on)
			server.playSound(null, worldPosition, SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 2, 0.5f);
	}

	/** Broken or wrenched off in the count, it leaves none of the engines it lit burning. */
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
		Vec3 here = Vec3.atCenterOf(worldPosition);
		for (ServerPlayer player : server.players())
			if (player.position().closerThan(here, 24))
				player.displayClientMessage(message, true);
	}

	// ------------------------------------------------------------------------------------------------ sync

	@Override
	protected void write(CompoundTag tag, boolean clientPacket) {
		super.write(tag, clientPacket);
		if (!clientPacket)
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
		tooltip.add(RocketSurvey.line(getBlockState().getBlock().getName()));
		if (countdown >= 0)
			tooltip.add(RocketSurvey.line(RocketSurvey.lang("counting", (countdown + 19) / 20)
				.withStyle(ChatFormatting.AQUA)));
		if (survey == null)
			tooltip.add(RocketSurvey.line(RocketSurvey.lang("surveying").withStyle(ChatFormatting.GRAY)));
		else
			survey.addToGoggles(tooltip, isPlayerSneaking);
		return true;
	}
}
