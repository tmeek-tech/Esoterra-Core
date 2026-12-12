package com.mcremix.element;

import java.util.function.Supplier;

import com.mcremix.McRemix;
import com.mcremix.client.FinaleClient;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

/** Tells a player's client to roll the credits, the moment they have held every element ({@link EveryElement}). */
public final class FinaleNetwork {
	private static final String VERSION = "1";
	public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(McRemix.asResource("finale"),
		() -> VERSION, VERSION::equals, VERSION::equals);

	private FinaleNetwork() {}

	public static void register() {
		CHANNEL.messageBuilder(Roll.class, 0, NetworkDirection.PLAY_TO_CLIENT)
			.encoder(Roll::write)
			.decoder(Roll::read)
			.consumerMainThread(Roll::handle)
			.add();
	}

	public static void roll(ServerPlayer player) {
		CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new Roll());
	}

	/** Roll the credits, as soon as nothing else is on the screen. */
	public record Roll() {
		public void write(FriendlyByteBuf buf) {}

		public static Roll read(FriendlyByteBuf buf) {
			return new Roll();
		}

		public void handle(Supplier<NetworkEvent.Context> context) {
			DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> FinaleClient::roll);
		}
	}
}
