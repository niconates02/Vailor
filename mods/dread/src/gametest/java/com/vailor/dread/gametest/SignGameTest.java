package com.vailor.dread.gametest;

import static com.vailor.dread.gametest.DreadGameTest.finish;
import static com.vailor.dread.gametest.DreadGameTest.floor;
import static com.vailor.dread.gametest.DreadGameTest.input;
import static com.vailor.dread.gametest.DreadGameTest.survivalPlayer;

import com.vailor.dread.domain.DisguiseStage;
import com.vailor.dread.infrastructure.DreadContent;
import com.vailor.dread.infrastructure.Semblant;
import com.vailor.dread.infrastructure.sign.GroundSignBlock;
import com.vailor.dread.infrastructure.sign.Sign;
import com.vailor.dread.infrastructure.sign.SignBlock;
import com.vailor.dread.infrastructure.sign.Signs;
import java.util.HashMap;
import java.util.Map;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** The traces of the horrors: where they may be, that they fade, and that the real creatures leave them. */
public final class SignGameTest {
	private static final String NIGHT = "vailor_dread_test:night";
	private static final String DAY = "vailor_dread_test:day";
	private static final String STREET = "vailor_dread_test:street";
	private static final int APART = 64;
	private static final BlockPos MIDDLE = new BlockPos(3, 1, 3);
	private static final Vec3 OUT_OF_THE_WAY = new Vec3(0.5, 1, 7.5);

	/** One place that has room for all six: mud, a wall, a pond in one corner, and a tree's lowest leaves. */
	private static void scene(GameTestHelper helper) {
		for (BlockPos pos : BlockPos.betweenClosed(0, 0, 0, 7, 0, 7)) {
			helper.setBlock(pos, Blocks.MUD);
		}
		for (BlockPos pos : BlockPos.betweenClosed(3, 1, 5, 5, 2, 5)) {
			helper.setBlock(pos, Blocks.STONE);
		}
		helper.setBlock(new BlockPos(1, 0, 1), Blocks.WATER);
		leaves(helper, new BlockPos(3, 4, 3));
	}

	private static void leaves(GameTestHelper helper, BlockPos pos) {
		helper.setBlock(pos, Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true));
	}

	private static Map<BlockPos, BlockState> everything(GameTestHelper helper) {
		Map<BlockPos, BlockState> all = new HashMap<>();
		for (BlockPos pos : BlockPos.betweenClosed(-12, -4, -12, 19, 9, 19)) {
			all.put(pos.immutable(), helper.getBlockState(pos));
		}
		return all;
	}

	private static int count(GameTestHelper helper, Sign sign) {
		return (int) everything(helper).values().stream().filter(state -> state.is(Signs.block(sign))).count();
	}

	private static boolean leave(GameTestHelper helper, Sign sign) {
		return Signs.leave(helper.getLevel(), helper.absolutePos(MIDDLE), sign, Direction.NORTH);
	}

	/** Called far more often than there is room for, so that every place that would do has been tried. */
	@GameTest(environment = DAY, padding = APART)
	public void tracesOnlyEverTakeEmptyAir(GameTestHelper helper) {
		scene(helper);
		helper.setBlock(new BlockPos(2, 1, 3), Blocks.DANDELION);
		helper.setBlock(new BlockPos(4, 1, 3), Blocks.TORCH);
		Map<BlockPos, BlockState> before = everything(helper);
		for (Sign sign : Sign.values()) {
			helper.assertTrue(leave(helper, sign), "found no place for " + sign);
		}
		for (Sign sign : Sign.values()) {
			for (int i = 0; i < 60; i++) {
				leave(helper, sign);
			}
			helper.assertTrue(count(helper, sign) > 0, "left no " + sign);
		}
		everything(helper).forEach((pos, state) -> helper.assertTrue(state == before.get(pos)
				|| before.get(pos).isAir() && state.getBlock() instanceof SignBlock, state + " in place of " + before.get(pos)));
		helper.succeed();
	}

	@GameTest(environment = DAY, padding = APART)
	public void noTraceOnProtectedGroundOrWhereTheRuleForbidsIt(GameTestHelper helper) {
		scene(helper);
		AABB ward = SemblantGameTest.protect(helper.absoluteVec(new Vec3(4, 1, 4)), 20);
		for (Sign sign : Sign.values()) {
			helper.assertFalse(leave(helper, sign), sign + " on protected ground");
		}
		SemblantGameTest.PROTECTED.remove(ward);
		ServerLevel level = helper.getLevel();
		boolean before = level.getGameRules().get(GameRules.MOB_GRIEFING);
		level.getGameRules().set(GameRules.MOB_GRIEFING, false, level.getServer());
		try {
			for (Sign sign : Sign.values()) {
				helper.assertFalse(leave(helper, sign), sign + " against the rule");
			}
		} finally {
			level.getGameRules().set(GameRules.MOB_GRIEFING, before, level.getServer());
		}
		for (Sign sign : Sign.values()) {
			helper.assertTrue(leave(helper, sign), "found no place for " + sign + " afterwards");
		}
		helper.succeed();
	}

	/** Two like places, sixteen blocks apart. The first is somebody's. */
	private static Claim twoScenes(GameTestHelper helper) {
		scene(helper);
		for (BlockPos pos : BlockPos.betweenClosed(12, 0, 0, 24, 0, 7)) {
			helper.setBlock(pos, Blocks.MUD);
		}
		for (BlockPos pos : BlockPos.betweenClosed(17, 1, 5, 21, 2, 5)) {
			helper.setBlock(pos, Blocks.STONE);
		}
		helper.setBlock(new BlockPos(15, 0, 1), Blocks.WATER);
		leaves(helper, new BlockPos(19, 4, 3));
		return Claim.over(helper, -3, -2, -3, 10, 10, 10);
	}

	private static int countOutside(GameTestHelper helper, Sign sign) {
		int found = 0;
		for (BlockPos pos : BlockPos.betweenClosed(11, 0, -12, 40, 9, 19)) {
			found += helper.getBlockState(pos).is(Signs.block(sign)) ? 1 : 0;
		}
		return found;
	}

	@GameTest(structure = STREET, environment = DAY, padding = APART, skyAccess = true)
	public void onSomebodysLandTheWarningIsLeftOutsideIt(GameTestHelper helper) {
		Claim claim = twoScenes(helper);
		Map<BlockPos, BlockState> before = everything(helper);
		for (Sign sign : Sign.values()) {
			int asked = claim.asked();
			boolean isPrint = sign == Sign.STILT_HOLES || sign == Sign.PALE_FOOTPRINTS;
			helper.assertValueEqual(leave(helper, sign), !isPrint, "left " + sign);
			helper.assertValueEqual(countOutside(helper, sign) > 0, !isPrint, sign + " outside");
			helper.assertTrue(claim.asked() - asked <= 12, "asked " + (claim.asked() - asked) + " times about " + sign);
		}
		for (BlockPos pos : BlockPos.betweenClosed(-3, -2, -3, 10, 9, 10)) {
			helper.assertTrue(helper.getBlockState(pos) == before.get(pos), "changed " + pos + " on somebody's land");
		}
		claim.lift();
		for (Sign sign : Sign.values()) {
			helper.assertTrue(leave(helper, sign) && count(helper, sign) > 0, "no " + sign + " where it may");
		}
		helper.succeed();
	}

	/** It is due for a hole at every look, and asks about each piece of ground once. */
	@GameTest(environment = NIGHT, padding = APART, maxTicks = 1300)
	public void aTarrierLeavesNoHolesOnSomebodysLandAndDoesNotKeepAsking(GameTestHelper helper) {
		scene(helper);
		Claim claim = Claim.overAll(helper);
		Mob tarrier = helper.spawnWithNoFreeWill(DreadContent.TARRIER, new Vec3(1.5, 1, 3.5));
		// Not in step with its looks, or each of them might find it still landing.
		for (int i = 0; i < 157; i++) {
			int step = i;
			helper.runAfterDelay(7L * i, () -> {
				tarrier.setPos(helper.absoluteVec(new Vec3(1.5 + step % 6, 1, 3.5)));
				tarrier.setOnGround(true);
			});
		}
		helper.runAfterDelay(1100, () -> {
			helper.assertValueEqual(count(helper, Sign.STILT_HOLES), 0, "holes");
			helper.assertTrue(claim.asked() >= 1 && claim.asked() <= 4, "asked " + claim.asked() + " times in 1100 ticks");
			tarrier.discard();
			helper.succeed();
		});
	}

	/** And is content with the one outside, though it hangs further off than it would by itself. */
	@GameTest(structure = STREET, environment = DAY, padding = APART, skyAccess = true, maxTicks = 1300)
	public void aSemblantOnSomebodysLandHangsItsHideOutside(GameTestHelper helper) {
		Claim claim = twoScenes(helper);
		leaves(helper, new BlockPos(21, 4, 3));
		helper.spawnWithNoFreeWill(DreadContent.SEMBLANT, new Vec3(4.5, 1, 3.5));
		helper.runAfterDelay(1200, () -> {
			helper.assertTrue(count(helper, Sign.HANGING_HIDE) <= 1, "more than one hide");
			helper.assertValueEqual(countOutside(helper, Sign.HANGING_HIDE), 1, "hides outside");
			helper.assertTrue(claim.asked() <= 12, "asked " + claim.asked() + " times in 1200 ticks");
			helper.succeed();
		});
	}

	@GameTest(environment = DAY, padding = APART)
	public void everyTraceFadesAwayByItself(GameTestHelper helper) {
		scene(helper);
		Map<BlockPos, BlockState> before = everything(helper);
		for (Sign sign : Sign.values()) {
			leave(helper, sign);
			int stages = 0;
			for (int i = 0; i < 2000; i++) {
				for (Map.Entry<BlockPos, BlockState> at : everythingLeft(helper).entrySet()) {
					at.getValue().randomTick(helper.getLevel(), helper.absolutePos(at.getKey()), helper.getLevel().getRandom());
					stages = Math.max(stages, at.getValue().getValue(SignBlock.FADE));
				}
				if (everythingLeft(helper).isEmpty()) {
					break;
				}
			}
			helper.assertValueEqual(stages, SignBlock.FAINTEST, "faintest stage of " + sign);
		}
		helper.assertTrue(everything(helper).equals(before), "something is left");
		helper.succeed();
	}

	private static Map<BlockPos, BlockState> everythingLeft(GameTestHelper helper) {
		Map<BlockPos, BlockState> left = new HashMap<>();
		for (BlockPos pos : BlockPos.betweenClosed(0, 1, 0, 7, 4, 7)) {
			if (helper.getBlockState(pos).getBlock() instanceof SignBlock) {
				left.put(pos.immutable(), helper.getBlockState(pos));
			}
		}
		return left;
	}

	@GameTest(environment = DAY, padding = APART)
	public void aTraceGoesWithWhatItIsOn(GameTestHelper helper) {
		scene(helper);
		leave(helper, Sign.HANGING_HIDE);
		helper.assertBlockPresent(Signs.block(Sign.HANGING_HIDE), new BlockPos(3, 3, 3));
		helper.setBlock(new BlockPos(3, 4, 3), Blocks.AIR);
		helper.assertBlockPresent(Blocks.AIR, new BlockPos(3, 3, 3));
		leave(helper, Sign.STILT_HOLES);
		helper.assertBlockPresent(Signs.block(Sign.STILT_HOLES), MIDDLE);
		helper.setBlock(MIDDLE.below(), Blocks.STONE);
		helper.assertBlockPresent(Blocks.AIR, MIDDLE);
		helper.succeed();
	}

	/** The holes are drawn on the snow, from the block above it, and the snow stays. */
	@GameTest(environment = DAY, padding = APART)
	public void stiltsSinkIntoThinSnowAndNotIntoStone(GameTestHelper helper) {
		floor(helper);
		helper.assertFalse(leave(helper, Sign.STILT_HOLES), "holes in stone");
		for (BlockPos pos : BlockPos.betweenClosed(2, 1, 2, 4, 1, 4)) {
			helper.setBlock(pos, Blocks.SNOW);
		}
		helper.assertTrue(leave(helper, Sign.STILT_HOLES), "no holes in snow");
		helper.assertBlockPresent(Blocks.SNOW, MIDDLE);
		helper.assertBlockProperty(MIDDLE.above(), GroundSignBlock.ON_SNOW, true);
		helper.succeed();
	}

	@GameTest(environment = DAY, padding = APART)
	public void scratchesGoBesideADoorAndNotOnIt(GameTestHelper helper) {
		floor(helper);
		BlockPos door = new BlockPos(3, 1, 5);
		for (Direction facing : Direction.Plane.HORIZONTAL) {
			helper.setBlock(door, Blocks.OAK_DOOR.defaultBlockState().setValue(DoorBlock.FACING, facing));
			helper.setBlock(door.above(), Blocks.OAK_DOOR.defaultBlockState().setValue(DoorBlock.FACING, facing)
					.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
			helper.assertFalse(leave(helper, Sign.DOOR_SCRATCHES), "scratches with no wall there");
		}
		for (int y = 1; y <= 2; y++) {
			helper.setBlock(new BlockPos(2, y, 5), Blocks.OAK_PLANKS);
			helper.setBlock(new BlockPos(4, y, 5), Blocks.OAK_PLANKS);
		}
		helper.assertTrue(leave(helper, Sign.DOOR_SCRATCHES), "no scratches beside the door");
		helper.assertValueEqual(count(helper, Sign.DOOR_SCRATCHES), 1, "scratches");
		helper.succeed();
	}

	@GameTest(environment = DAY, padding = APART)
	public void aWetTrailLeadsAwayFromTheWater(GameTestHelper helper) {
		floor(helper);
		for (int z = 0; z < 8; z++) {
			helper.setBlock(new BlockPos(0, 0, z), Blocks.WATER);
		}
		helper.assertTrue(leave(helper, Sign.WET_TRAIL), "no trail");
		for (int x = 1; x <= 4; x++) {
			helper.assertBlockPresent(Signs.block(Sign.WET_TRAIL), new BlockPos(x, 1, 3));
			helper.assertBlockProperty(new BlockPos(x, 1, 3), SignBlock.FACING, Direction.EAST);
		}
		helper.assertValueEqual(count(helper, Sign.WET_TRAIL), 4, "pieces");
		helper.succeed();
	}

	/** Moved by hand, so that how far it goes is no matter of luck. */
	@GameTest(environment = NIGHT, padding = APART, maxTicks = 200)
	public void aTarrierLeavesAFewHolesWhereItWalks(GameTestHelper helper) {
		scene(helper);
		Mob tarrier = helper.spawnWithNoFreeWill(DreadContent.TARRIER, new Vec3(1.5, 1, 3.5));
		int[] steps = new int[1];
		for (int i = 0; i < 6; i++) {
			helper.runAfterDelay(20L * i, () -> {
				tarrier.setPos(helper.absoluteVec(new Vec3(1.5 + steps[0]++, 1, 3.5)));
				tarrier.setOnGround(true);
			});
		}
		helper.runAfterDelay(140, () -> {
			helper.assertValueEqual(count(helper, Sign.STILT_HOLES), 3, "holes");
			helper.succeed();
		});
	}

	/** It looks again after a quarter of a minute, sees that its hide still hangs, and leaves it at that. */
	@GameTest(environment = DAY, padding = APART, maxTicks = 400)
	public void aWornSemblantLeavesOneHideOnABranch(GameTestHelper helper) {
		scene(helper);
		leaves(helper, new BlockPos(5, 4, 3));
		helper.spawnWithNoFreeWill(DreadContent.SEMBLANT, new Vec3(4.5, 1, 3.5));
		helper.runAfterDelay(40, () -> helper.assertValueEqual(count(helper, Sign.HANGING_HIDE), 1, "hides at first"));
		helper.runAfterDelay(380, () -> {
			helper.assertValueEqual(count(helper, Sign.HANGING_HIDE), 1, "hides later");
			helper.assertValueEqual(count(helper, Sign.STILT_HOLES) + count(helper, Sign.WET_TRAIL), 0, "false traces");
			helper.succeed();
		});
	}

	@GameTest(environment = DAY, padding = APART, maxTicks = 60)
	public void aSemblantInItsTrueFormLeavesNoHide(GameTestHelper helper) {
		scene(helper);
		Semblant semblant = helper.spawnWithNoFreeWill(DreadContent.SEMBLANT, new Vec3(4.5, 1, 3.5));
		TagValueOutput saved = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, helper.getLevel().registryAccess());
		semblant.saveWithoutId(saved);
		CompoundTag tag = saved.buildResult();
		tag.putString("disguise_stage", DisguiseStage.HUNTING.name());
		tag.putBoolean("NoAI", true);
		semblant.load(input(helper, tag));
		helper.runAfterDelay(40, () -> {
			helper.assertFalse(semblant.isWorn(), "it put a shape on");
			helper.assertValueEqual(count(helper, Sign.HANGING_HIDE), 0, "hides");
			helper.succeed();
		});
	}

	@GameTest(environment = DAY, padding = APART, maxTicks = 60)
	public void anUndermireLeavesOneTrailOutOfItsWater(GameTestHelper helper) {
		pond(helper);
		helper.spawnWithNoFreeWill(DreadContent.UNDERMIRE, new Vec3(2, 1.9, 4));
		helper.runAfterDelay(40, () -> {
			int pieces = count(helper, Sign.WET_TRAIL);
			helper.assertTrue(pieces >= 1 && pieces <= 4, "pieces of trail: " + pieces);
			helper.succeed();
		});
	}

	private static void pond(GameTestHelper helper) {
		for (BlockPos pos : BlockPos.betweenClosed(0, 0, 0, 7, 2, 7)) {
			boolean bank = pos.getX() == 0 || pos.getX() > 3 || pos.getZ() == 0 || pos.getZ() == 7 || pos.getY() == 0;
			helper.setBlock(pos, bank ? Blocks.MUD : Blocks.WATER);
		}
	}

	/** A hide that appears while somebody stands there would be no warning but a trick. */
	@GameTest(environment = DAY, padding = APART, maxTicks = 400)
	public void aHideDoesNotAppearBesideAPlayer(GameTestHelper helper) {
		scene(helper);
		ServerPlayer player = survivalPlayer(helper, 0);
		player.setPos(helper.absoluteVec(OUT_OF_THE_WAY));
		helper.spawnWithNoFreeWill(DreadContent.SEMBLANT, new Vec3(4.5, 1, 3.5));
		helper.runAfterDelay(40, () -> {
			helper.assertValueEqual(count(helper, Sign.HANGING_HIDE), 0, "hides beside a player");
			player.setPos(player.position().add(0, 0, 40));
		});
		helper.runAfterDelay(380, () -> {
			helper.assertValueEqual(count(helper, Sign.HANGING_HIDE), 1, "hides once the player has gone");
			finish(helper, player);
		});
	}
}
