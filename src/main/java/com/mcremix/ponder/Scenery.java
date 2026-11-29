package com.mcremix.ponder;

import java.io.Reader;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mcremix.McRemix;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;

/**
 * The set dressing round a scene's build (0.51.0, Taran: every scene a tidy little build): the floor its schematic lays
 * at y 0 ({@code FLOORS} in tools/gen_assets.py) and the props at its back, away from the camera. Ponder shows only
 * what a scene shows, so the props come up here, with the plate, before the build goes up. Which blocks are props is
 * the generator's to say: it lists each schematic's in {@code ponder/props.json} as it sets them ({@code prop()}).
 */
final class Scenery {
	private static final ResourceLocation PROPS = McRemix.asResource("ponder/props.json");

	private Scenery() {}

	/** Shows the base plate, and the props of {@code schematic} (as the scene is registered) settling onto it. */
	static void showPlate(SceneBuilder scene, SceneBuildingUtil util, String schematic) {
		scene.showBasePlate();
		Selection props = null;
		for (BlockPos pos : props(schematic)) {
			Selection one = util.select().position(pos);
			props = props == null ? one : props.add(one);
		}
		if (props != null)
			scene.world().showSection(props, Direction.DOWN);
	}

	/** Where the props of {@code schematic} stand, or none if the file or its entry is missing. */
	static List<BlockPos> props(String schematic) {
		List<BlockPos> found = new ArrayList<>();
		Optional<Resource> resource = Minecraft.getInstance().getResourceManager().getResource(PROPS);
		if (resource.isEmpty())
			return found;
		try (Reader reader = resource.get().openAsReader()) {
			JsonObject all = JsonParser.parseReader(reader).getAsJsonObject();
			if (!all.has(schematic))
				return found;
			for (JsonElement entry : all.getAsJsonArray(schematic)) {
				JsonArray xyz = entry.getAsJsonArray();
				found.add(new BlockPos(xyz.get(0).getAsInt(), xyz.get(1).getAsInt(), xyz.get(2).getAsInt()));
			}
		} catch (Exception e) {
			McRemix.LOGGER.warn("Could not read the Ponder props of {}", schematic, e);
			found.clear();
		}
		return found;
	}
}
