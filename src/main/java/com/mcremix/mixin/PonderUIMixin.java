package com.mcremix.mixin;

import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mcremix.client.PonderPause;

import net.createmod.ponder.foundation.ui.AbstractPonderScreen;
import net.createmod.ponder.foundation.ui.PonderButton;
import net.createmod.ponder.foundation.ui.PonderUI;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/**
 * A pause button on Ponder's scenes ({@link PonderPause}). Paused, the screen holds its scene the way Identify does:
 * the scene gets no ticks, and it, its text and everything in it that animates are drawn at the frame time it stopped
 * at ({@code PonderUI.ponderPartialTicksPaused}). Nothing else of Identify comes with it, so the text stays up.
 */
@Mixin(value = PonderUI.class, remap = false)
public abstract class PonderUIMixin extends AbstractPonderScreen implements PonderPause.Pausable {
	private static final String IDENTIFY_MODE = "Lnet/createmod/ponder/foundation/ui/PonderUI;identifyMode:Z";

	@Shadow
	private PonderButton replay;

	@Unique
	private boolean esoterra_core$paused;
	@Unique
	private PonderPause.Button esoterra_core$pause;

	@Override
	public boolean esoterra_core$paused() {
		return esoterra_core$paused;
	}

	/**
	 * Between Next and Replay, so the buttons that start and stop a scene sit together; there is room there on the
	 * narrowest screen. Its key is the forward key, as Ponder's own buttons take the other movement keys.
	 */
	@Inject(method = "init()V", at = @At("TAIL"), remap = true)
	private void esoterra_core$addPause(CallbackInfo ci) {
		esoterra_core$pause = new PonderPause.Button(replay.getX() - 28, replay.getY());
		esoterra_core$pause.withShortcut(Minecraft.getInstance().options.keyUp)
			.showing(PonderPause.icon(this::esoterra_core$paused))
			.enableFade(0, 5)
			.withCallback(this::esoterra_core$toggle);
		addRenderableWidget(esoterra_core$pause);
	}

	/** Ponder opens on a held W, so its key counts again only once it has been let go ({@link PonderPause.Button}). */
	@Inject(method = "tick()V", at = @At("HEAD"), remap = true)
	private void esoterra_core$watchKey(CallbackInfo ci) {
		if (esoterra_core$pause != null)
			esoterra_core$pause.tickKey();
	}

	/** It stops at the frame on screen: Identify's frozen frame time, if Identify has the scene held already. */
	@Unique
	private void esoterra_core$toggle() {
		if (!esoterra_core$paused)
			PonderUI.ponderPartialTicksPaused = PonderUI.getPartialTicks();
		esoterra_core$paused = !esoterra_core$paused;
	}

	@Inject(method = "replay", at = @At("HEAD"))
	private void esoterra_core$playOnReplay(CallbackInfo ci) {
		esoterra_core$paused = false;
	}

	/** Going to another scene plays it, as it turns Identify off. */
	@Inject(method = "scroll", at = @At("RETURN"))
	private void esoterra_core$playOnOtherScene(boolean forward, CallbackInfoReturnable<Boolean> cir) {
		if (cir.getReturnValueZ())
			esoterra_core$paused = false;
	}

	/** Paused, the scene gets no ticks... */
	@WrapOperation(method = "tick()V", remap = true,
		at = @At(value = "FIELD", target = IDENTIFY_MODE, opcode = Opcodes.GETFIELD, remap = false))
	private boolean esoterra_core$holdTicks(PonderUI ui, Operation<Boolean> original) {
		return original.call(ui) || esoterra_core$paused;
	}

	/** ...and is drawn at the frame time it stopped at, as are the buttons and bar under it... */
	@WrapOperation(method = "renderWindow", at = @At(value = "FIELD", target = IDENTIFY_MODE, opcode = Opcodes.GETFIELD))
	private boolean esoterra_core$holdFrame(PonderUI ui, Operation<Boolean> original) {
		return original.call(ui) || esoterra_core$paused;
	}

	/** ...and its text, which stays up: the first check, which hides it in Identify, is left alone... */
	@WrapOperation(method = "renderOverlay",
		at = @At(value = "FIELD", target = IDENTIFY_MODE, opcode = Opcodes.GETFIELD, ordinal = 1))
	private boolean esoterra_core$holdText(PonderUI ui, Operation<Boolean> original) {
		return original.call(ui) || esoterra_core$paused;
	}

	/** ...and whatever else asks Ponder for its frame time, such as Create's shafts turning in the scene. */
	@WrapOperation(method = "getPartialTicks",
		at = @At(value = "FIELD", target = IDENTIFY_MODE, opcode = Opcodes.GETFIELD))
	private static boolean esoterra_core$holdAnimations(PonderUI ui, Operation<Boolean> original) {
		return original.call(ui) || ((PonderPause.Pausable) ui).esoterra_core$paused();
	}

	/** Lit while paused, as Identify's and Slow Text's buttons are while they are on. */
	@Inject(method = "renderWidgets", at = @At("HEAD"))
	private void esoterra_core$lightPause(GuiGraphics graphics, int mouseX, int mouseY, float partialTicks, CallbackInfo ci) {
		if (esoterra_core$pause == null)
			return;
		if (esoterra_core$paused)
			esoterra_core$pause.flash();
		else
			esoterra_core$pause.dim();
	}

	/** Its name under it when hovered, where Ponder writes its own buttons' names. */
	@Inject(method = "renderHoverTooltips", at = @At("TAIL"))
	private void esoterra_core$pauseLabel(GuiGraphics graphics, int color, CallbackInfo ci) {
		if (esoterra_core$pause == null || !esoterra_core$pause.isHoveredOrFocused())
			return;
		graphics.pose().pushPose();
		graphics.pose().translate(0, 0, 500);
		graphics.drawCenteredString(font, Component.translatable(esoterra_core$paused ? PonderPause.PLAY : PonderPause.PAUSE),
			esoterra_core$pause.getX() + 10, height - 16, color);
		graphics.pose().popPose();
	}
}
