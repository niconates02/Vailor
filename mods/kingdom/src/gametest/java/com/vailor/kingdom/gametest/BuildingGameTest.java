package com.vailor.kingdom.gametest;

import static com.vailor.kingdom.gametest.TestTown.APART;
import static com.vailor.kingdom.gametest.TestTown.DAY;
import static com.vailor.kingdom.gametest.TestTown.FIELD;

import com.vailor.kingdom.domain.building.Building;
import com.vailor.kingdom.infrastructure.KingdomContent;
import com.vailor.kingdom.infrastructure.block.CharterBlock;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;

/** What a charter makes of the real blocks around it. */
public final class BuildingGameTest {
	private static List<String> lacks(Building building) {
		return building.survey().shortfalls().stream().map(shortfall -> shortfall.key()).toList();
	}

	@GameTest(structure = FIELD, environment = DAY, padding = APART, skyAccess = true, maxTicks = 80)
	public void aDarkHouseIsAHomeOnceItHasATorch(GameTestHelper helper) {
		TestTown t = TestTown.found(helper);
		t.walls(4, 4, 1, false);
		BlockPos charter = new BlockPos(5, 2, 8);
		Building home = t.charter(charter, Direction.EAST, "home");
		helper.assertValueEqual(lacks(home), List.of("light"), "what a dark house lacks");
		helper.assertFalse(home.survey().shortfalls().getFirst().where().isEmpty(), "it does not say where it is dark");
		helper.assertBlockProperty(charter, CharterBlock.SEALED, false);
		helper.setBlock(new BlockPos(9, 1, 8), Blocks.TORCH);
		t.after(40, () -> {
			t.mustBeSound(home);
			helper.assertValueEqual(home.survey().beds().size(), 1, "beds");
			helper.assertBlockProperty(charter, CharterBlock.SEALED, true);
			t.finish();
		});
	}

	@GameTest(structure = FIELD, environment = DAY, padding = APART, skyAccess = true, maxTicks = 1160)
	public void aHoleInTheWallCostsAHomeAndMendingItGivesItBack(GameTestHelper helper) {
		TestTown t = TestTown.found(helper);
		Building home = t.home(4, 4, 1);
		t.ready(() -> {
			var who = t.settle(new BlockPos(20, 1, 20), "brave");
			var subject = who.subject().orElseThrow();
			helper.assertTrue(subject.bed() != null, "nobody moved in");
			helper.destroyBlock(new BlockPos(4, 2, 6));
			t.after(30, () -> {
				helper.assertValueEqual(lacks(home), List.of("open_to_sky"), "what a house with a hole lacks");
				helper.setBlock(new BlockPos(4, 2, 6), Blocks.OAK_PLANKS);
			});
			t.after(70, () -> {
				t.mustBeSound(home);
				helper.assertTrue(subject.bed() != null, "they did not get their bed back");
				t.finish();
			});
		});
	}

	/** Everything at once: walls, charter and bed. The person is not harmed and is homeless. */
	@GameTest(structure = FIELD, environment = DAY, padding = APART, skyAccess = true, maxTicks = 1160)
	public void aHouseTornDownLeavesPeopleHomelessNotGone(GameTestHelper helper) {
		TestTown t = TestTown.found(helper);
		t.home(4, 4, 1);
		t.ready(() -> {
			var who = t.settle(new BlockPos(20, 1, 20), "brave");
			for (BlockPos pos : BlockPos.betweenClosed(4, 1, 4, 10, 4, 9)) {
				helper.setBlock(pos, Blocks.AIR);
			}
			t.after(40, () -> {
				helper.assertValueEqual(t.town.realm().buildings().size(), 0, "buildings");
				helper.assertTrue(who.subject().orElseThrow().bed() == null, "they still think they have a bed");
				helper.assertFalse(who.isRemoved(), "the person went with the house");
				t.finish();
			});
		});
	}

	@GameTest(structure = FIELD, environment = DAY, padding = APART, skyAccess = true, maxTicks = 60)
	public void stakesMakeAFarm(GameTestHelper helper) {
		TestTown t = TestTown.found(helper);
		Building farm = t.farm(30, 4);
		t.mustBeSound(farm);
		helper.destroyBlock(new BlockPos(38, 1, 12));
		helper.destroyBlock(new BlockPos(38, 1, 4));
		t.after(30, () -> {
			helper.assertTrue(lacks(farm).contains("stake"), "a farm with two stakes lacks " + lacks(farm));
			t.finish();
		});
	}

	/** The search stops by itself, however far the open space goes. */
	@GameTest(structure = FIELD, environment = DAY, padding = APART, skyAccess = true)
	public void aCharterInTheOpenIsRefusedQuickly(GameTestHelper helper) {
		TestTown t = TestTown.found(helper);
		helper.setBlock(new BlockPos(10, 1, 10), Blocks.OAK_PLANKS);
		long before = System.nanoTime();
		Building nothing = t.charter(new BlockPos(11, 1, 10), Direction.EAST, "home");
		long took = (System.nanoTime() - before) / 1_000_000;
		helper.assertTrue(lacks(nothing).contains("open_to_sky") || lacks(nothing).contains("too_large"), "the open field lacks " + lacks(nothing));
		helper.assertTrue(took < 250, "looking took " + took + " ms");
		helper.destroyBlock(new BlockPos(10, 1, 10));
		helper.assertBlockNotPresent(KingdomContent.CHARTER, new BlockPos(11, 1, 10));
		t.finish();
	}
}
