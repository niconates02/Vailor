package com.vailor.wilds.gametest.animals;

import com.vailor.wilds.infrastructure.kit.AnimalGroup;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import static com.vailor.wilds.gametest.animals.Animals.APART;
import static com.vailor.wilds.gametest.animals.Animals.FIELD;
import static com.vailor.wilds.gametest.animals.Animals.check;
import static com.vailor.wilds.gametest.animals.Animals.fill;
import static com.vailor.wilds.gametest.animals.Animals.saveAndLoad;
import static com.vailor.wilds.gametest.animals.Animals.spawn;


/** Taming, following and riding, on an animal that exists only here. */
public final class KitTest {
	private static TestPony tamePony(GameTestHelper helper, TestPlayer player) {
		TestPony pony = spawn(helper, TestPony.TYPE, 6.5, 1, 11.5);
		pony.tame(player);
		return pony;
	}

	private static void use(TestPlayer player, TestPony pony, ItemStack stack) {
		player.setItemInHand(InteractionHand.MAIN_HAND, stack);
		player.interactOn(pony, InteractionHand.MAIN_HAND, Vec3.ZERO);
	}

	private static void field(GameTestHelper helper) {
		fill(helper, 0, 0, 0, 31, 0, 23, Blocks.GRASS_BLOCK);
	}

	@GameTest(structure = FIELD, padding = APART)
	public void mealsWinItsTrustAndProgressIsSaved(GameTestHelper helper) {
		field(helper);
		TestPony pony = spawn(helper, TestPony.TYPE, 6.5, 1, 11.5);
		TestPlayer player = TestPlayer.join(helper, 7.5, 1, 11.5);
		ItemStack carrots = new ItemStack(Items.CARROT, 5);
		use(player, pony, carrots);
		check(helper, !pony.isTame() && carrots.getCount() == 4, "one meal should not be enough");
		TestPony loaded = saveAndLoad(helper, pony);
		pony.discard();
		helper.getLevel().addFreshEntity(loaded);
		use(player, loaded, carrots);
		check(helper, loaded.isTame() && loaded.isOwnedBy(player), "the second meal should win it");
		player.leave();
		helper.succeed();
	}

	@GameTest(structure = FIELD, padding = APART, maxTicks = 400)
	public void followsItsOwnerAndStaysWhenTold(GameTestHelper helper) {
		field(helper);
		TestPlayer player = TestPlayer.join(helper, 7.5, 1, 11.5);
		TestPony pony = tamePony(helper, player);
		Vec3 far = helper.absoluteVec(new Vec3(26.5, 1, 11.5));
		Vec3[] left = {null};
		use(player, pony, ItemStack.EMPTY);
		check(helper, pony.isOrderedToSit(), "did not stay");
		helper.startSequence()
				.thenIdle(10)
				.thenExecute(() -> {
					left[0] = pony.position();
					player.teleportTo(far.x, far.y, far.z);
				})
				.thenIdle(80)
				.thenExecute(() -> check(helper, pony.position().distanceTo(left[0]) < 1, "wandered off"))
				.thenExecute(() -> use(player, pony, ItemStack.EMPTY))
				.thenWaitUntil(() -> check(helper, pony.distanceTo(player) < 5, "does not follow"))
				.thenExecute(player::leave)
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = APART, maxTicks = 200)
	public void saddledItGoesWhereItsRiderSteers(GameTestHelper helper) {
		field(helper);
		TestPlayer player = TestPlayer.join(helper, 7.5, 1, 11.5);
		TestPony pony = tamePony(helper, player);
		use(player, pony, new ItemStack(Items.SADDLE));
		check(helper, pony.isSaddled(), "no saddle on");
		use(player, pony, ItemStack.EMPTY);
		check(helper, player.getVehicle() == pony && pony.getControllingPassenger() == player, "not riding");
		Vec3 start = pony.position();
		helper.startSequence()
				.thenExecuteFor(40, () -> {
					player.setYRot(-90);
					player.zza = 1;
				})
				.thenExecute(() -> {
					Vec3 moved = pony.position().subtract(start);
					check(helper, moved.x > 4 && Math.abs(moved.z) < 1, "moved " + moved);
					player.sneak(true);
				})
				.thenIdle(3)
				.thenExecute(() -> {
					check(helper, !player.isPassenger(), "cannot get off");
					player.leave();
				})
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = APART)
	public void aGroupSharesOutItsLooks(GameTestHelper helper) {
		field(helper);
		SpawnGroupData group = null;
		for (int i = 0; i < 4; i++) {
			TestPony pony = spawn(helper, TestPony.TYPE, 6.5 + 3 * i, 1, 11.5);
			group = pony.finalizeSpawn(helper.getLevel(), helper.getLevel().getCurrentDifficultyAt(pony.blockPosition()),
					EntitySpawnReason.NATURAL, group);
			check(helper, pony.variant() == (i == 0 ? 2 : 1), "number " + i + " looks like " + pony.variant());
		}
		check(helper, group instanceof AnimalGroup friends && friends.firstVariant() == 2 && friends.place() == 4, "lost count");
		helper.succeed();
	}

	@GameTest(structure = FIELD, padding = APART, maxTicks = 100)
	public void panicCanBeSwitchedOff(GameTestHelper helper) {
		field(helper);
		TestPony timid = spawn(helper, TestPony.TYPE, 8.5, 1, 11.5);
		TestPony steady = spawn(helper, TestPony.TYPE, 20.5, 1, 11.5);
		steady.steadfast = true;
		for (TestPony pony : new TestPony[] {timid, steady}) {
			pony.hurtServer(helper.getLevel(), helper.getLevel().damageSources().lava(), 1);
		}
		boolean[] ran = {false};
		helper.onEachTick(() -> ran[0] |= !timid.getNavigation().isDone());
		helper.startSequence()
				.thenExecuteFor(60, () -> check(helper, steady.getNavigation().isDone(), "ran after all"))
				.thenExecute(() -> check(helper, ran[0], "the timid one did not run"))
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = APART, maxTicks = 300)
	public void followingCanBeSwitchedOff(GameTestHelper helper) {
		field(helper);
		TestPlayer player = TestPlayer.join(helper, 7.5, 1, 11.5);
		TestPony pony = tamePony(helper, player);
		pony.waits = true;
		Vec3 far = helper.absoluteVec(new Vec3(26.5, 1, 11.5));
		player.teleportTo(far.x, far.y, far.z);
		helper.startSequence()
				.thenExecuteFor(80, () -> check(helper, pony.distanceTo(player) > 9, "came along"))
				.thenExecute(() -> pony.waits = false)
				.thenWaitUntil(() -> check(helper, pony.distanceTo(player) < 5, "does not come when it may"))
				.thenExecute(player::leave)
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = APART, maxTicks = 200)
	public void aFoalAtRestDoesNotSlideAfterItsMother(GameTestHelper helper) {
		field(helper);
		spawn(helper, TestPony.TYPE, 14.5, 1, 11.5);
		TestPony resting = spawn(helper, TestPony.TYPE, 8.5, 1, 8.5);
		TestPony awake = spawn(helper, TestPony.TYPE, 8.5, 1, 14.5);
		resting.setBaby(true);
		awake.setBaby(true);
		resting.lieDown();
		Vec3 at = resting.position();
		boolean[] followed = {false};
		helper.onEachTick(() -> followed[0] |= !awake.getNavigation().isDone());
		helper.startSequence()
				.thenExecuteFor(100, () -> check(helper, resting.getNavigation().isDone() && resting.position().distanceTo(at) < 0.5, "slides along"))
				.thenExecute(() -> check(helper, followed[0], "the other did not follow either"))
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = APART, maxTicks = 200)
	public void aConstrictorSqueezesOnDryLandWithoutRolling(GameTestHelper helper) {
		field(helper);
		TestSqueezer snake = spawn(helper, TestSqueezer.TYPE, 10.5, 1, 11.5);
		TestPlayer player = TestPlayer.join(helper, 11.5, 1, 11.5);
		Vec3 at = snake.position();
		float full = player.getHealth();
		check(helper, snake.jaws().seize(player), "did not take hold");
		helper.startSequence()
				.thenExecuteFor(50, () -> {
					check(helper, snake.isHolding() && snake.roll(0) == 0, "rolls or let go");
					check(helper, snake.position().distanceTo(at) < 0.5, "moved off with its victim");
				})
				.thenExecute(() -> check(helper, player.getHealth() < full, "squeezes without hurting"))
				.thenWaitUntil(() -> check(helper, !snake.isHolding() && player.getVehicle() == null, "never lets go"))
				.thenExecute(() -> {
					check(helper, player.isAlive() && full - player.getHealth() <= full * 0.3F + 0.01F, "over the limit");
					player.leave();
				})
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = APART, maxTicks = 200)
	public void walksToTheExactSpot(GameTestHelper helper) {
		field(helper);
		TestPony pony = spawn(helper, TestPony.TYPE, 6.5, 1, 11.5);
		Vec3 spot = helper.absoluteVec(new Vec3(14.3, 1, 8.7));
		helper.onEachTick(() -> pony.walkRightTo(spot, 1));
		helper.succeedWhen(() -> check(helper, pony.position().distanceTo(spot) < 0.35, "stops short, " + pony.position().distanceTo(spot)));
	}

	@GameTest(structure = FIELD, padding = APART)
	public void anAnimalChoosesItsSurface(GameTestHelper helper) {
		check(helper, SpawnPlacements.getHeightmapType(TestSqueezer.TYPE) == Heightmap.Types.MOTION_BLOCKING, "not on the treetops");
		check(helper, SpawnPlacements.getHeightmapType(TestPony.TYPE) == Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, "not on the ground");
		helper.succeed();
	}
}
