package com.vailor.household.gametest;

import static com.vailor.household.gametest.TestHouse.some;
import static com.vailor.household.gametest.TestHouse.top;

import com.vailor.household.domain.chore.Snag;
import com.vailor.household.infrastructure.elf.Elf;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

/** One slip keeps a machine going: goods in, fuel in, results out. */
public final class TendGameTest {
	private static final BlockPos CHEST = new BlockPos(12, 1, 14);
	private static final BlockPos STORE = new BlockPos(20, 1, 14);
	private static final BlockPos FURNACE = new BlockPos(14, 1, 18);
	private static final BlockPos SECOND = FURNACE.east(2);

	private static void ironAddsUp(TestHouse t, int iron) {
		t.each(() -> {
			var goods = t.goods();
			t.helper.assertValueEqual(goods.getOrDefault("raw_iron", 0) + goods.getOrDefault("iron_ingot", 0), iron, "iron");
			t.nothingOnTheGround();
		});
	}

	@GameTest(structure = TestHouse.YARD, environment = TestHouse.NIGHT, padding = TestHouse.APART, skyAccess = true, maxTicks = 4200)
	public void twoFurnacesAreKeptGoing(GameTestHelper helper) {
		TestHouse t = new TestHouse(helper);
		helper.setBlock(FURNACE, Blocks.FURNACE);
		helper.setBlock(SECOND, Blocks.FURNACE);
		t.chest(CHEST, some(Items.RAW_IRON, 24), some(Items.COAL, 6), some(Items.OAK_PLANKS, 20));
		t.chest(STORE);
		Elf elf = t.elf();
		t.give(elf, top(CHEST), top(FURNACE), top(SECOND), top(STORE));
		ironAddsUp(t, 24);
		// One furnace alone would take 4800 ticks for these.
		t.until(4100, () -> t.mustHold(STORE, Items.IRON_INGOT, 24), () -> {
			t.mustHold(CHEST, Items.OAK_PLANKS, 20);
			t.finish();
		});
	}

	@GameTest(structure = TestHouse.YARD, environment = TestHouse.NIGHT, padding = TestHouse.APART, skyAccess = true, maxTicks = 2200)
	public void itSaysWhenThereIsNoFuelAndCooksNoMoreThanIsWanted(GameTestHelper helper) {
		TestHouse t = new TestHouse(helper);
		helper.setBlock(FURNACE, Blocks.FURNACE);
		t.chest(CHEST, some(Items.RAW_IRON, 24));
		t.chest(STORE);
		Elf elf = t.elf();
		t.give(elf, t.slip(chore -> chore.withLimits(0, 5), top(CHEST), top(FURNACE), top(STORE)));
		ironAddsUp(t, 24);
		t.each(() -> helper.assertTrue(t.count(STORE, Items.IRON_INGOT) <= 5, "too many ingots"));
		t.until(300, () -> helper.assertTrue(elf.snag() != null && elf.snag().why() == Snag.Why.NO_FUEL, "it says " + elf.snag()), () -> {
			t.container(CHEST).setItem(9, some(Items.CHARCOAL, 10));
			t.until(1700, () -> t.mustHold(STORE, Items.IRON_INGOT, 5), () -> t.after(120, () -> {
				t.mustHold(CHEST, Items.RAW_IRON, 19);
				t.finish();
			}));
		});
	}
}
