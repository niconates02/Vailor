package com.vailor.household.gametest;

import static com.vailor.household.gametest.TestHouse.some;
import static com.vailor.household.gametest.TestHouse.top;

import com.vailor.household.domain.chore.Snag;
import com.vailor.household.infrastructure.elf.Elf;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmlandBlock;
import net.minecraft.world.level.block.NetherWartBlock;

/** Ripe things are cut, put back into the ground, and brought home. */
public final class FarmGameTest {
	private static final BlockPos STORE = new BlockPos(20, 1, 10);
	private static final BlockPos CORNER = new BlockPos(6, 0, 14);
	private static final BlockPos OTHER_CORNER = new BlockPos(12, 0, 19);

	static void sow(GameTestHelper helper, BlockPos from, BlockPos to, Block crop, int age) {
		for (BlockPos pos : BlockPos.betweenClosed(from, to)) {
			helper.setBlock(pos, Blocks.FARMLAND.defaultBlockState().setValue(FarmlandBlock.MOISTURE, 7), Block.UPDATE_CLIENTS);
			helper.setBlock(pos.above(), crop.defaultBlockState().setValue(CropBlock.AGE, age), Block.UPDATE_CLIENTS);
		}
	}

	private static int ripe(GameTestHelper helper, Block crop) {
		int ripe = 0;
		for (BlockPos pos : BlockPos.betweenClosed(CORNER.above(), OTHER_CORNER.above())) {
			ripe += helper.getBlockState(pos).is(crop) && helper.getBlockState(pos).getValue(CropBlock.AGE) == CropBlock.MAX_AGE ? 1 : 0;
		}
		return ripe;
	}

	private static void allStillPlanted(GameTestHelper helper, Block crop) {
		for (BlockPos pos : BlockPos.betweenClosed(CORNER.above(), OTHER_CORNER.above())) {
			helper.assertTrue(helper.getBlockState(pos).is(crop), "nothing grows at " + pos.toShortString());
		}
	}

	@GameTest(structure = TestHouse.YARD, environment = TestHouse.NIGHT, padding = TestHouse.APART, skyAccess = true, maxTicks = 2600)
	public void aFieldIsBroughtInAndSownAgain(GameTestHelper helper) {
		TestHouse t = new TestHouse(helper);
		t.chest(STORE);
		sow(helper, CORNER, OTHER_CORNER, Blocks.WHEAT, CropBlock.MAX_AGE);
		BlockPos outside = OTHER_CORNER.east();
		sow(helper, outside, outside, Blocks.WHEAT, CropBlock.MAX_AGE);
		Elf elf = t.elf();
		t.give(elf, top(CORNER), top(OTHER_CORNER), top(STORE));
		t.each(() -> {
			helper.assertValueEqual(t.goods().getOrDefault("wheat", 0) + ripe(helper, Blocks.WHEAT), 42, "wheat, cut and standing");
			allStillPlanted(helper, Blocks.WHEAT);
			t.nothingOnTheGround();
		});
		t.until(2400, () -> t.mustHold(STORE, Items.WHEAT, 42), () -> {
			helper.assertTrue(t.count(STORE, Items.WHEAT_SEEDS) > 0, "it kept the seeds to itself");
			helper.assertValueEqual(helper.getBlockState(outside.above()).getValue(CropBlock.AGE), CropBlock.MAX_AGE, "wheat outside the field");
			t.finish();
		});
	}

	/** What one plant is worth is counted against what has gone, so a carrot too many or too few shows. */
	@GameTest(structure = TestHouse.YARD, environment = TestHouse.NIGHT, padding = TestHouse.APART, skyAccess = true, maxTicks = 2600)
	public void otherPlantsAreKnownToo(GameTestHelper helper) {
		TestHouse t = new TestHouse(helper);
		t.chest(STORE);
		helper.setBlock(new BlockPos(6, 0, 14), Blocks.SOUL_SAND);
		helper.setBlock(new BlockPos(6, 1, 14), Blocks.NETHER_WART.defaultBlockState().setValue(NetherWartBlock.AGE, 3));
		sow(helper, new BlockPos(8, 0, 14), new BlockPos(8, 0, 14), Blocks.CARROTS, 7);
		helper.setBlock(new BlockPos(9, 1, 16), Blocks.MELON);
		helper.setBlock(new BlockPos(10, 1, 18), Blocks.PUMPKIN);
		helper.setBlock(new BlockPos(6, 0, 18), Blocks.SAND);
		helper.setBlock(new BlockPos(6, 0, 19), Blocks.WATER);
		for (int y = 1; y <= 3; y++) {
			helper.setBlock(new BlockPos(6, y, 18), Blocks.SUGAR_CANE);
		}
		// Taller than an elf reaches, and one with a flower on top: nothing of them may fall down.
		for (int y = 1; y <= 8; y++) {
			helper.setBlock(new BlockPos(12, y, 15), Blocks.BAMBOO);
		}
		helper.setBlock(new BlockPos(12, 0, 18), Blocks.SAND);
		for (int y = 1; y <= 3; y++) {
			helper.setBlock(new BlockPos(12, y, 18), Blocks.CACTUS);
		}
		helper.setBlock(new BlockPos(12, 4, 18), Blocks.CACTUS_FLOWER);
		Elf elf = t.elf();
		t.give(elf, top(CORNER), top(OTHER_CORNER), top(STORE));
		t.each(t::nothingOnTheGround);
		// Looked at in the very tick it is cut, for it grows again by itself.
		int[] wart = {3};
		boolean[] sownAgain = {false};
		t.each(() -> {
			int age = helper.getBlockState(new BlockPos(6, 1, 14)).getValue(NetherWartBlock.AGE);
			if (age < wart[0]) {
				helper.assertValueEqual(age, 0, "nether wart just cut");
				sownAgain[0] = true;
			}
			wart[0] = age;
		});
		t.until(2400, () -> {
			for (Item item : new Item[] {Items.CARROT, Items.MELON_SLICE, Items.PUMPKIN, Items.NETHER_WART}) {
				helper.assertTrue(t.count(STORE, item) > 0, "no " + item + ", " + t.about(elf));
			}
			t.mustHold(STORE, Items.SUGAR_CANE, 2);
			t.mustHold(STORE, Items.CACTUS, 2);
			t.mustHold(STORE, Items.CACTUS_FLOWER, 1);
			helper.assertTrue(t.count(STORE, Items.BAMBOO) >= 7, "too little bamboo");
		}, () -> {
			helper.assertBlockPresent(Blocks.SUGAR_CANE, new BlockPos(6, 1, 18));
			helper.assertBlockPresent(Blocks.AIR, new BlockPos(6, 2, 18));
			helper.assertBlockPresent(Blocks.AIR, new BlockPos(9, 1, 16));
			helper.assertTrue(sownAgain[0], "the nether wart was never cut");
			t.finish();
		});
	}

	/** No plant of the game itself does anything when it is broken. Quartz ore does, so the tests call it a fruit. */
	@GameTest(structure = TestHouse.YARD, environment = TestHouse.NIGHT, padding = TestHouse.APART, skyAccess = true, maxTicks = 1500)
	public void whatIsCutDoesWhatItDoesWhenAPlayerBreaksIt(GameTestHelper helper) {
		TestHouse t = new TestHouse(helper);
		t.chest(STORE);
		sow(helper, CORNER, OTHER_CORNER, Blocks.WHEAT, 0);
		BlockPos ore = new BlockPos(9, 1, 16);
		helper.setBlock(ore, Blocks.NETHER_QUARTZ_ORE);
		Elf elf = t.elf();
		t.give(elf, top(CORNER), top(OTHER_CORNER), top(STORE));
		var experience = new boolean[1];
		t.each(() -> experience[0] |= !helper.getEntities(EntityTypes.EXPERIENCE_ORB, ore, 4).isEmpty());
		t.until(1200, () -> t.mustHold(STORE, Items.QUARTZ, 1), () -> {
			helper.assertBlockPresent(Blocks.AIR, ore);
			helper.assertTrue(experience[0], "the ore gave no experience");
			t.finish();
		});
	}

	@GameTest(structure = TestHouse.YARD, environment = TestHouse.NIGHT, padding = TestHouse.APART, skyAccess = true, maxTicks = 1500)
	public void aFullStoreLeavesTheCropStanding(GameTestHelper helper) {
		TestHouse t = new TestHouse(helper);
		var store = t.chest(STORE);
		for (int slot = 0; slot < store.getContainerSize(); slot++) {
			store.setItem(slot, some(Items.DIRT, 64));
		}
		sow(helper, CORNER, OTHER_CORNER, Blocks.WHEAT, CropBlock.MAX_AGE);
		Elf elf = t.elf();
		t.give(elf, top(CORNER), top(OTHER_CORNER), top(STORE));
		t.after(400, () -> {
			helper.assertValueEqual(ripe(helper, Blocks.WHEAT), 42, "wheat standing");
			helper.assertValueEqual(elf.snag().why(), Snag.Why.FULL, "what it says");
			store.setItem(0, some(Items.WHEAT, 54));
			store.setItem(1, some(Items.WHEAT_SEEDS, 1));
			t.each(() -> helper.assertValueEqual(t.goods().getOrDefault("wheat", 0) + ripe(helper, Blocks.WHEAT), 96, "wheat, cut and standing"));
			t.until(1000, () -> t.mustHold(STORE, Items.WHEAT, 64), t::finish);
		});
	}

	@GameTest(structure = TestHouse.YARD, environment = "vailor_household_test:no_griefing", padding = TestHouse.APART, skyAccess = true, maxTicks = 500)
	public void whereCreaturesMustNotTouchBlocksItDoesNot(GameTestHelper helper) {
		TestHouse t = new TestHouse(helper);
		t.chest(STORE);
		sow(helper, CORNER, OTHER_CORNER, Blocks.WHEAT, CropBlock.MAX_AGE);
		Elf elf = t.elf();
		t.give(elf, top(CORNER), top(OTHER_CORNER), top(STORE));
		t.after(400, () -> {
			helper.assertValueEqual(ripe(helper, Blocks.WHEAT), 42, "wheat standing");
			helper.assertValueEqual(elf.snag().why(), Snag.Why.HANDS_OFF, "what it says");
			t.finish();
		});
	}
}
