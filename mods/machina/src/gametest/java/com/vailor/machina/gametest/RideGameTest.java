package com.vailor.machina.gametest;

import static com.vailor.machina.gametest.DriveGameTest.player;
import static com.vailor.machina.gametest.WorksGameTest.belt;
import static com.vailor.machina.gametest.WorksGameTest.eastwards;

import com.vailor.machina.infrastructure.BeltBlockEntity;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Belts carry those who stand on them. */
public final class RideGameTest {
	/** 32 turns a minute are 64 blocks a minute. */
	private static final double STEP = 64.0 / 1200;
	private static final double TOP = 11.0 / 16;

	/** As fast as the belt, no faster and never in jumps, past every seam, beside a load that rides as before. */
	@GameTest(maxTicks = 100)
	public void aBeltCarriesAnAnimalAtItsOwnSpeed(GameTestHelper helper) {
		line(helper, 1, 6);
		Pig pig = helper.spawnWithNoFreeWill(EntityTypes.PIG, new Vec3(1.5, 2 + TOP, 3.5));
		BeltBlockEntity first = helper.getBlockEntity(new BlockPos(1, 2, 3), BeltBlockEntity.class);
		double[] was = {0};
		helper.runAfterDelay(10, () -> {
			was[0] = pig.getX();
			first.bed().add(new ItemStack(Items.APPLE), 0.5);
		});
		for (int tick = 11; tick <= 70; tick++) {
			helper.runAfterDelay(tick, () -> {
				helper.assertTrue(Math.abs(pig.getX() - was[0] - STEP) < 0.002, "it went " + (pig.getX() - was[0]) + " in a tick");
				was[0] = pig.getX();
			});
		}
		helper.runAfterDelay(71, () -> {
			helper.assertValueEqual(pig.getHealth(), pig.getMaxHealth(), "health");
			helper.assertTrue(first.bed().isEmpty(), "the apple should have gone on too");
			helper.assertValueEqual(WorksGameTest.inTheWorld(helper).get(Items.APPLE), 1, "apples");
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 80)
	public void sneakingStandsFirmAndPlayersMoveThemselves(GameTestHelper helper) {
		line(helper, 1, 6);
		Pig pig = helper.spawnWithNoFreeWill(EntityTypes.PIG, new Vec3(2.5, 2 + TOP, 3.5));
		pig.setShiftKeyDown(true);
		ServerPlayer player = player(helper);
		player.setPos(helper.absoluteVec(new Vec3(4.5, 2 + TOP, 3.5)));
		player.setOnGround(true);
		double pigWas = pig.getX();
		double playerWas = player.getX();
		helper.runAfterDelay(50, () -> {
			helper.assertValueEqual(pig.getX(), pigWas, "a sneaking pig");
			// Its own game moves a player. If the server did too, the two would pull against each other.
			helper.assertValueEqual(player.getX(), playerWas, "a player, as the server sees it");
			helper.getLevel().getServer().getPlayerList().remove(player);
			helper.succeed();
		});
	}

	/** Up one side and down the other, without falling or stopping, and off at the end. */
	@GameTest(maxTicks = 200)
	public void aBeltCarriesAnAnimalOverAHill(GameTestHelper helper) {
		belt(helper, new BlockPos(1, 2, 3), Direction.EAST, false);
		belt(helper, new BlockPos(2, 2, 3), Direction.EAST, true);
		belt(helper, new BlockPos(3, 3, 3), Direction.EAST, false);
		belt(helper, new BlockPos(4, 2, 3), Direction.WEST, true);
		belt(helper, new BlockPos(5, 2, 3), Direction.EAST, false);
		eastwards(helper, new BlockPos(1, 2, 2));
		Pig pig = helper.spawnWithNoFreeWill(EntityTypes.PIG, new Vec3(1.5, 2 + TOP, 3.5));
		double ground = helper.absolutePos(BlockPos.ZERO).getY();
		double start = pig.getX();
		double[] highest = {0};
		double[] was = {pig.getX(), pig.getY()};
		for (int tick = 5; tick <= 80; tick++) {
			helper.runAfterDelay(tick, () -> {
				highest[0] = Math.max(highest[0], pig.getY() - ground);
				helper.assertTrue(pig.getX() - was[0] > 0.02 || pig.getX() == start, "it stopped at " + (pig.getX() - start));
				helper.assertTrue(Math.abs(pig.getY() - was[1]) < 0.21, "it jumped by " + (pig.getY() - was[1]));
				was[0] = pig.getX();
				was[1] = pig.getY();
			});
		}
		helper.runAfterDelay(80, () -> {
			helper.assertValueInBetween(3 + TOP - 0.01, highest[0], 3 + TOP + 0.13, "the highest it was");
			helper.assertValueInBetween(3.6, pig.getX() - start, 4.4, "how far it came");
			helper.assertValueInBetween(2 + TOP - 0.01, pig.getY() - ground, 2 + TOP + 0.01, "height at the end");
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 120)
	public void aWallStopsARiderGently(GameTestHelper helper) {
		line(helper, 1, 3);
		helper.setBlock(new BlockPos(4, 2, 3), Blocks.STONE);
		helper.setBlock(new BlockPos(4, 3, 3), Blocks.STONE);
		Pig pig = helper.spawnWithNoFreeWill(EntityTypes.PIG, new Vec3(1.5, 2 + TOP, 3.5));
		double wall = helper.absolutePos(new BlockPos(4, 2, 3)).getX();
		helper.runAfterDelay(100, () -> {
			helper.assertValueInBetween(wall - 0.01, pig.getBoundingBox().maxX, wall + 0.001, "where it stands");
			helper.assertValueEqual(pig.getHealth(), pig.getMaxHealth(), "health");
			helper.succeed();
		});
	}

	private static void line(GameTestHelper helper, int from, int to) {
		for (int x = from; x <= to; x++) {
			belt(helper, new BlockPos(x, 2, 3), Direction.EAST, false);
		}
		eastwards(helper, new BlockPos(from, 2, 2));
	}
}
