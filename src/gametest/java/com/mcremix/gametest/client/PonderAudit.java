package com.mcremix.gametest.client;

import java.io.IOException;
import java.io.InputStream;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.mcremix.McRemix;
import com.mojang.blaze3d.platform.NativeImage;

import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.registration.StoryBoardEntry;
import net.createmod.ponder.foundation.PonderIndex;
import net.createmod.ponder.foundation.PonderScene;
import net.createmod.ponder.foundation.element.InputWindowElement;
import net.createmod.ponder.foundation.element.TextWindowElement;
import net.createmod.ponder.foundation.registration.PonderLocalization;
import net.createmod.ponder.foundation.registration.PonderSceneRegistry;
import net.createmod.ponder.foundation.ui.PonderUI;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.Font;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * A dev-only check of every Ponder scene this mod registers (never in the jar: it is in the gametest source set). Run a
 * client with {@code ./gradlew runClient -PponderAudit=<options>} and join any world; once in, it:
 * <ul>
 * <li>{@code check}: reads every schematic's palette and says which blocks or block properties don't exist (they load
 * as air or as the default, silently); builds every scene and plays it to its end, catching what throws; and compares
 * every text box's key with the lang file, naming keys that are missing (Ponder shows the raw key) or whose text
 * differs from the code's.</li>
 * <li>{@code shots}: opens each of this mod's own scenes once in Ponder and saves a screenshot at each keyframe (once
 * its text is up) and at the end, to {@code run/ponder-audit/shots/<scene id>/}, saying where a note, pointer,
 * controls box or the build lands badly. {@code create} adds Create's scenes that this mod registers for its own
 * blocks; {@code only=a|b} keeps scenes whose schematic or id contains a or b.</li>
 * <li>{@code film=<from>-<to>}: with {@code shots}, shoots every tick of each scene from {@code from} to {@code to} instead
 * of its keyframes, to {@code shots/<scene id>/film_<tick>.png}: the scene moves on a tick only once a frame of it has
 * been drawn, so each shot is a frame of its own however slowly the game draws (0.89.0, for particles and animated
 * textures).</li>
 * <li>{@code quit}: closes the game when done.</li>
 * </ul>
 * Results are in {@code run/ponder-audit/}: {@code report.txt}, {@code scenes.json} (each scene's keyframes and text),
 * {@code frames.txt} (each scene's camera, with shots) and {@code done} once finished. tools/ponder_sheets.py lays the
 * shots out a sheet per scene.
 */
@Mod.EventBusSubscriber(modid = McRemix.ID, value = Dist.CLIENT)
public final class PonderAudit {
	private static final String OPTIONS = System.getProperty("esoterra_core.ponderAudit");
	/** Ticks a scene plays before each shot, after a seek: Ponder fades its text back in after a skip. */
	private static final int LEAD = 20;
	/** How long after its keyframe a box is shot: its text is in by then. */
	private static final int AFTER_KEYFRAME = 26;

	private static Run run;

	private PonderAudit() {}

	@SubscribeEvent
	public static void onClientTick(TickEvent.ClientTickEvent event) {
		if (OPTIONS == null || event.phase != TickEvent.Phase.END)
			return;
		Minecraft mc = Minecraft.getInstance();
		if (mc.level == null || mc.player == null)
			return;
		if (run == null)
			run = new Run(OPTIONS);
		run.tick(mc);
	}

	/** One scene to look at: the board, as registered for one of its components. */
	private record Board(StoryBoardEntry entry, String schematic, boolean ours) {}

	private static final class Run {
		final boolean check, shots, create, quit;
		final List<String> only = new ArrayList<>();
		/** Filming: the scene ticks shot, first and last; or -1. */
		int filmFrom = -1, filmTo = -1;
		final Path out;
		final List<Board> boards = new ArrayList<>();
		final StringBuilder report = new StringBuilder();
		final JsonArray scenesJson = new JsonArray();
		/** Scenes already shot: a board registered for several components, or twice, is shot once. */
		final Set<String> shotScenes = new HashSet<>();
		int problems;
		boolean started, finished;
		// screenshots
		List<Board> toShoot;
		int shootIndex = -1;
		Shooter shooter;
		int wait = 40;

		Run(String options) {
			boolean check = false, shots = false, create = false, quit = false;
			for (String option : options.split(",")) {
				option = option.trim();
				if (option.equals("check"))
					check = true;
				else if (option.equals("shots"))
					shots = true;
				else if (option.equals("create"))
					create = true;
				else if (option.equals("quit"))
					quit = true;
				else if (option.startsWith("only=")) {
					for (String s : option.substring(5).split("\\|"))
						if (!s.isBlank())
							only.add(s.trim());
				} else if (option.startsWith("film=")) {
					// one tick, or two either way round
					String[] range = option.substring(5).split("-");
					try {
						int a = Integer.parseInt(range[0].trim());
						int b = range.length > 1 ? Integer.parseInt(range[1].trim()) : a;
						filmFrom = Math.max(0, Math.min(a, b));
						filmTo = Math.max(a, b);
					} catch (NumberFormatException e) {
						problem("BAD OPTION " + option + ": film=<from>-<to>, in ticks");
					}
				}
			}
			if (!check && !shots)
				check = true;
			this.check = check;
			this.shots = shots;
			this.create = create;
			this.quit = quit;
			this.out = Minecraft.getInstance().gameDirectory.toPath().resolve("ponder-audit");
		}

		void tick(Minecraft mc) {
			if (finished)
				return;
			if (wait > 0) {
				wait--;
				return;
			}
			if (!started) {
				started = true;
				try {
					Files.createDirectories(out);
					Files.deleteIfExists(out.resolve("done"));
					collectBoards();
					if (check)
						checkAll();
					write("report.txt", report.toString());
					write("scenes.json", new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create()
						.toJson(scenesJson));
				} catch (Throwable t) {
					McRemix.LOGGER.error("Ponder audit failed", t);
					report.append("AUDIT FAILED: ").append(trace(t));
					write("report.txt", report.toString());
				}
				if (shots) {
					// the scene alone: no hotbar or hand under the screen, no toasts over it
					mc.options.hideGui = true;
					mc.getToasts().clear();
					toShoot = new ArrayList<>();
					for (Board board : boards)
						if (board.ours || create)
							toShoot.add(board);
				}
				return;
			}
			if (shots && toShoot != null) {
				if (shooter == null || shooter.tick(mc)) {
					shootIndex++;
					if (shootIndex >= toShoot.size()) {
						toShoot = null;
						mc.setScreen(null);
						// the hotbar and overlays back, for a client kept open after the audit
						mc.options.hideGui = false;
					} else
						shooter = new Shooter(this, toShoot.get(shootIndex), mc);
				}
				return;
			}
			finished = true;
			write("report.txt", report.toString());
			if (!frameLines.isEmpty())
				write("frames.txt", String.join("\n", frameLines) + "\n");
			write("done", "problems " + problems + "\n");
			McRemix.LOGGER.info("Ponder audit done: {} problems, see {}", problems, out);
			if (quit)
				mc.stop();
		}

		boolean wanted(Board board, String sceneId) {
			if (only.isEmpty())
				return true;
			for (String s : only)
				if (board.schematic.contains(s) || (sceneId != null && sceneId.contains(s)))
					return true;
			return false;
		}

		/** Every board this mod registered, once each (a board registered for many components is looked at once). */
		void collectBoards() {
			Map<String, Board> unique = new LinkedHashMap<>();
			for (Map.Entry<ResourceLocation, StoryBoardEntry> e : PonderIndex.getSceneAccess().getRegisteredEntries()) {
				StoryBoardEntry entry = e.getValue();
				if (!entry.getNamespace().equals(McRemix.ID))
					continue;
				String schematic = entry.getSchematicLocation().toString();
				// one lambda class per place a board is registered: the same board from two places is looked at twice
				String key = schematic + "|" + entry.getBoard().getClass().getName();
				unique.putIfAbsent(key, new Board(entry, schematic,
					entry.getSchematicLocation().getNamespace().equals(McRemix.ID)));
			}
			boards.addAll(unique.values());
			boards.sort((a, b) -> a.schematic.compareTo(b.schematic));
		}

		void checkAll() {
			PonderLocalization lang = (PonderLocalization) PonderIndex.getLangAccess();
			Map<String, String> seenScenes = new TreeMap<>();
			Map<String, Boolean> schematicsChecked = new TreeMap<>();
			for (Board board : boards) {
				if (!schematicsChecked.containsKey(board.schematic)) {
					schematicsChecked.put(board.schematic, true);
					checkSchematic(board.entry.getSchematicLocation());
				}
				PonderScene scene;
				try {
					scene = PonderIndex.getSceneAccess().compile(List.of(board.entry)).get(0);
				} catch (Throwable t) {
					problem("CRASH building " + board.schematic + " (for " + board.entry.getComponent() + "): "
						+ trace(t));
					continue;
				}
				String id = scene.getId().toString();
				String twice = seenScenes.put(id + "|" + board.schematic, board.schematic);
				if (twice != null)
					continue;
				if (!wanted(board, id))
					continue;
				JsonObject json = new JsonObject();
				json.addProperty("id", id);
				json.addProperty("schematic", board.schematic);
				json.addProperty("component", board.entry.getComponent().toString());
				json.addProperty("ours", board.ours);
				json.addProperty("total", scene.getTotalTime());
				JsonArray keyframes = new JsonArray();
				for (int k = 0; k < scene.getKeyframeCount(); k++)
					keyframes.add(scene.getKeyframeTime(k));
				json.add("keyframes", keyframes);
				// play it through
				try {
					int limit = scene.getTotalTime() + 200;
					for (int t = 0; t < limit && !scene.isFinished(); t++)
						scene.tick();
					if (!scene.isFinished())
						problem("NEVER FINISHES " + id + " (" + board.schematic + ") within " + limit + " ticks");
				} catch (Throwable t) {
					problem("CRASH playing " + id + " (" + board.schematic + ") at tick " + scene.getCurrentTime()
						+ ": " + trace(t));
				}
				// its text
				Map<String, String> texts = lang.specific.getOrDefault(scene.getId(), Map.of());
				JsonObject text = new JsonObject();
				for (Map.Entry<String, String> t : new TreeMap<>(texts).entrySet()) {
					String key = scene.getId().getNamespace() + ".ponder." + scene.getId().getPath() + "." + t.getKey();
					if (!I18n.exists(key)) {
						problem("MISSING LANG " + key + " (" + board.schematic + "): \"" + t.getValue() + "\"");
						text.addProperty(t.getKey(), "[MISSING] " + t.getValue());
					} else {
						String shown = I18n.get(key);
						text.addProperty(t.getKey(), shown);
						if (!shown.equals(t.getValue()))
							note("LANG DIFFERS " + key + " (" + board.schematic + ")\n    code: " + t.getValue()
								+ "\n    lang: " + shown);
					}
				}
				json.add("text", text);
				scenesJson.add(json);
			}
			report.append("\n").append(boards.size()).append(" boards, ").append(seenScenes.size())
				.append(" scenes, ").append(schematicsChecked.size()).append(" schematics\n");
		}

		/** Every block a schematic names must exist, with properties its block has and values they take. */
		void checkSchematic(ResourceLocation schematic) {
			ResourceLocation file = new ResourceLocation(schematic.getNamespace(),
				"ponder/" + schematic.getPath() + ".nbt");
			Optional<Resource> resource = Minecraft.getInstance().getResourceManager().getResource(file);
			if (resource.isEmpty()) {
				problem("NO SCHEMATIC " + file);
				return;
			}
			CompoundTag tag;
			try (InputStream in = resource.get().open()) {
				tag = NbtIo.readCompressed(in);
			} catch (IOException e) {
				problem("UNREADABLE SCHEMATIC " + file + ": " + e);
				return;
			}
			ListTag palette = tag.getList("palette", Tag.TAG_COMPOUND);
			for (int i = 0; i < palette.size(); i++) {
				CompoundTag state = palette.getCompound(i);
				ResourceLocation name = ResourceLocation.tryParse(state.getString("Name"));
				if (name == null || !BuiltInRegistries.BLOCK.containsKey(name)) {
					problem("UNKNOWN BLOCK " + state.getString("Name") + " in " + schematic + " (loads as air)");
					continue;
				}
				Block block = BuiltInRegistries.BLOCK.get(name);
				CompoundTag props = state.getCompound("Properties");
				for (String prop : props.getAllKeys()) {
					Property<?> property = block.getStateDefinition().getProperty(prop);
					if (property == null)
						problem("UNKNOWN PROPERTY " + name + "[" + prop + "] in " + schematic);
					else if (property.getValue(props.getString(prop)).isEmpty())
						problem("BAD VALUE " + name + "[" + prop + "=" + props.getString(prop) + "] in " + schematic);
				}
			}
		}

		void problem(String line) {
			problems++;
			report.append(line).append('\n');
			McRemix.LOGGER.warn("Ponder audit: {}", line);
		}

		void note(String line) {
			report.append(line).append('\n');
		}

		void write(String name, String text) {
			try {
				Files.writeString(out.resolve(name), text, StandardCharsets.UTF_8);
			} catch (IOException e) {
				McRemix.LOGGER.error("Ponder audit could not write {}", name, e);
			}
		}

		static String trace(Throwable t) {
			StringWriter s = new StringWriter();
			t.printStackTrace(new PrintWriter(s));
			String[] lines = s.toString().split("\n");
			StringBuilder b = new StringBuilder();
			for (int i = 0; i < Math.min(lines.length, 14); i++)
				b.append(lines[i]).append('\n');
			return b.toString();
		}
	}

	/** Ponder's own screen, opened on one scene. Held, its scene moves on only by {@link #step}. */
	private static final class AuditUI extends PonderUI {
		boolean held;
		/** Frames drawn so far. */
		int drawn;

		AuditUI(List<PonderScene> scenes) {
			super(scenes);
		}

		@Override
		public void tick() {
			if (!held)
				super.tick();
		}

		void step() {
			super.tick();
		}

		@Override
		public void render(net.minecraft.client.gui.GuiGraphics graphics, int mouseX, int mouseY, float partialTicks) {
			super.render(graphics, mouseX, mouseY, partialTicks);
			drawn++;
		}
	}

	/** Opens one scene and shoots it at each of its frames, a few ticks apart. */
	private static final class Shooter {
		final Run run;
		final Board board;
		final List<Integer> frames = new ArrayList<>();
		AuditUI ui;
		Path dir;
		String id;
		int frame = -1, wait = 30;
		boolean seeking;
		/** Filming: the frame last shot, and the tick the scene is held at to start. */
		int filmDrawn = -1, filmStart;

		Shooter(Run run, Board board, Minecraft mc) {
			this.run = run;
			this.board = board;
			try {
				List<PonderScene> scenes = PonderIndex.getSceneAccess().compile(List.of(board.entry));
				// each scene once, in a folder of its own (two scenes can share a schematic)
				id = scenes.get(0).getId().toString();
				if (!run.wanted(board, id) || !run.shotScenes.add(id))
					return;
				ui = new AuditUI(new ArrayList<>(scenes));
				mc.setScreen(ui);
				PonderScene scene = ui.getActiveScene();
				int total = scene.getTotalTime();
				int count = run.filmFrom >= 0 ? 0 : scene.getKeyframeCount();
				for (int k = 0; k < count; k++) {
					int at = scene.getKeyframeTime(k) + AFTER_KEYFRAME;
					int next = k + 1 < count ? scene.getKeyframeTime(k + 1) - 2 : total - 1;
					frames.add(Math.max(1, Math.min(at, next)));
				}
				if (run.filmFrom < 0)
					frames.add(Math.max(1, total - 1));
				dir = run.out.resolve("shots").resolve(id.replace(':', '/'));
				Files.createDirectories(dir);
				try (var old = Files.list(dir)) {
					old.forEach(p -> p.toFile().delete());
				}
			} catch (Throwable t) {
				run.problem("CRASH opening " + board.schematic + ": " + Run.trace(t));
				ui = null;
			}
		}

		/** True once done. */
		boolean tick(Minecraft mc) {
			if (ui == null)
				return true;
			if (mc.screen != ui) {
				run.problem("SCREEN CLOSED while shooting " + board.schematic);
				return true;
			}
			if (wait > 0) {
				wait--;
				return false;
			}
			if (run.filmFrom >= 0)
				return film(mc);
			if (seeking) {
				// the frame is up: shoot it
				shoot(mc);
				seeking = false;
				wait = 1;
				return false;
			}
			frame++;
			if (frame >= frames.size())
				return true;
			int at = frames.get(frame);
			try {
				ui.seekToTime(Math.max(0, at - LEAD));
			} catch (Throwable t) {
				run.problem("CRASH seeking " + board.schematic + " to " + (at - LEAD) + ": " + Run.trace(t));
				return true;
			}
			mc.getToasts().clear();
			seeking = true;
			wait = LEAD;
			return false;
		}

		/**
		 * Filming: played up to the first tick, the scene is held; each tick a new frame of it has been drawn, that frame
		 * is shot and the scene moves on a tick.
		 */
		boolean film(Minecraft mc) {
			PonderScene scene = ui.getActiveScene();
			if (!seeking) {
				// seeks to LEAD ticks before the first tick, at most to the start, and plays up to it, so its text is in
				filmStart = Math.min(run.filmFrom, scene.getTotalTime() - 1);
				int to = Math.max(0, filmStart - LEAD);
				try {
					ui.seekToTime(to);
				} catch (Throwable t) {
					run.problem("CRASH seeking " + board.schematic + " to " + to + ": " + Run.trace(t));
					return true;
				}
				mc.getToasts().clear();
				seeking = true;
				return false;
			}
			if (!ui.held) {
				if (scene.getCurrentTime() < filmStart && !scene.isFinished())
					return false;
				ui.held = true;
				filmDrawn = ui.drawn;
				return false;
			}
			if (ui.drawn == filmDrawn)
				return false;
			int at = scene.getCurrentTime();
			if (at > run.filmTo || scene.isFinished())
				return true;
			try (NativeImage image = Screenshot.takeScreenshot(mc.getMainRenderTarget())) {
				image.writeToFile(dir.resolve(String.format(Locale.ROOT, "film_%04d.png", at)));
			} catch (Throwable t) {
				run.problem("SCREENSHOT FAILED " + board.schematic + " film " + at + ": " + t);
			}
			ui.step();
			filmDrawn = ui.drawn;
			return false;
		}

		void shoot(Minecraft mc) {
			PonderScene scene = ui.getActiveScene();
			String name = String.format(Locale.ROOT, "%02d_t%04d.png", frame, scene.getCurrentTime());
			try {
				layout(mc, scene, name);
			} catch (Throwable t) {
				run.problem("LAYOUT CHECK FAILED " + board.schematic + " " + name + ": " + Run.trace(t));
			}
			try (NativeImage image = Screenshot.takeScreenshot(mc.getMainRenderTarget())) {
				image.writeToFile(dir.resolve(name));
			} catch (Throwable t) {
				run.problem("SCREENSHOT FAILED " + board.schematic + " " + name + ": " + t);
			}
		}

		/**
		 * Where things land on this screen (1280x720 is 427x240 at the GUI scale it picks, as are 1440p and 4K: the
		 * shortest a 16:9 screen gets): each text box, placed as Ponder places it (TextWindowElement.render), and what
		 * it points at; each showControls box; and, at the end, the whole build. A text box over the buttons, a box or
		 * pointer off the screen, a pointer on the title's words and a build cut off at the top are problems. Each
		 * scene's camera goes to frames.txt, for tools to work out framings.
		 */
		void layout(Minecraft mc, PonderScene scene, String shot) throws ReflectiveOperationException {
			if (TEXT == null) {
				TEXT = field(TextWindowElement.class, "bakedText");
				GETTER = field(TextWindowElement.class, "textGetter");
				VEC = field(TextWindowElement.class, "vec");
				Y = field(TextWindowElement.class, "y");
				NEAR = field(TextWindowElement.class, "nearScene");
				SPACE = field(InputWindowElement.class, "sceneSpace");
				POINTING = field(InputWindowElement.class, "direction");
				KEY = field(InputWindowElement.class, "key");
				ICON = field(InputWindowElement.class, "icon");
				ITEM = field(InputWindowElement.class, "item");
			}
			int w = ui.width, h = ui.height;
			PonderScene.SceneTransform transform = scene.getTransform();
			Font font = mc.font;
			String where = id + " " + shot;
			// the title's words and icon as PonderUI draws them (the streak behind them is see-through): its icon's box
			// at 21, 21, "Pondering about..." at 59, 25 and the title under it, wrapped at 180. A pointer within 6 of
			// the words reads as part of them.
			List<float[]> title = new ArrayList<>();
			title.add(new float[] {19, 19, 53, 53});
			title.add(new float[] {57, 23, 59 + font.width("Pondering about...") + 6, 35});
			List<FormattedText> titleLines = font.getSplitter().splitLines(scene.getTitle(), 180, Style.EMPTY);
			for (int i = 0; i < titleLines.size(); i++)
				title.add(new float[] {57, 37 + i * font.lineHeight, 59 + font.width(titleLines.get(i)) + 6,
					48 + i * font.lineHeight});
			List<String> found = new ArrayList<>();
			scene.forEachVisible(TextWindowElement.class, text -> {
				try {
					if (text.getFade(0) < 1 / 16f)
						return;
					String words = (String) TEXT.get(text);
					if (words == null)
						words = ((java.util.function.Supplier<?>) GETTER.get(text)).get().toString();
					Vec3 vec = (Vec3) VEC.get(text);
					Vec2 at = vec != null ? transform.sceneToScreen(vec, 0)
						: new Vec2(w / 2f, (h - 200) / 2f + Y.getInt(text) - 8);
					float yDiff = (h / 2f - at.y - 10) / 100f;
					int targetX = (int) (w * Mth.lerp(yDiff * yDiff, 6f / 8, 5f / 8));
					if (NEAR.getBoolean(text))
						targetX = (int) Math.min(targetX, at.x + 50);
					int textWidth = Math.min(w - targetX, 180);
					int lines = font.getSplitter().splitLines(words, textWidth, Style.EMPTY).size();
					float top = at.y - 1, bottom = at.y + 6 + lines * font.lineHeight;
					String quote = "\"" + (words.length() > 40 ? words.substring(0, 40) + "..." : words) + "\"";
					if (bottom > h - 52)
						found.add(String.format(Locale.ROOT, "TEXT OVER BUTTONS %s %s: box to y %.0f of %d", where,
							quote, bottom, h));
					if (top < 0)
						found.add(String.format(Locale.ROOT, "TEXT OFF THE TOP %s %s: box from y %.0f", where, quote,
							top));
					if (vec != null && (at.x < 0 || at.x > w || at.y < 0 || at.y > h))
						found.add(String.format(Locale.ROOT, "POINTER OFF SCREEN %s %s: at %.0f, %.0f", where, quote,
							at.x, at.y));
					else if (vec != null && title.stream().anyMatch(b -> at.x >= b[0] && at.x <= b[2] && at.y >= b[1]
						&& at.y <= b[3]))
						found.add(String.format(Locale.ROOT, "POINTER UNDER THE TITLE %s %s: at %.0f, %.0f", where,
							quote, at.x, at.y));
				} catch (ReflectiveOperationException e) {
					throw new IllegalStateException(e);
				}
			});
			// each showControls box, sized and placed as Ponder does (InputWindowElement.render and
			// PonderUI.renderSpeechBox)
			scene.forEachVisible(InputWindowElement.class, input -> {
				try {
					if (input.getFade(0) < 1 / 16f)
						return;
					Vec2 at = transform.sceneToScreen((Vec3) SPACE.get(input), 0);
					ResourceLocation key = (ResourceLocation) KEY.get(input);
					ItemStack item = (ItemStack) ITEM.get(input);
					int bw = (ICON.get(input) != null ? 24 : 0) + (item != null && !item.isEmpty() ? 24 : 0)
						+ (key != null ? font.width(PonderIndex.getLangAccess().getShared(key)) : 0);
					int bh = 24;
					float x0, y0;
					switch ((Pointing) POINTING.get(input)) {
						case DOWN -> { x0 = at.x - bw / 2f; y0 = at.y - bh - 10; }
						case UP -> { x0 = at.x - bw / 2f; y0 = at.y + 10; }
						case LEFT -> { x0 = at.x + 10; y0 = at.y - bh / 2f; }
						default -> { x0 = at.x - bw - 10; y0 = at.y - bh / 2f; }
					}
					// its border reaches 3 past the box
					if (x0 - 3 < 0 || y0 - 3 < 0 || x0 + bw + 3 > w || y0 + bh + 3 > h)
						found.add(String.format(Locale.ROOT, "CONTROLS OFF SCREEN %s: box %.0f, %.0f to %.0f, %.0f",
							where, x0 - 3, y0 - 3, x0 + bw + 3, y0 + bh + 3));
				} catch (ReflectiveOperationException e) {
					throw new IllegalStateException(e);
				}
			});
			found.forEach(run::problem);
			if (frame != frames.size() - 1)
				return;

			// the camera: where the point it turns about lands, and where each block's step from it goes
			float s = scene.getScaleFactor(), yOffset = scene.getYOffset();
			int size = scene.getBasePlateSize();
			Vec3 pivot = new Vec3(size / 2f + scene.getBasePlateOffsetX(), 1 - yOffset,
				size / 2f + scene.getBasePlateOffsetZ());
			Vec2 o = transform.sceneToScreen(pivot, 0);
			Vec2 ex = transform.sceneToScreen(pivot.add(1, 0, 0), 0);
			Vec2 ey = transform.sceneToScreen(pivot.add(0, 1, 0), 0);
			Vec2 ez = transform.sceneToScreen(pivot.add(0, 0, 1), 0);
			// the build, every block of the world that isn't air, in its own place
			float top = Float.MAX_VALUE, low = -Float.MAX_VALUE, left = Float.MAX_VALUE, right = -Float.MAX_VALUE;
			float plateLow = -Float.MAX_VALUE;
			BoundingBox bounds = scene.getBounds();
			for (BlockPos pos : BlockPos.betweenClosed(bounds.minX(), bounds.minY(), bounds.minZ(), bounds.maxX(),
				bounds.maxY(), bounds.maxZ())) {
				if (scene.getWorld().getBlockState(pos).isAir())
					continue;
				for (int corner = 0; corner < 8; corner++) {
					Vec2 p = transform.sceneToScreen(new Vec3(pos.getX() + (corner & 1), pos.getY() + (corner >> 1 & 1),
						pos.getZ() + (corner >> 2 & 1)), 0);
					if (pos.getY() == 0) {
						plateLow = Math.max(plateLow, p.y);
						continue;
					}
					top = Math.min(top, p.y);
					low = Math.max(low, p.y);
					left = Math.min(left, p.x);
					right = Math.max(right, p.x);
				}
			}
			frameLines.add(String.format(Locale.ROOT,
				"%s schematic %s screen %d %d scale %.3f yoffset %.2f plate %d pivot %.3f %.3f %.3f o %.2f %.2f"
					+ " x %.3f %.3f y %.3f %.3f z %.3f %.3f build %.1f %.1f %.1f %.1f platelow %.1f",
				id, board.schematic, w, h, s, yOffset, size, pivot.x, pivot.y, pivot.z, o.x, o.y, ex.x - o.x,
				ex.y - o.y, ey.x - o.x, ey.y - o.y, ez.x - o.x, ez.y - o.y, top, low, left, right, plateLow));
			if (top < 0)
				run.problem(String.format(Locale.ROOT, "BUILD CUT AT THE TOP %s: from y %.0f", where, top));
		}
	}

	/** One line per scene shot: its camera and where its build lands on screen. */
	private static final List<String> frameLines = new ArrayList<>();
	/** TextWindowElement's and InputWindowElement's own fields, looked up once a world is joined: loading Ponder's
	 * classes while mods are still being built breaks Create's registration. */
	private static java.lang.reflect.Field TEXT, GETTER, VEC, Y, NEAR, SPACE, POINTING, KEY, ICON, ITEM;

	private static java.lang.reflect.Field field(Class<?> owner, String name) {
		try {
			java.lang.reflect.Field f = owner.getDeclaredField(name);
			f.setAccessible(true);
			return f;
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException(e);
		}
	}

}
