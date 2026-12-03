package com.mcremix.client.fluids;

import java.util.concurrent.ConcurrentHashMap;

import org.jetbrains.annotations.NotNull;
import org.joml.Vector3f;

import com.mcremix.fluids.TintNetwork;
import com.mcremix.fluids.WaterTints;
import com.mcremix.mixin.FluidTypeAccessor;
import com.mojang.blaze3d.shaders.FogShape;
import com.mojang.blaze3d.vertex.PoseStack;

import it.unimi.dsi.fastutil.ints.Int2IntMap;
import it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import it.unimi.dsi.fastutil.ints.IntSet;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FluidState;
import net.minecraftforge.client.extensions.common.IClientFluidTypeExtensions;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidType;

/**
 * Water a liquid has been poured into, drawn in the liquid's colour ({@link WaterTints}): what the server says of each
 * chunk near, kept as the colour each block of it is drawn, which the game's own water drawing asks for block by block
 * as it builds each section, on its own threads. Ponder's scenes, schematics and the like are left alone.
 */
public final class TintedWater {
	/** For each chunk with any, each coloured block's colour, {@code strength << 24 | 0xRRGGBB}, by where it is in it. */
	private static final ConcurrentHashMap<Long, Int2IntOpenHashMap> CHUNKS = new ConcurrentHashMap<>();
	private static volatile ClientLevel shown;
	private static volatile int bottom;

	private TintedWater() {}

	/** Water drawn by the game asks this, wrapping what it asked before, which it still answers everything else. */
	public static void install() {
		FluidType water = ForgeMod.WATER_TYPE.get();
		IClientFluidTypeExtensions before = IClientFluidTypeExtensions.of(water);
		if (!(before instanceof Extension))
			((FluidTypeAccessor) water).esoterra_core$setRenderProperties(new Extension(before));
	}

	/** What the server said of a chunk: all of its coloured water, which replaces what was known of it. */
	public static void accept(TintNetwork.ChunkTints tints) {
		Minecraft mc = Minecraft.getInstance();
		ClientLevel level = mc.level;
		if (level == null)
			return;
		if (level != shown) {
			CHUNKS.clear();
			shown = level;
			bottom = level.getMinBuildHeight();
		}
		int[] colours = new int[tints.liquids().size()];
		for (int i = 0; i < colours.length; i++)
			colours[i] = FluidColours.inWater(tints.liquids().get(i));
		Int2IntOpenHashMap now = new Int2IntOpenHashMap(tints.where().length);
		for (int i = 0; i < tints.where().length; i++) {
			int what = tints.what()[i];
			int a = what >>> 24, b = what >>> 16 & 255, share = what >>> 8 & 255, strength = what & 255;
			if (a >= colours.length || b != 255 && b >= colours.length || strength == 0)
				continue;
			int colour = b == 255 ? colours[a] : mix(colours[a], colours[b], share / 255f);
			now.put(tints.where()[i], strength << 24 | colour);
		}
		long key = ChunkPos.asLong(tints.x(), tints.z());
		Int2IntOpenHashMap before = now.isEmpty() ? CHUNKS.remove(key) : CHUNKS.put(key, now);
		// the sections whose water looks different now are built again
		IntSet sections = new IntOpenHashSet();
		for (Int2IntMap.Entry e : now.int2IntEntrySet())
			if (before == null || before.get(e.getIntKey()) != e.getIntValue())
				sections.add(e.getIntKey() >> 8);
		if (before != null)
			for (Int2IntMap.Entry e : before.int2IntEntrySet())
				if (!now.containsKey(e.getIntKey()))
					sections.add(e.getIntKey() >> 8);
		IntSet done = new IntOpenHashSet();
		for (int y : sections) {
			int section = y + bottom >> 4;
			if (done.add(section))
				mc.levelRenderer.setSectionDirty(tints.x(), section, tints.z());
		}
	}

	/** A chunk the client let go of. */
	public static void forget(int x, int z) {
		CHUNKS.remove(ChunkPos.asLong(x, z));
	}

	/** The world the client was in, left. */
	public static void forget() {
		CHUNKS.clear();
		shown = null;
	}

	/** How many chunks have any, for the tests. */
	public static int chunks() {
		return CHUNKS.size();
	}

	/** The colour the water at {@code pos} is given, {@code strength << 24 | 0xRRGGBB}, or 0 if it has none. */
	public static int at(BlockPos pos) {
		if (CHUNKS.isEmpty())
			return 0;
		Int2IntOpenHashMap chunk = CHUNKS.get(ChunkPos.asLong(pos.getX() >> 4, pos.getZ() >> 4));
		if (chunk == null)
			return 0;
		return chunk.get(pos.getX() & 15 | (pos.getZ() & 15) << 4 | pos.getY() - bottom << 8);
	}

	/** {@code a} toward {@code b} by {@code t}, both {@code 0xRRGGBB}. */
	static int mix(int a, int b, float t) {
		int r = Math.round((a >> 16 & 255) + ((b >> 16 & 255) - (a >> 16 & 255)) * t);
		int g = Math.round((a >> 8 & 255) + ((b >> 8 & 255) - (a >> 8 & 255)) * t);
		int bl = Math.round((a & 255) + ((b & 255) - (a & 255)) * t);
		return r << 16 | g << 8 | bl;
	}

	/** Water's colour {@code base} ({@code 0xAARRGGBB}) with {@code tint} from {@link #at} in it. */
	static int tinted(int base, int tint) {
		return base & 0xFF000000 | mix(base & 0xFFFFFF, tint & 0xFFFFFF, (tint >>> 24) / 255f);
	}

	/** Whether {@code getter} is the world the player is in, as the game draws it, not a scene or a schematic. */
	private static boolean inTheWorld(BlockAndTintGetter getter) {
		return !(getter instanceof Level level) || level == shown;
	}

	/** Water's own way of being drawn, as it was, but coloured where a liquid has been poured into it. */
	private static final class Extension implements IClientFluidTypeExtensions {
		private final IClientFluidTypeExtensions water;

		Extension(IClientFluidTypeExtensions water) {
			this.water = water;
		}

		@Override
		public int getTintColor(FluidState state, BlockAndTintGetter getter, BlockPos pos) {
			int base = water.getTintColor(state, getter, pos);
			if (pos == null || getter == null || !inTheWorld(getter))
				return base;
			int tint = at(pos);
			return tint == 0 ? base : tinted(base, tint);
		}

		@Override
		public @NotNull Vector3f modifyFogColor(Camera camera, float partialTick, ClientLevel level, int renderDistance,
			float darkenWorldAmount, Vector3f fluidFogColor) {
			Vector3f fog = water.modifyFogColor(camera, partialTick, level, renderDistance, darkenWorldAmount,
				fluidFogColor);
			int tint = level == shown ? at(camera.getBlockPosition()) : 0;
			if (tint == 0)
				return fog;
			float t = (tint >>> 24) / 255f * .85f;
			return new Vector3f(fog.x() + ((tint >> 16 & 255) / 255f - fog.x()) * t,
				fog.y() + ((tint >> 8 & 255) / 255f - fog.y()) * t, fog.z() + ((tint & 255) / 255f - fog.z()) * t);
		}

		@Override
		public int getTintColor() {
			return water.getTintColor();
		}

		@Override
		public ResourceLocation getStillTexture() {
			return water.getStillTexture();
		}

		@Override
		public ResourceLocation getFlowingTexture() {
			return water.getFlowingTexture();
		}

		@Override
		public ResourceLocation getOverlayTexture() {
			return water.getOverlayTexture();
		}

		@Override
		public ResourceLocation getRenderOverlayTexture(Minecraft mc) {
			return water.getRenderOverlayTexture(mc);
		}

		@Override
		public void renderOverlay(Minecraft mc, PoseStack poseStack) {
			water.renderOverlay(mc, poseStack);
		}

		@Override
		public void modifyFogRender(Camera camera, FogRenderer.FogMode mode, float renderDistance, float partialTick,
			float nearDistance, float farDistance, FogShape shape) {
			water.modifyFogRender(camera, mode, renderDistance, partialTick, nearDistance, farDistance, shape);
		}

		@Override
		public ResourceLocation getStillTexture(FluidState state, BlockAndTintGetter getter, BlockPos pos) {
			return water.getStillTexture(state, getter, pos);
		}

		@Override
		public ResourceLocation getFlowingTexture(FluidState state, BlockAndTintGetter getter, BlockPos pos) {
			return water.getFlowingTexture(state, getter, pos);
		}

		@Override
		public ResourceLocation getOverlayTexture(FluidState state, BlockAndTintGetter getter, BlockPos pos) {
			return water.getOverlayTexture(state, getter, pos);
		}

		@Override
		public int getTintColor(FluidStack stack) {
			return water.getTintColor(stack);
		}

		@Override
		public ResourceLocation getStillTexture(FluidStack stack) {
			return water.getStillTexture(stack);
		}

		@Override
		public ResourceLocation getFlowingTexture(FluidStack stack) {
			return water.getFlowingTexture(stack);
		}

		@Override
		public ResourceLocation getOverlayTexture(FluidStack stack) {
			return water.getOverlayTexture(stack);
		}
	}
}
