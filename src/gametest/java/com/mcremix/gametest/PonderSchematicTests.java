package com.mcremix.gametest;

import java.io.IOException;
import java.io.InputStream;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mcremix.McRemix;
import com.mcremix.energistics.Energistics;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * The Ponder scenes' schematics (assets/esoterra_core/ponder), read as the game reads them. A block that no longer exists, or
 * a property its block doesn't have, loads silently as air or as the block's default, so a scene would show a gap or
 * the wrong block without a word; these check every schematic's palette against the game's registries instead. Ponder
 * itself runs only on the client: the scenes are checked there by the dev-only PonderAudit (client/PonderAudit.java).
 */
@GameTestHolder(McRemix.ID)
@PrefixGameTestTemplate(false)
public class PonderSchematicTests {
	private static final String FOLDER = "assets/" + McRemix.ID + "/ponder";

	private static Path folder() {
		return ModList.get().getModFileById(McRemix.ID).getFile().findResource(FOLDER.split("/"));
	}

	private static CompoundTag read(Path file) throws IOException {
		try (InputStream in = Files.newInputStream(file)) {
			return NbtIo.readCompressed(in);
		}
	}

	private static String name(Path file) {
		String path = folder().relativize(file).toString().replace('\\', '/');
		return path.substring(0, path.length() - ".nbt".length());
	}

	/**
	 * Every block in every schematic exists, and every property it is saved with is one its block has, set to a value
	 * the property takes: the removed glass pipe, say, or a section core of 0.63.0, would load as air. Applied Energistics'
	 * are read only in a game that has it, down to the cables, buses and cells its blocks keep in their data.
	 */
	@GameTest(template = GT.PLATFORM)
	public static void everyPonderSchematicNamesBlocksThatExist(GameTestHelper h) throws IOException {
		List<Path> files;
		try (Stream<Path> walk = Files.walk(folder())) {
			files = walk.filter(p -> p.toString().endsWith(".nbt")).sorted().toList();
		}
		h.assertTrue(files.size() >= 60, "there should be the Ponder schematics, found " + files.size());
		List<String> wrong = new ArrayList<>();
		for (Path file : files) {
			if (name(file).startsWith("energistics/") && !Energistics.there())
				continue;
			CompoundTag schematic = read(file);
			for (Tag block : schematic.getList("blocks", Tag.TAG_COMPOUND))
				partsThatDontExist(((CompoundTag) block).getCompound("nbt")).forEach(id -> wrong.add(name(file) + ": no such part " + id));
			ListTag palette = schematic.getList("palette", Tag.TAG_COMPOUND);
			if (palette.isEmpty())
				wrong.add(name(file) + " has no blocks");
			for (int i = 0; i < palette.size(); i++) {
				CompoundTag state = palette.getCompound(i);
				ResourceLocation id = ResourceLocation.tryParse(state.getString("Name"));
				if (id == null || !BuiltInRegistries.BLOCK.containsKey(id)) {
					wrong.add(name(file) + ": no such block " + state.getString("Name"));
					continue;
				}
				Block block = BuiltInRegistries.BLOCK.get(id);
				CompoundTag props = state.getCompound("Properties");
				for (String key : props.getAllKeys()) {
					Property<?> property = block.getStateDefinition().getProperty(key);
					if (property == null)
						wrong.add(name(file) + ": " + id + " has no property " + key);
					else if (property.getValue(props.getString(key)).isEmpty())
						wrong.add(name(file) + ": " + id + " can't be " + key + "=" + props.getString(key));
				}
			}
		}
		h.assertTrue(wrong.isEmpty(), "Ponder schematics name blocks the game doesn't have: " + wrong);
		h.succeed();
	}

	/** What of Applied Energistics' a block's saved data names that isn't there, a cable's parts and a drive's cells. */
	private static List<String> partsThatDontExist(CompoundTag nbt) {
		List<String> missing = new ArrayList<>();
		ResourceLocation id = ResourceLocation.tryParse(nbt.getString("id"));
		if (id != null && id.getNamespace().equals(Energistics.ID) && !BuiltInRegistries.ITEM.containsKey(id)
			&& !BuiltInRegistries.BLOCK_ENTITY_TYPE.containsKey(id))
			missing.add(id.toString());
		for (String key : nbt.getAllKeys())
			if (nbt.get(key) instanceof CompoundTag inside)
				missing.addAll(partsThatDontExist(inside));
		return missing;
	}

	/**
	 * Every prop props.json lists (Scenery.showPlate shows them) stands inside its schematic on a block that isn't air,
	 * and every schematic it names exists: a generator that moves a prop off its schematic leaves the scene without it.
	 */
	@GameTest(template = GT.PLATFORM)
	public static void everyPonderPropIsABlockOfItsSchematic(GameTestHelper h) throws IOException {
		JsonObject props;
		try (Reader reader = Files.newBufferedReader(folder().resolve("props.json"), StandardCharsets.UTF_8)) {
			props = JsonParser.parseReader(reader).getAsJsonObject();
		}
		h.assertTrue(props.size() > 30, "props.json should list the scenes' props");
		List<String> wrong = new ArrayList<>();
		for (Map.Entry<String, JsonElement> entry : props.entrySet()) {
			Path file = folder().resolve(entry.getKey() + ".nbt");
			if (!Files.isRegularFile(file)) {
				wrong.add("props for a schematic that isn't there: " + entry.getKey());
				continue;
			}
			CompoundTag schematic = read(file);
			ListTag palette = schematic.getList("palette", Tag.TAG_COMPOUND);
			Map<BlockPos, String> blocks = new HashMap<>();
			for (Tag t : schematic.getList("blocks", Tag.TAG_COMPOUND)) {
				CompoundTag block = (CompoundTag) t;
				ListTag pos = block.getList("pos", Tag.TAG_INT);
				blocks.put(new BlockPos(pos.getInt(0), pos.getInt(1), pos.getInt(2)),
					palette.getCompound(block.getInt("state")).getString("Name"));
			}
			for (JsonElement prop : entry.getValue().getAsJsonArray()) {
				var xyz = prop.getAsJsonArray();
				BlockPos at = new BlockPos(xyz.get(0).getAsInt(), xyz.get(1).getAsInt(), xyz.get(2).getAsInt());
				String there = blocks.get(at);
				if (there == null || there.endsWith(":air"))
					wrong.add(entry.getKey() + " has no prop block at " + at.toShortString());
			}
		}
		h.assertTrue(wrong.isEmpty(), "Ponder props missing from their schematics: " + wrong);
		h.succeed();
	}

	/**
	 * Create reads a tooltip's text, and the game a Ponder scene's, through String.format, so a lone percent sign
	 * ("30% charged") shows the whole line as "Format error: ...": it has to be written "%%". Every tooltip and Ponder
	 * line in the lang file formats cleanly (a rocket tank's and pig iron's tooltips did not, before 0.128.0).
	 */
	@GameTest(template = GT.PLATFORM)
	public static void tooltipAndPonderTextFormatsCleanly(GameTestHelper h) throws IOException {
		JsonObject lang;
		Path file = ModList.get().getModFileById(McRemix.ID).getFile().findResource("assets", McRemix.ID, "lang",
			"en_us.json");
		try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
			lang = JsonParser.parseReader(reader).getAsJsonObject();
		}
		Object[] args = { "a", "b", "c", "d", "e", "f", "g", "h" };
		List<String> wrong = new ArrayList<>();
		int checked = 0;
		for (Map.Entry<String, JsonElement> entry : lang.entrySet()) {
			String key = entry.getKey();
			if (!key.contains(".tooltip.") && !key.contains(".ponder."))
				continue;
			checked++;
			try {
				String.format(entry.getValue().getAsString(), args);
			} catch (java.util.IllegalFormatException e) {
				wrong.add(key);
			}
		}
		h.assertTrue(checked > 500, "the lang file should hold the tooltips and Ponder text, found " + checked);
		h.assertTrue(wrong.isEmpty(), "these would show as a format error (write % as %%): " + wrong);
		h.succeed();
	}
}
