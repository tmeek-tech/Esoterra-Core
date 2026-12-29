package com.mcremix.gametest;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.HexFormat;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import com.mcremix.McRemix;
import com.mcremix.compat.QuestBook;
import com.mcremix.energistics.Energistics;
import com.mcremix.ores.ElementCaves;
import com.mojang.brigadier.exceptions.CommandSyntaxException;

import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Items;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * The FTB Quests book the mod ships (made by tools/gen_quests.py) and the installer that copies it into
 * config/ftbquests/quests. FTB Quests itself is not loaded here, so these check what the book names against the game's
 * registries, and the installer against a folder of its own.
 */
@GameTestHolder(McRemix.ID)
@PrefixGameTestTemplate(false)
public class QuestBookTests {
	private static final Pattern ITEM = Pattern.compile("^\\s*(?:item|icon): \"([^\"]+)\"$", Pattern.MULTILINE);
	private static final Pattern OBSERVE_TYPE = Pattern.compile("^\\s*observe_type: (\\d+)$", Pattern.MULTILINE);
	private static final Pattern TO_OBSERVE = Pattern.compile("^\\s*to_observe: \"([^\"]+)\"$", Pattern.MULTILINE);
	private static final Pattern STRUCTURE = Pattern.compile("^\\s*structure: \"#([^\"]+)\"$", Pattern.MULTILINE);
	private static final Pattern STAT = Pattern.compile("^\\s*stat: \"([^\"]+)\"$", Pattern.MULTILINE);
	private static final Pattern DIMENSION = Pattern.compile("^\\s*dimension: \"([^\"]+)\"$", Pattern.MULTILINE);
	private static final Pattern IMAGE = Pattern.compile("^\\s*image: \"([^\"]+)\"$", Pattern.MULTILINE);
	/** The picture on FTB Quests' custom icon item, which is how a quest or chapter shows a picture as its icon. */
	private static final Pattern CUSTOM_ICON = Pattern.compile("^\\s*Icon: \"([^\"]+)\"$", Pattern.MULTILINE);
	private static final Pattern ADVANCEMENT = Pattern.compile("^\\s*advancement: \"([^\"]+)\"$", Pattern.MULTILINE);
	/** A chapter picture that opens a quest when clicked (which is what lets its hover text show). */
	private static final Pattern CLICK = Pattern.compile("^\\s*click: \"#([0-9A-F]{16})\"$", Pattern.MULTILINE);
	private static final Pattern ID = Pattern.compile("^\\s*id: \"([0-9A-F]{16})\"$", Pattern.MULTILINE);
	private static final Pattern DEPENDENCIES = Pattern.compile("dependencies: \\[([^\\]]*)\\]");
	private static final Pattern QUOTED = Pattern.compile("\"([0-9A-F]{16})\"");

	/** Where Applied Energistics' chapter is in the books that have it. */
	private static final String ENERGISTICS_CHAPTER = "chapters/energistics.snbt";
	/** The book of a game with none of the mods that change it, and every book there is. */
	private static final Set<String> PLAIN = Set.of();
	private static final List<Set<String>> BOOKS = List.of(PLAIN, Set.of(QuestBook.CAVES), Set.of(QuestBook.ENERGISTICS),
		Set.of(QuestBook.CAVES, QuestBook.ENERGISTICS));

	/** Whether a picture a book names ({@code namespace:textures/....png}) is among the mod's assets. */
	private static boolean picture(String location) {
		ResourceLocation id = ResourceLocation.tryParse(location);
		return id != null && id.getPath().endsWith(".png")
			&& QuestBook.class.getResource("/assets/" + id.getNamespace() + "/" + id.getPath()) != null;
	}

	private static List<String> all(Pattern pattern, String text) {
		List<String> found = new ArrayList<>();
		Matcher m = pattern.matcher(text);
		while (m.find())
			found.add(m.group(1));
		return found;
	}

	/**
	 * Every item a quest asks for or shows exists, every block state a quest looks for parses against its block, every
	 * block tag it looks for has blocks in it, every stat it counts is one the game keeps (the off-roader's distance),
	 * any structure tag a quest wants has structures in it (none since the ruins chapter went, 0.94.0), every dimension a
	 * quest sends you to is in the game (the moon's), every picture a chapter or quest shows is in the mod (0.120.0's
	 * Periodic Table squares), every advancement a quest waits on is loaded (an element's, earned by holding it), and
	 * every quest a quest waits on, or a picture opens, is in the book. So for the books of games with Esoterra: Depths'
	 * element caves (0.161.0) or Applied Energistics (0.165.0) as well, whose things are only looked for in one.
	 */
	@GameTest(template = GT.PLATFORM)
	public static void questBookNamesThingsThatExist(GameTestHelper h) throws IOException {
		for (Set<String> with : BOOKS)
			namesThingsThatExist(h, QuestBook.Book.read(QuestBook::resource, with));
		h.succeed();
	}

	/**
	 * Whether an id is one of Esoterra: Depths' in a game without its element caves, or of Applied Energistics' in a game
	 * without that, which nothing can be said of.
	 */
	private static boolean elsewhere(String id) {
		return id.startsWith(ElementCaves.DEPTHS + ":") && !ElementCaves.there()
			|| id.startsWith(Energistics.ID + ":") && !Energistics.there();
	}

	/**
	 * Whether an item is one of this mod's that only a game with Applied Energistics has (0.166.0's photomasks and
	 * crystals), named by that mod's chapter in a game without it: its model shows it is one, and not a slip of the pen.
	 */
	private static boolean onlyBesideEnergistics(String chapter, String item) {
		return !Energistics.there() && chapter.equals(ENERGISTICS_CHAPTER) && item.startsWith(McRemix.ID + ":")
			&& QuestBook.class.getResource("/assets/" + McRemix.ID + "/models/item/" + item.substring(McRemix.ID.length() + 1)
				+ ".json") != null;
	}

	private static void namesThingsThatExist(GameTestHelper h, QuestBook.Book book) throws IOException {
		h.assertTrue(book.files().keySet().stream().filter(n -> n.startsWith("chapters/")).count() >= 10,
			"the book should have its chapters");
		Set<String> ids = new HashSet<>(), wanted = new HashSet<>();
		int observations = 0, dimensions = 0, pictures = 0, advancements = 0;
		for (Map.Entry<String, byte[]> file : book.files().entrySet()) {
			String name = file.getKey(), text = new String(file.getValue(), StandardCharsets.UTF_8);
			for (String item : all(ITEM, text)) {
				// FTB Quests reads an icon as an item: a picture named there shows as a missing item, a purple "?"
				h.assertTrue(!item.contains(":textures/"),
					name + " names a picture as an item (it goes on a ftbquests:custom_icon): " + item);
				ResourceLocation id = ResourceLocation.tryParse(item);
				h.assertTrue(id != null && (elsewhere(item) || onlyBesideEnergistics(name, item)
					|| ForgeRegistries.ITEMS.containsKey(id) && ForgeRegistries.ITEMS.getValue(id) != Items.AIR),
					name + " names an item that doesn't exist: " + item);
			}
			List<String> types = all(OBSERVE_TYPE, text), targets = all(TO_OBSERVE, text);
			h.assertTrue(types.size() == targets.size(), name + " should give each observation one thing to look at");
			for (int i = 0; i < types.size(); i++, observations++) {
				String target = targets.get(i);
				if (target.startsWith("#")) {
					h.assertTrue(types.get(i).equals("1"), name + " should look for " + target + " as a block tag");
					if (elsewhere(target.substring(1)))
						continue;
					var tag = BuiltInRegistries.BLOCK.getTag(TagKey.create(Registries.BLOCK, new ResourceLocation(target.substring(1))));
					h.assertTrue(tag.isPresent() && tag.get().size() > 0, name + " looks for an empty block tag: " + target);
				} else {
					h.assertTrue(types.get(i).equals("2"), name + " should look for " + target + " as a block state");
					if (elsewhere(target))
						continue;
					try {
						BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK.asLookup(), target, false);
					} catch (CommandSyntaxException e) {
						throw new AssertionError(name + " looks for a block state that can't be: " + target + " (" + e.getMessage() + ")");
					}
				}
			}
			for (String stat : all(STAT, text)) {
				ResourceLocation id = ResourceLocation.tryParse(stat);
				h.assertTrue(id != null && BuiltInRegistries.CUSTOM_STAT.containsKey(id),
					name + " counts a stat the game doesn't keep: " + stat);
			}
			for (String structure : all(STRUCTURE, text)) {
				var tag = h.getLevel().registryAccess().registryOrThrow(Registries.STRUCTURE)
					.getTag(TagKey.create(Registries.STRUCTURE, new ResourceLocation(structure)));
				h.assertTrue(tag.isPresent() && tag.get().size() > 0, name + " wants a structure tag that's empty: #" + structure);
			}
			for (String dimension : all(DIMENSION, text)) {
				ResourceLocation id = ResourceLocation.tryParse(dimension);
				h.assertTrue(id != null && h.getLevel().getServer()
					.getLevel(ResourceKey.create(Registries.DIMENSION, id)) != null,
					name + " sends you to a dimension that isn't there: " + dimension);
				dimensions++;
			}
			for (String icon : all(CUSTOM_ICON, text)) {
				h.assertTrue(picture(icon), name + " shows a picture that isn't in the mod: " + icon);
				pictures++;
			}
			for (String image : all(IMAGE, text)) {
				h.assertTrue(picture(image), name + " draws a picture that isn't in the mod: " + image);
				pictures++;
			}
			for (String advancement : all(ADVANCEMENT, text)) {
				ResourceLocation id = ResourceLocation.tryParse(advancement);
				h.assertTrue(id != null && h.getLevel().getServer().getAdvancements().getAdvancement(id) != null,
					name + " waits on an advancement that isn't loaded: " + advancement);
				advancements++;
			}
			for (String id : all(ID, text))
				h.assertTrue(ids.add(id), name + " repeats the id " + id);
			for (String list : all(DEPENDENCIES, text))
				wanted.addAll(all(QUOTED, list));
			wanted.addAll(all(CLICK, text));
		}
		h.assertTrue(observations > 0, "the book should have quests that look at a working block");
		h.assertTrue(dimensions > 0, "the book should have a quest for reaching the moon");
		h.assertTrue(pictures >= 118, "the Periodic Table should show a square for every element, not " + pictures);
		h.assertTrue(advancements >= 21, "the Periodic Table should tick off every element in reach, not " + advancements);
		wanted.removeAll(ids);
		h.assertTrue(wanted.isEmpty(), "quests wait on quests that aren't in the book: " + wanted);
	}

	/**
	 * The two books (0.161.0): the one for a game without the element caves never speaks of Esoterra: Depths' blocks, and the
	 * one with them has the same chapters and every quest of the other's under the same id, so that progress carries over
	 * when a game gains or loses the caves, with a few quests of its own.
	 */
	@GameTest(template = GT.PLATFORM)
	public static void theElementCavesHaveABookOfTheirOwn(GameTestHelper h) throws IOException {
		QuestBook.Book plain = QuestBook.Book.read(QuestBook::resource, PLAIN),
			caves = QuestBook.Book.read(QuestBook::resource, Set.of(QuestBook.CAVES));
		h.assertTrue(plain.files().keySet().equals(caves.files().keySet()), "both books should have the same files, and not "
			+ plain.files().keySet() + " and " + caves.files().keySet());
		h.assertFalse(plain.version().equals(caves.version()), "each book should have a version of its own");
		Set<String> ids = ids(plain), withCaves = ids(caves);
		h.assertTrue(withCaves.containsAll(ids) && withCaves.size() > ids.size(),
			"the caves' book should have every quest of the other, and more");
		String depths = "\"" + ElementCaves.DEPTHS + ":";
		int chapters = 0;
		for (Map.Entry<String, byte[]> file : plain.files().entrySet()) {
			h.assertFalse(new String(file.getValue(), StandardCharsets.UTF_8).contains(depths),
				file.getKey() + " should not ask for Esoterra: Depths' blocks without it");
			if (new String(caves.files().get(file.getKey()), StandardCharsets.UTF_8).contains(depths))
				chapters++;
		}
		h.assertTrue(chapters >= 4, "with the caves, the chapters about their elements should ask for their blocks, not " + chapters);
		h.succeed();
	}

	/**
	 * Applied Energistics' chapter (0.165.0) is added to either book where that mod is, changing none of its other files,
	 * which never ask for that mod's things.
	 */
	@GameTest(template = GT.PLATFORM)
	public static void appliedEnergisticsAddsAChapter(GameTestHelper h) throws IOException {
		String theirs = "\"" + Energistics.ID + ":", chapter = ENERGISTICS_CHAPTER;
		for (Set<String> without : List.of(PLAIN, Set.of(QuestBook.CAVES))) {
			Set<String> with = new HashSet<>(without);
			with.add(QuestBook.ENERGISTICS);
			QuestBook.Book book = QuestBook.Book.read(QuestBook::resource, without),
				more = QuestBook.Book.read(QuestBook::resource, with);
			h.assertFalse(book.version().equals(more.version()), "the book with that chapter should have a version of its own");
			h.assertTrue(more.files().containsKey(chapter), "it should have the chapter");
			h.assertTrue(more.files().size() == book.files().size() + 1, "and only that one more");
			for (Map.Entry<String, byte[]> file : book.files().entrySet()) {
				h.assertTrue(Arrays.equals(more.files().get(file.getKey()), file.getValue()), file.getKey() + " should be the same");
				h.assertFalse(new String(file.getValue(), StandardCharsets.UTF_8).contains(theirs),
					file.getKey() + " should ask for nothing of that mod's");
			}
		}
		h.succeed();
	}

	/** Each game's book takes the place of any other's as an update does, whatever mods it gained or lost in between. */
	@GameTest(template = GT.PLATFORM)
	public static void eachGameGetsItsOwnBook(GameTestHelper h) throws IOException {
		Path tmp = Files.createTempDirectory("esoterra_core_questbooks");
		try {
			for (int from = 0; from < BOOKS.size(); from++)
				for (int to = 0; to < BOOKS.size(); to++) {
					if (from == to)
						continue;
					for (Set<String> with : List.of(BOOKS.get(from), BOOKS.get(to))) {
						QuestBook.Result result = QuestBook.install(tmp, QuestBook::resource, with);
						if (with == BOOKS.get(to))
							h.assertTrue(result == QuestBook.Result.UPDATED, "one book should take another's place, not " + result);
					}
					Map<String, byte[]> files = QuestBook.Book.read(QuestBook::resource, BOOKS.get(to)).files();
					for (Map.Entry<String, byte[]> file : files.entrySet())
						h.assertTrue(Arrays.equals(Files.readAllBytes(tmp.resolve(file.getKey())), file.getValue()),
							file.getKey() + " should be the book's of a game " + BOOKS.get(to));
					try (Stream<Path> chapters = Files.list(tmp.resolve("chapters"))) {
						h.assertTrue(chapters.count() == files.keySet().stream().filter(n -> n.startsWith("chapters/")).count(),
							"no chapter of another game's book should be left");
					}
					h.assertTrue(QuestBook.install(tmp, QuestBook::resource, BOOKS.get(to)) == QuestBook.Result.UP_TO_DATE,
						"the same book should be left be");
				}
		} finally {
			try (Stream<Path> walk = Files.walk(tmp)) {
				walk.sorted(Comparator.reverseOrder()).forEach(p -> p.toFile().delete());
			}
		}
		h.succeed();
	}

	private static Set<String> ids(QuestBook.Book book) {
		Set<String> ids = new HashSet<>();
		book.files().values().forEach(file -> ids.addAll(all(ID, new String(file, StandardCharsets.UTF_8))));
		return ids;
	}

	/**
	 * The installer writes the book into an empty folder (or one holding only FTB Quests' empty book), leaves it be at
	 * the same version, replaces an earlier version only while nobody has changed it (deleting a chapter the new book no
	 * longer has, and taking a book under the marker's name from before 0.95.0 as its own), and never writes over a changed book, a book of someone else's, or anything outside the folder.
	 */
	@GameTest(template = GT.PLATFORM)
	public static void questBookInstallsOnlyOverItsOwnUnchangedBook(GameTestHelper h) throws IOException {
		Path tmp = Files.createTempDirectory("esoterra_core_questbook");
		try {
			QuestBook.Book book = QuestBook.Book.read(QuestBook::resource, PLAIN);
			Path a = tmp.resolve("a"), marker = a.resolve(QuestBook.MARKER);
			h.assertTrue(QuestBook.install(a, QuestBook::resource, PLAIN) == QuestBook.Result.INSTALLED, "an empty folder should get the book");
			for (Map.Entry<String, byte[]> file : book.files().entrySet())
				h.assertTrue(Arrays.equals(Files.readAllBytes(a.resolve(file.getKey())), file.getValue()), file.getKey() + " should be written");
			h.assertTrue(Files.isRegularFile(marker), "the marker should be written");
			h.assertTrue(QuestBook.install(a, QuestBook::resource, PLAIN) == QuestBook.Result.UP_TO_DATE, "the same version should be left be");

			// an earlier version, untouched, with a chapter this one doesn't have
			byte[] old = "{ }\n".getBytes(StandardCharsets.UTF_8);
			Files.write(a.resolve("chapters/gone.snbt"), old);
			Files.writeString(marker, Files.readString(marker).replace("book " + book.version(), "book 0")
				+ sha1(old) + " chapters/gone.snbt\n");
			h.assertTrue(QuestBook.install(a, QuestBook::resource, PLAIN) == QuestBook.Result.UPDATED, "an unchanged earlier version should be updated");
			h.assertTrue(!Files.exists(a.resolve("chapters/gone.snbt")), "a chapter the new book doesn't have should go");
			h.assertTrue(Files.readString(marker).contains("book " + book.version()), "the marker should name the new version");

			// an earlier version someone changed in the editor
			String someChapter = book.files().keySet().stream().filter(n -> n.startsWith("chapters/")).findFirst().orElseThrow();
			Files.writeString(a.resolve(someChapter), "\n", StandardCharsets.UTF_8, java.nio.file.StandardOpenOption.APPEND);
			Files.writeString(marker, Files.readString(marker).replace("book " + book.version(), "book 0"));
			h.assertTrue(QuestBook.install(a, QuestBook::resource, PLAIN) == QuestBook.Result.KEPT_CHANGED, "a changed book should be kept");
			h.assertTrue(!Arrays.equals(Files.readAllBytes(a.resolve(someChapter)), book.files().get(someChapter)), "the change should stay");

			// an unchanged book installed before 0.95.0, whose marker has the mod's old id in its name
			Path f = tmp.resolve("f");
			QuestBook.install(f, QuestBook::resource, PLAIN);
			Files.writeString(f.resolve(QuestBook.OLD_MARKER), Files.readString(f.resolve(QuestBook.MARKER)).replace("book " + book.version(), "book 0"));
			Files.delete(f.resolve(QuestBook.MARKER));
			h.assertTrue(QuestBook.install(f, QuestBook::resource, PLAIN) == QuestBook.Result.UPDATED, "a book under the old marker should be updated");
			h.assertTrue(Files.isRegularFile(f.resolve(QuestBook.MARKER)) && !Files.exists(f.resolve(QuestBook.OLD_MARKER)), "the marker should take its new name");

			// an earlier version with a chapter someone added
			Path c = tmp.resolve("c");
			QuestBook.install(c, QuestBook::resource, PLAIN);
			Files.writeString(c.resolve(QuestBook.MARKER), Files.readString(c.resolve(QuestBook.MARKER)).replace("book " + book.version(), "book 0"));
			Files.writeString(c.resolve("chapters/added.snbt"), "{ }\n");
			h.assertTrue(QuestBook.install(c, QuestBook::resource, PLAIN) == QuestBook.Result.KEPT_CHANGED, "a book with an added chapter should be kept");

			// someone else's book, and FTB Quests' own empty book
			Path b = tmp.resolve("b");
			Files.createDirectories(b.resolve("chapters"));
			Files.writeString(b.resolve("chapters/mine.snbt"), "{ }\n");
			h.assertTrue(QuestBook.install(b, QuestBook::resource, PLAIN) == QuestBook.Result.KEPT_OTHER, "another book should be kept");
			h.assertTrue(!Files.exists(b.resolve(QuestBook.MARKER)), "another book should get no marker");
			Path e = tmp.resolve("e");
			Files.createDirectories(e);
			Files.writeString(e.resolve("data.snbt"), "{ }\n");
			h.assertTrue(QuestBook.install(e, QuestBook::resource, PLAIN) == QuestBook.Result.INSTALLED, "FTB Quests' empty book should be filled");

			// a marker naming a file outside the folder
			Path d = tmp.resolve("d"), outside = tmp.resolve("outside.txt");
			Files.createDirectories(d);
			Files.write(outside, old);
			Files.writeString(d.resolve(QuestBook.MARKER), "book 0\n" + sha1(old) + " ../outside.txt\n");
			boolean refused = false;
			try {
				QuestBook.install(d, QuestBook::resource, PLAIN);
			} catch (IOException ex) {
				refused = true;
			}
			h.assertTrue(refused && Files.exists(outside), "a marker naming a file outside the folder should be refused");
		} finally {
			try (Stream<Path> walk = Files.walk(tmp)) {
				walk.sorted(Comparator.reverseOrder()).forEach(p -> p.toFile().delete());
			}
		}
		h.succeed();
	}

	private static String sha1(byte[] bytes) {
		try {
			return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-1").digest(bytes));
		} catch (java.security.NoSuchAlgorithmException e) {
			throw new IllegalStateException(e);
		}
	}
}
