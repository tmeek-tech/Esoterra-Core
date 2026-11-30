package com.mcremix.assembly;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.simibubi.create.content.equipment.goggles.GogglesItem;

import net.createmod.catnip.client.render.model.BakedModelBufferer;
import net.createmod.catnip.ghostblock.GhostBlockParams;
import net.createmod.catnip.ghostblock.GhostBlockRenderer;
import net.createmod.catnip.ghostblock.GhostBlocks;
import net.createmod.catnip.impl.client.render.ColoringVertexConsumer;
import net.createmod.catnip.outliner.Outliner;
import net.createmod.catnip.render.SuperRenderTypeBuffer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

/**
 * The blocks a multiblock's core still needs, shown where they go as breathing ghosts, with whatever stands in the way
 * outlined in red (0.63.0): while its builder holds one of its blocks, looks at the core or wears goggles, from up to
 * {@link #RANGE} blocks away.
 */
@OnlyIn(Dist.CLIENT)
public final class AssemblyGhosts {
	public static final int RANGE = 16;

	private AssemblyGhosts() {}

	public static void tick(SectionCoreBlockEntity core) {
		Minecraft mc = Minecraft.getInstance();
		LocalPlayer player = mc.player;
		// only in the world being played, not a Ponder scene's
		if (player == null || mc.level == null || core.getLevel() != mc.level)
			return;
		BlockPos pos = core.getBlockPos();
		if (player.distanceToSqr(pos.getX() + .5, pos.getY() + .5, pos.getZ() + .5) > RANGE * RANGE)
			return;
		Blueprint blueprint = core.blueprint();
		if (!lookingAt(mc, pos) && !holdsPart(player.getItemInHand(InteractionHand.MAIN_HAND), blueprint)
			&& !holdsPart(player.getItemInHand(InteractionHand.OFF_HAND), blueprint)
			&& !GogglesItem.isWearingGoggles(player))
			return;
		Blueprint.Plan plan = core.plan();
		for (Blueprint.Need need : plan.needs()) {
			Object slot = slot(pos, need.part());
			if (need.block() != null) {
				BlockState ghost = need.block().defaultBlockState();
				GhostBlocks.getInstance().showGhost(slot, new Ghost(ghost, need.pos()),
					GhostBlockParams.of(ghost).at(need.pos()), 1);
			}
			if (need.blocked())
				Outliner.getInstance().showAABB(slot, new AABB(need.pos()).deflate(1 / 64d)).colored(0xE85A50)
					.lineWidth(1 / 16f);
		}
	}

	private static boolean lookingAt(Minecraft mc, BlockPos pos) {
		HitResult hit = mc.hitResult;
		return hit instanceof BlockHitResult block && hit.getType() == HitResult.Type.BLOCK
			&& block.getBlockPos().equals(pos);
	}

	/** Whether {@code stack} is one of the blueprint's blocks, or its core's item. */
	private static boolean holdsPart(ItemStack stack, Blueprint blueprint) {
		return stack.getItem() instanceof BlockItem item
			&& (item.getBlock() == blueprint.coreBlock() || blueprint.uses(item.getBlock()));
	}

	private static Object slot(BlockPos core, int part) {
		return "mcremix_assembly_" + core.asLong() + "_" + part;
	}

	/**
	 * A missing block, drawn as Create's see-through ghost is but always: Create's fades with its placement helper's
	 * arrows, so with none showing it isn't drawn at all.
	 */
	private static final class Ghost extends GhostBlockRenderer {
		private final BlockState state;
		private final BlockPos pos;

		Ghost(BlockState state, BlockPos pos) {
			this.state = state;
			this.pos = pos;
		}

		@Override
		public void render(PoseStack ms, SuperRenderTypeBuffer buffer, Vec3 camera, GhostBlockParams params) {
			Minecraft mc = Minecraft.getInstance();
			BakedModel model = mc.getBlockRenderer().getBlockModel(state);
			float alpha = (float) GhostBlocks.getBreathingAlpha() * .75f;
			VertexConsumer consumer = new ColoringVertexConsumer(buffer.getEarlyBuffer(RenderType.translucent()), 1, 1,
				1, alpha);
			ms.pushPose();
			ms.translate(pos.getX() - camera.x, pos.getY() - camera.y, pos.getZ() - camera.z);
			ms.translate(.5, .5, .5);
			ms.scale(.85f, .85f, .85f);
			ms.translate(-.5, -.5, -.5);
			BakedModelBufferer.bufferModel(model, pos, mc.level, state, ms, (type, shaded) -> consumer);
			ms.popPose();
		}
	}
}
