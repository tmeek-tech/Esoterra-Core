package com.mcremix.fluids;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

import com.mcremix.McRemix;
import com.mcremix.client.fluids.TintedWater;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

/**
 * Tells players which water near them is coloured, and by what ({@link WaterTints}): a chunk at a time, all of its
 * coloured water at once, when they start to see the chunk and whenever what they would see of it changes.
 */
public final class TintNetwork {
	private static final String VERSION = "1";
	public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(McRemix.asResource("water_tints"),
		() -> VERSION, VERSION::equals, VERSION::equals);

	private TintNetwork() {}

	public static void register() {
		CHANNEL.messageBuilder(ChunkTints.class, 0, NetworkDirection.PLAY_TO_CLIENT)
			.encoder(ChunkTints::write)
			.decoder(ChunkTints::read)
			.consumerMainThread(ChunkTints::handle)
			.add();
	}

	/** To everyone who can see {@code chunk}. */
	public static void sendChunk(ServerLevel level, LevelChunk chunk, ChunkTints tints) {
		CHANNEL.send(PacketDistributor.TRACKING_CHUNK.with(() -> chunk), tints);
	}

	/** To a player who has just started to see the chunk. */
	public static void sendTo(ServerPlayer player, ChunkTints tints) {
		CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), tints);
	}

	/**
	 * The coloured water in chunk {@code x, z}: the liquids in it, and for each coloured block, where it is in the chunk
	 * ({@code x | z << 4 | (y - the world's bottom) << 8}) and what is in it, packed as {@link WaterTints.Cell#shown} but
	 * with the liquids counted among this message's. None at all clears the chunk.
	 */
	public record ChunkTints(int x, int z, List<FluidStack> liquids, int[] where, int[] what) {
		public void write(FriendlyByteBuf buf) {
			buf.writeVarInt(x);
			buf.writeVarInt(z);
			buf.writeVarInt(liquids.size());
			for (FluidStack liquid : liquids)
				liquid.writeToPacket(buf);
			buf.writeVarInt(where.length);
			for (int i = 0; i < where.length; i++) {
				buf.writeVarInt(where[i]);
				buf.writeInt(what[i]);
			}
		}

		public static ChunkTints read(FriendlyByteBuf buf) {
			int x = buf.readVarInt(), z = buf.readVarInt();
			int kinds = buf.readVarInt();
			List<FluidStack> liquids = new ArrayList<>(Math.min(kinds, 255));
			for (int i = 0; i < kinds; i++)
				liquids.add(FluidStack.readFromPacket(buf));
			int n = buf.readVarInt();
			if (n < 0 || n > 16 * 16 * 4096)
				throw new IllegalArgumentException("Too many coloured blocks in one chunk: " + n);
			int[] where = new int[n], what = new int[n];
			for (int i = 0; i < n; i++) {
				where[i] = buf.readVarInt();
				what[i] = buf.readInt();
			}
			return new ChunkTints(x, z, liquids, where, what);
		}

		public void handle(Supplier<NetworkEvent.Context> context) {
			DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> TintedWater.accept(this));
		}
	}
}
