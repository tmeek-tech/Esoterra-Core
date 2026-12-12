package com.mcremix.client;

import java.util.List;

import com.mcremix.McRemix;
import com.mcremix.element.Element;
import com.mcremix.element.PeriodicTable;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.Music;
import net.minecraft.sounds.Musics;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;

/**
 * The credits that roll when a player has held every element (0.134.0, card 141's pick; {@link FinaleClient}). Under
 * the title the periodic table lights up a square at a time in the order of the elements' numbers, to the game's own
 * end credits music, with a chime as the last square lights; then the table rolls up and away and the lines of
 * tools/gen_accelerator.py's FINALE roll up after it, the last held in the middle a while before the screen fades back
 * to the world. Space rolls them faster, as in the game's own credits, and Esc leaves at any time.
 */
public class FinaleScreen extends Screen {
	private static final ResourceLocation VIGNETTE = new ResourceLocation("textures/misc/vignette.png");
	private static final int TOP = 0xFF0D1017, BOTTOM = 0xFF1B2130;
	private static final int GOLD = 0xF2C64E, TEXT = 0xE8E2D4, GREY = 0x8E897F;
	/** Ticks before the first square lights, between one square and the next, and each takes to light. */
	private static final float FIRST = 30, EVERY = 1.2f, LIGHT = 10;
	/** How faint a square is before it lights, and how much bigger it starts as it does. */
	private static final float UNLIT = 0.12f, POP = 0.3f;
	/** Ticks the lit table holds before the roll starts. */
	private static final float HOLD = 50;
	/** Pixels the roll moves a tick, and how many times that with space held. */
	private static final float SPEED = 0.45f, FAST = 6;
	/** Ticks the screen takes to come up from black, the last line holds in the middle, and the fade back. */
	private static final int FADE_IN = 15, END_HOLD = 100, FADE_OUT = 20;
	/** Pixels over which lines fade out at the screen's top and bottom edges. */
	private static final float EDGE = 24;
	private static final int TITLE_GAP = 14, ROLL_GAP = 28, LINE = 12;

	private enum Kind {
		TEXT, HEADING, DIM, GAP
	}

	private record Line(Kind kind, String key) {
		static Line text(String key) {
			return new Line(Kind.TEXT, key);
		}
	}

	private static final Line GAP = new Line(Kind.GAP, "");
	private static final List<Line> ROLL = List.of(
		Line.text("held"), GAP,
		Line.text("fire"), Line.text("current"), Line.text("air"), Line.text("bank"), Line.text("ore"),
		Line.text("pile"), Line.text("cyclotron"), GAP,
		Line.text("nobody"), Line.text("traps"), GAP, GAP, GAP,
		new Line(Kind.HEADING, "mod"), Line.text("author"), GAP, GAP,
		new Line(Kind.DIM, "built_on"), Line.text("create"), Line.text("power_grid"), Line.text("ftb_quests"),
		new Line(Kind.DIM, "and"), Line.text("minecraft"), GAP, GAP, GAP,
		new Line(Kind.HEADING, "thanks"));

	private int ticks;
	private float scroll, scrollO;
	private boolean fast;
	private int endedAt = -1;

	// laid out in init(), for the screen's size
	private int titleScale, headingScale;
	private float step, tile, tableWidth, tableHeight, blockTop, scrollEnd;

	public FinaleScreen() {
		super(Component.translatable("esoterra_core.finale.title"));
	}

	private static Component line(String key) {
		return Component.translatable("esoterra_core.finale." + key);
	}

	@Override
	protected void init() {
		titleScale = width >= 360 ? 3 : 2;
		headingScale = width >= 300 ? 2 : 1;
		// the squares as big as fit eighteen across, up to their own 16 pixels, a pixel apart
		tile = Mth.clamp((width - 24) / 18f - 1, 4, 16);
		step = tile + 1;
		tableWidth = 18 * step - 1;
		tableHeight = 9.5f * step - 1;
		float titled = 9 * titleScale + TITLE_GAP + tableHeight;
		blockTop = (height - titled) / 2;
		// the roll ends with its last line in the middle of the screen
		float y = rollTop();
		for (int i = 0; i < ROLL.size() - 1; i++)
			y += height(ROLL.get(i));
		scrollEnd = Math.max(0, blockTop + y + height(ROLL.get(ROLL.size() - 1)) / 2f - height / 2f);
	}

	/** Where the roll starts, down from the top of the title. */
	private float rollTop() {
		return 9 * titleScale + TITLE_GAP + tableHeight + ROLL_GAP;
	}

	private int height(Line line) {
		return line.kind() == Kind.HEADING ? 9 * headingScale + 5 : LINE;
	}

	/** When the last square has lit. */
	private static float tableLit() {
		return FIRST + (PeriodicTable.all().size() - 1) * EVERY + LIGHT;
	}

	@Override
	public void tick() {
		// a pause screen in single player stops the game's own ticking of the music, as for its own credits
		if (minecraft.isPaused()) {
			minecraft.getMusicManager().tick();
			minecraft.getSoundManager().tick(false);
		}
		ticks++;
		if (ticks == (int) tableLit())
			minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1, 0.6f));
		scrollO = scroll;
		if (ticks > tableLit() + HOLD)
			scroll = Math.min(scrollEnd, scroll + SPEED * (fast ? FAST : 1));
		if (endedAt < 0 && ticks > tableLit() + HOLD && scroll >= scrollEnd)
			endedAt = ticks;
		if (endedAt >= 0 && ticks - endedAt >= END_HOLD + FADE_OUT)
			onClose();
	}

	@Override
	public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
		if (keyCode == 32)
			fast = true;
		return super.keyPressed(keyCode, scanCode, modifiers);
	}

	@Override
	public boolean keyReleased(int keyCode, int scanCode, int modifiers) {
		if (keyCode == 32)
			fast = false;
		return super.keyReleased(keyCode, scanCode, modifiers);
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
		float t = ticks + partialTick;
		float top = blockTop - Mth.lerp(partialTick, scrollO, scroll);
		g.fillGradient(0, 0, width, height, TOP, BOTTOM);

		float titleAlpha = Mth.clamp(t / 20, 0, 1);
		centred(g, line("title"), top, titleScale, GOLD, titleAlpha);
		table(g, top + 9 * titleScale + TITLE_GAP, t);

		float y = top + rollTop();
		for (Line line : ROLL) {
			int colour = switch (line.kind()) {
				case HEADING -> GOLD;
				case DIM -> GREY;
				default -> TEXT;
			};
			if (line.kind() != Kind.GAP)
				centred(g, line(line.key()), y, line.kind() == Kind.HEADING ? headingScale : 1, colour, 1);
			y += height(line);
		}

		// the game's own credits' vignette, darkening the corners
		RenderSystem.enableBlend();
		RenderSystem.blendFunc(GlStateManager.SourceFactor.ZERO, GlStateManager.DestFactor.ONE_MINUS_SRC_COLOR);
		g.blit(VIGNETTE, 0, 0, 0, 0f, 0f, width, height, width, height);
		RenderSystem.defaultBlendFunc();
		RenderSystem.disableBlend();

		float black = t < FADE_IN ? 1 - t / FADE_IN : endedAt >= 0 ? (t - endedAt - END_HOLD) / FADE_OUT : 0;
		black = Mth.clamp(black, 0, 1);
		if (black > 0)
			g.fill(0, 0, width, height, (int) (black * 255) << 24);
		super.render(g, mouseX, mouseY, partialTick);
	}

	/** The table, its top at y: each square faint till its turn, then lighting up with a little pop. */
	private void table(GuiGraphics g, float y, float t) {
		float left = (width - tableWidth) / 2;
		RenderSystem.enableBlend();
		for (Element element : PeriodicTable.all()) {
			float col, row;
			if (element.group() == 0) {
				int first = element.number() <= 71 ? 57 : 89;
				col = element.number() - first + 2;
				row = element.number() <= 71 ? 7.5f : 8.5f;
			} else {
				col = element.group() - 1;
				row = element.period() - 1;
			}
			float cx = left + col * step + tile / 2, cy = y + row * step + tile / 2;
			float edge = edge(cy);
			if (edge <= 0)
				continue;
			float lit = Mth.clamp((t - FIRST - (element.number() - 1) * EVERY) / LIGHT, 0, 1);
			float size = tile * (lit > 0 && lit < 1 ? 1 + POP * (1 - lit) : 1);
			g.pose().pushPose();
			g.pose().translate(cx, cy, 0);
			g.pose().scale(size / 16, size / 16, 1);
			g.setColor(1, 1, 1, (UNLIT + (1 - UNLIT) * lit) * edge * Mth.clamp(t / 20, 0, 1));
			g.blit(McRemix.asResource("textures/gui/periodic_table/" + element.id() + ".png"), -8, -8, 0, 0, 16, 16,
				16, 16);
			g.pose().popPose();
		}
		g.setColor(1, 1, 1, 1);
		RenderSystem.disableBlend();
	}

	/** Text centred across the screen, its top at y, faded at the screen's edges. */
	private void centred(GuiGraphics g, Component text, float y, int scale, int colour, float alpha) {
		float a = alpha * edge(y + 4.5f * scale);
		if (a < 0.02f)
			return;
		g.pose().pushPose();
		g.pose().translate(width / 2f, y, 0);
		g.pose().scale(scale, scale, 1);
		g.drawString(font, text, -font.width(text) / 2, 0, colour | Mth.clamp((int) (a * 255), 4, 255) << 24, false);
		g.pose().popPose();
	}

	/** 1 well inside the screen, falling to 0 at its top and bottom edges. */
	private float edge(float y) {
		return Mth.clamp(Math.min(y, height - y) / EDGE, 0, 1);
	}

	@Override
	public void removed() {
		minecraft.getMusicManager().stopPlaying(Musics.CREDITS);
	}

	@Override
	public Music getBackgroundMusic() {
		return Musics.CREDITS;
	}
}
