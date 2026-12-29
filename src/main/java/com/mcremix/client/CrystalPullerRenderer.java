package com.mcremix.client;

import com.mcremix.energistics.Energistics;
import com.mcremix.registry.ModEnergistics;
import com.mcremix.registry.ModRefineryUses;
import com.mcremix.registry.ModSilicon;
import com.mcremix.silicon.CrystalPullerBlockEntity;
import com.mcremix.silicon.CrystalPullingRecipe;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;
import com.simibubi.create.foundation.blockEntity.renderer.SafeBlockEntityRenderer;

import dev.engine_room.flywheel.lib.model.baked.PartialModel;

import net.createmod.catnip.render.CachedBuffers;
import net.createmod.catnip.render.SuperByteBuffer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * What is seen through the Crystal Puller's viewport and up its pull chamber's window: the quartz crucible on its
 * floor, glowing over Blazing heat, the polysilicon in it slumping into a pool of melt, and the boule drawn up out of
 * the pool under its seed rod, turning with the pull head's shaft, the pool sinking as the crystal takes it. A finished
 * boule hangs in the pull chamber until it is taken out. Drawn here even with Flywheel on: the furnace has no visual.
 * P-type crystal is drawn a shade warm and N-type a shade cool, as their wafers are; germanium (0.125.0) in its carbon
 * crucible, glowing a duller orange at Hot, a plainer, darker grey.
 */
public class CrystalPullerRenderer extends SafeBlockEntityRenderer<CrystalPullerBlockEntity> {
	private static final float PX = 1 / 16f;
	/** The crucible's inside floor, and the top of its melt when full and when the crystal has taken most of it. */
	public static final float FLOOR = 2.5f * PX, MELT_FULL = 6.5f * PX, MELT_LOW = 4f * PX;
	/** The pull head's underside, where the seed rod comes out of it, in the block above. */
	public static final float HEAD = 1 + 13 * PX;
	/** A whole boule, crown to tail: its body grows under its crown, a 3-pixel cone to the seed. */
	public static final float LENGTH = 18 * PX, CROWN = 3 * PX;
	private static final int P_TINT = 0xF4EAE4, N_TINT = 0xE6EAF8;
	private static final int GERMANIUM_P_TINT = 0xE8DECE, GERMANIUM_N_TINT = 0xDADBD6;
	private static final int GALLIUM_ARSENIDE_TINT = 0xB3A6A8, SILICON_CARBIDE_TINT = 0xB9D88C;

	public CrystalPullerRenderer(BlockEntityRendererProvider.Context context) {}

	@Override
	protected void renderSafe(CrystalPullerBlockEntity be, float partialTicks, PoseStack ms, MultiBufferSource buffer,
		int light, int overlay) {
		Level level = be.getLevel();
		BlockState state = be.getBlockState();
		VertexConsumer solid = buffer.getBuffer(RenderType.cutoutMipped());
		BlockPos above = be.getBlockPos().above();
		int headLight = level == null ? light : LevelRenderer.getLightColor(level, above);
		float angle = level != null && level.getBlockEntity(above) instanceof KineticBlockEntity head
			? KineticBlockEntityRenderer.getAngleForBe(head, above, Direction.Axis.Y) : 0;

		CrystalPullingRecipe recipe = be.loadedRecipe();
		if (recipe == null) {
			// a finished boule hangs clear of the empty floor until it is taken out
			ItemStack made = be.made();
			if (!made.isEmpty())
				boule(state, tint(made), MELT_LOW + 2 * PX, LENGTH, true, angle, headLight, ms, solid);
			else
				seed(state, MELT_FULL + 6 * PX, angle, headLight, ms, solid);
			return;
		}
		boolean hot = be.hot();
		float melt = be.melt(partialTicks), pull = be.pull(partialTicks);
		CachedBuffers.partial(crucible(recipe, hot), state).light(hot ? LightTexture.FULL_BRIGHT : light)
			.renderInto(ms, solid);
		// the pool rises as the charge melts, and sinks as the crystal draws it up
		float top = melt < 1 ? FLOOR + (MELT_FULL - FLOOR) * melt : MELT_FULL - (MELT_FULL - MELT_LOW) * pull;
		if (melt > 0)
			CachedBuffers.partial(ModPartialModels.CRYSTAL_PULLER_MELT, state).translate(0, top, 0)
				.light(hot ? LightTexture.FULL_BRIGHT : light).renderInto(ms, solid);
		if (melt < 1)
			chunks(be, recipe, top, 1 - melt, light, ms, buffer, overlay);
		int tint = tint(recipe.boule());
		if (melt < 1 || pull <= 0)
			seed(state, top + (melt < 1 ? 3 * PX : 0), angle, headLight, ms, solid);
		else
			boule(state, tint, top, LENGTH * pull, false, angle, headLight, ms, solid);
	}

	/**
	 * A crystal's tint, a shade warm for P-type and cool for N-type, as their wafers are; germanium's a plainer, darker
	 * grey than silicon's, without the sky's blue in it; and Applied Energistics' two (0.166.0), gallium arsenide darker
	 * still and silicon carbide bottle green.
	 */
	public static int tint(ItemStack boule) {
		if (Energistics.there()) {
			if (boule.is(ModEnergistics.GALLIUM_ARSENIDE_BOULE.get()))
				return GALLIUM_ARSENIDE_TINT;
			if (boule.is(ModEnergistics.SILICON_CARBIDE_BOULE.get()))
				return SILICON_CARBIDE_TINT;
		}
		if (boule.is(ModRefineryUses.N_TYPE_GERMANIUM_BOULE.get()))
			return GERMANIUM_N_TINT;
		if (boule.is(ModRefineryUses.P_TYPE_GERMANIUM_BOULE.get()))
			return GERMANIUM_P_TINT;
		return boule.is(ModSilicon.N_TYPE_BOULE.get()) ? N_TINT : P_TINT;
	}

	/** The crucible its charge melts in, cold or glowing: silicon's quartz, or germanium's carbon. */
	public static PartialModel crucible(CrystalPullingRecipe recipe, boolean hot) {
		if (recipe.inCarbon())
			return hot ? ModPartialModels.CRYSTAL_PULLER_CARBON_CRUCIBLE_HOT : ModPartialModels.CRYSTAL_PULLER_CARBON_CRUCIBLE;
		return hot ? ModPartialModels.CRYSTAL_PULLER_CRUCIBLE_HOT : ModPartialModels.CRYSTAL_PULLER_CRUCIBLE;
	}

	/**
	 * A boule whose foot is at {@code foot} and whose seed end is {@code length} above it: its body under its crown,
	 * and the seed rod on up to the pull head; a finished one has its tail too, a cone under its body.
	 */
	private static void boule(BlockState state, int tint, float foot, float length, boolean tail, float angle, int light,
		PoseStack ms, VertexConsumer vb) {
		float crownFoot = foot + Math.max(0, length - CROWN);
		float body = crownFoot - foot - (tail ? 2 * PX : 0);
		if (tail)
			tinted(turned(CachedBuffers.partial(ModPartialModels.CRYSTAL_PULLER_TAIL, state), angle).translate(0, foot, 0),
				tint).light(light).renderInto(ms, vb);
		if (body > 0)
			tinted(turned(CachedBuffers.partial(ModPartialModels.CRYSTAL_PULLER_BOULE, state), angle)
				.translate(0, crownFoot - body, 0).scale(1, body / (16 * PX), 1), tint).light(light).renderInto(ms, vb);
		tinted(turned(CachedBuffers.partial(ModPartialModels.CRYSTAL_PULLER_CROWN, state), angle)
			.translate(0, crownFoot, 0), tint).light(light).renderInto(ms, vb);
		seed(state, crownFoot + CROWN, angle, light, ms, vb);
	}

	/** The seed rod, from the pull head down to {@code bottom}. */
	private static void seed(BlockState state, float bottom, float angle, int light, PoseStack ms, VertexConsumer vb) {
		float length = HEAD - bottom;
		if (length <= 0)
			return;
		turned(CachedBuffers.partial(ModPartialModels.CRYSTAL_PULLER_SEED, state), angle).translate(0, bottom, 0)
			.scale(1, length, 1).light(light).renderInto(ms, vb);
	}

	private static SuperByteBuffer tinted(SuperByteBuffer part, int tint) {
		return part.color(tint >> 16 & 255, tint >> 8 & 255, tint & 255, 255);
	}

	/** A part turned about the puller's upright middle, as the seed turns with the shaft. */
	private static SuperByteBuffer turned(SuperByteBuffer part, float angle) {
		return part.translate(.5f, 0, .5f).rotateY(angle).translate(-.5f, 0, -.5f);
	}

	/** The charge's polysilicon still to melt, lying in the pool, the fewer the more has melted. */
	private static void chunks(CrystalPullerBlockEntity be, CrystalPullingRecipe recipe, float top, float left, int light,
		PoseStack ms, MultiBufferSource buffer, int overlay) {
		Ingredient first = recipe.getIngredients().isEmpty() ? null : recipe.getIngredients().get(0);
		if (first == null || first.getItems().length == 0)
			return;
		ItemStack lump = first.getItems()[0];
		int shown = Math.max(1, Math.round(3 * left));
		for (int i = 0; i < shown; i++) {
			ms.pushPose();
			ms.translate(.5f + (i - 1) * 1.6f * PX, top + .4f * PX, .5f + (i % 2 * 2 - 1) * 1.2f * PX);
			ms.mulPose(Axis.YP.rotationDegrees(i * 97 + 30));
			ms.mulPose(Axis.XP.rotationDegrees(90));
			ms.scale(.22f, .22f, .22f);
			Minecraft.getInstance().getItemRenderer().renderStatic(lump, ItemDisplayContext.FIXED, light, overlay, ms,
				buffer, be.getLevel(), (int) be.getBlockPos().asLong() + i);
			ms.popPose();
		}
	}
}
