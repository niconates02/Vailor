package com.vailor.dread.gametest;

import static com.vailor.dread.gametest.DreadGameTest.face;
import static com.vailor.dread.gametest.DreadGameTest.finish;
import static com.vailor.dread.gametest.DreadGameTest.input;
import static com.vailor.dread.gametest.DreadGameTest.survivalPlayer;
import static com.vailor.dread.gametest.SemblantGameTest.PROTECTED;
import static com.vailor.dread.gametest.SemblantGameTest.protect;

import com.vailor.dread.domain.VisitStage;
import com.vailor.dread.infrastructure.DreadContent;
import com.vailor.dread.infrastructure.DreadItems;
import com.vailor.dread.infrastructure.Haunts;
import com.vailor.dread.infrastructure.HouseCalls;
import com.vailor.dread.infrastructure.Latchwight;
import com.vailor.dread.infrastructure.PlayerDread;
import com.vailor.dread.infrastructure.Processions;
import com.vailor.dread.infrastructure.Tarrier;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.UUIDUtil;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipBlockStateContext;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** One dark room with a door to the south and a stretch of open ground before it. */
public final class LatchwightGameTest {
	private static final String STREET = "vailor_dread_test:street";
	private static final String NIGHT = "vailor_dread_test:night";
	private static final String DAY = "vailor_dread_test:day";
	private static final int APART = 64;

	private static final BlockPos DOOR = new BlockPos(12, 1, 10);
	private static final double SILL = 10.5;
	/** Out of the door's line, so that the place to the left of it outside cannot be seen from here. */
	private static final Vec3 CORNER = new Vec3(9.5, 1, 8.5);
	private static final Vec3 OTHER_CORNER = new Vec3(14.0, 1, 8.5);
	private static final Vec3 BESIDE_DOOR = new Vec3(11.5, 1, 11.5);
	private static final Vec3 DOWN_THE_STREET = new Vec3(12.5, 1, 26.5);

	/** The whole visit as it goes for somebody who keeps the rule. */
	@GameTest(structure = STREET, environment = NIGHT, padding = APART, skyAccess = true, maxTicks = 2400)
	public void knocksNineTimesUnseenAndLeavesWhoeverDoesNotOpen(GameTestHelper helper) {
		house(helper);
		ServerPlayer player = playerAt(helper, CORNER);
		Latchwight wight = helper.spawn(DreadContent.LATCHWIGHT, DOWN_THE_STREET);
		int[] knocks = new int[1];
		boolean[] settled = new boolean[1];
		helper.onEachTick(() -> {
			helper.assertValueEqual(player.getHealth(), player.getMaxHealth(), "health behind a shut door");
			helper.assertTrue(isShut(helper), "it opened the door itself");
			if (wight.isRemoved()) {
				helper.assertValueEqual(knocks[0], 9, "knocks");
				helper.assertTrue(PlayerDread.of(player).value() > 0, "was not felt behind the door");
				finish(helper, player);
				return;
			}
			knocks[0] = wight.visit().knocked();
			helper.assertTrue(z(helper, wight) > SILL, "came in unasked");
			helper.assertTrue(wight.visit().stage() != VisitStage.LET_IN, "was let in by nobody");
			settled[0] |= knocks[0] > 0;
			if (settled[0]) {
				helper.assertFalse(couldSee(helper, player, wight), "in plain view while it waits");
			}
		});
	}

	@GameTest(structure = STREET, environment = NIGHT, padding = APART, skyAccess = true, maxTicks = 200)
	public void stepsAsideWhenLookedFor(GameTestHelper helper) {
		house(helper);
		ServerPlayer player = playerAt(helper, CORNER);
		Latchwight wight = visitor(helper, player, VisitStage.WAITING);
		helper.runAfterDelay(10, () -> {
			helper.assertFalse(couldSee(helper, player, wight), "in view to begin with");
			moveTo(helper, player, OTHER_CORNER);
			helper.assertTrue(couldSee(helper, player, wight), "the other corner proves nothing");
		});
		helper.runAfterDelay(80, () -> {
			helper.assertValueEqual(wight.visit().stage(), VisitStage.WAITING, "stage");
			helper.assertFalse(couldSee(helper, player, wight), "still in view at " + helper.relativeVec(wight.position()));
			helper.assertTrue(z(helper, wight) > SILL, "inside");
			finish(helper, player);
		});
	}

	@GameTest(structure = STREET, environment = NIGHT, padding = APART, skyAccess = true, maxTicks = 300)
	public void openingTheDoorLetsItIn(GameTestHelper helper) {
		house(helper);
		ServerPlayer player = playerAt(helper, CORNER);
		Latchwight wight = visitor(helper, player, VisitStage.WAITING);
		long[] openedAt = new long[1];
		helper.runAfterDelay(10, () -> {
			helper.useBlock(DOOR, player);
			helper.assertFalse(isShut(helper), "the door did not open");
			openedAt[0] = helper.getTick();
		});
		helper.onEachTick(() -> {
			if (player.getHealth() < player.getMaxHealth()) {
				helper.assertTrue(z(helper, wight) < SILL, "struck from outside");
				helper.assertTrue(helper.getTick() - openedAt[0] >= 20, "no time to shut the door");
				helper.assertTrue(player.getHealth() > 0, "killed at a blow");
				finish(helper, player);
			}
		});
	}

	@GameTest(structure = STREET, environment = NIGHT, padding = APART, skyAccess = true, maxTicks = 300)
	public void aDoorShutInItsFaceSendsItAway(GameTestHelper helper) {
		house(helper);
		ServerPlayer player = playerAt(helper, CORNER);
		Latchwight wight = visitor(helper, player, VisitStage.WAITING);
		helper.runAfterDelay(10, () -> helper.useBlock(DOOR, player));
		helper.runAfterDelay(24, () -> {
			helper.assertValueEqual(wight.visit().stage(), VisitStage.LET_IN, "stage at an open door");
			helper.useBlock(DOOR, player);
		});
		staysOutAndLeaves(helper, wight, player, 120);
	}

	@GameTest(structure = STREET, environment = NIGHT, padding = APART, skyAccess = true, maxTicks = 200)
	public void goingOutToItLetsItIn(GameTestHelper helper) {
		house(helper);
		ServerPlayer player = playerAt(helper, CORNER);
		Latchwight wight = visitor(helper, player, VisitStage.WAITING);
		helper.runAfterDelay(10, () -> moveTo(helper, player, new Vec3(11.5, 1, 14.5)));
		helper.onEachTick(() -> {
			if (player.getHealth() < player.getMaxHealth()) {
				helper.assertValueEqual(wight.visit().stage(), VisitStage.LET_IN, "stage");
				finish(helper, player);
			}
		});
	}

	/** The door stands open for a while, and nobody has asked it in. */
	@GameTest(structure = STREET, environment = NIGHT, padding = APART, skyAccess = true, maxTicks = 200)
	public void aVillagerCannotLetItIn(GameTestHelper helper) {
		house(helper);
		ServerPlayer player = playerAt(helper, CORNER);
		Mob villager = helper.spawnWithNoFreeWill(EntityTypes.VILLAGER, new Vec3(13.5, 1, 8.5));
		Latchwight wight = visitor(helper, player, VisitStage.WAITING);
		helper.runAfterDelay(10, () -> {
			BlockPos door = helper.absolutePos(DOOR);
			BlockState state = helper.getLevel().getBlockState(door);
			((DoorBlock) state.getBlock()).setOpen(villager, helper.getLevel(), state, door, true);
		});
		helper.runAfterDelay(100, () -> {
			helper.assertFalse(isShut(helper), "the door did not stay open");
			helper.assertValueEqual(wight.visit().stage(), VisitStage.WAITING, "stage");
			helper.assertValueEqual(wight.visit().knocked(), 1, "knocks at an open door");
			helper.assertTrue(z(helper, wight) > SILL, "came in unasked");
			finish(helper, player);
		});
	}

	@GameTest(structure = STREET, environment = NIGHT, padding = APART, skyAccess = true, maxTicks = 200)
	public void barringTheDoorEndsTheVisit(GameTestHelper helper) {
		house(helper);
		ServerPlayer player = playerAt(helper, CORNER);
		Latchwight wight = visitor(helper, player, VisitStage.WAITING);
		helper.runAfterDelay(10, () -> {
			helper.assertValueEqual(wight.visit().stage(), VisitStage.WAITING, "stage before");
			helper.setBlock(DOOR.above().north(), Blocks.LODESTONE);
		});
		staysOutAndLeaves(helper, wight, player, 60);
	}

	/** Whoever was just killed must not be sought out again the same night. */
	@GameTest
	public void deathDoesNotEndThePeace(GameTestHelper helper) {
		ServerPlayer player = playerAt(helper, new Vec3(1.5, 1, 1.5));
		player.setAttached(Haunts.SOUGHT_OUT_AT, 5L);
		HouseCalls.calledOn(player, 6);
		Processions.passedOn(player, 7);
		ServerPlayer again = helper.getLevel().getServer().getPlayerList().respawn(player, false, Entity.RemovalReason.KILLED);
		helper.assertValueEqual(again.getAttached(Haunts.SOUGHT_OUT_AT), 5L, "last horror");
		helper.assertValueEqual(again.getAttached(HouseCalls.CALLED_ON), 6L, "night of the last knock");
		helper.assertValueEqual(again.getAttached(Processions.PASSED_ON), 7L, "night of the last procession");
		finish(helper, again);
	}

	/** Every reason there is not to come, and then the one night there is none. */
	@GameTest(structure = STREET, environment = NIGHT, padding = APART, skyAccess = true, maxTicks = 100)
	public void callsOnlyWhereItMay(GameTestHelper helper) {
		house(helper);
		ServerPlayer player = playerAt(helper, CORNER);
		helper.setBlock(DOOR.above().north(), Blocks.LODESTONE);
		helper.assertFalse(HouseCalls.callOn(player), "called at a barred door");
		helper.setBlock(DOOR.above().north(), Blocks.AIR);
		AABB ward = protect(player.position(), 1);
		helper.assertFalse(HouseCalls.callOn(player), "called on protected ground");
		PROTECTED.remove(ward);
		moveTo(helper, player, DOWN_THE_STREET);
		helper.assertFalse(HouseCalls.callOn(player), "called on somebody out of doors");
		moveTo(helper, player, CORNER);
		helper.setBlock(DOOR.above(), Blocks.STONE);
		helper.setBlock(DOOR, Blocks.STONE);
		helper.assertFalse(HouseCalls.callOn(player), "called at a house without a door");
		door(helper);
		lieDown(helper, player);
		helper.assertFalse(HouseCalls.callOn(player), "called on a sleeper");
		player.stopSleeping();
		moveTo(helper, player, CORNER);
		Tarrier other = helper.spawn(DreadContent.TARRIER, DOWN_THE_STREET);
		helper.runAfterDelay(10, () -> {
			helper.assertTrue(other.haunts(player), "the other horror took no notice");
			helper.assertFalse(HouseCalls.callOn(player), "called on somebody already stalked");
			other.discard();
			long tonight = HouseCalls.tonight(helper.getLevel());
			HouseCalls.calledOn(player, tonight - 1);
			helper.assertFalse(HouseCalls.callOn(player), "called two nights in a row");
			HouseCalls.calledOn(player, tonight - 2);
			helper.assertTrue(HouseCalls.callOn(player), "never calls at all");
			var calling = helper.getLevel().getEntitiesOfClass(Latchwight.class, player.getBoundingBox().inflate(40));
			helper.assertValueEqual(calling.size(), 1, "callers");
			Latchwight wight = calling.getFirst();
			helper.assertTrue(wight.distanceTo(player) > 14, "arrived at the door");
			helper.assertFalse(couldSee(helper, player, wight), "arrived in plain view");
			wight.discard();
			helper.assertFalse(HouseCalls.callOn(player), "called twice in one night");
			finish(helper, player);
		});
	}

	@GameTest(structure = STREET, environment = DAY, padding = APART, skyAccess = true, setupTicks = 5, maxTicks = 100)
	public void daylightDrivesItOut(GameTestHelper helper) {
		house(helper);
		ServerPlayer player = playerAt(helper, CORNER);
		helper.assertFalse(HouseCalls.callOn(player), "called by day");
		Latchwight wight = visitor(helper, player, VisitStage.LET_IN);
		staysOutAndLeaves(helper, wight, player, 60);
	}

	/** Dim light in the room makes no difference. Lamps overhead do. */
	@GameTest(structure = STREET, environment = NIGHT, padding = APART, skyAccess = true, maxTicks = 300)
	public void strongLightDrivesItOut(GameTestHelper helper) {
		house(helper);
		ServerPlayer player = playerAt(helper, CORNER);
		Latchwight wight = visitor(helper, player, VisitStage.LET_IN);
		wight.setPos(helper.absoluteVec(new Vec3(14.5, 1, 3.5)));
		helper.setBlock(new BlockPos(9, 1, 3), Blocks.TORCH);
		moveTo(helper, player, new Vec3(16.5, 1, 9.5));
		helper.runAfterDelay(35, () -> {
			helper.assertValueEqual(wight.visit().stage(), VisitStage.LET_IN, "stage in dim light");
			for (BlockPos lamp : BlockPos.betweenClosed(9, 4, 3, 16, 4, 9)) {
				helper.setBlock(lamp, Blocks.GLOWSTONE);
			}
			player.setHealth(player.getMaxHealth());
		});
		helper.runAfterDelay(65, () -> {
			helper.assertTrue(isLeaving(wight), "stayed in strong light");
			float health = player.getHealth();
			helper.runAfterDelay(60, () -> {
				helper.assertTrue(player.getHealth() >= health, "struck again on its way out");
				finish(helper, player);
			});
		});
	}

	@GameTest(structure = STREET, environment = NIGHT, padding = APART, skyAccess = true, maxTicks = 200)
	public void threeBlowsDriveItOut(GameTestHelper helper) {
		house(helper);
		ServerPlayer player = playerAt(helper, CORNER);
		Latchwight wight = visitor(helper, player, VisitStage.LET_IN);
		wight.setPos(helper.absoluteVec(new Vec3(14.5, 1, 4.5)));
		for (int blow = 0; blow < 3; blow++) {
			boolean last = blow == 2;
			helper.runAfterDelay(5 + 15 * blow, () -> {
				wight.hurtServer(helper.getLevel(), helper.getLevel().damageSources().playerAttack(player), 1);
				helper.assertValueEqual(isLeaving(wight), last, "leaving");
			});
		}
		helper.runAfterDelay(45, () -> finish(helper, player));
	}

	/** It is in, but the player has got to protected ground. */
	@GameTest(structure = STREET, environment = NIGHT, padding = APART, skyAccess = true, maxTicks = 200)
	public void protectedGroundEndsIt(GameTestHelper helper) {
		house(helper);
		ServerPlayer player = playerAt(helper, CORNER);
		AABB ward = protect(player.position(), 1);
		Latchwight wight = visitor(helper, player, VisitStage.LET_IN);
		helper.onEachTick(() -> helper.assertValueEqual(player.getHealth(), player.getMaxHealth(), "health on protected ground"));
		helper.runAfterDelay(60, () -> {
			PROTECTED.remove(ward);
			helper.assertTrue(isLeaving(wight), "stayed");
			finish(helper, player);
		});
	}

	/** The game's own dice, only rolled more often than in a night. */
	@GameTest(structure = STREET, environment = "vailor_dread_test:night_alone", padding = APART, skyAccess = true, maxTicks = 500)
	public void comesByItselfToAHouseAtNight(GameTestHelper helper) {
		house(helper);
		ServerPlayer player = playerAt(helper, CORNER);
		var server = helper.getLevel().getServer();
		GameRules rules = helper.getLevel().getGameRules();
		helper.onEachTick(() -> {
			rules.set(GameRules.SPAWN_MOBS, true, server);
			for (int i = 0; i < 3000; i++) {
				HouseCalls.tick(server);
			}
			rules.set(GameRules.SPAWN_MOBS, false, server);
			if (!helper.getEntities(DreadContent.LATCHWIGHT).isEmpty()) {
				finish(helper, player);
			}
		});
	}

	@GameTest(structure = STREET, environment = NIGHT, padding = APART, skyAccess = true, maxTicks = 100)
	public void leavesItsLatchToWhoeverKillsIt(GameTestHelper helper) {
		house(helper);
		ServerPlayer player = playerAt(helper, CORNER);
		Latchwight wight = visitor(helper, player, VisitStage.WAITING);
		wight.hurtServer(helper.getLevel(), helper.getLevel().damageSources().playerAttack(player), 1000);
		helper.runAfterDelay(30, () -> {
			helper.assertItemEntityPresent(DreadItems.WORN_LATCH, new BlockPos(11, 1, 11), 4);
			finish(helper, player);
		});
	}

	@GameTest(structure = STREET, environment = NIGHT, padding = APART, skyAccess = true, maxTicks = 100)
	public void neverTwoHorrorsAtOnePlayer(GameTestHelper helper) {
		house(helper);
		ServerPlayer player = playerAt(helper, CORNER);
		Latchwight wight = visitor(helper, player, VisitStage.WAITING);
		Tarrier tarrier = helper.spawn(DreadContent.TARRIER, DOWN_THE_STREET);
		helper.runAfterDelay(20, () -> {
			helper.assertTrue(wight.haunts(player), "the first let go");
			helper.assertFalse(tarrier.haunts(player), "two at once");
			wight.discard();
		});
		helper.runAfterDelay(40, () -> {
			helper.assertTrue(tarrier.haunts(player), "the second never got its turn");
			finish(helper, player);
		});
	}

	/** Lying down must not tell a player whether it is at the door. */
	@GameTest(structure = STREET, environment = NIGHT, padding = APART, skyAccess = true, maxTicks = 60)
	public void goingToBedEndsTheVisitAndTellsNothing(GameTestHelper helper) {
		house(helper);
		ServerPlayer player = playerAt(helper, CORNER);
		Latchwight wight = visitor(helper, player, VisitStage.WAITING);
		helper.assertFalse(wight.isPreventingPlayerRest(helper.getLevel(), player), "keeps the player up");
		lieDown(helper, player);
		helper.runAfterDelay(20, () -> {
			helper.assertTrue(isLeaving(wight), "waits for a sleeper");
			helper.assertTrue(visitor(helper, player, VisitStage.LET_IN).isPreventingPlayerRest(helper.getLevel(), player), "slept with it in the room");
			player.stopSleeping();
			finish(helper, player);
		});
	}

	@GameTest(structure = STREET, environment = NIGHT, padding = APART, skyAccess = true, maxTicks = 60)
	public void standsTallOutsideAndFitsThroughTheDoor(GameTestHelper helper) {
		house(helper);
		ServerPlayer player = playerAt(helper, CORNER);
		Latchwight outside = visitor(helper, player, VisitStage.WAITING);
		helper.runAfterDelay(10, () -> {
			helper.assertTrue(outside.getBbHeight() > 2.5, "only " + outside.getBbHeight() + " tall outside");
			outside.discard();
			Latchwight inside = visitor(helper, player, VisitStage.LET_IN);
			helper.assertTrue(inside.getBbHeight() < 2, "too tall for a door");
			helper.assertValueEqual(inside.bend(1), 1F, "fold on its first frame");
			helper.assertValueEqual(inside.agape(1), 1F, "face on its first frame");
			finish(helper, player);
		});
	}

	@GameTest(structure = STREET, environment = NIGHT, padding = APART, skyAccess = true)
	public void aVisitSurvivesSavingAndLoading(GameTestHelper helper) {
		house(helper);
		ServerPlayer player = playerAt(helper, CORNER);
		Latchwight before = visitor(helper, player, VisitStage.WAITING, tag -> {
			tag.putDouble("visit_time", 7.5);
			tag.putInt("visit_knocked", 4);
			tag.putInt("visit_blows", 2);
		});
		Latchwight after = DreadContent.LATCHWIGHT.create(helper.getLevel(), EntitySpawnReason.LOAD);
		after.load(input(helper, saved(helper, before)));
		helper.assertValueEqual(after.visit().stage(), VisitStage.WAITING, "stage");
		helper.assertValueEqual(after.visit().timeLeft(), 7.5, "time left");
		helper.assertValueEqual(after.visit().knocked(), 4, "knocks");
		helper.assertValueEqual(after.visit().blows(), 2, "blows");
		helper.assertTrue(after.haunts(player), "forgot whom it came for");
		helper.assertValueEqual(saved(helper, after).read("visit_door", BlockPos.CODEC).orElseThrow(), helper.absolutePos(DOOR), "door");
		finish(helper, player);
	}

	/** One saved before there was a look has one all the same, and the same after every loading. */
	@GameTest(structure = STREET, environment = NIGHT, padding = APART, skyAccess = true)
	public void keepsItsLook(GameTestHelper helper) {
		Latchwight before = helper.spawn(DreadContent.LATCHWIGHT, DOWN_THE_STREET);
		CompoundTag tag = saved(helper, before);
		Latchwight after = DreadContent.LATCHWIGHT.create(helper.getLevel(), EntitySpawnReason.LOAD);
		after.load(input(helper, tag));
		helper.assertValueEqual(after.look(), before.look(), "look");
		tag.remove("look");
		Latchwight old = DreadContent.LATCHWIGHT.create(helper.getLevel(), EntitySpawnReason.LOAD);
		old.load(input(helper, tag));
		helper.assertValueEqual(old.look(), before.getUUID().hashCode(), "look of an old one");
		helper.succeed();
	}

	@GameTest(structure = STREET, environment = NIGHT, padding = APART, skyAccess = true)
	public void spawnEggPlacesALatchwight(GameTestHelper helper) {
		house(helper);
		ServerPlayer player = playerAt(helper, new Vec3(12.5, 1, 20.5));
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(DreadContent.LATCHWIGHT_SPAWN_EGG));
		helper.useBlock(new BlockPos(12, 0, 22), player);
		helper.assertEntitiesPresent(DreadContent.LATCHWIGHT, 1);
		finish(helper, player);
	}

	private static void staysOutAndLeaves(GameTestHelper helper, Latchwight wight, ServerPlayer player, int ticks) {
		helper.onEachTick(() -> {
			helper.assertValueEqual(player.getHealth(), player.getMaxHealth(), "health");
			helper.assertTrue(wight.isRemoved() || z(helper, wight) > SILL, "came in");
		});
		helper.runAfterDelay(ticks, () -> {
			helper.assertTrue(isLeaving(wight), "still there: " + wight.visit().stage());
			finish(helper, player);
		});
	}

	private static boolean isLeaving(Latchwight wight) {
		return wight.isRemoved() || wight.visit().stage() == VisitStage.LEAVING;
	}

	private static double z(GameTestHelper helper, Latchwight wight) {
		return helper.relativeVec(wight.position()).z;
	}

	private static boolean isShut(GameTestHelper helper) {
		return !helper.getBlockState(DOOR).getValue(DoorBlock.OPEN);
	}

	/** Worked out apart from the mod's own way of hiding: only solid blocks hide anything. */
	private static boolean couldSee(GameTestHelper helper, ServerPlayer player, Latchwight wight) {
		// Either shoulder is enough to be seen by.
		for (double aside : new double[] {-0.3, 0, 0.3}) {
			var line = new ClipBlockStateContext(player.getEyePosition(), wight.position().add(aside, 1.3, 0), BlockState::isSolidRender);
			if (helper.getLevel().isBlockInLine(line).getType() == HitResult.Type.MISS) {
				return true;
			}
		}
		return false;
	}

	private static void house(GameTestHelper helper) {
		for (BlockPos pos : BlockPos.betweenClosed(0, 0, 0, 24, 0, 32)) {
			helper.setBlock(pos, Blocks.GRASS_BLOCK, Block.UPDATE_CLIENTS);
		}
		for (BlockPos pos : BlockPos.betweenClosed(8, 1, 2, 17, 4, 10)) {
			boolean wall = pos.getX() == 8 || pos.getX() == 17 || pos.getZ() == 2 || pos.getZ() == 10 || pos.getY() == 4;
			if (wall) {
				helper.setBlock(pos, Blocks.STONE);
			}
		}
		door(helper);
	}

	private static void door(GameTestHelper helper) {
		BlockState lower = Blocks.OAK_DOOR.defaultBlockState().setValue(DoorBlock.FACING, Direction.NORTH);
		helper.setBlock(DOOR, lower, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
		helper.setBlock(DOOR.above(), lower.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
	}

	private static ServerPlayer playerAt(GameTestHelper helper, Vec3 spot) {
		ServerPlayer player = survivalPlayer(helper, 0);
		moveTo(helper, player, spot);
		face(player, helper.absoluteVec(Vec3.atBottomCenterOf(DOOR)));
		return player;
	}

	private static void moveTo(GameTestHelper helper, ServerPlayer player, Vec3 spot) {
		player.setPos(helper.absoluteVec(spot));
	}

	private static void lieDown(GameTestHelper helper, ServerPlayer player) {
		BlockPos foot = new BlockPos(10, 1, 4);
		BlockState bed = Blocks.BED.white().defaultBlockState().setValue(BedBlock.FACING, Direction.SOUTH);
		helper.setBlock(foot, bed.setValue(BedBlock.PART, BedPart.FOOT));
		helper.setBlock(foot.south(), bed.setValue(BedBlock.PART, BedPart.HEAD));
		helper.assertTrue(player.startSleeping(helper.absolutePos(foot.south())), "could not lie down");
	}

	private static Latchwight visitor(GameTestHelper helper, ServerPlayer player, VisitStage stage) {
		return visitor(helper, player, stage, tag -> {
		});
	}

	/** Beside the door, one knock into its visit. */
	private static Latchwight visitor(GameTestHelper helper, ServerPlayer player, VisitStage stage, Consumer<CompoundTag> change) {
		Latchwight wight = helper.spawn(DreadContent.LATCHWIGHT, BESIDE_DOOR);
		CompoundTag tag = saved(helper, wight);
		tag.putString("visit_stage", stage.name());
		tag.remove("visit_time");
		tag.putInt("visit_knocked", 1);
		tag.store("visit_door", BlockPos.CODEC, helper.absolutePos(DOOR));
		tag.store("visit_prey", UUIDUtil.CODEC, player.getUUID());
		change.accept(tag);
		wight.load(input(helper, tag));
		return wight;
	}

	private static CompoundTag saved(GameTestHelper helper, Latchwight wight) {
		TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, helper.getLevel().registryAccess());
		wight.saveWithoutId(output);
		return output.buildResult();
	}
}
