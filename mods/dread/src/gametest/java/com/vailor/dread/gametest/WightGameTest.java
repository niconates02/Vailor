package com.vailor.dread.gametest;

import static com.vailor.dread.gametest.DreadGameTest.face;
import static com.vailor.dread.gametest.DreadGameTest.faceAwayFrom;
import static com.vailor.dread.gametest.DreadGameTest.finish;
import static com.vailor.dread.gametest.DreadGameTest.survivalPlayer;

import com.vailor.dread.domain.ProwlStage;
import com.vailor.dread.infrastructure.DreadContent;
import com.vailor.dread.infrastructure.Gaze;
import com.vailor.dread.infrastructure.PlayerDread;
import com.vailor.dread.infrastructure.Wight;
import com.vailor.dread.domain.Dread;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Wights in a forest at night, one test for each of their rules. */
public final class WightGameTest {
	static final String STREET = "vailor_dread_test:street";
	static final String NIGHT = "vailor_dread_test:night";
	static final int APART = 64;
	/** All around, whichever way somebody looks. */
	private static final double ANYWHERE = -1;
	private static final Vec3 FAR = new Vec3(14.5, 0, 11.5);

	private static ServerPlayer wanderer(GameTestHelper helper, Vec3 at, double dread) {
		ServerPlayer player = survivalPlayer(helper, dread);
		player.setPos(helper.absoluteVec(at));
		return player;
	}

	/** How much of its width shows past what is in between: 0 to 5. */
	private static int shows(ServerLevel level, ServerPlayer player, Wight wight) {
		Vec3 eye = player.getEyePosition(), to = wight.position().subtract(player.position()).multiply(1, 0, 1).normalize();
		int seen = 0;
		for (int i = -2; i <= 2; i++) {
			Vec3 point = wight.position().add(new Vec3(-to.z, 0, to.x).scale(i * 0.22 * wight.getBbWidth())).add(0, wight.getEyeHeight(), 0);
			seen += level.clip(new ClipContext(eye, point, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, player)).getType() == HitResult.Type.MISS ? 1 : 0;
		}
		return seen;
	}

	private void stalks(GameTestHelper helper, EntityType<Wight> kind) {
		Forest.plant(helper);
		ServerPlayer player = wanderer(helper, Forest.PATH, 0);
		Wight wight = Forest.wight(helper, kind, FAR, player);
		int[] ticks = {0, 0, 0};
		Vec3[] first = new Vec3[1];
		helper.onEachTick(() -> {
			PlayerDread.set(player, Dread.CALM);
			faceAwayFrom(player, wight.position());
			helper.assertTrue(wight.prowl().stage() == ProwlStage.STALKING, "stage " + wight.prowl().stage());
			long now = helper.getTick();
			if (now > 200) {
				// Halfway through, the player walks on.
				double distance = wight.distanceTo(player);
				helper.assertTrue(distance > 13 && distance < 46, "distance " + distance);
			}
			if (now > 200 && now <= 400 || now > 800) {
				int shows = shows(helper.getLevel(), player, wight);
				ticks[0]++;
				ticks[1] += shows > 0 && shows < 5 ? 1 : 0;
				ticks[2] += wight.lean() != 0 ? 1 : 0;
			}
			if (now == 400) {
				first[0] = wight.position();
			}
			if (now > 400 && now <= 520) {
				player.setPos(player.position().add(first[0].x > player.getX() ? -0.2158 : 0.2158, 0, 0));
			}
		});
		helper.runAfterDelay(1000, () -> {
			helper.assertTrue(ticks[1] > ticks[0] * 0.7, "half hidden in " + ticks[1] + " of " + ticks[0] + " ticks");
			helper.assertTrue(ticks[2] > ticks[0] * 0.7, "peered in " + ticks[2] + " of " + ticks[0] + " ticks");
			helper.assertTrue(wight.position().distanceTo(first[0]) > 6, "it stayed at its tree");
			finish(helper, player);
		});
	}

	@GameTest(structure = STREET, environment = NIGHT, padding = APART, skyAccess = true, maxTicks = 1100)
	public void theTallOneGoesFromTreeToTree(GameTestHelper helper) {
		stalks(helper, DreadContent.TALL_WIGHT);
	}

	@GameTest(structure = STREET, environment = NIGHT, padding = APART, skyAccess = true, maxTicks = 1100)
	public void theCrawlingOneGoesFromTreeToTree(GameTestHelper helper) {
		stalks(helper, DreadContent.CRAWLING_WIGHT);
	}

	@GameTest(structure = STREET, environment = NIGHT, padding = APART, skyAccess = true, maxTicks = 1100)
	public void theSquattingOneGoesFromTreeToTree(GameTestHelper helper) {
		stalks(helper, DreadContent.SQUATTING_WIGHT);
	}

	@GameTest(structure = STREET, environment = NIGHT, padding = APART, skyAccess = true, maxTicks = 700)
	public void twoSecondsOfLookingSendItOutOfSight(GameTestHelper helper) {
		Forest.plant(helper);
		ServerPlayer player = wanderer(helper, Forest.PATH, 0);
		Wight wight = Forest.wight(helper, DreadContent.TALL_WIGHT, FAR, player);
		long[] at = {-1, -1};
		int[] hidden = {0};
		Vec3[] caught = new Vec3[1];
		helper.onEachTick(() -> {
			PlayerDread.set(player, Dread.CALM);
			boolean open = Gaze.sees(player, wight, ANYWHERE);
			if (at[0] < 0) {
				faceAwayFrom(player, wight.position());
				if (helper.getTick() > 150 && wight.lean() != 0) {
					at[0] = helper.getTick();
					caught[0] = wight.position();
				}
				return;
			}
			face(player, wight.position());
			long looked = helper.getTick() - at[0];
			if (looked > 3 && looked < 35) {
				helper.assertTrue(open && wight.position().distanceTo(caught[0]) < 0.3, "did not stand still when it was seen: " + open);
			}
			if (looked > 70 && looked < 150) {
				hidden[0] += open ? 0 : 1;
			}
			if (looked == 150) {
				helper.assertTrue(hidden[0] > 70, "out of sight for " + hidden[0] + " of 79 ticks");
				finish(helper, player);
			}
		});
	}
}
