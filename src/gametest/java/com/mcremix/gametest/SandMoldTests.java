package com.mcremix.gametest;

import static com.mcremix.gametest.GT.p;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;

import javax.imageio.ImageIO;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import com.mcremix.McRemix;
import com.mcremix.crucible.CrucibleBlockEntity;
import com.mcremix.crucible.SandMoldBlock;
import com.mcremix.crucible.SandMoldBlockEntity;
import com.mcremix.crucible.SandMoldItem;
import com.mcremix.fluids.MoltenMetal;
import com.mcremix.registry.ModBlocks;
import com.mcremix.registry.ModMetals;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** 0.47.2 (Taran: the molds as blocks): a sand mold set down takes metal from above, sets and breaks out. */
@GameTestHolder(McRemix.ID)
@PrefixGameTestTemplate(false)
public class SandMoldTests {

	/**
	 * Set down in front of a crucible, a mold turns its runner to the lip, whichever way its setter faced; tipped, the
	 * crucible pours into the runner, the mold fills and sets, and the ingot and the sand are left where it stood.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 200)
	public static void aMoldSetDownTakesTheStreamAndBreaksOut(GameTestHelper h) {
		BlockPos at = p(5, 3, 4), mold = p(5, 2, 5);
		CrucibleBlockEntity crucible = CrucibleTests.crucible(h, at, Direction.SOUTH);
		h.setBlock(at.below(), Blocks.STONE);
		crucible.add(MoltenMetal.COPPER.stack(90));
		TestPlayer player = GT.player(h, p(2, 2, 5));
		player.setYRot(-90); // looking east, across the crucible's front
		GT.click(h, player, mold.below(), Direction.UP, 0, ModBlocks.SAND_INGOT_MOLD.asStack());
		GT.assertIs(h, mold, ModBlocks.SAND_INGOT_MOLD.get());
		h.assertTrue(h.getBlockState(mold).getValue(SandMoldBlock.FACING) == Direction.NORTH,
			"set down in front of the crucible, its runner should face it (north), not "
				+ h.getBlockState(mold).getValue(SandMoldBlock.FACING));
		h.runAtTickTime(5, () -> GT.motor(h, at.west(), Direction.EAST, 32));
		h.runAtTickTime(60, () -> {
			h.assertTrue(crucible.stored() == 0, "it should have poured all of it, not kept " + crucible.stored());
			SandMoldBlockEntity be = (SandMoldBlockEntity) h.getBlockEntity(mold);
			h.assertTrue(be.amount() == 90 && be.metal() == MoltenMetal.COPPER,
				"the mold should be full of copper, not hold " + be.amount() + " mB of " + be.metal());
			float runner = h.absolutePos(mold).getY() + 4 / 16f;
			h.assertTrue(crucible.getStreamBottom() == runner, "the stream should fall into the runner, at y "
				+ runner + ", not " + crucible.getStreamBottom());
		});
		h.runAtTickTime(130, () -> {
			GT.assertIs(h, mold, Blocks.AIR);
			List<ItemStack> left = itemsAround(h, mold);
			h.assertTrue(count(left, Items.COPPER_INGOT) == 1 && count(left, Items.SAND) == 1,
				"a copper ingot and a sand should be left where the mold stood, not " + left);
			h.succeed();
		});
	}

	/**
	 * A mold takes molten metal from above only, one metal; mined, it keeps what it holds (and an empty one stacks with
	 * new ones); set down again, it still holds it, and topped up it sets and a block breaks out.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 200)
	public static void aMoldKeepsItsMetalWhenMinedAndSetDownAgain(GameTestHelper h) {
		BlockPos mold = p(2, 2, 2), again = p(6, 2, 6);
		h.setBlock(mold, ModBlocks.SAND_BLOCK_MOLD.getDefaultState());
		h.assertFalse(h.getBlockEntity(mold).getCapability(ForgeCapabilities.FLUID_HANDLER, Direction.NORTH).isPresent(),
			"a mold should take metal from above only");
		IFluidHandler top = inlet(h, mold);
		h.assertTrue(top.fill(new FluidStack(Fluids.WATER, 100), FluidAction.EXECUTE) == 0, "a mold takes no water");
		h.assertTrue(top.fill(MoltenMetal.TIN.stack(405), FluidAction.EXECUTE) == 405, "it should take 405 mB of tin");
		h.assertTrue(top.fill(MoltenMetal.LEAD.stack(90), FluidAction.EXECUTE) == 0, "a mold of tin takes no lead");
		GT.reload(h, mold);
		List<ItemStack> drops = GT.breakWith(h, mold, new ItemStack(Items.IRON_SHOVEL));
		h.assertTrue(drops.size() == 1 && drops.get(0).is(ModBlocks.SAND_BLOCK_MOLD.asItem())
				&& SandMoldItem.metal(drops.get(0)) == MoltenMetal.TIN && SandMoldItem.amount(drops.get(0)) == 405,
			"mined, it should come away whole with its 405 mB of tin, not " + drops + " "
				+ drops.stream().map(ItemStack::getTag).toList());

		h.setBlock(mold, ModBlocks.SAND_BLOCK_MOLD.getDefaultState());
		List<ItemStack> empty = GT.breakWith(h, mold, ItemStack.EMPTY);
		h.assertTrue(empty.size() == 1 && empty.get(0).is(ModBlocks.SAND_BLOCK_MOLD.asItem()) && !empty.get(0).hasTag(),
			"an empty mold should come away with no metal on it, to stack with new ones, not " + empty);

		TestPlayer player = GT.player(h, p(6, 2, 3)); // looking south, at nothing that pours
		GT.click(h, player, again.below(), Direction.UP, 0, drops.get(0));
		h.assertTrue(h.getBlockState(again).getValue(SandMoldBlock.FACING) == Direction.SOUTH,
			"with no crucible about, its runner should face where its setter looked (south), not "
				+ h.getBlockState(again).getValue(SandMoldBlock.FACING));
		SandMoldBlockEntity be = (SandMoldBlockEntity) h.getBlockEntity(again);
		h.assertTrue(be.metal() == MoltenMetal.TIN && be.amount() == 405,
			"set down again it should hold its 405 mB of tin, not " + be.amount() + " mB of " + be.metal());
		h.assertTrue(inlet(h, again).fill(MoltenMetal.TIN.stack(1000), FluidAction.EXECUTE) == 405,
			"topped up, it should take the 405 mB it lacks");
		h.runAfterDelay(SandMoldItem.COOLING_TICKS + 5, () -> {
			GT.assertIs(h, again, Blocks.AIR);
			List<ItemStack> left = itemsAround(h, again);
			h.assertTrue(count(left, ModMetals.TIN_BLOCK.get()) == 1 && count(left, Items.SAND) == 4,
				"a block of tin and four sand should be left where the mold stood, not " + left);
			h.succeed();
		});
	}

	/**
	 * 0.82.0 (Taran: better molten metal textures): every molten metal ships its own still and flowing textures, and a
	 * full mold's item shows its own metal's. The item's model picks by the metal's place in MoltenMetal, a 64th for
	 * each since 0.129.0 (McRemixClient's "metal" property), so its overrides must list the metals in that order, and
	 * there may be no more than 64: a property past 1 is clamped.
	 */
	@GameTest(template = GT.PLATFORM)
	public static void aFullMoldShowsItsOwnMetal(GameTestHelper h) {
		h.assertTrue(MoltenMetal.values().length <= 64, "a mold's model tells 64 metals apart, not "
			+ MoltenMetal.values().length);
		for (MoltenMetal metal : MoltenMetal.values())
			for (String file : new String[] { "_still.png", "_flow.png", "_still.png.mcmeta", "_flow.png.mcmeta" })
				h.assertTrue(Files.exists(resource("textures", "block", "molten_" + metal.id + file)),
					"molten " + metal.id + " should have its own texture molten_" + metal.id + file);
		// what is seen from inside it, and a mold's bar as it fills, is the colour its texture averages
		for (MoltenMetal metal : MoltenMetal.values()) {
			int average = average(resource("textures", "block", "molten_" + metal.id + "_still.png"));
			for (int shift : new int[] { 16, 8, 0 })
				h.assertTrue(Math.abs((average >> shift & 255) - (metal.tint >> shift & 255)) <= 4,
					String.format("molten %s's tint #%06X should be the colour its texture averages, #%06X", metal.id,
						metal.tint & 0xFFFFFF, average));
		}
		for (String mold : new String[] { "sand_ingot_mold", "sand_block_mold" }) {
			JsonArray overrides = json("models", "item", mold + ".json").getAsJsonArray("overrides");
			for (MoltenMetal metal : MoltenMetal.values()) {
				float value = (metal.ordinal() + 1) / 64f;
				// as Minecraft picks: the last override every predicate of which the item meets
				String drawn = null;
				for (JsonElement entry : overrides) {
					JsonObject predicate = entry.getAsJsonObject().getAsJsonObject("predicate");
					if (predicate.get("esoterra_core:filled").getAsFloat() <= 1
						&& (!predicate.has("esoterra_core:metal") || predicate.get("esoterra_core:metal").getAsFloat() <= value))
						drawn = entry.getAsJsonObject().get("model").getAsString();
				}
				String model = mold + "_filled_" + metal.id;
				h.assertTrue(("esoterra_core:item/" + model).equals(drawn),
					"a " + mold + " full of " + metal.id + " should be drawn as " + model + ", not " + drawn);
				String texture = json("models", "item", model + ".json").getAsJsonObject("textures").get("metal")
					.getAsString();
				h.assertTrue(texture.equals("esoterra_core:block/molten_" + metal.id + "_still"),
					model + " should show molten " + metal.id + ", not " + texture);
			}
		}
		h.succeed();
	}

	/** A file of the mod's client assets, read straight out of the mod (FluidLookTests reads them too). */
	static Path resource(String... path) {
		return ModList.get().getModFileById(McRemix.ID).getFile()
			.findResource(Stream.concat(Stream.of("assets", McRemix.ID), Arrays.stream(path)).toArray(String[]::new));
	}

	/** The colour a texture averages, over all its frames. */
	private static int average(Path png) {
		try (InputStream in = Files.newInputStream(png)) {
			BufferedImage image = ImageIO.read(in);
			long r = 0, g = 0, b = 0;
			for (int y = 0; y < image.getHeight(); y++)
				for (int x = 0; x < image.getWidth(); x++) {
					int argb = image.getRGB(x, y);
					r += argb >> 16 & 255;
					g += argb >> 8 & 255;
					b += argb & 255;
				}
			long n = (long) image.getWidth() * image.getHeight();
			return (int) Math.round((double) r / n) << 16 | (int) Math.round((double) g / n) << 8
				| (int) Math.round((double) b / n);
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	static JsonObject json(String... path) {
		try (Reader reader = Files.newBufferedReader(resource(path))) {
			return JsonParser.parseReader(reader).getAsJsonObject();
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	private static IFluidHandler inlet(GameTestHelper h, BlockPos rel) {
		return h.getBlockEntity(rel).getCapability(ForgeCapabilities.FLUID_HANDLER, Direction.UP)
			.orElseThrow(IllegalStateException::new);
	}

	private static List<ItemStack> itemsAround(GameTestHelper h, BlockPos rel) {
		return h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(h.absolutePos(rel)).inflate(1.5)).stream()
			.map(ItemEntity::getItem).toList();
	}

	private static int count(List<ItemStack> stacks, ItemLike item) {
		Item it = item.asItem();
		return stacks.stream().filter(s -> s.is(it)).mapToInt(ItemStack::getCount).sum();
	}
}
