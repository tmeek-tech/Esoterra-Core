package com.mcremix.car;

import java.util.function.Supplier;

import com.mcremix.McRemix;
import com.mcremix.client.car.CarClient;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

/**
 * The car's packets (0.48.0): the driver's game works the car out as they drive, so it answers their hands at once,
 * and tells the server where it went every tick; the server passes that on to everyone else, and puts the car back in
 * the driver's game when it won't take its word, or moved the car itself.
 */
public final class CarNetwork {
	private static final String VERSION = "1";
	public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(McRemix.asResource("car"),
		() -> VERSION, VERSION::equals, VERSION::equals);

	private CarNetwork() {}

	public static void register() {
		CHANNEL.messageBuilder(DriveState.class, 0, NetworkDirection.PLAY_TO_SERVER)
			.encoder(DriveState::write)
			.decoder(DriveState::read)
			.consumerMainThread(DriveState::handle)
			.add();
		CHANNEL.messageBuilder(Correction.class, 1, NetworkDirection.PLAY_TO_CLIENT)
			.encoder(Correction::write)
			.decoder(Correction::read)
			.consumerMainThread(Correction::handle)
			.add();
	}

	/**
	 * Where the car is, how it moves and what its wheels and engine are doing, after the tick its driver stepped; and
	 * how many times the server had put it right by then.
	 */
	public static final class DriveState {
		public int id, correction;
		public double x, y, z;
		public float qx, qy, qz, qw, vx, vy, vz, sx, sy, sz;
		public float steer, rpm, burnt, jolt, impact, traction, throttle, brake;
		public byte gear;
		public boolean handbrake;
		public final float[] extension = new float[4], spin = new float[4];

		public void write(FriendlyByteBuf buf) {
			buf.writeVarInt(id);
			buf.writeVarInt(correction);
			buf.writeDouble(x);
			buf.writeDouble(y);
			buf.writeDouble(z);
			for (float f : new float[] { qx, qy, qz, qw, vx, vy, vz, sx, sy, sz, steer, rpm, burnt, jolt, impact,
				traction, throttle, brake })
				buf.writeFloat(f);
			buf.writeByte(gear);
			buf.writeBoolean(handbrake);
			for (int i = 0; i < 4; i++) {
				buf.writeFloat(extension[i]);
				buf.writeFloat(spin[i]);
			}
		}

		public static DriveState read(FriendlyByteBuf buf) {
			DriveState s = new DriveState();
			s.id = buf.readVarInt();
			s.correction = buf.readVarInt();
			s.x = buf.readDouble();
			s.y = buf.readDouble();
			s.z = buf.readDouble();
			s.qx = buf.readFloat();
			s.qy = buf.readFloat();
			s.qz = buf.readFloat();
			s.qw = buf.readFloat();
			s.vx = buf.readFloat();
			s.vy = buf.readFloat();
			s.vz = buf.readFloat();
			s.sx = buf.readFloat();
			s.sy = buf.readFloat();
			s.sz = buf.readFloat();
			s.steer = buf.readFloat();
			s.rpm = buf.readFloat();
			s.burnt = buf.readFloat();
			s.jolt = buf.readFloat();
			s.impact = buf.readFloat();
			s.traction = buf.readFloat();
			s.throttle = buf.readFloat();
			s.brake = buf.readFloat();
			s.gear = buf.readByte();
			s.handbrake = buf.readBoolean();
			for (int i = 0; i < 4; i++) {
				s.extension[i] = buf.readFloat();
				s.spin[i] = buf.readFloat();
			}
			return s;
		}

		public void handle(Supplier<NetworkEvent.Context> context) {
			ServerPlayer sender = context.get().getSender();
			if (sender == null)
				return;
			Entity entity = sender.level().getEntity(id);
			if (entity instanceof OffRoader car && car.driver() == sender)
				car.acceptDrive(this);
		}

		private static boolean finite(float... values) {
			for (float v : values)
				if (!Float.isFinite(v))
					return false;
			return true;
		}

		/** Whether it holds only numbers, and a turn that is one, as a well-behaved game sends. */
		public boolean sane() {
			float turn = qx * qx + qy * qy + qz * qz + qw * qw;
			return Double.isFinite(x) && Double.isFinite(y) && Double.isFinite(z)
				&& finite(qx, qy, qz, qw, vx, vy, vz, sx, sy, sz, steer, rpm, burnt, jolt, impact, traction, throttle, brake)
				&& finite(extension) && finite(spin) && turn > 0.9f && turn < 1.1f;
		}
	}

	/** Where the server has the car, and how it moves, for its driver's game to drive on from. */
	public static final class Correction {
		public int id;
		public double x, y, z;
		public float qx, qy, qz, qw, vx, vy, vz;

		public void write(FriendlyByteBuf buf) {
			buf.writeVarInt(id);
			buf.writeDouble(x);
			buf.writeDouble(y);
			buf.writeDouble(z);
			for (float f : new float[] { qx, qy, qz, qw, vx, vy, vz })
				buf.writeFloat(f);
		}

		public static Correction read(FriendlyByteBuf buf) {
			Correction c = new Correction();
			c.id = buf.readVarInt();
			c.x = buf.readDouble();
			c.y = buf.readDouble();
			c.z = buf.readDouble();
			c.qx = buf.readFloat();
			c.qy = buf.readFloat();
			c.qz = buf.readFloat();
			c.qw = buf.readFloat();
			c.vx = buf.readFloat();
			c.vy = buf.readFloat();
			c.vz = buf.readFloat();
			return c;
		}

		public void handle(Supplier<NetworkEvent.Context> context) {
			DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> CarClient.correct(this));
		}
	}
}
