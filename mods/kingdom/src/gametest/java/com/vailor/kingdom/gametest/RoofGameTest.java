package com.vailor.kingdom.gametest;

import static com.vailor.kingdom.gametest.TestTown.APART;
import static com.vailor.kingdom.gametest.TestTown.DAY;
import static com.vailor.kingdom.gametest.TestTown.FIELD;
import static com.vailor.kingdom.gametest.TestTown.NIGHT;

import com.vailor.kingdom.infrastructure.person.Settler;
import com.vailor.kingdom.infrastructure.ui.Texts;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StairBlock;

/** Roofs are not streets. */
public final class RoofGameTest {
	private static final int HOMES = 4;

	/** Houses whose roofs come down to the ground behind like a flight of stairs, and people with nothing to do but stroll. */
	@GameTest(structure = FIELD, environment = DAY, padding = APART, skyAccess = true, maxTicks = 6400)
	public void nobodyStrollsOverTheRoofs(GameTestHelper helper) {
		TestTown t = TestTown.found(helper);
		for (int i = 0; i < HOMES; i++) {
			int x = 8 + i % 2 * 18, z = 10 + i / 2 * 16;
			t.home(x, z, 2);
			for (int up = 1; up <= 4; up++) {
				for (int along = 0; along <= 6; along++) {
					helper.setBlock(new BlockPos(x + along, up, z - 5 + up), Blocks.OAK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.SOUTH));
				}
			}
		}
		int onRoofs = helper.absolutePos(new BlockPos(0, 4, 0)).getY();
		t.ready(() -> {
			for (int i = 0; i < 8; i++) {
				t.settle(new BlockPos(14 + i, 1, 24), i % 2 == 0 ? "restless" : "talkative");
			}
			t.each(() -> t.town.bodies().forEach(who -> helper.assertTrue(who.getY() < onRoofs, "on a roof: " + TestTown.about(who))));
			t.after(6000, t::finish);
		});
	}

	@GameTest(structure = FIELD, environment = DAY, padding = APART, skyAccess = true, maxTicks = 1500)
	public void whoeverIsOnARoofComesDownUnhurt(GameTestHelper helper) {
		TestTown t = TestTown.found(helper);
		t.home(20, 10, 2);
		int ground = helper.absolutePos(new BlockPos(0, 1, 0)).getY();
		t.ready(() -> {
			Settler who = t.settle(new BlockPos(23, 5, 13), "restless");
			helper.assertValueEqual(who.getBlockY(), ground + 4, "where they begin");
			t.each(() -> helper.assertValueEqual(who.getHealth(), who.getMaxHealth(), "health"));
			t.until(1300, () -> {
				helper.assertTrue(who.getBlockY() == ground && who.onGround(), "still up there: " + TestTown.about(who));
				t.finish();
			});
		});
	}

	@GameTest(structure = FIELD, environment = NIGHT, padding = APART, skyAccess = true, maxTicks = 2500)
	public void theRulerHearsHowManyBedsAreMissing(GameTestHelper helper) {
		TestTown t = TestTown.found(helper);
		t.home(20, 10, 1);
		t.ready(() -> {
			for (int i = 0; i < 3; i++) {
				t.settle(new BlockPos(22 + i, 1, 20), "kind");
			}
			t.until(2300, () -> {
				String said = t.town.sleepingRough().orElseThrow(() -> helper.assertionException(Component.literal("nobody sleeps rough"))).getString();
				helper.assertTrue(said.contains("2"), "it says " + said);
				t.finish();
			});
		});
	}

	@GameTest(structure = FIELD, environment = DAY, padding = APART)
	public void tradesHaveTheirArticle(GameTestHelper helper) {
		helper.assertValueEqual(Texts.aPost("archer").getString(), "an archer", "the archer");
		helper.assertValueEqual(Texts.aPost("day_guard").getString(), "a day guard", "the day guard");
		helper.succeed();
	}
}
