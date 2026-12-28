package com.mcremix.gametest;

import static com.mcremix.gametest.EarthsTests.gives;
import static com.mcremix.gametest.EarthsTests.takes;
import static com.mcremix.gametest.GT.p;
import static com.mcremix.gametest.PowerGridRecipeTests.ours;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.mcremix.McRemix;
import com.mcremix.crucible.MeltingRecipe;
import com.mcremix.electrolysis.Vat;
import com.mcremix.electrolysis.VatMixerBlockEntity;
import com.mcremix.flint.FlintTools;
import com.mcremix.fluids.Chemical;
import com.mcremix.fluids.OsmiumTetroxideCloud;
import com.mcremix.heat.HeatLevel;
import com.mcremix.kiln.KilnBlock;
import com.mcremix.kiln.KilnBlockEntity;
import com.mcremix.kiln.KilnProcessing;
import com.mcremix.moon.IronMeteoriteBlock;
import com.mcremix.moon.Meteorite;
import com.mcremix.moon.MeteoriticIronBlock;
import com.mcremix.moon.Moon;
import com.mcremix.moon.MoonChunkGenerator;
import com.mcremix.moon.MoonTerrain;
import com.mcremix.registry.ModBlocks;
import com.mcremix.registry.ModMoon;
import com.mcremix.registry.ModPlatinum;
import com.simibubi.create.content.processing.recipe.ProcessingRecipe;
import com.simibubi.create.content.schematics.requirement.ItemRequirement;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * The moon's iron meteorites (0.160.0; Taran, 2026-12-28: "add iridium and osmium to meteorites in craters on the
 * moon"): where they lie, that every chunk one reaches draws the same one, what one breaks into, and how its osmium and
 * iridium are parted, which come from nowhere else.
 */
@GameTestHolder(McRemix.ID)
@PrefixGameTestTemplate(false)
public class MeteoriteTests {

	private static MoonTerrain terrain(ServerLevel moon) {
		return ((MoonChunkGenerator) moon.getChunkSource().getGenerator()).terrain(moon.getChunkSource().randomState());
	}

	/** The craters whose middles lie within {@code reach} blocks of (0, 0), a square each way. */
	private static List<MoonTerrain.Crater> craters(MoonTerrain terrain, int reach) {
		return terrain.craters(-reach, -reach, reach, reach).stream()
			.filter(c -> Math.abs(c.x()) < reach && Math.abs(c.z()) < reach).toList();
	}

	/**
	 * Most meteorites vaporise as they strike: about three in ten of the middling craters hold a lump of one, half of the
	 * big ones, a piece or two one in twelve of the small bowls, and the basins none. A lump lies near its crater's middle,
	 * at the foot of the peak if there is one, sunk in the floor and standing out of it, all of it well inside its crater,
	 * with glass round it and pieces of it loose no further out than the rim's blanket.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 100)
	public static void meteoritesLieInTheCratersTheyDug(GameTestHelper h) {
		MoonTerrain terrain = new MoonTerrain(20261228L);
		int[] craters = new int[3], held = new int[3];
		for (MoonTerrain.Crater crater : craters(terrain, 3000)) {
			Meteorite meteorite = Meteorite.in(terrain, crater);
			if (crater.radius() > 48) {
				h.assertTrue(meteorite == null, "a basin melted what dug it: " + crater);
				continue;
			}
			int kind = crater.radius() < 6 ? 0 : crater.complex() ? 2 : 1;
			craters[kind]++;
			if (meteorite == null)
				continue;
			held[kind]++;
			double out = Math.hypot(meteorite.x - crater.x(), meteorite.z - crater.z());
			h.assertTrue(out <= .3 * crater.radius() + 1e-6 && (!crater.peak() || out >= .2 * crater.radius() - 1e-6),
				"it should lie at the foot of the peak, or in the middle: " + out + " out in " + crater);
			h.assertTrue(meteorite.hasLump() == kind > 0, "the small bowls should hold no lump, the rest one: " + crater);
			h.assertTrue(meteorite.pieces().size() >= (kind == 0 ? 1 : 3), "pieces should lie round it");
			for (Meteorite.Piece piece : meteorite.pieces())
				h.assertTrue(Math.hypot(piece.x() + .5 - crater.x(), piece.z() + .5 - crater.z()) < 1.75 * crater.radius()
					+ 2, "a piece lies too far out: " + piece + " of " + crater);
			if (kind == 0 || held[kind] > 60) // a lump's blocks take a while to count: enough of each
				continue;
			int reach = meteorite.lumpReach();
			int mx = (int) Math.floor(meteorite.x), my = (int) Math.floor(meteorite.y), mz = (int) Math.floor(meteorite.z);
			int under = 0, over = 0;
			double far = 0;
			for (int x = mx - reach; x <= mx + reach; x++)
				for (int z = mz - reach; z <= mz + reach; z++) {
					int ground = (int) Math.floor(terrain.height(x + .5, z + .5));
					for (int y = my - reach; y <= my + reach; y++) {
						int corners = Integer.bitCount(meteorite.corners(x, y, z));
						if (corners == 0)
							continue;
						h.assertTrue(Math.abs(x - mx) < reach && Math.abs(z - mz) < reach && Math.abs(y - my) < reach,
							"its metal should stay inside its reach");
						if (y <= ground)
							under += corners;
						else {
							over += corners;
							far = Math.max(far, Math.max(Math.abs(x + .5 - meteorite.x), Math.abs(z + .5 - meteorite.z)));
						}
					}
				}
			h.assertTrue(over >= 16 && under >= 16, "it should be sunk in the floor and stand out of it: " + over
				+ " half blocks over the ground and " + under + " under, in " + crater);
			h.assertTrue(far <= Math.max(3, .3 * crater.radius()), "a lump reaching " + far + " blocks out is too big for "
				+ crater);
			h.assertTrue(meteorite.melted(mx, mz) == 2, "the ground under it should be melted deep");
		}
		h.assertTrue(craters[0] > 2000 && craters[1] > 800 && craters[2] > 80, "there should be craters of each size, "
			+ List.of(craters[0], craters[1], craters[2]));
		near(h, "small bowls", held[0], craters[0], .08);
		near(h, "middling craters", held[1], craters[1], .3);
		near(h, "big craters", held[2], craters[2], .5);
		h.succeed();
	}

	/** Whether a share is within four times what chance would throw it off by. */
	private static void near(GameTestHelper h, String of, int held, int all, double share) {
		h.assertTrue(Math.abs(held - share * all) < 4 * Math.sqrt(share * (1 - share) * all),
			held + " of " + all + " " + of + " hold a meteorite, about " + share + " of them should");
	}

	/**
	 * A meteorite in the world is the one its crater works out to, in every chunk it reaches: its lump cut to the same half
	 * blocks where it stands in the open, whole in the ground, glass round it, its loose pieces on the ground. The one
	 * looked at lies over the seam between two chunks or more.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 200)
	public static void aMeteoriteIsWholeAcrossItsChunks(GameTestHelper h) {
		ServerLevel moon = h.getLevel().getServer().getLevel(Moon.LEVEL);
		h.assertTrue(moon != null, "the moon should be there");
		MoonTerrain terrain = terrain(moon);
		Meteorite meteorite = null;
		for (int reach = 400; meteorite == null && reach <= 1600; reach *= 2)
			meteorite = craters(terrain, reach).stream().filter(c -> c.radius() >= 6 && c.radius() < 16)
				.map(c -> Meteorite.in(terrain, c)).filter(m -> m != null && acrossASeam(m))
				.min((a, b) -> Double.compare(Math.hypot(a.x, a.z), Math.hypot(b.x, b.z))).orElse(null);
		h.assertTrue(meteorite != null, "a meteorite should lie over a seam somewhere near the middle of the moon");
		int mx = (int) Math.floor(meteorite.x), my = (int) Math.floor(meteorite.y), mz = (int) Math.floor(meteorite.z);
		int reach = meteorite.lumpReach();
		int metal = 0, glass = 0, pieces = 0;
		Set<ChunkPos> chunks = new HashSet<>();
		BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
		for (int x = mx - reach; x <= mx + reach; x++)
			for (int z = mz - reach; z <= mz + reach; z++) {
				int ground = (int) Math.floor(terrain.height(x + .5, z + .5));
				for (int y = my - reach; y <= my + reach; y++) {
					int corners = meteorite.corners(x, y, z);
					BlockState state = moon.getBlockState(at.set(x, y, z));
					boolean here = state.is(ModMoon.IRON_METEORITE.get());
					if (y <= ground)
						corners = Integer.bitCount(corners) >= 3 ? IronMeteoriteBlock.WHOLE : 0;
					// a boulder from a crater beside this one can lie where the lump's edge would
					if (!here && corners != 0 && y > ground && !state.isAir() && Integer.bitCount(corners) < 3)
						continue;
					h.assertTrue(here == (corners != 0), "at " + at + " the meteorite has corners " + corners + ", there is "
						+ state);
					if (!here)
						continue;
					h.assertTrue(IronMeteoriteBlock.corners(state) == corners || IronMeteoriteBlock.corners(state)
						== IronMeteoriteBlock.WHOLE, "at " + at + " it should have corners " + corners + ", has " + state);
					metal++;
					chunks.add(new ChunkPos(at));
				}
			}
		int around = (int) Math.ceil(meteorite.reach);
		for (int x = mx - around; x <= mx + around; x++)
			for (int z = mz - around; z <= mz + around; z++) {
				int ground = (int) Math.floor(terrain.height(x + .5, z + .5));
				if (moon.getBlockState(at.set(x, ground, z)).is(ModMoon.IMPACT_GLASS.get())) {
					h.assertTrue(meteorite.melted(x, z) > 0, "the glass at " + at + " is none of this meteorite's");
					glass++;
				}
				else
					h.assertTrue(meteorite.melted(x, z) == 0 || moon.getBlockState(at).is(ModMoon.IRON_METEORITE.get()),
						"the ground at " + at + " should have melted, is " + moon.getBlockState(at));
			}
		for (Meteorite.Piece piece : meteorite.pieces()) {
			int ground = (int) Math.floor(terrain.height(piece.x() + .5, piece.z() + .5));
			BlockState state = moon.getBlockState(at.set(piece.x(), ground + 1, piece.z()));
			if (!state.is(ModMoon.METEORITIC_IRON.get()))
				continue;
			h.assertTrue(state.canSurvive(moon, at), "a piece should lie on the ground at " + at);
			pieces++;
		}
		h.assertTrue(chunks.size() > 1, "it should lie in more than one chunk, lies in " + chunks);
		h.assertTrue(metal >= 6 && glass >= 6 && pieces >= 2, "there should be metal, glass and pieces: " + metal + ", "
			+ glass + ", " + pieces);
		h.succeed();
	}

	/**
	 * Where a meteorite struck beside one that lay there already, its glass stops at the other's metal: a big lump keeps
	 * what it has in the ground under the pool of a smaller crater on the same floor.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 200)
	public static void glassStopsAtAnothersMetal(GameTestHelper h) {
		ServerLevel moon = h.getLevel().getServer().getLevel(Moon.LEVEL);
		h.assertTrue(moon != null, "the moon should be there");
		MoonTerrain terrain = terrain(moon);
		List<BlockPos> shared = List.of();
		for (MoonTerrain.Crater crater : craters(terrain, 3000)) {
			Meteorite big = crater.complex() ? Meteorite.in(terrain, crater) : null;
			if (big == null)
				continue;
			int x = (int) Math.floor(big.x), z = (int) Math.floor(big.z), reach = big.lumpReach();
			for (MoonTerrain.Crater other : terrain.craters(x - reach, z - reach, x + reach, z + reach)) {
				Meteorite small = other.complex() ? null : Meteorite.in(terrain, other);
				List<BlockPos> both = small == null ? List.of() : metalUnderGlass(terrain, big, small);
				if (both.size() > shared.size())
					shared = both;
			}
		}
		h.assertTrue(shared.size() >= 4, "a small crater's pool should reach a big one's lump somewhere, the most it does is "
			+ shared.size() + " blocks");
		for (BlockPos at : shared)
			h.assertTrue(moon.getBlockState(at).is(ModMoon.IRON_METEORITE.get()), "the big lump's metal at " + at
				+ " should be left, there is " + moon.getBlockState(at));
		h.succeed();
	}

	/** Where in the ground {@code big}'s metal is solid and {@code small}'s blow would have melted what lay there. */
	private static List<BlockPos> metalUnderGlass(MoonTerrain terrain, Meteorite big, Meteorite small) {
		List<BlockPos> both = new ArrayList<>();
		int mx = (int) Math.floor(big.x), mz = (int) Math.floor(big.z), reach = big.lumpReach();
		for (int x = mx - reach; x <= mx + reach; x++)
			for (int z = mz - reach; z <= mz + reach; z++)
				for (int depth = small.melted(x, z) - 1; depth >= 0; depth--) {
					int y = (int) Math.floor(terrain.height(x + .5, z + .5)) - depth;
					if (Integer.bitCount(big.corners(x, y, z)) >= 3)
						both.add(new BlockPos(x, y, z));
				}
		return both;
	}

	/** Whether metal of its lump lies in the open on both sides of a chunk's edge. */
	private static boolean acrossASeam(Meteorite meteorite) {
		int mx = (int) Math.floor(meteorite.x), my = (int) Math.floor(meteorite.y), mz = (int) Math.floor(meteorite.z);
		Set<ChunkPos> chunks = new HashSet<>();
		for (int x = mx - 3; x <= mx + 3; x++)
			for (int z = mz - 3; z <= mz + 3; z++)
				if (Integer.bitCount(meteorite.corners(x, my, z)) >= 4)
					chunks.add(new ChunkPos(x >> 4, z >> 4));
		return chunks.size() > 1;
	}

	/**
	 * A block of a meteorite gives a piece for each upright quarter with metal in it: four whole, two with a corner low on
	 * one side and one high on another, one with two in the same quarter; four craft it back whole. It wants iron. Turned
	 * and flipped, it keeps its corners: four quarter turns or two flips bring it back.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 20)
	public static void aMeteoriteBreaksIntoItsPieces(GameTestHelper h) {
		IronMeteoriteBlock block = ModMoon.IRON_METEORITE.get();
		Item piece = ModMoon.METEORITIC_IRON.asItem();
		BlockPos at = p(4, 2, 4);
		int[][] cases = { { IronMeteoriteBlock.WHOLE, 4 }, { 0b0010_0001, 2 }, { 0b0001_0001, 1 }, { 0b0000_1111, 4 },
			{ 0b1000_0000, 1 } };
		for (int[] c : cases) {
			h.setBlock(at, block.withCorners(c[0]));
			h.assertTrue(IronMeteoriteBlock.corners(h.getBlockState(at)) == c[0], "corners " + c[0] + " should be kept");
			List<ItemStack> drops = GT.breakWith(h, at, new ItemStack(Items.IRON_PICKAXE));
			int count = drops.stream().filter(s -> s.is(piece)).mapToInt(ItemStack::getCount).sum();
			h.assertTrue(count == c[1] && drops.stream().allMatch(s -> s.is(piece)), "with corners "
				+ Integer.toBinaryString(c[0]) + " it should give " + c[1] + " pieces, gives " + drops);
		}
		h.setBlock(at, block.defaultBlockState());
		h.assertTrue(IronMeteoriteBlock.corners(block.defaultBlockState()) == IronMeteoriteBlock.WHOLE,
			"set down, it should be whole");
		List<ItemStack> drops = GT.breakWith(h, at, FlintTools.PICKAXE.asStack());
		h.assertTrue(drops.isEmpty(), "a flint pickaxe should get nothing out of it, gets " + drops);
		ItemStack made = GT.craftInInventory(h, piece, piece, piece, piece);
		h.assertTrue(made.is(block.asItem()) && made.getCount() == 1, "four pieces should craft a block, make " + made);
		for (int corners = 1; corners <= IronMeteoriteBlock.WHOLE; corners++) {
			BlockState state = block.withCorners(corners), turned = state;
			for (int i = 0; i < 4; i++) {
				turned = turned.rotate(h.getLevel(), h.absolutePos(at), Rotation.CLOCKWISE_90);
				h.assertTrue(Integer.bitCount(IronMeteoriteBlock.corners(turned)) == Integer.bitCount(corners),
					"turned, it should keep its corners");
			}
			h.assertTrue(turned == state, "four quarter turns should bring it back: " + corners);
			for (Mirror mirror : Mirror.values())
				h.assertTrue(state.mirror(mirror).mirror(mirror) == state, "two flips should bring it back: " + corners);
		}
		// a quarter turn clockwise seen from above takes the north-west corner to the north-east
		h.assertTrue(IronMeteoriteBlock.corners(block.withCorners(1).rotate(h.getLevel(), h.absolutePos(at),
			Rotation.CLOCKWISE_90)) == 2, "a quarter turn should take the north-west corner to the north-east");
		h.succeed();
	}

	/**
	 * Its pieces lie loose, one to three to a block, and are picked up by hand. With the ground under them gone they all
	 * drop, and leave the water they lay in. A schematicannon wants one for each that lies there.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 40)
	public static void meteoriticIronLiesLoose(GameTestHelper h) {
		BlockPos at = p(4, 3, 4);
		h.setBlock(at.below(), Blocks.STONE);
		TestPlayer player = GT.player(h, at.west(2));
		GT.click(h, player, at.below(), Direction.UP, .5, ModMoon.METEORITIC_IRON.asStack(4));
		h.assertTrue(h.getBlockState(at).is(ModMoon.METEORITIC_IRON.get()), "a piece should go down on the ground");
		GT.click(h, player, at, Direction.UP, .5, player.getMainHandItem());
		GT.click(h, player, at, Direction.UP, .5, player.getMainHandItem());
		h.assertTrue(h.getBlockState(at).getValue(MeteoriticIronBlock.PIECES) == 3, "two more on it should make three");
		List<ItemStack> drops = GT.breakWith(h, at, ItemStack.EMPTY);
		h.assertTrue(drops.stream().filter(s -> s.is(ModMoon.METEORITIC_IRON.asItem())).mapToInt(ItemStack::getCount)
			.sum() == 3, "broken by hand, it should give back all three, gave " + drops);
		BlockState wet = ModMoon.METEORITIC_IRON.getDefaultState().setValue(MeteoriticIronBlock.PIECES, 3)
			.setValue(MeteoriticIronBlock.WATERLOGGED, true);
		h.assertTrue(ItemRequirement.of(wet, null).getRequiredItems().stream().mapToInt(r -> r.stack.getCount()).sum() == 3,
			"a schematicannon should want a piece for each that lies there");
		h.setBlock(at, wet);
		h.setBlock(at.below(), Blocks.AIR);
		h.succeedWhen(() -> {
			h.assertTrue(h.getBlockState(at).is(Blocks.WATER), "with their floor gone the pieces should leave the water they "
				+ "lay in, there is " + h.getBlockState(at));
			int dropped = MachineTierTests.itemsNear(h, at, ModMoon.METEORITIC_IRON.asItem());
			h.assertTrue(dropped == 3, "with their floor gone all three pieces should drop, " + dropped + " did");
		});
	}

	/**
	 * The recipes that part them: four pieces and carbon monoxide in a vat into nickel carbonyl, iron and a residue; the
	 * residue roasted Hot into iridium oxide, giving off osmium tetroxide; and its iron alone by melting, an ingot's worth
	 * a piece. No other recipe gives either metal: the black residue of crude platinum gives ruthenium alone.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 20)
	public static void onlyMeteoritesGiveOsmiumAndIridium(GameTestHelper h) {
		var parted = (ProcessingRecipe<?>) ours(h, "vat_mixing/meteorite_carbonyl");
		h.assertTrue(takes(parted, ModMoon.METEORITIC_IRON.asItem()) && parted.getIngredients().size() == 4
			&& takes(parted, Chemical.CARBON_MONOXIDE.stack(100)) && gives(parted, Chemical.NICKEL_CARBONYL, 25)
			&& gives(parted, ModMoon.METEORITE_RESIDUE.get()) && gives(parted, Items.IRON_NUGGET),
			"four pieces and carbon monoxide should give nickel carbonyl, iron and a residue");
		KilnProcessing roasted = KilnProcessing.find(h.getLevel(), ModMoon.METEORITE_RESIDUE.asStack()).orElseThrow();
		h.assertTrue(roasted.result().is(ModPlatinum.IRIDIUM_OXIDE.get()) && roasted.minHeat() == HeatLevel.HOT
			&& ColumnTests.holds(roasted.byproduct(), Chemical.OSMIUM_TETROXIDE, 25), "the residue should roast Hot into "
				+ "iridium oxide, giving off 25 mB of osmium tetroxide");
		h.assertTrue(((MeltingRecipe) ours(h, "melting/meteoritic_iron")).getResult().getAmount() == 90
			&& ((MeltingRecipe) ours(h, "melting/iron_meteorite")).getResult().getAmount() == 360,
			"a piece should melt into an ingot's worth of iron, a block into four");
		List<String> others = new ArrayList<>();
		for (Recipe<?> recipe : h.getLevel().getRecipeManager().getRecipes()) {
			boolean oxide = recipe.getResultItem(h.getLevel().registryAccess()).is(ModPlatinum.IRIDIUM_OXIDE.get());
			if (recipe instanceof ProcessingRecipe<?> processing)
				oxide |= gives(processing, ModPlatinum.IRIDIUM_OXIDE.get()) || processing.getFluidResults().stream()
					.anyMatch(f -> f.isFluidEqual(Chemical.OSMIUM_TETROXIDE.stack(1)));
			if (oxide && !recipe.getId().getPath().equals("firing/iridium_oxide"))
				others.add(recipe.getId().toString());
		}
		h.assertTrue(others.isEmpty(), "osmium and iridium should come from meteorites alone, come from " + others);
		h.succeed();
	}

	/** Stirred in a vat, carbon monoxide parts the pieces four by four, and the vat keeps the nickel carbonyl it makes. */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 500)
	public static void carbonMonoxidePartsAMeteoriteInAVat(GameTestHelper h) {
		BlockPos tank = p(6, 3, 4);
		ElectrolysisTests.smallVat(h, tank.below());
		VatMixerBlockEntity mixer = VatTests.mixer(h, tank, 128);
		h.startSequence()
			.thenWaitUntil(() -> h.assertTrue(ElectrolysisTests.vat(h, tank) != null, "the vat should form"))
			.thenWaitUntil(() -> h.assertTrue(mixer.doing() == VatMixerBlockEntity.Doing.IDLE, "the mixer should be turning, "
				+ "is " + mixer.doing()))
			.thenExecute(() -> {
				DyesSulfurTests.insert(h, tank, ModMoon.METEORITIC_IRON.asStack(8));
				IFluidHandler pipes = ElectrolysisTests.fluids(h.getBlockEntity(tank));
				h.assertTrue(pipes.fill(Chemical.CARBON_MONOXIDE.stack(250), FluidAction.EXECUTE) == 250,
					"the vat should take carbon monoxide");
			})
			.thenWaitUntil(() -> {
				Vat vat = ElectrolysisTests.vat(h, tank);
				IFluidHandler pipes = ElectrolysisTests.fluids(h.getBlockEntity(tank));
				int residue = DyesSulfurTests.count(vat.outputs(), ModMoon.METEORITE_RESIDUE.get());
				h.assertTrue(residue == 2, "waiting for eight pieces to be parted, " + residue + " residues so far");
				h.assertTrue(DyesSulfurTests.count(vat.outputs(), Items.IRON_NUGGET) == 66, "their iron should be left, "
					+ DyesSulfurTests.count(vat.outputs(), Items.IRON_NUGGET) + " nuggets of it");
				h.assertTrue(ElectrolysisTests.amount(pipes, Chemical.NICKEL_CARBONYL) == 50
					&& ElectrolysisTests.amount(pipes, Chemical.CARBON_MONOXIDE) == 50, "200 mB of the carbon monoxide should "
						+ "have gone into 50 mB of nickel carbonyl");
			})
			.thenSucceed();
	}

	/**
	 * Roasted in a Furnace, a residue leaves iridium oxide, and its osmium goes off as the tetroxide: kept in the tank for
	 * a pipe, or, with no room there, out of the chimney as a cloud that blinds whoever stands at the door, though it is
	 * one residue's worth.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 700)
	public static void aRoastedResidueGivesOffItsOsmium(GameTestHelper h) {
		BlockPos kept = p(4, 3, 4), lost = p(11, 3, 4);
		KilnTests.walledLava(h, kept.below());
		KilnTests.walledLava(h, lost.below());
		h.setBlock(kept, ModBlocks.KILN.getDefaultState());
		h.setBlock(lost, ModBlocks.KILN.getDefaultState());
		KilnBlockEntity keeps = KilnTests.kiln(h, kept), full = KilnTests.kiln(h, lost);
		CompoundTag tag = full.saveWithoutMetadata();
		tag.put("Byproducts", Chemical.COAL_TAR.stack(KilnBlockEntity.BYPRODUCT_CAPACITY).writeToNBT(new CompoundTag()));
		full.load(tag);
		keeps.insertIntoChamber(ModMoon.METEORITE_RESIDUE.asStack(2));
		full.insertIntoChamber(ModMoon.METEORITE_RESIDUE.asStack(1));
		Mob watching = h.spawnWithNoFreeWill(EntityType.VILLAGER, lost.relative(full.getBlockState()
			.getValue(KilnBlock.FACING)));
		boolean[] seen = { false, false };
		h.onEachTick(() -> {
			seen[0] |= !CrudeOilTests.clouds(h, OsmiumTetroxideCloud.class, lost, 5).isEmpty();
			seen[1] |= watching.hasEffect(MobEffects.BLINDNESS);
		});
		h.succeedWhen(() -> {
			FluidStack held = keeps.getByproducts();
			h.assertTrue(held.isFluidEqual(Chemical.OSMIUM_TETROXIDE.stack(1)) && held.getAmount() == 50,
				"waiting for 50 mB of osmium tetroxide, have " + held.getAmount());
			h.assertTrue(KilnTests.trayCount(keeps, ModPlatinum.IRIDIUM_OXIDE.get()) == 2
				&& KilnTests.trayCount(full, ModPlatinum.IRIDIUM_OXIDE.get()) == 1, "waiting for the iridium oxide");
			h.assertTrue(seen[0], "with no room in the tank the osmium should go up the chimney as its cloud");
			h.assertTrue(seen[1], "the cloud should blind whoever stands at the Furnace's door");
		});
	}
}
