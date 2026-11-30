package com.mcremix.client;

import java.util.HashMap;
import java.util.Map;

import com.mcremix.McRemix;
import com.mcremix.wood.WoodenChest;

import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.resources.model.Material;
import net.minecraft.world.level.block.state.properties.ChestType;

/**
 * Where each wood's chest textures are on the chest sheet: textures/entity/chest/{wood}[_trapped][_left|_right].png
 * in this mod's namespace, which vanilla's chest atlas takes in with its own (it lists the folder in every namespace).
 * They are drawn by tools/gen_wood.py.
 */
public final class WoodChestMaterials {
	private static final Map<String, Material> MATERIALS = new HashMap<>();

	private WoodChestMaterials() {
	}

	public static Material of(WoodenChest chest, ChestType type) {
		String name = chest.wood().id + (chest.trapped() ? "_trapped" : "") + switch (type) {
			case LEFT -> "_left";
			case RIGHT -> "_right";
			case SINGLE -> "";
		};
		return MATERIALS.computeIfAbsent(name,
			n -> new Material(Sheets.CHEST_SHEET, McRemix.asResource("entity/chest/" + n)));
	}
}
