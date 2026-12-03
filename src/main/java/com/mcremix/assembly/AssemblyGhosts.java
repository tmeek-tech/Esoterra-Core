package com.mcremix.assembly;

import javax.annotation.Nullable;

import com.mcremix.McRemix;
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
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * The blocks a multiblock being built still needs, shown where they go as breathing ghosts, with whatever stands in
 * the way outlined in red (0.63.0; since 0.70.0, with no core to start from, for whichever multiblock the block looked
 * at looks most like the start of, {@link Assembly#guess}): while its builder holds one of its blocks, for one well
 * begun or the next section of a blast furnace, or wears goggles, for any begun, and then the action bar says what is
 * missing.
 */
@OnlyIn(Dist.CLIENT)
@Mod.EventBusSubscriber(modid = McRemix.ID, value = Dist.CLIENT)
public final class AssemblyGhosts {
	@Nullable
	private static Component said;
	private static long saidAt;

	private AssemblyGhosts() {}

	@SubscribeEvent
	public static void onClientTick(TickEvent.ClientTickEvent event) {
		if (event.phase != TickEvent.Phase.END)
			return;
		Minecraft mc = Minecraft.getInstance();
		LocalPlayer player = mc.player;
		if (player == null || mc.level == null || mc.isPaused()
			|| !(mc.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK)
			return;
		boolean goggles = GogglesItem.isWearingGoggles(player);
		Block held = held(player.getItemInHand(InteractionHand.MAIN_HAND));
		if (held == null)
			held = held(player.getItemInHand(InteractionHand.OFF_HAND));
		if (held == null && !goggles)
			return;
		Blueprint.Plan plan = Assembly.guess(mc.level, hit.getBlockPos(), goggles ? null : held, goggles);
		if (plan == null)
			return;
		for (Blueprint.Need need : plan.needs()) {
			Object slot = "esoterra_core_assembly_" + need.pos().asLong();
			if (need.block() != null) {
				BlockState ghost = need.block().defaultBlockState();
				GhostBlocks.getInstance().showGhost(slot, new Ghost(ghost, need.pos()),
					GhostBlockParams.of(ghost).at(need.pos()), 2);
			}
			if (need.blocked())
				Outliner.getInstance().showAABB(slot, new AABB(need.pos()).deflate(1 / 64d)).colored(0xE85A50)
					.lineWidth(1 / 16f);
		}
		if (goggles) {
			Component line = Assembly.needs(plan);
			long now = mc.level.getGameTime();
			if (!line.equals(said) || now - saidAt > 40) {
				player.displayClientMessage(line, true);
				said = line;
				saidAt = now;
			}
		}
	}

	/** The block a held item sets down, if any multiblock is built from it. */
	@Nullable
	private static Block held(ItemStack stack) {
		return stack.getItem() instanceof BlockItem item && Assembly.usedAnywhere(item.getBlock()) ? item.getBlock()
			: null;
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
