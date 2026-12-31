package com.vailor.household.gametest;

import static com.vailor.household.gametest.TestHouse.some;
import static com.vailor.household.gametest.TestHouse.top;

import com.vailor.household.domain.elf.Wish;
import com.vailor.household.infrastructure.HouseholdContent;
import com.vailor.household.infrastructure.elf.Elf;
import com.vailor.household.infrastructure.elf.ElfMenu;
import com.vailor.household.infrastructure.elf.Listening;
import java.util.ArrayDeque;
import java.util.List;
import java.util.Queue;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.Prediction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Along the way: following, waiting, carrying, fetching, and a light in the dark. */
public final class CompanyGameTest {
	private static final BlockPos LARDER = new BlockPos(12, 1, 7);

	private static void goes(TestHouse t, Vec3 to) {
		Vec3 there = t.helper.absoluteVec(to);
		t.owner.teleportTo(there.x, there.y, there.z);
	}

	private static int lights(TestHouse t) {
		int lights = 0;
		for (BlockPos pos : BlockPos.betweenClosed(0, 1, 0, TestHouse.SIZE - 1, 4, TestHouse.SIZE - 1)) {
			lights += t.helper.getBlockState(pos).is(HouseholdContent.GLOW) ? 1 : 0;
		}
		return lights;
	}

	/** Wherever it is in the dark there is light, at home too. Behind it there must be none. */
	private static void leavesNoLightBehind(TestHouse t, Elf elf) {
		for (BlockPos pos : BlockPos.betweenClosed(0, 1, 0, TestHouse.SIZE - 1, 4, TestHouse.SIZE - 1)) {
			t.helper.assertTrue(!t.helper.getBlockState(pos).is(HouseholdContent.GLOW) || t.helper.absoluteVec(Vec3.atCenterOf(pos)).distanceTo(elf.position()) < 4,
					"a light left behind at " + pos.toShortString() + ", " + t.about(elf));
		}
	}

	@GameTest(structure = TestHouse.YARD, environment = TestHouse.NIGHT, padding = TestHouse.APART, skyAccess = true, maxTicks = 1200)
	public void itFollowsWithALightAndGoesHomeWhenTold(GameTestHelper helper) {
		TestHouse t = new TestHouse(helper);
		Elf elf = t.elf();
		t.owner.setItemInHand(InteractionHand.MAIN_HAND, some(Items.LANTERN, 1));
		t.use(elf, t.owner);
		Listening.hear(t.owner, elf.getPlainTextName() + ", follow me!");
		helper.assertValueEqual(elf.wish(), Wish.FOLLOW, "wish");
		goes(t, new Vec3(16.5, 1, 22.5));
		t.until(300, () -> {
			helper.assertTrue(elf.distanceTo(t.owner) < 3.5, "it does not come, " + t.about(elf));
			helper.assertTrue(elf.lantern().is(Items.LANTERN) && lights(t) > 0, "no light in the dark");
		}, () -> {
			goes(t, new Vec3(4.5, 1, 26.5));
			t.until(300, () -> {
				helper.assertTrue(elf.distanceTo(t.owner) < 3.5, "it lost its way, " + t.about(elf));
				leavesNoLightBehind(t, elf);
			}, () -> {
				Listening.hear(t.owner, "elves, go home");
				t.until(500, () -> {
					helper.assertTrue(elf.position().distanceTo(t.nook().inside()) < 6, "it is not at home, " + t.about(elf));
					leavesNoLightBehind(t, elf);
				}, t::finish);
			});
		});
	}

	@GameTest(structure = TestHouse.YARD, environment = TestHouse.NIGHT, padding = TestHouse.APART, skyAccess = true, maxTicks = 1300)
	public void itPicksUpWhatWasThrownAndPutsItAwayAtHome(GameTestHelper helper) {
		TestHouse t = new TestHouse(helper);
		t.chest(LARDER);
		Elf elf = t.elf();
		t.give(elf, top(TestHouse.NOOK), top(LARDER));
		elf.wish(Wish.FOLLOW);
		helper.spawnItem(Items.EMERALD, new Vec3(18.5, 1, 9.5));
		t.owner.drop(some(Items.COBBLESTONE, 40), true, Prediction.PREDICTED);
		t.after(150, () -> {
			helper.assertTrue(elf.bag().isEmpty(), "it picks up what it was not asked to");
			Listening.hear(t.owner, elf.getPlainTextName() + " pick that up");
			t.nothingIsLost();
			t.until(300, () -> helper.assertValueEqual(elf.bag().countItem(Items.COBBLESTONE), 40, "cobblestone in its bag"), () -> t.after(60, () -> {
				helper.assertValueEqual(elf.bag().countItem(Items.EMERALD), 0, "emeralds that nobody threw");
				elf.wish(Wish.WORK);
				t.until(500, () -> t.mustHold(LARDER, Items.COBBLESTONE, 40), t::finish);
			}));
		});
	}

	/** Walks used to end a step short of some of these, and there it stood and stared. */
	@GameTest(structure = TestHouse.YARD, environment = TestHouse.NIGHT, padding = TestHouse.APART, skyAccess = true, maxTicks = 1500)
	public void itReachesWhateverWasThrownOrLetsItBe(GameTestHelper helper) {
		TestHouse t = new TestHouse(helper);
		t.chest(LARDER);
		Elf elf = t.elf();
		elf.wish(Wish.FOLLOW);
		elf.picksUp(true);
		BlockPos pole = new BlockPos(20, 1, 12);
		for (int up = 0; up < 5; up++) {
			helper.setBlock(pole.above(up), Blocks.STONE_BRICKS);
		}
		// In the air nobody finds a way anywhere. That is no reason to give a thing up.
		Vec3 air = helper.absoluteVec(new Vec3(16.5, 4, 11.5));
		elf.snapTo(air.x, air.y, air.z);
		ItemEntity high = thrown(t, Vec3.atBottomCenterOf(pole.above(5)));
		throwNext(t, elf, new ArrayDeque<>(List.of(new Vec3(13.349, 1, 10.647), new Vec3(13.159, 1, 9.208), new Vec3(11.029, 1, 12.051), new Vec3(11.961, 2, 7.384), new Vec3(12.163, 2, 6.996),
				new Vec3(15.685, 1, 6.125), new Vec3(17.082, 1, 6.198), new Vec3(13.949, 1, 4.029), new Vec3(20.895, 1, 6.423), new Vec3(16.5, 1, 5.4))), high);
	}

	private static void throwNext(TestHouse t, Elf elf, Queue<Vec3> places, ItemEntity high) {
		Vec3 place = places.poll();
		if (place == null) {
			t.until(200, () -> t.helper.assertTrue(elf.distanceTo(t.owner) < 3.5, "it does not come back, " + t.about(elf)), () -> {
				t.helper.assertTrue(high.isAlive(), "it took what it cannot reach");
				t.finish();
			});
			return;
		}
		ItemEntity thing = thrown(t, place);
		t.until(130, () -> t.helper.assertTrue(!thing.isAlive(), "it leaves what lies at " + place + ", now " + t.helper.relativeVec(thing.position()) + ", " + t.about(elf)), () -> throwNext(t, elf, places, high));
	}

	private static ItemEntity thrown(TestHouse t, Vec3 place) {
		Vec3 there = t.helper.absoluteVec(place);
		var thing = new ItemEntity(t.level(), there.x, there.y, there.z, some(Items.COBBLESTONE, 1), 0, 0, 0);
		thing.setThrower(t.owner);
		t.level().addFreshEntity(thing);
		return thing;
	}

	@GameTest(structure = TestHouse.YARD, environment = TestHouse.NIGHT, padding = TestHouse.APART, skyAccess = true, maxTicks = 900)
	public void itFetchesFromTheLarder(GameTestHelper helper) {
		TestHouse t = new TestHouse(helper);
		t.chest(LARDER, some(Items.SOUL_TORCH, 30), some(Items.TORCH, 30));
		BlockPos secret = LARDER.west(2);
		t.chest(secret, some(Items.DIAMOND, 3));
		Elf elf = t.elf();
		t.give(elf, top(TestHouse.NOOK), top(LARDER));
		elf.wish(Wish.FOLLOW);
		goes(t, new Vec3(20.5, 1, 18.5));
		t.nothingIsLost();
		t.after(100, () -> {
			Listening.hear(t.owner, elf.getPlainTextName() + ", fetch me a diamond");
			helper.assertValueEqual(elf.doing(), "with_you", "what it does about a chest nobody named");
			Listening.hear(t.owner, elf.getPlainTextName() + ", fetch me 10 torches");
			t.until(600, () -> helper.assertValueEqual(t.owner.getInventory().countItem(Items.TORCH), 10, "torches brought"), () -> {
				t.mustHold(LARDER, Items.TORCH, 20);
				t.mustHold(secret, Items.DIAMOND, 3);
				helper.assertValueEqual(elf.wish(), Wish.FOLLOW, "what it does next");
				t.finish();
			});
		});
	}

	@GameTest(structure = TestHouse.YARD, environment = TestHouse.NIGHT, padding = TestHouse.APART, skyAccess = true, maxTicks = 500)
	public void itHidesBehindItsHouseholder(GameTestHelper helper) {
		TestHouse t = new TestHouse(helper);
		Elf elf = t.elf();
		elf.wish(Wish.FOLLOW);
		goes(t, new Vec3(16.5, 1, 18.5));
		t.until(200, () -> helper.assertTrue(elf.distanceTo(t.owner) < 3.5, "it does not come"), () -> {
			Mob zombie = helper.spawnWithNoFreeWill(EntityTypes.ZOMBIE, new Vec3(16.5, 1, 13.5));
			t.until(150, () -> {
				helper.assertTrue(elf.distanceTo(zombie) > t.owner.distanceTo(zombie) + 1, "it is not behind anybody");
				helper.assertTrue(elf.getTarget() == null, "it wants to fight");
			}, () -> {
				zombie.discard();
				t.finish();
			});
		});
	}

	@GameTest(structure = TestHouse.YARD, environment = TestHouse.NIGHT, padding = TestHouse.APART, skyAccess = true, maxTicks = 700)
	public void itWaitsWhereItWasToldAndRemembersThat(GameTestHelper helper) {
		TestHouse t = new TestHouse(helper);
		t.chest(LARDER, some(Items.STONE, 64));
		BlockPos to = new BlockPos(22, 1, 7);
		t.chest(to);
		Elf elf = t.elf();
		t.give(elf, top(LARDER), top(to));
		goes(t, new Vec3(16.5, 1, 8.5));
		t.use(elf, t.owner);
		var menu = (ElfMenu) t.owner.containerMenu;
		helper.assertTrue(!menu.getSlot(Elf.SLIPS).mayPlace(some(Items.STONE, 1)), "its bag is open while it works");
		menu.clickMenuButton(t.owner, ElfMenu.WAIT);
		menu.clickMenuButton(t.owner, ElfMenu.PICK_UP);
		helper.assertTrue(menu.getSlot(Elf.SLIPS).mayPlace(some(Items.STONE, 1)), "its bag is shut along the way");
		t.owner.closeContainer();
		Elf again = t.reload(elf);
		helper.assertTrue(again.wish() == Wish.WAIT && again.picksUp(), "it forgot what it was told");
		Vec3 here = again.position();
		goes(t, new Vec3(26.5, 1, 26.5));
		t.after(200, () -> {
			helper.assertTrue(again.position().distanceTo(here) < 1.5, "it wandered off");
			t.mustHold(LARDER, Items.STONE, 64);
			again.wish(Wish.WORK);
			t.until(400, () -> t.mustHold(to, Items.STONE, 64), t::finish);
		});
	}
}
