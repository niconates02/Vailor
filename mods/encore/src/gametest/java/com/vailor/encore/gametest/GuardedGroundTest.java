package com.vailor.encore.gametest;

import static com.vailor.encore.gametest.Field.APART;
import static com.vailor.encore.gametest.Field.FIELD;
import static com.vailor.encore.gametest.Field.NIGHT;
import static com.vailor.encore.gametest.Field.spawn;
import static com.vailor.encore.gametest.Scene.DAY;
import static com.vailor.encore.gametest.Scene.check;
import static com.vailor.encore.gametest.Scene.fill;

import com.vailor.encore.domain.hunger.HungerLife.Stage;
import com.vailor.encore.domain.moobloom.FlowerTrail;
import com.vailor.encore.infrastructure.AnimalContent;
import com.vailor.encore.infrastructure.EncoreContent;
import com.vailor.encore.infrastructure.hunger.GreatHunger;
import com.vailor.encore.infrastructure.meerkat.Meerkat;
import com.vailor.encore.infrastructure.moobloom.Moobloom;
import com.vailor.encore.infrastructure.ostrich.Ostrich;
import com.vailor.encore.infrastructure.termite.DeadLogBlock;
import com.vailor.encore.infrastructure.termite.Termite;
import java.util.Comparator;
import java.util.List;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Where another mod lets no stranger break a block, no creature changes or takes anything, and it goes on living. */
public final class GuardedGroundTest {
	private static int count(GameTestHelper helper, Block block) {
		int found = 0;
		for (BlockPos pos : BlockPos.betweenClosed(-4, 1, -4, 35, 3, 27)) {
			found += helper.getBlockState(pos).is(block) ? 1 : 0;
		}
		return found;
	}

	/** The guarded log is the nearer one, and at first the only one. */
	@GameTest(padding = 56, maxTicks = 7000)
	public void termitesGnawAtTheFreeLogOnly(GameTestHelper helper) {
		fill(helper, 0, 0, 0, 7, 0, 7, Blocks.GRASS_BLOCK);
		fill(helper, 1, 1, 1, 1, 3, 1, EncoreContent.TERMITE_MOUND);
		BlockState wild = EncoreContent.DEAD_LOG.defaultBlockState().setValue(DeadLogBlock.WILD, true);
		BlockPos guarded = new BlockPos(4, 1, 2);
		BlockPos free = new BlockPos(3, 1, 6);
		helper.setBlock(guarded, wild);
		Claim claim = Claim.over(helper, 4, 1, 2, 4, 1, 2);
		for (int i = 0; i < 2; i++) {
			Termite termite = helper.spawn(EncoreContent.TERMITE, new Vec3(3.5, 1, 3.5 + i));
			termite.settleAt(helper.absolutePos(new BlockPos(1, 3, 1)));
		}
		helper.onEachTick(() -> check(helper, helper.getBlockState(guarded).equals(wild), "gnawed at the guarded log"));
		helper.startSequence()
				.thenIdle(1500)
				.thenExecute(() -> {
					check(helper, claim.asked() >= 1 && claim.asked() <= 4, "asked " + claim.asked() + " times in 1500 ticks");
					helper.setBlock(free, wild);
				})
				.thenWaitUntil(() -> check(helper, !helper.getBlockState(free).equals(wild), "does not gnaw at the free one"))
				.thenExecute(() -> helper.getEntities(EncoreContent.TERMITE).forEach(Termite::discard))
				.thenSucceed();
	}

	@GameTest(padding = 32, maxTicks = 7000)
	public void meerkatsLiveWithoutABurrowUntilTheyMayDig(GameTestHelper helper) {
		fill(helper, 0, 0, 0, 7, 0, 7, Blocks.SAND);
		Claim claim = Claim.overAll(helper);
		List<Meerkat> group = IntStream.range(0, 4).mapToObj(i -> helper.spawn(EncoreContent.MEERKAT, new Vec3(1.5 + i, 1, 1.5))).toList();
		group.forEach(Meerkat::setPersistenceRequired);
		helper.startSequence()
				.thenExecuteFor(2000, () -> check(helper, count(helper, EncoreContent.BURROW) == 0, "dug a burrow"))
				.thenExecute(() -> check(helper, claim.asked() >= 1 && claim.asked() <= 8, "asked " + claim.asked() + " times in 2000 ticks"))
				.thenWaitUntil(() -> check(helper, group.stream().anyMatch(meerkat -> meerkat.duty().isOnWatch()), "nobody stands guard"))
				.thenExecute(claim::lift)
				.thenWaitUntil(() -> check(helper, count(helper, EncoreContent.BURROW) > 0, "digs none where it may"))
				.thenSucceed();
	}

	/** It never so much as opens its mouth. Whoever steps on it is bitten all the same. */
	@GameTest(padding = 32, maxTicks = 4000)
	public void theGreatHungerTakesNothingAndStillBites(GameTestHelper helper) {
		fill(helper, 0, 0, 0, 7, 0, 7, Blocks.GRASS_BLOCK);
		Claim claim = Claim.overAll(helper);
		Vec3 spot = new Vec3(3.5, 1, 3.5);
		GreatHunger hunger = helper.spawn(EncoreContent.GREAT_HUNGER, spot);
		TestPlayer player = TestPlayer.join(helper, 0.5, 1, 0.5);
		player.setMode(GameType.CREATIVE);
		ItemEntity stars = helper.spawnItem(Items.NETHER_STAR, spot.add(0, 0.1, 0));
		stars.setDeltaMovement(Vec3.ZERO);
		Mob spider = EntityTypes.SPIDER.create(helper.getLevel(), EntitySpawnReason.NATURAL);
		Vec3 at = helper.absoluteVec(spot);
		spider.snapTo(at.x, at.y, at.z, 0, 0);
		spider.setNoAi(true);
		helper.getLevel().addFreshEntity(spider);
		helper.startSequence()
				.thenExecuteFor(600, () -> {
					check(helper, stars.isAlive() && spider.isAlive(), "swallowed something");
					check(helper, hunger.stage() == Stage.LURKS || hunger.stage() == Stage.PEEKS, "opened its mouth: " + hunger.stage());
				})
				.thenExecute(() -> {
					check(helper, claim.asked() >= 1 && claim.asked() <= 3, "asked " + claim.asked() + " times in 600 ticks");
					player.setMode(GameType.SURVIVAL);
					player.teleportTo(at.x, at.y + 0.5, at.z);
				})
				.thenWaitUntil(() -> check(helper, player.getHealth() < player.getMaxHealth(), "bites nobody"))
				.thenExecute(() -> {
					// The player may have picked the stars up in passing.
					check(helper, hunger.stomach().creatures() == 0 && hunger.stomach().things().isEmpty(), "swallowed something with the bite");
					player.setMode(GameType.CREATIVE);
					Vec3 away = helper.absoluteVec(new Vec3(0.5, 1, 0.5));
					player.teleportTo(away.x, away.y, away.z);
					claim.lift();
				})
				.thenWaitUntil(() -> check(helper, hunger.stomach().creatures() == 1, "takes nothing where it may"))
				.thenExecute(() -> {
					hunger.discard();
					spider.discard();
					player.leave();
				})
				.thenSucceed();
	}

	@GameTest(padding = 24, environment = DAY, maxTicks = 2500)
	public void aMoobloomKeepsItsFlowerUntilItMayPlant(GameTestHelper helper) {
		fill(helper, 0, 0, 0, 7, 0, 7, Blocks.GRASS_BLOCK);
		Claim claim = Claim.overAll(helper);
		Moobloom moobloom = helper.spawn(EncoreContent.MOOBLOOM, new Vec3(3.5, 1, 3.5));
		moobloom.setPersistenceRequired();
		moobloom.trail().pass(FlowerTrail.TICKS_BETWEEN, FlowerTrail.BLOCKS_BETWEEN);
		helper.startSequence()
				.thenExecuteFor(500, () -> check(helper, count(helper, Blocks.DANDELION) == 0, "planted a flower"))
				.thenExecute(() -> {
					check(helper, claim.asked() == 1, "asked " + claim.asked() + " times in 500 ticks");
					check(helper, moobloom.trail().isReady(), "lost its flower");
					claim.lift();
				})
				.thenWaitUntil(() -> check(helper, count(helper, Blocks.DANDELION) == 1, "plants none where it may"))
				.thenSucceed();
	}

	private static ItemEntity scraps(GameTestHelper helper, Item item, double x, double z) {
		ItemEntity scraps = helper.spawnItem(item, new Vec3(x, 1, z));
		scraps.setDeltaMovement(Vec3.ZERO);
		scraps.setItem(new ItemStack(item, 3));
		scraps.setNoPickUpDelay();
		return scraps;
	}

	/** Meat on guarded ground, and later some that lies free, further off. */
	private static void eatsOnlyWhatLiesFree(GameTestHelper helper, Mob animal, Item food) {
		Claim claim = Claim.over(helper, 13, 0, 9, 17, 3, 13);
		ItemEntity guarded = scraps(helper, food, 15.5, 11.5);
		helper.onEachTick(() -> check(helper, guarded.getItem().getCount() == 3, animal + " ate what lies on guarded ground"));
		ItemEntity[] free = new ItemEntity[1];
		helper.startSequence()
				.thenIdle(800)
				.thenExecute(() -> {
					check(helper, claim.asked() >= 1 && claim.asked() <= 2, "asked " + claim.asked() + " times in 800 ticks");
					Vec3 near = Stream.of(new Vec3(6.5, 1, 6.5), new Vec3(6.5, 1, 17.5), new Vec3(24.5, 1, 6.5), new Vec3(24.5, 1, 17.5), new Vec3(15.5, 1, 19.5))
							.min(Comparator.comparingDouble(spot -> spot.distanceToSqr(helper.relativeVec(animal.position())))).orElseThrow();
					free[0] = scraps(helper, food, near.x, near.z);
				})
				.thenWaitUntil(() -> {
					// A test that has failed is still asked once more.
					check(helper, free[0] != null, "nothing lies free yet");
					check(helper, free[0].getItem().getCount() == 2, "does not eat what lies free, " + animal.distanceTo(free[0]) + " away");
				})
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = APART, environment = NIGHT, maxTicks = 3000, skyAccess = true)
	public void aVultureCleansUpFreeGroundOnly(GameTestHelper helper) {
		fill(helper, 0, 0, 0, 31, 0, 23, Blocks.SAND);
		eatsOnlyWhatLiesFree(helper, spawn(helper, AnimalContent.VULTURE, 9.5, 1, 11.5), Items.BEEF);
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 3000)
	public void aCrabTidiesFreeGroundOnly(GameTestHelper helper) {
		fill(helper, 0, 0, 0, 31, 0, 23, Blocks.SAND);
		eatsOnlyWhatLiesFree(helper, spawn(helper, AnimalContent.CRAB, 10.5, 1, 11.5), Items.ROTTEN_FLESH);
	}

	@GameTest(structure = FIELD, padding = APART, environment = "vailor_encore_test:no_griefing", maxTicks = 900)
	public void withoutGriefingACrabTakesNothing(GameTestHelper helper) {
		fill(helper, 0, 0, 0, 31, 0, 23, Blocks.SAND);
		spawn(helper, AnimalContent.CRAB, 12.5, 1, 11.5);
		ItemEntity scraps = scraps(helper, Items.ROTTEN_FLESH, 15.5, 11.5);
		helper.startSequence().thenExecuteFor(700, () -> check(helper, scraps.getItem().getCount() == 3, "ate")).thenSucceed();
	}

	/** Her eggs wait for as long as all the land is guarded, and then go to the part that is free. */
	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 9000)
	public void anOstrichLaysOnFreeGroundOnly(GameTestHelper helper) {
		fill(helper, 0, 0, 0, 31, 0, 23, Blocks.GRASS_BLOCK);
		Claim all = Claim.overAll(helper);
		Claim[] west = new Claim[1];
		Ostrich hen = spawn(helper, AnimalContent.OSTRICH, 8.5, 1, 11.5);
		hen.brood().carry(true);
		// With no player near, animals stop roaming after five seconds, and from where she stood then she might not see the free part.
		helper.onEachTick(() -> hen.setNoActionTime(0));
		helper.startSequence()
				.thenExecuteFor(1500, () -> check(helper, count(helper, AnimalContent.OSTRICH_EGG) == 0 && hen.brood().isCarried(), "laid on guarded ground"))
				.thenExecute(() -> {
					check(helper, all.asked() >= 1 && all.asked() <= 38, "asked " + all.asked() + " times in 1500 ticks");
					west[0] = Claim.over(helper, -12, -4, -12, 19, 20, 44);
					all.lift();
				})
				.thenWaitUntil(() -> check(helper, hen.brood().nest() != null, "lays nowhere, is at " + helper.relativeVec(hen.position()) + ", carries " + hen.brood().isCarried()))
				.thenExecute(() -> check(helper, !west[0].covers(hen.brood().nest()), "nest at " + helper.relativePos(hen.brood().nest())))
				.thenSucceed();
	}
}
