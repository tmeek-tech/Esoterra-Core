package com.mcremix.client;

import com.mcremix.heat.HeatLevel;
import com.mcremix.oven.BeehiveOven;
import com.mcremix.oven.BeehiveOvenBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.simibubi.create.foundation.blockEntity.renderer.SafeBlockEntityRenderer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * Draws what lies on a beehive oven's chamber floor, seen through its door and down its chimney, glowing as it fires,
 * and the fuel on its firebox's grate. Only the heart draws, for the whole oven.
 */
public class BeehiveOvenRenderer extends SafeBlockEntityRenderer<BeehiveOvenBlockEntity> {

	public BeehiveOvenRenderer(BlockEntityRendererProvider.Context context) {}

	@Override
	protected void renderSafe(BeehiveOvenBlockEntity oven, float partialTicks, PoseStack ms, MultiBufferSource buffer,
		int light, int overlay) {
		if (!oven.isCore())
			return;
		ItemRenderer items = Minecraft.getInstance().getItemRenderer();
		BlockPos pos = oven.getBlockPos();
		Direction facing = oven.facing();
		Vec3 base = Vec3.atLowerCornerOf(oven.origin().subtract(pos));
		float time = oven.getLevel().getGameTime() + partialTicks;
		boolean glowing = oven.getHeat().isAtLeast(HeatLevel.HOT);

		for (int slot = 0; slot < BeehiveOvenBlockEntity.CHAMBER_SLOTS; slot++) {
			ItemStack stack = oven.getChamberItem(slot);
			if (stack.isEmpty())
				continue;
			double[] point = BeehiveOven.slotPoint(slot);
			Vec3 p = base.add(BeehiveOven.turn(point[0], point[1], point[2], facing));
			boolean firing = oven.getSlotState(slot) == BeehiveOvenBlockEntity.SlotState.FIRING;

			ms.pushPose();
			ms.translate(p.x, p.y + 0.015, p.z);
			ms.mulPose(Axis.YP.rotationDegrees(-facing.toYRot() + slot * 37 % 90 - 45));
			ms.mulPose(Axis.XP.rotationDegrees(90));
			float scale = 0.24f;
			if (firing) // a gentle heat shimmer
				scale += Mth.sin(time * 0.3f + slot) * 0.005f;
			ms.scale(scale, scale, scale);
			int itemLight = firing && (glowing || oven.getProgress(slot) > 0.35f) ? LightTexture.FULL_BRIGHT : light;
			for (int i = 0; i < Math.min(3, stack.getCount()); i++) {
				items.renderStatic(stack, ItemDisplayContext.FIXED, itemLight, overlay, ms, buffer, oven.getLevel(),
					(int) pos.asLong() + slot);
				ms.translate(0.05, 0.04, -0.06);
			}
			ms.popPose();
		}

		ItemStack fuel = oven.getFuelItem();
		if (!fuel.isEmpty()) {
			Vec3 p = base.add(BeehiveOven.turn(24, BeehiveOven.FIREBOX_BOTTOM + 0.5, BeehiveOven.FIREBOX_DEPTH - 4.5,
				facing));
			ms.pushPose();
			ms.translate(p.x, p.y, p.z);
			ms.mulPose(Axis.YP.rotationDegrees(-facing.toYRot()));
			ms.mulPose(Axis.XP.rotationDegrees(90));
			ms.scale(0.3f, 0.3f, 0.3f);
			int fuelLight = oven.isBurningFuel() ? LightTexture.FULL_BRIGHT : light;
			items.renderStatic(fuel, ItemDisplayContext.FIXED, fuelLight, overlay, ms, buffer, oven.getLevel(), 0);
			ms.popPose();
		}
	}

	@Override
	public boolean shouldRenderOffScreen(BeehiveOvenBlockEntity oven) {
		return true;
	}
}
