package com.mcremix.client.uv;

import java.util.Map;
import java.util.WeakHashMap;

import javax.annotation.Nullable;

import com.mcremix.uv.UvLampBlockEntity;
import com.mcremix.uv.UvLight;
import com.mojang.blaze3d.vertex.PoseStack;

import net.createmod.ponder.api.level.PonderLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Draws what a UV Lamp set down shines on (0.158.0), in the world and in Ponder. The lamp itself is its block's model. It
 * does not move, so what it lights is looked for again only when a block it lights changes, and now and then for one set
 * down in its beam.
 */
public class UvLampRenderer implements BlockEntityRenderer<UvLampBlockEntity> {
	/** Ticks between looks for something new in the beam. */
	private static final int LOOK_AGAIN = 10;
	/** How dark a Ponder scene goes, and over how many ticks. */
	private static final float DARK = 0.72f, DUSK = 15;

	private static final Map<UvLampBlockEntity, Shining> SHINING = new WeakHashMap<>();

	private static final class Shining {
		final UvBeam beam = new UvBeam();
		BlockState state;
		/** When it was switched on and last looked round, by the clock it is drawn by. */
		float since = Float.NEGATIVE_INFINITY, looked = Float.NEGATIVE_INFINITY;
		boolean on;
		/** In a Ponder scene shown as in the dark: all of it, and since when. */
		@Nullable
		UvBeam scene;
		float dark;
	}

	public UvLampRenderer(BlockEntityRendererProvider.Context context) {}

	@Override
	public void render(UvLampBlockEntity be, float partialTick, PoseStack ms, MultiBufferSource buffers, int light,
		int overlay) {
		Level level = be.getLevel();
		boolean on = be.isLit();
		Shining shining = SHINING.get(be);
		if (level == null || !on && shining == null && !be.sceneDark)
			return;
		float now = net.createmod.catnip.animation.AnimationTickHolder.getRenderTime(level);
		if (shining == null) {
			SHINING.put(be, shining = new Shining());
			// one already lit when it is first seen is not just striking
			shining.on = on;
			shining.state = be.getBlockState();
		}
		if (on != shining.on) {
			shining.on = on;
			shining.since = now;
		}
		if (be.sceneDark && level instanceof PonderLevel ponder)
			darken(shining, ponder, now, Vec3.atLowerCornerOf(be.getBlockPos()), ms, buffers);
		Vec3 from = be.lens(), dir = be.beam();
		boolean turned = shining.state != be.getBlockState();
		shining.state = be.getBlockState();
		if (on && (turned || now < shining.looked || now - shining.looked >= LOOK_AGAIN
			|| !shining.beam.stillThere(level))) {
			shining.looked = now;
			shining.beam.scan(level, from, dir, false);
			shining.beam.settle();
		} else if (!on && now - shining.looked >= 1) {
			shining.looked = now;
			shining.beam.fade(level);
			if (shining.beam.isEmpty()) {
				if (!be.sceneDark)
					SHINING.remove(be);
				return;
			}
		}
		// a dark scene's light goes with the dark: another type would have the dark drawn first, under the blocks
		shining.beam.draw(ms, buffers, shining.scene == null ? UvRenderTypes.LIGHT : UvRenderTypes.DARK,
			Vec3.atLowerCornerOf(be.getBlockPos()), from, dir, on ? UvLampClient.power(now - shining.since) : 0, 1);
	}

	private static void darken(Shining shining, PonderLevel level, float now, Vec3 origin, PoseStack ms,
		MultiBufferSource buffers) {
		if (shining.scene == null) {
			shining.scene = new UvBeam();
			shining.dark = now;
		}
		// as it is now: a scene adds blocks and takes them away
		shining.scene.scanAll(level, level.getBounds());
		shining.scene.darken(ms, buffers, origin, DARK * Mth.clamp((now - shining.dark) / DUSK, 0, 1));
	}

	/** Whether any lamp set down is lit. */
	static boolean anyLit() {
		for (Shining shining : SHINING.values())
			if (shining.on)
				return true;
		return false;
	}

	/** How strongly the best placed of the lamps set down makes something at a point glow, in the dark. */
	static float strengthAt(Level level, Vec3 at) {
		float most = 0;
		for (Map.Entry<UvLampBlockEntity, Shining> lamp : SHINING.entrySet()) {
			UvLampBlockEntity be = lamp.getKey();
			if (lamp.getValue().on && !be.isRemoved() && be.getLevel() == level)
				most = Math.max(most, UvLampClient.strength(level, be.lens(), be.beam(), at));
		}
		return most;
	}

	/** Whether a lamp set down makes a block glow now. */
	static boolean showsGlow(Level level, BlockPos pos) {
		for (Map.Entry<UvLampBlockEntity, Shining> lamp : SHINING.entrySet()) {
			UvLampBlockEntity be = lamp.getKey();
			if (lamp.getValue().on && !be.isRemoved() && be.getLevel() == level
				&& lamp.getValue().beam.showsGlow(pos, be.lens(), be.beam()))
				return true;
		}
		return false;
	}

	@Override
	public int getViewDistance() {
		return 64 + (int) UvLight.REACH;
	}
}
