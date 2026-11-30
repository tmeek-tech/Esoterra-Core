package com.mcremix.client.car;

import java.io.Reader;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import org.joml.Matrix3f;
import org.joml.Matrix4f;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mcremix.McRemix;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;

/**
 * The off-roader's look (0.48.0): its parts as quads, read from {@code models/entity/offroader.json}, which
 * tools/gen_car.py writes with the texture it packs every face into. Each part is in its own frame, metres: the body's
 * (x to the car's left, y up from its centre of mass, z forward), a seat's (its cushion's top middle), a wheel's (its
 * hub, the axle along x, the outer face to +x), and so on; {@link OffRoaderRenderer} places them.
 * <p>
 * A quad is 24 floats: four corners of x, y, z, u, v (texels), its normal and its flags.
 */
public final class CarModel implements ResourceManagerReloadListener {
	public static final CarModel INSTANCE = new CarModel();
	public static final ResourceLocation MODEL = McRemix.asResource("models/entity/offroader.json");
	public static final ResourceLocation TEXTURE = McRemix.asResource("textures/entity/offroader.png");

	/** Painted with the body's paint (or the seat's colour, on a seat). */
	public static final int TINT = 1;
	/** Lit while the engine runs, the brakes are on, or it is in reverse. */
	public static final int HEADLIGHT = 2, BRAKE_LIGHT = 4, REVERSE_LIGHT = 8;
	/** See-through, drawn after the rest. */
	public static final int GLASS = 16;
	private static final int QUAD = 24;

	private final Map<String, float[]> parts = new HashMap<>();
	private float width = 256, height = 256;

	private CarModel() {}

	@Override
	public void onResourceManagerReload(ResourceManager resources) {
		parts.clear();
		Optional<Resource> found = resources.getResource(MODEL);
		if (found.isEmpty()) {
			McRemix.LOGGER.warn("No off-roader model at {}", MODEL);
			return;
		}
		try (Reader reader = found.get().openAsReader()) {
			JsonObject json = JsonParser.parseReader(reader).getAsJsonObject();
			JsonArray size = json.getAsJsonArray("texture_size");
			width = size.get(0).getAsFloat();
			height = size.get(1).getAsFloat();
			for (Map.Entry<String, JsonElement> part : json.getAsJsonObject("parts").entrySet()) {
				JsonArray quads = part.getValue().getAsJsonArray();
				float[] data = new float[quads.size() * QUAD];
				int i = 0;
				for (JsonElement quad : quads)
					for (JsonElement f : quad.getAsJsonArray())
						data[i++] = f.getAsFloat();
				parts.put(part.getKey(), data);
			}
		} catch (Exception e) {
			McRemix.LOGGER.error("Couldn't read the off-roader model", e);
		}
	}

	/** What lights are lit, and the paint on the part being drawn. */
	public static final class Look {
		public boolean headlights, brakeLights, reverseLights;
		public float r = 1, g = 1, b = 1;
		public int light;

		public Look tint(int rgb) {
			r = (rgb >> 16 & 255) / 255f;
			g = (rgb >> 8 & 255) / 255f;
			b = (rgb & 255) / 255f;
			return this;
		}
	}

	/** Draws a part where {@code pose} puts it: its glass if {@code glass}, else the rest. */
	public void draw(String name, PoseStack.Pose pose, VertexConsumer out, Look look, boolean glass) {
		float[] data = parts.get(name);
		if (data == null)
			return;
		Matrix4f m = pose.pose();
		Matrix3f n = pose.normal();
		for (int o = 0; o < data.length; o += QUAD) {
			int flags = (int) data[o + 23];
			if (((flags & GLASS) != 0) != glass)
				continue;
			float r = 1, g = 1, b = 1;
			int light = look.light;
			if ((flags & TINT) != 0) {
				r = look.r;
				g = look.g;
				b = look.b;
			}
			if ((flags & (HEADLIGHT | BRAKE_LIGHT | REVERSE_LIGHT)) != 0) {
				boolean lit = (flags & HEADLIGHT) != 0 && look.headlights || (flags & BRAKE_LIGHT) != 0 && look.brakeLights
					|| (flags & REVERSE_LIGHT) != 0 && look.reverseLights;
				if (lit)
					light = LightTexture.FULL_BRIGHT;
				else {
					// a headlamp's glass still looks like glass by day; a red or white lamp's colour sinks
					float dim = (flags & HEADLIGHT) != 0 ? 0.85f : 0.62f;
					r *= dim;
					g *= dim;
					b *= dim;
				}
			}
			float nx = data[o + 20], ny = data[o + 21], nz = data[o + 22];
			for (int v = 0; v < 4; v++) {
				int p = o + v * 5;
				out.vertex(m, data[p], data[p + 1], data[p + 2])
					.color(r, g, b, 1)
					.uv(data[p + 3] / width, data[p + 4] / height)
					.overlayCoords(OverlayTexture.NO_OVERLAY)
					.uv2(light)
					.normal(n, nx, ny, nz)
					.endVertex();
			}
		}
	}

	public boolean loaded() {
		return !parts.isEmpty();
	}

	/** The part {@code name} for a body of the look {@code style}: its own if the model has one, else the plain one. */
	public String part(String name, String style) {
		if (style.isEmpty())
			return name;
		String own = name + "_" + style;
		return parts.containsKey(own) ? own : name;
	}
}
