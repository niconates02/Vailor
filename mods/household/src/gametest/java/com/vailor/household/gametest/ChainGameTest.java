package com.vailor.household.gametest;

import static com.vailor.household.gametest.TestHouse.some;
import static com.vailor.household.gametest.TestHouse.top;

import com.vailor.household.domain.chore.Filter;
import com.vailor.household.infrastructure.elf.Elf;
import com.vailor.household.infrastructure.nook.NookBlockEntity;
import java.util.List;
import java.util.stream.Collectors;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/**
 * What all this is for: two days with nobody there. Cactus and wheat come in from the field. The cactus is
 * burnt to dye, the dye goes into wool, and the wool into the store. The wheat becomes bread, and the bread
 * goes onto the shelves of the three who do it all.
 */
public final class ChainGameTest {
	private static final Item WHITE_WOOL = Items.WOOL.pick(DyeColor.WHITE);
	private static final Item GREEN_WOOL = Items.WOOL.pick(DyeColor.GREEN);
	private static final Item GREEN_DYE = Items.DYE.pick(DyeColor.GREEN);
	private static final int DAY = 24_000;
	private static final BlockPos BARN = new BlockPos(12, 1, 12);
	private static final BlockPos STORE = new BlockPos(20, 1, 12);
	private static final BlockPos PANTRY = new BlockPos(22, 1, 12);
	private static final BlockPos FURNACE = new BlockPos(16, 1, 15);
	private static final BlockPos CORNER = new BlockPos(3, 0, 16);
	private static final BlockPos OTHER_CORNER = new BlockPos(11, 0, 24);

	@GameTest(structure = TestHouse.YARD, environment = "vailor_household_test:chain", padding = TestHouse.APART, skyAccess = true, maxTicks = 2 * DAY + 400)
	public void aHouseholdRunsForTwoDaysByItself(GameTestHelper helper) {
		TestHouse t = new TestHouse(helper);
		NookBlockEntity second = t.nook(new BlockPos(11, 1, 5)), third = t.nook(new BlockPos(21, 1, 5));
		helper.setBlock(StockGameTest.BENCH, Blocks.CRAFTING_TABLE);
		helper.setBlock(FURNACE, Blocks.FURNACE);
		t.chest(BARN, some(Items.COAL, 64), some(WHITE_WOOL, 64), some(WHITE_WOOL, 64));
		t.chest(STORE);
		t.chest(PANTRY);
		// Wheat in the middle, and cactus with a gap around each at the far side.
		FarmGameTest.sow(helper, new BlockPos(3, 0, 16), new BlockPos(11, 0, 19), Blocks.WHEAT, 7);
		for (int x = 3; x <= 11; x += 2) {
			for (int z = 21; z <= 23; z += 2) {
				helper.setBlock(new BlockPos(x, 0, z), Blocks.SAND, Block.UPDATE_CLIENTS);
				helper.setBlock(new BlockPos(x, 1, z), Blocks.CACTUS);
			}
		}
		helper.setBlock(new BlockPos(7, 1, 17), Blocks.AIR, Block.UPDATE_CLIENTS);
		helper.setBlock(new BlockPos(7, 0, 17), Blocks.WATER);
		for (BlockPos light : List.of(new BlockPos(2, 1, 17), new BlockPos(12, 1, 19), new BlockPos(7, 1, 15), new BlockPos(16, 1, 9))) {
			helper.setBlock(light, Blocks.LANTERN);
		}
		Elf farmer = t.elf(second), stoker = t.elf(), crafter = t.elf(third);
		List<Elf> all = List.of(farmer, stoker, crafter);
		for (NookBlockEntity nook : List.of(second, t.nook(), third)) {
			nook.setItem(0, some(Items.BREAD, 2));
		}
		t.give(farmer, top(CORNER), top(OTHER_CORNER), top(BARN));
		t.give(stoker, t.slip(chore -> chore.with(new Filter(List.of("minecraft:cactus"), false)), top(BARN), top(FURNACE)));
		for (BlockPos nook : List.of(TestHouse.NOOK, new BlockPos(11, 1, 5), new BlockPos(21, 1, 5))) {
			t.give(stoker, t.slip(chore -> chore.withLimits(0, 4), top(PANTRY), top(nook)));
		}
		t.give(crafter, top(TestHouse.NOOK), top(BARN));
		t.give(crafter, StockGameTest.order(t, 999, STORE, WHITE_WOOL, GREEN_DYE));
		t.give(crafter, StockGameTest.order(t, 32, PANTRY, Items.WHEAT, Items.WHEAT, Items.WHEAT));
		// The householder goes away. The land stays loaded.
		t.level().getServer().getPlayerList().remove(t.owner);

		int[] wool = new int[1];
		t.each(() -> {
			t.nothingOnTheGround();
			var goods = t.goods();
			helper.assertValueEqual(goods.getOrDefault("white_wool", 0) + goods.getOrDefault("green_wool", 0), 128, "wool of any colour");
			helper.assertValueEqual(goods.get("chore_slip"), 8, "slips");
			helper.assertValueEqual(t.elves().size(), 3, "elves");
		});
		t.after(DAY, () -> {
			wool[0] = t.count(STORE, GREEN_WOOL);
			helper.assertTrue(wool[0] > 0, "no green wool on the first day, " + all.stream().map(t::about).collect(Collectors.joining("\n")));
		});
		t.after(2 * DAY, () -> {
			String how = all.stream().map(elf -> t.about(elf) + " " + elf.spirits()).collect(Collectors.joining("\n"));
			int made = t.count(STORE, GREEN_WOOL), bread = t.count(PANTRY, Items.BREAD);
			helper.assertTrue(made > wool[0], "nothing new on the second day: " + made + "\n" + how);
			helper.assertTrue(bread > 0, "no bread is left over\n" + how);
			for (Elf elf : all) {
				helper.assertTrue(elf.spirits().food() > 0.4 && elf.spirits().rest() > 0.5, "neglected:\n" + how);
			}
			System.out.println("COMPLETE A household by itself for two days: " + made + " green wool, " + bread + " bread, " + t.goods() + "\n" + how);
			t.finish();
		});
	}
}
