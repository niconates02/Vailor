package com.vailor.dread.gametest;

import static com.vailor.dread.gametest.DreadGameTest.finish;
import static com.vailor.dread.gametest.DreadGameTest.input;
import static com.vailor.dread.gametest.DreadGameTest.remove;
import static com.vailor.dread.gametest.DreadGameTest.survivalPlayer;
import static com.vailor.dread.gametest.SemblantGameTest.PROTECTED;
import static com.vailor.dread.gametest.SemblantGameTest.protect;

import com.vailor.dread.domain.DouseStage;
import com.vailor.dread.domain.ProcessionStage;
import com.vailor.dread.infrastructure.Cortege;
import com.vailor.dread.infrastructure.DreadContent;
import com.vailor.dread.infrastructure.DreadItems;
import com.vailor.dread.infrastructure.HouseCalls;
import com.vailor.dread.infrastructure.PlayerDread;
import com.vailor.dread.infrastructure.Processions;
import com.vailor.dread.infrastructure.Snuffwick;
import com.vailor.dread.infrastructure.sign.Sign;
import com.vailor.dread.infrastructure.sign.Signs;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Open ground under the night sky. The bearers come along the middle of it, and players stand to the side. */
public final class CortegeGameTest {
	private static final String STREET = "vailor_dread_test:street";
	private static final String NIGHT = "vailor_dread_test:night";
	private static final int APART = 64;
	private static final int BEARERS = 5;
	/** What a player walks in a tick, without sprinting. */
	private static final double WALK = 0.2158;

	private static final Vec3 FIRST = new Vec3(12.5, 1, 11.5);
	private static final Vec3 ASIDE = new Vec3(6.5, 1, 16.5);

	@GameTest(structure = STREET, environment = NIGHT, padding = APART, skyAccess = true, maxTicks = 700)
	public void passesInFileAndLeavesALightForWhoeverLetsIt(GameTestHelper helper) {
		ServerPlayer player = playerAt(helper, ASIDE);
		cortege(helper, tag -> tag.putDouble("procession_time", 9));
		Vec3[] last = new Vec3[1];
		helper.runAfterDelay(140, () -> {
			List<Cortege> line = line(helper);
			helper.assertValueEqual(line.size(), BEARERS, "bearers");
			for (int i = 1; i < line.size(); i++) {
				double gap = line.get(i).distanceTo(line.get(i - 1));
				helper.assertTrue(gap > 0.9 && gap < 3.2, "gap of " + gap);
			}
			helper.assertTrue(first(helper).presenceTo(player).nearness() > 0 && !first(helper).presenceTo(player).seen(), "no chill from the side");
		});
		helper.onEachTick(() -> {
			List<Cortege> line = line(helper);
			if (!line.isEmpty()) {
				last[0] = line.getLast().position();
				helper.assertFalse(first(helper).procession().isDisturbed(), "disturbed by nobody");
			} else if (helper.getTick() > 200) {
				helper.assertTrue(helper.getLevel().getBlockState(BlockPos.containing(last[0])).is(DreadItems.CORTEGE_LANTERN),
						"no lantern at " + helper.relativeVec(last[0]));
				helper.assertTrue(player.getHealth() == player.getMaxHealth(), "harmed somebody who let it pass");
				helper.getLevel().removeBlock(BlockPos.containing(last[0]), false);
				finish(helper, player);
			}
		});
	}

	/** Nothing is set down there, no prints and no lantern. Its thanks are not lost: they lie there to be picked up. */
	@GameTest(structure = STREET, environment = NIGHT, padding = APART, skyAccess = true, maxTicks = 700)
	public void onSomebodysLandItsLightLiesThereToBePickedUp(GameTestHelper helper) {
		Claim claim = Claim.over(helper, -40, -4, -40, 60, 20, 70);
		ServerPlayer player = playerAt(helper, ASIDE);
		cortege(helper, tag -> tag.putDouble("procession_time", 9));
		helper.onEachTick(() -> {
			if (helper.getTick() > 200 && line(helper).isEmpty()) {
				List<ItemEntity> gifts = helper.getLevel().getEntitiesOfClass(ItemEntity.class, player.getBoundingBox().inflate(48),
						item -> item.getItem().is(DreadItems.CORTEGE_LANTERN.asItem()));
				helper.assertValueEqual(gifts.size(), 1, "lanterns to pick up");
				for (BlockPos pos : BlockPos.betweenClosed(-6, 0, -6, 31, 4, 50)) {
					BlockState state = helper.getBlockState(pos);
					helper.assertFalse(state.is(DreadItems.CORTEGE_LANTERN) || state.is(Signs.block(Sign.PALE_FOOTPRINTS)), state + " on somebody's land");
				}
				helper.assertTrue(claim.asked() >= 1 && claim.asked() <= 20, "asked " + claim.asked() + " times");
				gifts.forEach(ItemEntity::discard);
				finish(helper, player);
			}
		});
	}

	@GameTest(structure = STREET, environment = NIGHT, padding = APART, skyAccess = true, maxTicks = 1200)
	public void whoCrossesTheLineIsFollowedAtAWalkAndLosesWarmthFirst(GameTestHelper helper) {
		ServerPlayer player = playerAt(helper, new Vec3(10.5, 1, 9));
		cortege(helper, tag -> {
		});
		Map<Entity, Vec3> before = new HashMap<>();
		long[] at = {-1, -1, -1};
		helper.runAfterDelay(30, () -> {
			helper.assertValueEqual(stage(helper), ProcessionStage.PASSING, "stage beside the line");
			step(helper, player, 4);
		});
		helper.onEachTick(() -> {
			for (Cortege bearer : line(helper)) {
				Vec3 was = before.put(bearer, bearer.position());
				double step = was == null ? 0 : bearer.position().subtract(was).horizontalDistance();
				helper.assertTrue(step < WALK, "faster than a walk: " + step);
			}
			if (helper.getTick() < 40) {
				return;
			}
			ProcessionStage stage = stage(helper);
			if (at[0] < 0) {
				helper.assertValueEqual(stage, ProcessionStage.TURNING, "stage after a crossing");
				helper.assertTrue(first(helper).haunts(player), "turned to somebody else");
				at[0] = helper.getTick();
				player.setPos(helper.absoluteVec(new Vec3(20.5, 1, 16.5)));
			} else if (at[1] < 0 && stage == ProcessionStage.FOLLOWING) {
				at[1] = helper.getTick();
				helper.assertTrue(at[1] - at[0] >= 30, "no time to get away");
			} else if (at[2] < 0 && player.hasEffect(MobEffects.SLOWNESS)) {
				at[2] = helper.getTick();
				helper.assertTrue(player.getHealth() == player.getMaxHealth(), "harm at the first touch");
				helper.assertTrue(player.getTicksFrozen() > 0 && hunger(helper, player) >= 10, "took no warmth");
				helper.assertTrue(PlayerDread.of(player).value() >= 10, "no dread");
			} else if (player.getHealth() < player.getMaxHealth()) {
				helper.assertTrue(at[2] > 0 && helper.getTick() - at[2] > 100, "harm too soon");
				finish(helper, player);
			}
		});
	}

	@GameTest(structure = STREET, environment = NIGHT, padding = APART, skyAccess = true, maxTicks = 300)
	public void standingInItsWayTurnsItButSteppingAsideInTimeDoesNot(GameTestHelper helper) {
		ServerPlayer player = playerAt(helper, FIRST.add(0, 0, 1.6));
		cortege(helper, tag -> {
		});
		helper.runAfterDelay(18, () -> player.setPos(helper.absoluteVec(ASIDE)));
		helper.runAfterDelay(80, () -> {
			helper.assertValueEqual(stage(helper), ProcessionStage.PASSING, "stage after stepping aside");
			Cortege first = first(helper);
			player.setPos(first.position().add(Vec3.directionFromRotation(0, first.getYRot()).scale(1.6)));
		});
		helper.runAfterDelay(125, () -> {
			helper.assertValueEqual(stage(helper), ProcessionStage.TURNING, "stage with somebody in the way");
			finish(helper, player);
		});
	}

	@GameTest(structure = STREET, environment = NIGHT, padding = APART, skyAccess = true, maxTicks = 100)
	public void aBlowTurnsAllOfItToTheFirstWhoStruck(GameTestHelper helper) {
		ServerPlayer player = playerAt(helper, ASIDE);
		ServerPlayer other = playerAt(helper, ASIDE.add(-2, 0, 0));
		cortege(helper, tag -> {
		});
		helper.runAfterDelay(20, () -> {
			strike(helper, player, line(helper).get(2));
			helper.assertValueEqual(stage(helper), ProcessionStage.TURNING, "stage after a blow");
		});
		helper.runAfterDelay(40, () -> {
			strike(helper, other, line(helper).get(3));
			helper.assertTrue(first(helper).haunts(player) && !first(helper).haunts(other), "let go of the first");
			remove(helper, other);
			finish(helper, player);
		});
	}

	@GameTest(structure = STREET, environment = NIGHT, padding = APART, skyAccess = true, maxTicks = 100)
	public void aLightSetDownBesideItTurnsIt(GameTestHelper helper) {
		ServerPlayer player = playerAt(helper, ASIDE);
		cortege(helper, tag -> {
		});
		helper.runAfterDelay(20, () -> helper.setBlock(new BlockPos(10, 1, 9), Blocks.TORCH));
		helper.runAfterDelay(30, () -> {
			helper.assertValueEqual(stage(helper), ProcessionStage.TURNING, "stage after a light");
			finish(helper, player);
		});
	}

	@GameTest(structure = STREET, environment = NIGHT, padding = APART, skyAccess = true, maxTicks = 100)
	public void aLightThrownAtItTurnsIt(GameTestHelper helper) {
		ServerPlayer player = playerAt(helper, ASIDE);
		cortege(helper, tag -> {
		});
		helper.runAfterDelay(20, () -> {
			Vec3 at = line(helper).get(1).position().add(1, 0, 0);
			ItemEntity torch = new ItemEntity(helper.getLevel(), at.x, at.y, at.z, new ItemStack(Items.TORCH));
			torch.setThrower(player);
			helper.getLevel().addFreshEntity(torch);
		});
		helper.runAfterDelay(40, () -> {
			helper.assertValueEqual(stage(helper), ProcessionStage.TURNING, "stage after a thrown light");
			finish(helper, player);
		});
	}

	@GameTest(structure = STREET, environment = NIGHT, padding = APART, skyAccess = true, maxTicks = 300)
	public void aLightThatStoodThereBeforeIsNobodysDoing(GameTestHelper helper) {
		helper.setBlock(new BlockPos(9, 1, 17), Blocks.TORCH);
		ServerPlayer player = playerAt(helper, ASIDE);
		cortege(helper, tag -> {
		});
		helper.runAfterDelay(200, () -> {
			helper.assertTrue(helper.relativeVec(first(helper).position()).z > 18, "never came past");
			helper.assertValueEqual(stage(helper), ProcessionStage.PASSING, "stage beside an old light");
			finish(helper, player);
		});
	}

	@GameTest(structure = STREET, environment = NIGHT, padding = APART, skyAccess = true, maxTicks = 100)
	public void whoeverCarriesItsLanternWalksAmongThem(GameTestHelper helper) {
		ServerPlayer player = playerAt(helper, new Vec3(10.5, 1, 9));
		player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(DreadItems.CORTEGE_LANTERN));
		cortege(helper, tag -> {
		});
		helper.runAfterDelay(30, () -> step(helper, player, 4));
		helper.runAfterDelay(50, () -> {
			helper.assertValueEqual(stage(helper), ProcessionStage.PASSING, "stage with one of their own among them");
			finish(helper, player);
		});
	}

	@GameTest(structure = STREET, environment = NIGHT, padding = APART, skyAccess = true, maxTicks = 300)
	public void waterEndsItAndNothingIsLeft(GameTestHelper helper) {
		ServerPlayer player = playerAt(helper, ASIDE);
		cortege(helper, tag -> {
		});
		helper.runAfterDelay(20, () -> {
			strike(helper, player, first(helper));
			helper.setBlock(BlockPos.containing(ASIDE), Blocks.WATER);
		});
		helper.onEachTick(() -> player.baseTick());
		helper.runAfterDelay(120, () -> {
			helper.assertTrue(line(helper).isEmpty(), "still there");
			helper.assertBlockNotPresent(DreadItems.CORTEGE_LANTERN, new BlockPos(12, 1, 4));
			for (BlockPos pos : BlockPos.betweenClosed(8, 1, 1, 16, 2, 20)) {
				helper.assertFalse(helper.getBlockState(pos).is(DreadItems.CORTEGE_LANTERN), "thanked for it");
			}
			finish(helper, player);
		});
	}

	@GameTest(structure = STREET, environment = NIGHT, padding = APART, skyAccess = true, maxTicks = 300)
	public void protectedGroundEndsIt(GameTestHelper helper) {
		ServerPlayer player = playerAt(helper, ASIDE);
		cortege(helper, tag -> {
		});
		helper.runAfterDelay(20, () -> {
			strike(helper, player, first(helper));
			helper.assertValueEqual(stage(helper), ProcessionStage.TURNING, "stage after a blow");
			AABB ward = protect(player.position(), 2);
			helper.runAfterDelay(100, () -> {
				PROTECTED.remove(ward);
				helper.assertTrue(line(helper).isEmpty(), "still there");
				finish(helper, player);
			});
		});
	}

	@GameTest(structure = STREET, environment = NIGHT, padding = APART, skyAccess = true, maxTicks = 100)
	public void leavesAloneWhomAnotherHorrorHas(GameTestHelper helper) {
		ServerPlayer player = playerAt(helper, ASIDE);
		cortege(helper, tag -> {
		});
		helper.runAfterDelay(20, () -> {
			Snuffwick other = helper.spawn(DreadContent.SNUFFWICK, ASIDE.add(-3, 0, 0));
			CompoundTag tag = saved(helper, other);
			tag.putString("douse_stage", DouseStage.CLOSING.name());
			tag.store("douse_prey", UUIDUtil.CODEC, player.getUUID());
			other.load(input(helper, tag));
			helper.assertTrue(other.haunts(player), "the other has nobody");
			strike(helper, player, first(helper));
			helper.assertValueEqual(stage(helper), ProcessionStage.PASSING, "stage");
			finish(helper, player);
		});
	}

	@GameTest(structure = STREET, environment = NIGHT, padding = APART, skyAccess = true, maxTicks = 100)
	public void theNextOneLeadsWhenTheFirstFalls(GameTestHelper helper) {
		ServerPlayer player = playerAt(helper, ASIDE);
		cortege(helper, tag -> {
		});
		helper.runAfterDelay(20, () -> {
			Cortege fallen = first(helper);
			fallen.hurtServer(helper.getLevel(), helper.getLevel().damageSources().playerAttack(player), 1000);
			helper.assertFalse(fallen.isAlive(), "still stands");
		});
		helper.runAfterDelay(50, () -> {
			helper.assertValueEqual(line(helper).size(), BEARERS - 1, "bearers left");
			helper.assertValueEqual(line(helper).stream().filter(Cortege::isLeading).count(), 1L, "leaders");
			helper.assertTrue(first(helper).haunts(player), "forgot who did it");
			helper.assertItemEntityNotPresent(DreadItems.CORTEGE_LANTERN.asItem(), new BlockPos(12, 1, 11), 8);
			finish(helper, player);
		});
	}

	@GameTest(structure = STREET, environment = NIGHT, padding = APART, skyAccess = true, maxTicks = 500)
	public void goesRoundAWallAndNotThroughIt(GameTestHelper helper) {
		for (BlockPos pos : BlockPos.betweenClosed(9, 1, 14, 15, 3, 14)) {
			helper.setBlock(pos, Blocks.STONE);
		}
		ServerPlayer player = playerAt(helper, new Vec3(2.5, 1, 26.5));
		cortege(helper, tag -> {
		});
		helper.onEachTick(() -> {
			List<Cortege> line = line(helper);
			for (Cortege bearer : line) {
				helper.assertTrue(helper.getLevel().noCollision(bearer, bearer.getBoundingBox().deflate(0.01)), "in the wall");
			}
			if (line.size() == BEARERS && line.stream().allMatch(bearer -> helper.relativeVec(bearer.position()).z > 15.5)) {
				for (BlockPos pos : BlockPos.betweenClosed(9, 1, 14, 15, 3, 14)) {
					helper.assertBlockPresent(Blocks.STONE, pos);
				}
				finish(helper, player);
			}
		});
	}

	@GameTest(structure = STREET, environment = NIGHT, padding = APART, skyAccess = true, maxTicks = 100)
	public void aProcessionIsTakenUpAgainAfterLoading(GameTestHelper helper) {
		ServerPlayer player = playerAt(helper, ASIDE);
		cortege(helper, tag -> {
		});
		helper.runAfterDelay(20, () -> {
			strike(helper, player, first(helper));
			List<Cortege> before = line(helper);
			List<CompoundTag> tags = before.stream().map(bearer -> saved(helper, bearer)).toList();
			before.forEach(Entity::discard);
			helper.runAfterDelay(5, () -> tags.forEach(tag -> {
				Cortege after = DreadContent.CORTEGE.create(helper.getLevel(), EntitySpawnReason.LOAD);
				after.load(input(helper, tag));
				helper.getLevel().addFreshEntity(after);
			}));
		});
		helper.runAfterDelay(50, () -> {
			helper.assertValueEqual(line(helper).size(), BEARERS, "bearers");
			helper.assertValueEqual(line(helper).stream().filter(Cortege::isLeading).count(), 1L, "leaders");
			helper.assertValueEqual(stage(helper), ProcessionStage.TURNING, "stage");
			helper.assertTrue(first(helper).haunts(player), "forgot whom it was after");
			finish(helper, player);
		});
	}

	@GameTest(structure = STREET, environment = NIGHT, padding = APART, skyAccess = true, maxTicks = 100)
	public void aSpawnEggBringsFiveToNine(GameTestHelper helper) {
		ServerPlayer player = playerAt(helper, ASIDE);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(DreadContent.CORTEGE_SPAWN_EGG));
		helper.useBlock(new BlockPos(12, 0, 16), player);
		helper.runAfterDelay(10, () -> {
			int count = line(helper).size();
			helper.assertTrue(count >= 5 && count <= 9, count + " bearers");
			finish(helper, player);
		});
	}

	/**
	 * Down on the ground of the world, because tests hang high above it, and with the game's own dice, only rolled more
	 * often. Has an environment to itself, and so a turn to itself: any other procession would be too near.
	 */
	@GameTest(structure = STREET, environment = "vailor_dread_test:night_alone", padding = APART, skyAccess = true, maxTicks = 1700)
	public void comesPastSomebodyOutsideByNightAndNotTwoNightsRunning(GameTestHelper helper) {
		ServerPlayer player = playerAt(helper, new Vec3(80.5, 1, 16.5));
		ServerLevel level = helper.getLevel();
		BlockPos column = player.blockPosition();
		forceChunks(helper, player, true);
		long tonight = HouseCalls.tonight(level);
		BlockPos[] open = new BlockPos[1];
		helper.runAfterDelay(60, () -> {
			open[0] = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column);
			for (BlockPos roof : BlockPos.betweenClosed(open[0].offset(-3, 4, -3), open[0].offset(3, 4, 3))) {
				level.setBlockAndUpdate(roof, Blocks.STONE.defaultBlockState());
			}
			player.setPos(Vec3.atBottomCenterOf(open[0]));
		});
		boolean[] refused = new boolean[1];
		Runnable refusals = () -> {
			helper.assertFalse(Processions.passBy(player), "came to somebody under a roof");
			for (BlockPos roof : BlockPos.betweenClosed(open[0].offset(-3, 4, -3), open[0].offset(3, 4, 3))) {
				level.setBlockAndUpdate(roof, Blocks.AIR.defaultBlockState());
			}
			player.setPos(player.position().add(10, 0, 0));
			AABB ward = protect(player.position(), 2);
			helper.assertFalse(Processions.passBy(player), "came to protected ground");
			PROTECTED.remove(ward);
			Processions.passedOn(player, tonight - 1);
			helper.assertFalse(Processions.passBy(player), "came two nights running");
			Processions.passedOn(player, tonight - 2);
			refused[0] = true;
		};
		boolean[] come = new boolean[1];
		double[] nearest = {1000};
		helper.onEachTick(() -> {
			if (helper.getTick() <= 100) {
				return;
			}
			if (!refused[0]) {
				helper.assertTrue(helper.getTick() < 600, "the roof has no shadow, or: came where it may not");
				if (!level.canSeeSky(player.blockPosition())) {
					refusals.run();
				} else {
					waitForLight();
				}
				return;
			}
			if (!come[0]) {
				roll(helper, 5000);
			}
			List<Cortege> line = level.getEntitiesOfClass(Cortege.class, player.getBoundingBox().inflate(64), Entity::isAlive);
			if (!come[0] && !line.isEmpty()) {
				come[0] = true;
				helper.assertTrue(line.size() == 1 && line.getFirst().distanceTo(player) > 30, "came too near");
				helper.assertFalse(Processions.passBy(player), "came twice in a night");
			}
			line.forEach(bearer -> nearest[0] = Math.min(nearest[0], bearer.distanceTo(player)));
			helper.assertTrue(helper.getTick() < 1680, "come: " + come[0] + ", nearest " + nearest[0] + ", now " + line.stream().map(Entity::position).toList() + " by " + player.position());
			if (line.size() >= 5 && nearest[0] < 18) {
				line.forEach(Entity::discard);
				forceChunks(helper, player, false);
				finish(helper, player);
			}
		});
	}

	/** Light is worked out beside the game, and takes its time by the clock, not in ticks, of which a server behind its time does a thousand a second. */
	private static void waitForLight() {
		try {
			Thread.sleep(10);
		} catch (InterruptedException stopped) {
			Thread.currentThread().interrupt();
		}
	}

	/** Creatures may not appear by themselves while tests run, but for this moment they may. */
	private static void roll(GameTestHelper helper, int times) {
		var server = helper.getLevel().getServer();
		GameRules rules = helper.getLevel().getGameRules();
		rules.set(GameRules.SPAWN_MOBS, true, server);
		for (int i = 0; i < times; i++) {
			Processions.tick(server);
		}
		rules.set(GameRules.SPAWN_MOBS, false, server);
	}


	/** The land a road needs, which is more than a test has. */
	private static void forceChunks(GameTestHelper helper, ServerPlayer player, boolean forced) {
		ChunkPos.rangeClosed(player.chunkPosition(), 5).forEach(chunk -> helper.getLevel().setChunkForced(chunk.x(), chunk.z(), forced));
	}

	private static float hunger(GameTestHelper helper, ServerPlayer player) {
		TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, helper.getLevel().registryAccess());
		player.getFoodData().addAdditionalSaveData(output);
		return output.buildResult().getFloatOr("foodExhaustionLevel", 0);
	}

	private static ProcessionStage stage(GameTestHelper helper) {
		return first(helper).procession().stage();
	}

	private static Cortege first(GameTestHelper helper) {
		return line(helper).stream().filter(Cortege::isLeading).findFirst()
				.orElseThrow(() -> helper.assertionException("nobody leads"));
	}

	/** All that stand here, the first of them first. */
	private static List<Cortege> line(GameTestHelper helper) {
		AABB here = new AABB(helper.absolutePos(new BlockPos(12, 1, 16))).inflate(30);
		return helper.getLevel().getEntitiesOfClass(Cortege.class, here, Entity::isAlive).stream()
				.sorted(Comparator.comparingDouble((Cortege bearer) -> -helper.relativeVec(bearer.position()).z)).toList();
	}

	private static void strike(GameTestHelper helper, ServerPlayer player, Cortege bearer) {
		bearer.hurtServer(helper.getLevel(), helper.getLevel().damageSources().playerAttack(player), 1);
	}

	/** Walks to the side, one step every other tick: the bearers look no more often. */
	private static void step(GameTestHelper helper, ServerPlayer player, int steps) {
		player.setPos(player.position().add(1, 0, 0));
		if (steps > 1) {
			helper.runAfterDelay(2, () -> step(helper, player, steps - 1));
		}
	}

	private static ServerPlayer playerAt(GameTestHelper helper, Vec3 spot) {
		ServerPlayer player = survivalPlayer(helper, 0);
		player.setPos(helper.absoluteVec(spot));
		return player;
	}

	private static void cortege(GameTestHelper helper, Consumer<CompoundTag> change) {
		Cortege first = helper.spawn(DreadContent.CORTEGE, FIRST);
		CompoundTag tag = saved(helper, first);
		tag.putInt("procession_bearers", BEARERS);
		tag.putFloat("procession_heading", 0);
		change.accept(tag);
		first.load(input(helper, tag));
	}

	private static CompoundTag saved(GameTestHelper helper, Entity mob) {
		TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, helper.getLevel().registryAccess());
		mob.saveWithoutId(output);
		return output.buildResult();
	}
}
