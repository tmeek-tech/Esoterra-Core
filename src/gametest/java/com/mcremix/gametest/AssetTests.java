package com.mcremix.gametest;

import java.io.IOException;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import java.util.function.Consumer;
import java.util.stream.Stream;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import com.mcremix.McRemix;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * 0.129.0: the four cast rare earths' spilled metal (rough lanthanum, cerium, praseodymium and neodymium) shipped with
 * models naming a texture no one had drawn, and showed the game's magenta and black squares. A server never loads a
 * model, so no other test could see it; this one reads the mod's own models and block states.
 */
@GameTestHolder(McRemix.ID)
@PrefixGameTestTemplate(false)
public class AssetTests {

	/**
	 * Every texture of this mod that one of its models names, every model of this mod that one of its models takes as
	 * its parent, and every model of this mod that one of its block states picks is in the mod. A texture named by a
	 * variable ({@code #side}) is the model's own business, and other mods' and Minecraft's are theirs.
	 */
	@GameTest(template = GT.PLATFORM)
	public static void everyTextureAndModelTheModNamesIsThere(GameTestHelper h) {
		Path assets = SandMoldTests.resource();
		TreeSet<String> missing = new TreeSet<>();
		int[] count = new int[2];
		eachJson(assets.resolve("models"), (json) -> {
			count[0]++;
			if (json.has("textures") && json.get("textures").isJsonObject())
				for (Map.Entry<String, JsonElement> texture : json.getAsJsonObject("textures").entrySet()) {
					JsonElement value = texture.getValue();
					if (value.isJsonPrimitive() && !value.getAsString().startsWith("#"))
						check(assets, "textures", value.getAsString(), ".png", missing);
				}
			if (json.has("parent"))
				check(assets, "models", json.get("parent").getAsString(), ".json", missing);
		});
		eachJson(assets.resolve("blockstates"), (json) -> {
			count[1]++;
			List<String> models = new ArrayList<>();
			modelsIn(json, models);
			for (String model : models)
				check(assets, "models", model, ".json", missing);
		});
		h.assertTrue(count[0] > 1000 && count[1] > 500,
			"the mod should ship over 1,000 models and 500 block states, not " + count[0] + " and " + count[1]);
		h.assertTrue(missing.isEmpty(), missing.size() + " named but not in the mod: "
			+ missing.stream().limit(12).toList());
		h.succeed();
	}

	/** Notes `name` (a resource location) in `missing` if it is this mod's and its file is not under `kind`. */
	private static void check(Path assets, String kind, String name, String extension, TreeSet<String> missing) {
		int colon = name.indexOf(':');
		String namespace = colon < 0 ? "minecraft" : name.substring(0, colon);
		if (!namespace.equals(McRemix.ID))
			return;
		Path file = assets.resolve(kind);
		for (String part : (name.substring(colon + 1) + extension).split("/"))
			file = file.resolve(part);
		if (!Files.exists(file))
			missing.add(kind + "/" + name.substring(colon + 1) + extension);
	}

	/** Every "model" a block state's variants or multipart cases name. */
	private static void modelsIn(JsonElement json, List<String> models) {
		if (json.isJsonArray())
			json.getAsJsonArray().forEach(element -> modelsIn(element, models));
		else if (json.isJsonObject())
			for (Map.Entry<String, JsonElement> entry : json.getAsJsonObject().entrySet())
				if (entry.getKey().equals("model") && entry.getValue().isJsonPrimitive())
					models.add(entry.getValue().getAsString());
				else
					modelsIn(entry.getValue(), models);
	}

	private static void eachJson(Path dir, Consumer<JsonObject> action) {
		try (Stream<Path> files = Files.walk(dir)) {
			for (Path file : files.filter(f -> f.getFileName().toString().endsWith(".json")).toList())
				try (Reader reader = Files.newBufferedReader(file)) {
					action.accept(JsonParser.parseReader(reader).getAsJsonObject());
				}
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}
}
