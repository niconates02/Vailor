package com.vailor.household.gametest;

import static com.vailor.household.gametest.TestHouse.some;
import static com.vailor.household.gametest.TestHouse.top;

import com.vailor.household.domain.elf.Looks;
import com.vailor.household.domain.elf.Spirits;
import com.vailor.household.domain.elf.Wish;
import com.vailor.household.infrastructure.HouseholdContent;
import com.vailor.household.infrastructure.elf.Elf;
import com.vailor.household.infrastructure.elf.ElfMenu;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Elves born in the house. A golden carrot stands for the cheese here, in the tests' own part of the tag. */
public final class FamilyGameTest {
	private static final BlockPos SECOND = new BlockPos(20, 1, 5);
	private static final BlockPos FROM = new BlockPos(10, 1, 12);
	private static final BlockPos TO = new BlockPos(20, 1, 12);

	private static void hold(TestHouse t, ItemStack stack) {
		t.owner.setItemInHand(InteractionHand.MAIN_HAND, stack);
	}

	/** @return whether it took what it was offered */
	private static boolean offer(TestHouse t, Elf elf, ItemStack stack) {
		hold(t, stack);
		t.use(elf, t.owner);
		boolean took = t.owner.getMainHandItem().getCount() < stack.getCount() || t.owner.getMainHandItem().isEmpty();
		hold(t, ItemStack.EMPTY);
		return took;
	}

	private static ItemStack treat() {
		return new ItemStack(Items.GOLDEN_CARROT);
	}

	private static <T> void ofEither(TestHouse t, T child, T one, T other, String what) {
		t.helper.assertTrue(child == one || child == other, "its " + what + " is neither parent's: " + child);
	}

	@GameTest(structure = TestHouse.YARD, environment = TestHouse.NIGHT, padding = TestHouse.APART, skyAccess = true, maxTicks = 1200)
	public void twoWhoAreContentHaveAYoungOneThatOnlyPlays(GameTestHelper helper) {
		TestHouse t = new TestHouse(helper);
		Elf one = t.elf(), other = t.elf(t.nook(SECOND));
		one.spirits(new Spirits(0.2, 0.5, 1));
		helper.assertTrue(!offer(t, one, treat()), "it courts though it is not content");
		one.spirits(new Spirits(0.9, 1, 1));
		helper.assertTrue(offer(t, one, treat()), "it does not take the treat");
		t.after(100, () -> {
			helper.assertValueEqual(t.elves().size(), 2, "elves after one has been given a treat");
			helper.assertTrue(offer(t, other, treat()), "the other does not take the treat");
			t.until(400, () -> helper.assertValueEqual(t.elves().size(), 3, "elves"), () -> {
				Elf young = t.elves().stream().filter(elf -> elf != one && elf != other).findFirst().orElseThrow();
				helper.assertTrue(young.isYoung() && young.isOwnedBy(t.owner) && !young.wearsShackles() && !young.isHoused() && !young.hasPack(), "it is no young one of this house");
				helper.assertTrue(young.getBbHeight() < one.getBbHeight() * 0.7, "it is as big as they are");
				Looks looks = young.looks();
				ofEither(t, looks.skin(), one.looks().skin(), other.looks().skin(), "skin");
				ofEither(t, looks.eyes(), one.looks().eyes(), other.looks().eyes(), "eyes");
				ofEither(t, looks.cloth(), one.looks().cloth(), other.looks().cloth(), "cloth");
				one.spirits(new Spirits(1, 1, 1));
				helper.assertTrue(!offer(t, one, treat()) && !offer(t, other, treat()), "they do not rest");
				helper.assertTrue(!offer(t, young, new ItemStack(HouseholdContent.SHACKLES)), "a young one was given shackles");
				t.use(young, t.owner);
				helper.assertTrue(!(t.owner.containerMenu instanceof ElfMenu), "a young one takes orders");
				Elf again = t.reload(young);
				helper.assertTrue(again.isYoung() && again.isOwnedBy(t.owner) && !again.wearsShackles() && again.getBbHeight() < one.getBbHeight() * 0.7, "it grew up by being saved");
				t.each(() -> helper.assertTrue(again.distanceTo(one) < 14, "it does not stay by its parents"));
				t.after(400, () -> {
					helper.assertValueEqual(t.elves().size(), 3, "elves");
					t.finish();
				});
			});
		});
	}

	@GameTest(structure = TestHouse.YARD, environment = TestHouse.NIGHT, padding = TestHouse.APART, skyAccess = true, maxTicks = 1600)
	public void onceGrownItHelpsWithShacklesAndANookOfItsOwn(GameTestHelper helper) {
		TestHouse t = new TestHouse(helper);
		t.chest(FROM, some(Items.STONE, 20));
		t.chest(TO);
		ItemStack slip = t.slip(chore -> chore, top(FROM), top(TO));
		Elf one = t.elf(), other = t.elf(t.nook(SECOND));
		offer(t, one, treat());
		offer(t, other, treat());
		t.until(400, () -> helper.assertValueEqual(t.elves().size(), 3, "elves"), () -> {
			Elf young = t.elves().stream().filter(Elf::isYoung).findFirst().orElseThrow();
			int before = t.save(young).getIntOr("grows_in", 0);
			helper.assertTrue(offer(t, young, treat()), "it does not like cheese");
			helper.assertTrue(t.save(young).getIntOr("grows_in", 0) < before - 1000, "cheese does not make it grow");
			Elf soon = t.reload(young, saved -> saved.putInt("grows_in", 60));
			t.until(120, () -> helper.assertTrue(!soon.isYoung() && soon.getBbHeight() > one.getBbHeight() * 0.95, "it does not grow up"), () -> {
				helper.assertTrue(!offer(t, soon, slip.copy()) && soon.duties().isEmpty(), "it works without shackles");
				double mood = soon.spirits().mood();
				helper.assertTrue(offer(t, soon, new ItemStack(HouseholdContent.SHACKLES)), "it takes no shackles");
				helper.assertTrue(soon.wearsShackles() && soon.wish() == Wish.FOLLOW && soon.spirits().mood() >= mood - 0.01, "it is sullen, though it was born here");
				t.nook(new BlockPos(24, 1, 20));
				helper.assertTrue(soon.isHoused(), "it does not take a nook of its own");
				Vec3 beside = soon.position();
				t.owner.teleportTo(beside.x + 1, beside.y, beside.z);
				t.give(soon, slip);
				t.until(700, () -> t.mustHold(TO, Items.STONE, 20), t::finish);
			});
		});
	}

	/** Glass between them, so that they see each other and cannot come together. The treats are not lost: once there is a way they find it. */
	@GameTest(structure = TestHouse.YARD, environment = TestHouse.NIGHT, padding = TestHouse.APART, skyAccess = true, maxTicks = 3600)
	public void whoCannotMeetStaysReadyAndTriesAgain(GameTestHelper helper) {
		TestHouse t = new TestHouse(helper);
		Elf one = t.elf(), other = t.elf(t.nook(SECOND));
		wall(helper, Blocks.GLASS);
		t.each(() -> {
			one.spirits(new Spirits(1, 1, 1));
			other.spirits(new Spirits(1, 1, 1));
		});
		helper.assertTrue(offer(t, one, treat()) && offer(t, other, treat()), "they do not take the treats");
		t.after(1000, () -> {
			helper.assertValueEqual(t.elves().size(), 2, "elves with a wall between the two");
			// By now they have given up for a while, and go about their own business.
			Elf again = t.reload(one);
			helper.assertTrue(t.save(again).getBooleanOr("ready_to_court", false) && t.save(other).getBooleanOr("ready_to_court", false), "they are not ready any more");
			wall(helper, Blocks.AIR);
			t.until(2400, () -> helper.assertValueEqual(t.elves().size(), 3, "elves once there is a way"), () -> {
				helper.assertTrue(!t.save(again).getBooleanOr("ready_to_court", true) && !t.save(other).getBooleanOr("ready_to_court", true), "they go on courting");
				t.finish();
			});
		});
	}

	/** Side by side, with a wall of one block between them, nobody has a young one. */
	@GameTest(structure = TestHouse.YARD, environment = TestHouse.NIGHT, padding = TestHouse.APART, skyAccess = true, maxTicks = 700)
	public void notThroughAWall(GameTestHelper helper) {
		TestHouse t = new TestHouse(helper);
		Elf one = t.elf(), other = t.elf(t.nook(SECOND));
		wall(helper, Blocks.STONE);
		Vec3 here = helper.absoluteVec(new Vec3(17.5, 1, 12.5)), there = helper.absoluteVec(new Vec3(19.5, 1, 12.5));
		helper.assertTrue(offer(t, one, treat()) && offer(t, other, treat()), "they do not take the treats");
		t.each(() -> {
			one.snapTo(here.x, here.y, here.z);
			other.snapTo(there.x, there.y, there.z);
		});
		t.after(500, () -> {
			helper.assertValueEqual(t.elves().size(), 2, "elves with a wall between the two");
			t.finish();
		});
	}

	/** Across the whole yard, between the two nooks. */
	private static void wall(GameTestHelper helper, Block block) {
		for (BlockPos pos : BlockPos.betweenClosed(18, 1, 0, 18, 5, TestHouse.SIZE - 1)) {
			helper.setBlock(pos, block);
		}
	}

	@GameTest(structure = TestHouse.YARD, environment = "vailor_household_test:wild_day", padding = TestHouse.APART, skyAccess = true, maxTicks = 400)
	public void wildOnesAreNotBred(GameTestHelper helper) {
		TestHouse t = new TestHouse(helper);
		Elf one = t.wild(helper.absoluteVec(new Vec3(15.5, 1, 14.5))), other = t.wild(helper.absoluteVec(new Vec3(17.5, 1, 14.5)));
		t.owner.setShiftKeyDown(true);
		offer(t, one, treat());
		offer(t, other, treat());
		t.after(300, () -> {
			helper.assertValueEqual(t.elves().size(), 2, "elves");
			t.finish();
		});
	}
}
