package com.mcremix.client;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Predicate;

import javax.annotation.Nullable;

import com.mcremix.McRemix;

import net.minecraft.client.renderer.block.BlockModelShaper;
import net.minecraft.client.renderer.block.model.multipart.Selector;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.Material;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.client.resources.model.ModelState;
import net.minecraft.client.resources.model.MultiPartBakedModel;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;

/**
 * Block models made up of parts, with only the parts each state of the block shows (0.164.0). The game keeps every part a
 * block has for every state it can be in, with what each part asks of the state, though a state only ever shows a few of
 * them. The big machines, whose every block of the frame is a state of one block, have thousands of both: the cyclotron's
 * 3136 states of 1616 parts alone took about 1.7 GB of memory, and the game stopped for a second or more again and again to
 * clear up behind them. What each state looks like stays exactly as it was.
 */
public final class OwnParts {
	private static final Predicate<BlockState> ALWAYS = state -> true, NEVER = state -> false;

	private final List<Selector> parts;
	/** What each part asks of a state, in their order. */
	private final List<Predicate<BlockState>> asked = new ArrayList<>();
	/** The block's states by their names in the list of models. */
	private final Map<String, BlockState> states = new HashMap<>();

	private OwnParts(StateDefinition<Block, BlockState> block, List<Selector> parts) {
		this.parts = parts;
		for (Selector part : parts)
			asked.add(part.getPredicate(block));
		for (BlockState state : block.getPossibleStates())
			states.put(BlockModelShaper.statePropertiesToString(state.getValues()), state);
	}

	/** Those of a block of this mod, or null for any other's, which are left to the game. */
	@Nullable
	public static OwnParts of(StateDefinition<Block, BlockState> block, List<Selector> parts) {
		return BuiltInRegistries.BLOCK.getKey(block.getOwner()).getNamespace().equals(McRemix.ID) ? new OwnParts(block, parts) : null;
	}

	/** The model of the state {@code location} names, or null if it names none of the block's. */
	@Nullable
	public BakedModel bake(ModelBaker baker, Function<Material, TextureAtlasSprite> sprites, ModelState turned,
		ResourceLocation location) {
		BlockState state = location instanceof ModelResourceLocation model ? states.get(model.getVariant()) : null;
		if (state == null)
			return null;
		MultiPartBakedModel.Builder shown = new MultiPartBakedModel.Builder();
		boolean first = true;
		for (int i = 0; i < parts.size(); i++) {
			boolean shows = asked.get(i).test(state);
			if (!shows && !first)
				continue;
			BakedModel part = parts.get(i).getVariant().bake(baker, sprites, turned, location);
			if (part == null)
				continue;
			// the first of all gives the whole its particles and its shading, whether it shows or not
			shown.add(shows ? ALWAYS : NEVER, part);
			first = false;
		}
		return first ? null : shown.build();
	}
}
