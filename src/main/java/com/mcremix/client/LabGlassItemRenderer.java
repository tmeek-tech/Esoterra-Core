package com.mcremix.client;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;

import com.mcremix.lab.CowReceiverBlock;
import com.mcremix.lab.FlaskItem;
import com.mcremix.lab.LabGlassItem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.foundation.block.IBE;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.item.render.CustomRenderedItemModel;
import com.simibubi.create.foundation.item.render.CustomRenderedItemModelRenderer;
import com.simibubi.create.foundation.item.render.PartialItemModelRenderer;
import com.simibubi.create.foundation.item.render.SimpleCustomRenderer;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import net.minecraftforge.fluids.FluidStack;

/**
 * Lab glass and flasks in the hand, in slots and on the ground, with what they hold inside: a piece picked up whole as
 * its renderer draws it set down ({@link LabGlassRenderer}), from a piece loaded from its item's kept save, and a flask
 * filled to its share of a bucket. The glass is the item's own model, drawn after the liquid so the liquid shows
 * through it.
 */
public class LabGlassItemRenderer extends CustomRenderedItemModelRenderer {
	/** The flask's inside, in sixteenths of a block: its model's body, a tenth in from the glass (gen_flasks.INSIDE). */
	public static final float[] FLASK_INSIDE = { 4.6f, 0.1f, 4.6f, 11.4f, 7.4f, 11.4f };

	/** Pieces loaded from kept saves, by the item's whole tag, so each is loaded once rather than every frame. */
	private static final Map<CompoundTag, SmartBlockEntity> PIECES = new LinkedHashMap<>(16, .75f, true) {
		@Override
		protected boolean removeEldestEntry(Map.Entry<CompoundTag, SmartBlockEntity> eldest) {
			return size() > 64;
		}
	};

	/** What Create draws {@code item} with; called only on the client. */
	public static IClientItemExtensions extensions(Item item) {
		return SimpleCustomRenderer.create(item, new LabGlassItemRenderer());
	}

	@Override
	protected void render(ItemStack stack, CustomRenderedItemModel model, PartialItemModelRenderer renderer,
		ItemDisplayContext context, PoseStack ms, MultiBufferSource buffer, int light, int overlay) {
		List<LabGlassRenderer.Pool> pools = pools(stack);
		if (!pools.isEmpty()) {
			ms.pushPose();
			ms.translate(-.5, -.5, -.5);
			LabGlassRenderer.draw(pools, ms, buffer, light);
			ms.popPose();
		}
		renderer.render(model.getOriginalModel(), light);
	}

	private static List<LabGlassRenderer.Pool> pools(ItemStack stack) {
		if (stack.getItem() instanceof FlaskItem) {
			FluidStack fluid = FlaskItem.contents(stack);
			float[] in = FLASK_INSIDE;
			return fluid.isEmpty() ? List.of()
				: List.of(new LabGlassRenderer.Pool(fluid, in[0], in[1], in[2], in[3], in[4], in[5],
					fluid.getAmount() / (float) FlaskItem.CAPACITY));
		}
		CompoundTag kept = LabGlassItem.kept(stack);
		if (kept == null || stack.getTag() == null)
			return List.of();
		SmartBlockEntity piece = PIECES.get(stack.getTag());
		if (piece == null) {
			piece = load(stack, kept);
			if (piece == null)
				return List.of();
			PIECES.put(stack.getTag().copy(), piece);
		}
		return LabGlassRenderer.poolsOf(piece);
	}

	/** The piece {@code stack} would set down, holding what it kept, standing nowhere. */
	@Nullable
	private static SmartBlockEntity load(ItemStack stack, CompoundTag kept) {
		if (!(stack.getItem() instanceof BlockItem item) || !(item.getBlock() instanceof IBE<?> ibe))
			return null;
		BlockState state = item.getBlock().defaultBlockState();
		CompoundTag turned = stack.getTagElement("BlockStateTag");
		// as placing it reads it: a turn it can't read is left as it is
		if (turned != null && state.hasProperty(CowReceiverBlock.TURN)) {
			BlockState unturned = state;
			state = CowReceiverBlock.TURN.getValue(turned.getString(CowReceiverBlock.TURN.getName()))
				.map(turn -> unturned.setValue(CowReceiverBlock.TURN, turn)).orElse(state);
		}
		BlockEntity be = ibe.getBlockEntityType().create(BlockPos.ZERO, state);
		if (!(be instanceof SmartBlockEntity piece))
			return null;
		piece.load(kept);
		return piece;
	}
}
