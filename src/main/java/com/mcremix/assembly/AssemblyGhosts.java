package com.mcremix.assembly;

import com.simibubi.create.content.equipment.goggles.GogglesItem;

import net.createmod.catnip.ghostblock.GhostBlocks;
import net.createmod.catnip.outliner.Outliner;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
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
			if (need.block() != null)
				GhostBlocks.getInstance().showGhostState(slot, need.block().defaultBlockState()).at(need.pos())
					.breathingAlpha();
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
}
