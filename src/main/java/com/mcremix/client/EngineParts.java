package com.mcremix.client;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;

import org.joml.Matrix4f;

import com.mcremix.oil.DieselEngineBlockEntity;
import com.mcremix.oil.EngineFuel;
import com.mcremix.oil.FuelEngineBlockEntity;
import com.simibubi.create.content.kinetics.base.HorizontalKineticBlock;

import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;

/**
 * Where an engine block's moving parts are, each frame (0.61.0): the gasoline V6's six pistons pumping in and out of
 * their sleeves and its two cam pulleys turning at half the crank's speed (Taran: "Can you make the gasoline engine a
 * v6 in Create style ... with moving parts?"), and the opened-up diesel's crank, rod and piston, its governor's spindle
 * and two balls, and the rain cap on its stack (Taran's card: "Open it up, parts moving"). The shaft and flywheel turn
 * as any kinetic part does ({@link FuelEngineRenderer}); these follow the shaft's angle. The renderer, the Flywheel
 * visual ({@link FuelEngineVisual}) and JEI all place them here, as a pose from the block's lowest corner, in blocks;
 * tools/gen_gasoline.py and tools/gen_oil.py draw them, each modelled facing north, with the same numbers.
 */
public final class EngineParts {
	private EngineParts() {
	}

	// the V6's, in pixels: the crank along x at y 8, z 8, the front bank leaned 45 degrees to the north and the back
	// bank 45 to the south, each cylinder's middle along the crank, the belt's plane and how far out the cams are
	private static final float[] V6_FRONT = { 3.25f, 7f, 10.75f }, V6_BACK = { 4.25f, 8f, 11.75f };
	private static final float V6_BANK = 45, V6_BELT_X = 0.75f, V6_CAM = 6.55f;
	/** A V6 piston's crank throw and rod, and how far out its foot is at the shortest, in pixels. */
	private static final float V6_THROW = 1.1f, V6_ROD = 3.5f, V6_FOOT = 2.35f;

	// the diesel's, in pixels: its works' middle line, crank throw and rod; the governor's foot; the stack's top and
	// the rain cap's hinge along it
	private static final float DIESEL_LINE = 7.5f, DIESEL_THROW = 1.5f, DIESEL_ROD = 3f;
	private static final float GOVERNOR_X = 7f, GOVERNOR_Y = 12.25f, GOVERNOR_Z = 12.5f, GOVERNOR_PIVOT = 3.25f;
	private static final float STACK_TOP = 15.5f, CAP_HINGE = 3.75f;
	/** How far the governor's balls swing out, in degrees, standing still and at the engine's own speed. */
	private static final float FLARE_STILL = 15, FLARE_RUNNING = 50;
	/** How far the rain cap lifts on a puff, in degrees, and how quickly it falls back, per tick. */
	private static final float CAP_LIFT = 50, CAP_FALL = 0.55f;
	/** How often the diesel puffs, in ticks, as {@link DieselEngineBlockEntity} chugs. */
	private static final int PUFF_TICKS = DieselEngineBlockEntity.PUFF_TICKS;

	/**
	 * Every moving part of {@code be}, its shaft at {@code angle} radians as Create turns it, {@code partialTick} into
	 * the tick.
	 */
	public static void place(FuelEngineBlockEntity be, float angle, float partialTick,
		BiConsumer<PartialModel, Matrix4f> out) {
		float rpm = be.getSpeed();
		Level level = be.getLevel();
		float sincePuff = be.running() && rpm != 0 && level != null
			? level.getGameTime() % PUFF_TICKS + partialTick
			: Float.POSITIVE_INFINITY;
		place(be.kind(), be.getBlockState().getValue(HorizontalKineticBlock.HORIZONTAL_FACING), angle, rpm, sincePuff,
			out);
	}

	/**
	 * Every moving part of an engine of this kind facing {@code facing}, its shaft at {@code angle} radians as Create
	 * turns it and at {@code rpm}, {@code sincePuff} ticks since its stack last puffed (infinite when it isn't firing):
	 * each part's model and its pose from the block's lowest corner, in blocks, always in the same order for a kind.
	 */
	public static void place(EngineFuel kind, Direction facing, float angle, float rpm, float sincePuff,
		BiConsumer<PartialModel, Matrix4f> out) {
		Matrix4f base = new Matrix4f().translate(.5f, .5f, .5f).rotateY((float) Math.toRadians(-blockstateTurn(facing)));
		// Create turns a shaft about its axis' positive end; the model's crank runs along x toward the engine's right,
		// which for an engine facing south or west is that axis' negative end
		if (facing.getClockWise().getAxisDirection() == Direction.AxisDirection.NEGATIVE)
			angle = -angle;
		switch (kind) {
			case GASOLINE -> v6(base, angle, out);
			case DIESEL -> diesel(base, angle, rpm, sincePuff, out);
		}
	}

	/** The models of an engine's moving parts, in the order {@link #place} gives them. */
	public static List<PartialModel> models(EngineFuel kind) {
		List<PartialModel> models = new ArrayList<>();
		place(kind, Direction.NORTH, 0, 0, Float.POSITIVE_INFINITY, (model, pose) -> models.add(model));
		return models;
	}

	/** How far its blockstate turns an engine's north-facing model, clockwise from above, in degrees. */
	static int blockstateTurn(Direction facing) {
		return (facing.get2DDataValue() + 2) % 4 * 90;
	}

	private static void v6(Matrix4f base, float angle, BiConsumer<PartialModel, Matrix4f> out) {
		for (int bank = 0; bank < 2; bank++) {
			float lean = (float) Math.toRadians(bank == 0 ? -V6_BANK : V6_BANK);
			float[] cylinders = bank == 0 ? V6_FRONT : V6_BACK;
			for (int k = 0; k < 3; k++) {
				// three crankpins a third of a turn apart, each shared by a cylinder in each bank
				float out_ = pistonOut(angle + k * Mth.TWO_PI / 3 - lean);
				out.accept(ModPartialModels.GASOLINE_PISTON, new Matrix4f(base).rotateX(lean)
					.translate((cylinders[k] - 8) / 16f - .5f, out_ / 16f, -.5f));
			}
			out.accept(ModPartialModels.GASOLINE_CAM_PULLEY, new Matrix4f(base).rotateX(lean)
				.translate((V6_BELT_X - 8) / 16f, V6_CAM / 16f, 0).rotateZ(-Mth.HALF_PI).rotateY(angle / 2)
				.translate(-.5f, -.5f, -.5f));
		}
	}

	/**
	 * How far out along its bank a V6 piston's foot is, in pixels, with its crankpin {@code phase} radians past the
	 * bank: a crank's throw and a rod, so it lingers at the bottom and darts over the top.
	 */
	public static float pistonOut(float phase) {
		float across = V6_THROW * Mth.sin(phase);
		return V6_FOOT + V6_THROW * Mth.cos(phase) + Mth.sqrt(V6_ROD * V6_ROD - across * across);
	}

	private static void diesel(Matrix4f base, float angle, float rpm, float sincePuff,
		BiConsumer<PartialModel, Matrix4f> out) {
		// the crank's pin, toward the cylinder at the piston's top dead centre, and the piston's pin a rod's length
		// ahead of it on the cylinder's line
		float pinY = DIESEL_THROW * Mth.sin(angle), pinZ = -DIESEL_THROW * Mth.cos(angle);
		float piston = pinZ - Mth.sqrt(DIESEL_ROD * DIESEL_ROD - pinY * pinY);
		float rod = (float) Math.atan2(-pinY, pinZ - piston);
		float line = (DIESEL_LINE - 8) / 16f;
		out.accept(ModPartialModels.DIESEL_CRANK, new Matrix4f(base).rotateX(angle).translate(-.5f, -.5f, -.5f));
		out.accept(ModPartialModels.DIESEL_ROD,
			new Matrix4f(base).translate(line, 0, piston / 16f).rotateX(rod).translate(-.5f, -.5f, -.5f));
		out.accept(ModPartialModels.DIESEL_PISTON,
			new Matrix4f(base).translate(line, 0, piston / 16f).translate(-.5f, -.5f, -.5f));
		// the governor, turning with the crank, its balls swinging out as the engine comes up to speed
		float speed = Math.min(1, Math.abs(rpm) / DieselEngineBlockEntity.SPEED);
		float flare = (float) Math.toRadians(Mth.lerp(speed, FLARE_STILL, FLARE_RUNNING));
		float gx = (GOVERNOR_X - 8) / 16f, gy = (GOVERNOR_Y - 8) / 16f, gz = (GOVERNOR_Z - 8) / 16f;
		out.accept(ModPartialModels.DIESEL_GOVERNOR,
			new Matrix4f(base).translate(gx, gy, gz).rotateY(angle).translate(-.5f, 0, -.5f));
		for (int k = 0; k < 2; k++)
			out.accept(ModPartialModels.DIESEL_FLYBALL, new Matrix4f(base).translate(gx, gy + GOVERNOR_PIVOT / 16f, gz)
				.rotateY(angle + k * Mth.PI).rotateZ(flare).translate(-.5f, -.5f, -.5f));
		// the rain cap, kicked up by each puff of smoke and falling back
		float lift = (float) Math.toRadians(CAP_LIFT * Math.exp(-sincePuff * CAP_FALL));
		out.accept(ModPartialModels.DIESEL_RAIN_CAP, new Matrix4f(base).translate(-.5f, -.5f, -.5f)
			.translate(0, STACK_TOP / 16f, CAP_HINGE / 16f).rotateX(lift).translate(0, -STACK_TOP / 16f, -CAP_HINGE / 16f));
	}
}
