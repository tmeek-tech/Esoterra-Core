package com.mcremix.rocket;

import java.util.Locale;

import com.mcremix.registry.ModRocket;
import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;

/**
 * A rocket's smoke and flame as particle types of their own (0.89.0), so a Ponder scene can make the very particles a
 * launch makes in the world: a Ponder scene makes particles by type, as the world does, and has no other way to show
 * the client's own. Both are seen however far off they are, as a launch's plume is (the game's own smoke shows only
 * within 32 blocks). The client draws them (com.mcremix.client.RocketParticles).
 */
public final class PlumeParticles {
	private PlumeParticles() {}

	/** A puff of the plume: how wide it starts, in blocks, about how many ticks it lasts, and how pale it is (0 to 1). */
	public record Smoke(float size, int life, float shade) implements ParticleOptions {
		public static final Codec<Smoke> CODEC = RecordCodecBuilder.create(i -> i.group(
			Codec.FLOAT.fieldOf("size").forGetter(Smoke::size),
			Codec.INT.fieldOf("life").forGetter(Smoke::life),
			Codec.FLOAT.fieldOf("shade").forGetter(Smoke::shade)).apply(i, Smoke::new));

		@SuppressWarnings("deprecation")
		public static final Deserializer<Smoke> DESERIALIZER = new Deserializer<>() {
			@Override
			public Smoke fromCommand(ParticleType<Smoke> type, StringReader reader) throws CommandSyntaxException {
				reader.expect(' ');
				float size = reader.readFloat();
				reader.expect(' ');
				int life = reader.readInt();
				reader.expect(' ');
				return new Smoke(size, life, reader.readFloat());
			}

			@Override
			public Smoke fromNetwork(ParticleType<Smoke> type, FriendlyByteBuf buffer) {
				return new Smoke(buffer.readFloat(), buffer.readVarInt(), buffer.readFloat());
			}
		};

		@Override
		public ParticleType<Smoke> getType() {
			return ModRocket.ROCKET_SMOKE.get();
		}

		@Override
		public void writeToNetwork(FriendlyByteBuf buffer) {
			buffer.writeFloat(size);
			buffer.writeVarInt(life);
			buffer.writeFloat(shade);
		}

		@Override
		public String writeToString() {
			return String.format(Locale.ROOT, "%s %.2f %d %.2f", BuiltInRegistries.PARTICLE_TYPE.getKey(getType()), size,
				life, shade);
		}
	}

	/** A tongue of the engine's flame, {@code size} blocks across as it leaves the bell. */
	public record Flame(float size) implements ParticleOptions {
		public static final Codec<Flame> CODEC = RecordCodecBuilder.create(i -> i.group(
			Codec.FLOAT.fieldOf("size").forGetter(Flame::size)).apply(i, Flame::new));

		@SuppressWarnings("deprecation")
		public static final Deserializer<Flame> DESERIALIZER = new Deserializer<>() {
			@Override
			public Flame fromCommand(ParticleType<Flame> type, StringReader reader) throws CommandSyntaxException {
				reader.expect(' ');
				return new Flame(reader.readFloat());
			}

			@Override
			public Flame fromNetwork(ParticleType<Flame> type, FriendlyByteBuf buffer) {
				return new Flame(buffer.readFloat());
			}
		};

		@Override
		public ParticleType<Flame> getType() {
			return ModRocket.ROCKET_FLAME.get();
		}

		@Override
		public void writeToNetwork(FriendlyByteBuf buffer) {
			buffer.writeFloat(size);
		}

		@Override
		public String writeToString() {
			return String.format(Locale.ROOT, "%s %.2f", BuiltInRegistries.PARTICLE_TYPE.getKey(getType()), size);
		}
	}

	/** A type of these, seen from any distance. */
	@SuppressWarnings("deprecation")
	public static <T extends ParticleOptions> ParticleType<T> type(ParticleOptions.Deserializer<T> deserializer,
		Codec<T> codec) {
		return new ParticleType<>(true, deserializer) {
			@Override
			public Codec<T> codec() {
				return codec;
			}
		};
	}
}
