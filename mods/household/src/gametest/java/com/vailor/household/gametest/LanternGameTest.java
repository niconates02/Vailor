package com.vailor.household.gametest;

import static com.vailor.household.gametest.TestHouse.some;
import static com.vailor.household.gametest.TestHouse.top;

import com.vailor.household.infrastructure.HouseholdContent;
import com.vailor.household.infrastructure.elf.Bag;
import com.vailor.household.infrastructure.elf.Elf;
import com.vailor.household.infrastructure.elf.ElfMenu;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/** Lanterns given to elves. */
public class LanternGameTest {
	private static final BlockPos FROM = new BlockPos(9, 1, 9);
	private static final BlockPos TO = new BlockPos(23, 1, 18);
	private static final int HAND = Elf.SLIPS + Bag.SIZE;

	private static void give(TestHouse t, Elf elf, Item what, int count) {
		t.owner.setItemInHand(InteractionHand.MAIN_HAND, some(what, count));
		t.use(elf, t.owner);
	}

	private static boolean isLightNear(TestHouse t, Elf elf) {
		return BlockPos.betweenClosedStream(elf.getBoundingBox().inflate(1.5)).anyMatch(pos -> t.level().getBlockState(pos).is(HouseholdContent.GLOW));
	}

	@GameTest(structure = TestHouse.YARD, environment = TestHouse.NIGHT, padding = TestHouse.APART, skyAccess = true, maxTicks = 1400)
	public void itLightsItsWayWhileItWorks(GameTestHelper helper) {
		TestHouse t = new TestHouse(helper);
		t.chest(FROM, some(Items.STONE, 40));
		t.chest(TO);
		Elf elf = t.elf();
		helper.assertTrue(elf.lantern().isEmpty(), "it has a lantern already");
		give(t, elf, Items.LANTERN, 3);
		helper.assertTrue(elf.lantern().is(Items.LANTERN) && t.owner.getMainHandItem().getCount() == 2, "it does not take one of them");
		boolean[] seen = {false};
		t.each(() -> seen[0] |= !elf.bag().isEmpty() && elf.lantern().is(Items.LANTERN) && isLightNear(t, elf));
		t.give(elf, top(FROM), top(TO));
		t.nothingIsLost();
		t.until(1000, () -> t.mustHold(TO, Items.STONE, 40), () -> {
			helper.assertTrue(seen[0], "it carries stone in the dark");
			t.finish();
		});
	}

	@GameTest(structure = TestHouse.YARD, environment = TestHouse.NIGHT, padding = TestHouse.APART, skyAccess = true, maxTicks = 500)
	public void itCanBeSwappedAndTakenBack(GameTestHelper helper) {
		TestHouse t = new TestHouse(helper);
		Elf given = t.elf();
		give(t, given, Items.LANTERN, 1);
		Elf elf = t.reload(given);
		helper.assertTrue(elf.lantern().is(Items.LANTERN), "it forgot its lantern");
		give(t, elf, Items.SOUL_LANTERN, 1);
		helper.assertTrue(elf.lantern().is(Items.SOUL_LANTERN), "it keeps the old one");
		helper.assertValueEqual(t.owner.getInventory().countItem(Items.LANTERN), 1, "lanterns that came back");
		t.owner.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
		t.use(elf, t.owner);
		var menu = (ElfMenu) t.owner.containerMenu;
		helper.assertTrue(menu.getSlot(HAND).getItem().is(Items.SOUL_LANTERN) && !menu.getSlot(HAND).mayPlace(some(Items.TORCH, 1)), "its hand is not on its screen");
		menu.quickMoveStack(t.owner, HAND);
		helper.assertTrue(elf.lantern().isEmpty(), "it will not let go of it");
		helper.assertValueEqual(t.owner.getInventory().countItem(Items.SOUL_LANTERN), 1, "soul lanterns that came back");
		t.owner.closeContainer();
		t.until(100, () -> helper.assertTrue(!isLightNear(t, elf), "light without a lantern"), t::finish);
	}

	@GameTest(structure = TestHouse.YARD, environment = TestHouse.NIGHT, padding = TestHouse.APART, skyAccess = true, maxTicks = 500)
	public void aWildOneKeepsItWhenCaughtAndDropsItInDeath(GameTestHelper helper) {
		TestHouse t = new TestHouse(helper);
		Elf elf = t.wild(helper.absoluteVec(new Vec3(16.5, 1, 12.5)));
		give(t, elf, Items.COPPER_LANTERN.waxed().oxidized(), 1);
		helper.assertTrue(elf.lantern().is(Items.COPPER_LANTERN.waxed().oxidized()) && !elf.wearsShackles(), "it takes no lantern");
		t.until(60, () -> helper.assertTrue(isLightNear(t, elf), "it gives no light"), () -> {
			give(t, elf, HouseholdContent.SHACKLES, 1);
			helper.assertTrue(elf.wearsShackles() && !elf.lantern().isEmpty(), "it lost its lantern when it was caught");
			elf.kill(t.level());
			long left = t.level().getEntitiesOfClass(ItemEntity.class, helper.getBounds()).stream().filter(item -> item.getItem().is(Items.COPPER_LANTERN.waxed().oxidized())).count();
			helper.assertValueEqual((int) left, 1, "lanterns left behind");
			t.finish();
		});
	}
}
