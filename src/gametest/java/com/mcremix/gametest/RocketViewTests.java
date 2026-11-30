package com.mcremix.gametest;

import static com.mcremix.gametest.GT.p;

import java.util.List;

import com.mcremix.McRemix;
import com.mcremix.rocket.RocketContraption;
import com.mcremix.rocket.RocketEntity;
import com.mcremix.rocket.RocketSurvey;
import com.mcremix.rocket.RocketView;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * The view from behind a rocket (0.61.2, {@link RocketView}): seated in one, it swings round the rocket's middle, out
 * where the whole of it fits, through the rocket and its pad but short of anything else; and in flight it comes in as
 * a stage drops away. What the client eases and draws is checked in game (TEST_REPORT).
 */
@GameTestHolder(McRemix.ID)
@PrefixGameTestTemplate(false)
public class RocketViewTests {
	/** A view as Minecraft's default: 70 degrees high on a 16:9 screen. */
	static final double FOV = 70, ASPECT = 16 / 9d;

	/** Every corner of {@code box} lies within {@code half} degrees of where a view from {@code eye} looks. */
	static void assertInView(GameTestHelper h, AABB box, Vec3 eye, Vec3 look, double half, String from) {
		for (int i = 0; i < 8; i++) {
			Vec3 corner = new Vec3((i & 1) == 0 ? box.minX : box.maxX, (i & 2) == 0 ? box.minY : box.maxY,
				(i & 4) == 0 ? box.minZ : box.maxZ);
			double angle = Math.toDegrees(Math.acos(Math.min(1, corner.subtract(eye).normalize().dot(look))));
			h.assertTrue(angle < half, "from " + from + ", its corner " + corner + " should be in view: " + angle
				+ " degrees off the middle of it");
		}
	}

	/**
	 * Seated in the test rocket on its pad (20 blocks tall with it), the view swings round the rocket's middle, out
	 * where all of it is in view from every side. Its own blocks and its pad don't stop it; a wall does, a tenth of a
	 * block short as Minecraft's own view stops; and looking straight up there's no room under the pad, so Minecraft's
	 * own view is left.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 20)
	public static void seatedInARocketTheViewTakesInAllOfIt(GameTestHelper h) {
		RocketTests.build(h, false);
		TestPlayer player = RocketTests.board(h, RocketTests.NOSE);
		RocketView.Frame frame = RocketView.of(h.getLevel(), player, 1);
		h.assertTrue(frame != null, "seated in its nose, they should have the rocket to frame");
		AABB box = new AABB(h.absoluteVec(Vec3.atLowerCornerOf(RocketTests.ENGINE)),
			h.absoluteVec(Vec3.atLowerCornerOf(RocketTests.NOSE.offset(3, 5, 3))));
		h.assertTrue(frame.box().equals(box), "it should frame the rocket from its engine to its tip: "
			+ frame.box() + ", not " + box);
		h.assertTrue(frame.through().minY == h.absolutePos(RocketTests.PAD).getY() && frame.through().maxY == box.maxY,
			"the view should pass through its pad too: " + frame.through());
		h.assertTrue(RocketView.of(h.getLevel(), GT.player(h, RocketTests.BESIDE), 1) == null,
			"someone standing beside it has no rocket to frame");

		double distance = RocketView.distance(frame, FOV, ASPECT);
		h.assertTrue(distance > 15 && distance < 25, "the 19-block rocket should be seen from about 20 blocks off: "
			+ distance);
		Vec3 middle = frame.middle();
		for (int yaw = 0; yaw < 360; yaw += 30)
			for (int pitch = -20; pitch <= 80; pitch += 20) {
				Vec3 look = Vec3.directionFromRotation(pitch, yaw);
				assertInView(h, box, middle.subtract(look.scale(distance)), look, FOV / 2,
					"yaw " + yaw + ", pitch " + pitch);
			}

		// looking straight down, it's open sky over it: the view goes all the way out, through the nose
		Vec3 over = RocketView.place(h.getLevel(), player, frame, middle, new Vec3(0, 1, 0), distance);
		h.assertTrue(over != null && over.distanceTo(middle.add(0, distance, 0)) < 1e-6,
			"over it, the view should be " + distance + " up from its middle: " + over);

		// a wall to the west stops it short, though its own blocks didn't
		for (int y = 2; y < 24; y++)
			for (int z = 0; z < 16; z++)
				h.setBlock(p(0, y, z), Blocks.STONE);
		Vec3 west = RocketView.place(h.getLevel(), player, frame, middle, new Vec3(-1, 0, 0), distance);
		double face = h.absoluteVec(new Vec3(1, 0, 0)).x;
		h.assertTrue(west != null && Math.abs(west.x - (face + 0.1)) < 1e-3 && west.y == middle.y
			&& west.z == middle.z, "the wall's face is at x " + face + ", so the view should stop a tenth short of it: "
			+ west);

		// looking straight up, the floor is right under its pad: no room, so Minecraft's own view is left
		h.assertTrue(RocketView.place(h.getLevel(), player, frame, middle, new Vec3(0, -1, 0), distance) == null,
			"there's no room for the view under its pad");
		player.stopRiding();
		h.succeed();
	}

	/**
	 * In flight, a rocket in two stages is framed from where it is; when its booster drops away the view frames what's
	 * left, its middle higher and the view nearer.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 20)
	public static void inFlightTheViewComesInAsAStageDrops(GameTestHelper h) {
		List<BlockPos> at = RocketTests.stack(h, RocketTests.PAD, RocketTests.pad(), RocketTests.engine(),
			RocketTests.keroseneTank(), RocketTests.oxygenTank(), RocketTests.decoupler(), RocketTests.engine(),
			RocketTests.keroseneTank(), RocketTests.oxygenTank(), RocketTests.oxygenTank(), RocketTests.nose());
		RocketSurvey survey = RocketTests.survey(h, RocketTests.PAD);
		RocketContraption contraption = RocketTests.assemble(h, survey);
		RocketEntity rocket = RocketEntity.launch(h.getLevel(), contraption, survey);
		RocketView.Frame whole = RocketView.of(rocket, 1);
		Vec3 base = h.absoluteVec(Vec3.atLowerCornerOf(at.get(1)));
		h.assertTrue(whole != null && whole.box().equals(new AABB(base, base.add(3, 20, 3))),
			"it should be framed whole, 20 blocks from its engine up: " + (whole == null ? null : whole.box()));
		h.assertTrue(whole.base().equals(base), "from where it stands: " + whole.base());

		int booster = at.get(5).getY() - at.get(1).getY();
		contraption.dropBelow(booster);
		RocketView.Frame upper = RocketView.of(rocket, 1);
		h.assertTrue(upper != null && upper.box().equals(new AABB(base.add(0, booster, 0), base.add(3, 20, 3))),
			"with its booster gone, what's left should be framed: " + (upper == null ? null : upper.box()));
		double before = RocketView.distance(whole, FOV, ASPECT), after = RocketView.distance(upper, FOV, ASPECT);
		h.assertTrue(upper.middle().y - whole.middle().y == booster / 2d && after < before - 3,
			"the view should swing round a middle " + booster / 2d + " higher, and come nearer: " + whole.middle()
				+ " to " + upper.middle() + ", " + before + " to " + after);
		h.succeed();
	}
}
