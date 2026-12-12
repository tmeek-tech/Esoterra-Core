package com.mcremix.radiation;

import java.util.function.Supplier;

import com.mcremix.McRemix;
import com.mcremix.client.RadiationClient;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

/**
 * Tells each player, once a second, the dose a second where they stand ({@link Radiation}), which a Radiation Counter
 * in their hotbar clicks and points its needle by, and how much has built up in them, which clouds their sight
 * ({@link RadiationClient}).
 */
public final class RadiationNetwork {
	private static final String VERSION = "2";
	public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(McRemix.asResource("radiation"),
		() -> VERSION, VERSION::equals, VERSION::equals);

	private RadiationNetwork() {}

	public static void register() {
		CHANNEL.messageBuilder(Reading.class, 0, NetworkDirection.PLAY_TO_CLIENT)
			.encoder(Reading::write)
			.decoder(Reading::read)
			.consumerMainThread(Reading::handle)
			.add();
	}

	public static void send(ServerPlayer player, float rate, float builtUp) {
		CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new Reading(rate, builtUp));
	}

	/** The dose a second where the player is, and how full of it they are, 0 to 1. */
	public record Reading(float rate, float builtUp) {
		public void write(FriendlyByteBuf buf) {
			buf.writeFloat(rate);
			buf.writeFloat(builtUp);
		}

		public static Reading read(FriendlyByteBuf buf) {
			return new Reading(buf.readFloat(), buf.readFloat());
		}

		public void handle(Supplier<NetworkEvent.Context> context) {
			DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> RadiationClient.read(rate, builtUp));
		}
	}
}
