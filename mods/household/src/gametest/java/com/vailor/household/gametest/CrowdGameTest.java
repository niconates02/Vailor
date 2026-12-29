package com.vailor.household.gametest;

import static com.vailor.household.gametest.TestHouse.some;
import static com.vailor.household.gametest.TestHouse.top;

import com.vailor.household.infrastructure.elf.Elf;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

/** Twenty elves at work, measured: the same yard with them, and after they are gone. */
public final class CrowdGameTest {
	private static final int SETTLING = 200;
	private static final int BUSY = 800;
	private static final int QUIET = 400;
	private static final double BUDGET = 1;

	private static final double[] TICKS = new double[SETTLING + BUSY + QUIET + 400];
	private static long began;
	private static int tick = -1;

	static {
		ServerTickEvents.START_SERVER_TICK.register(server -> began = System.nanoTime());
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (tick >= 0 && tick < TICKS.length) {
				TICKS[tick++] = (System.nanoTime() - began) / 1e6;
			}
		});
	}

	@GameTest(structure = TestHouse.YARD, environment = "vailor_household_test:crowd", padding = TestHouse.APART, skyAccess = true, maxTicks = SETTLING + BUSY + QUIET + 400)
	public void twentyElvesFitInATick(GameTestHelper helper) {
		TestHouse t = new TestHouse(helper);
		helper.setBlock(StockGameTest.BENCH, Blocks.CRAFTING_TABLE);
		FarmGameTest.sow(helper, new BlockPos(3, 0, 20), new BlockPos(28, 0, 28), Blocks.WHEAT, 7);
		BlockPos store = new BlockPos(16, 1, 18);
		t.chest(store);
		List<Elf> all = new ArrayList<>();
		for (int i = 0; i < 20; i++) {
			all.add(t.elf(t.nook(new BlockPos(1 + i % 10 * 3, 1, i < 10 ? 1 : 7))));
		}
		for (int i = 0; i < 20; i++) {
			int x = 2 + i % 5 * 6;
			BlockPos chest = new BlockPos(x, 1, 10 + i / 5 * 2), other = chest.east(3);
			Elf elf = all.get(i);
			switch (i % 4) {
				case 0 -> t.give(elf, top(new BlockPos(3, 0, 20)), top(new BlockPos(28, 0, 28)), top(store));
				case 1 -> {
					t.chest(chest, some(Items.RAW_IRON, 64), some(Items.COAL, 20));
					helper.setBlock(other, Blocks.FURNACE);
					t.give(elf, top(chest), top(other));
				}
				case 2 -> {
					t.chest(chest, some(Items.BIRCH_LOG, 64), some(Items.COAL, 64));
					t.give(elf, top(TestHouse.NOOK), top(chest));
					t.give(elf, StockGameTest.order(t, 999, null, Items.COAL, null, null, Items.STICK));
					t.give(elf, StockGameTest.order(t, 32, null, Items.OAK_PLANKS, null, null, Items.OAK_PLANKS));
					t.give(elf, StockGameTest.order(t, 32, null, Items.BIRCH_LOG));
				}
				default -> {
					t.chest(chest, some(Items.STONE, 64), some(Items.DIRT, 64), some(Items.SAND, 64), some(Items.GRAVEL, 64));
					t.chest(other);
					t.give(elf, top(chest), top(other));
				}
			}
		}
		t.after(20, () -> tick = 0);
		t.after(20 + SETTLING + BUSY, () -> all.forEach(Elf::discard));
		t.after(20 + SETTLING + BUSY + QUIET, () -> {
			double with = usual(SETTLING, SETTLING + BUSY), without = usual(SETTLING + BUSY + 100, SETTLING + BUSY + QUIET);
			System.out.printf("COMPLETE Twenty elves cost %.2f ms a tick: %.2f with them and %.2f without%n", with - without, with, without);
			helper.assertTrue(with - without < BUDGET, "twenty elves cost " + (with - without) + " ms a tick");
			t.finish();
		});
	}

	/** The mean without the worst twentieth, which are the machine's own pauses. */
	private static double usual(int from, int to) {
		double[] sorted = Arrays.stream(TICKS, from, to).sorted().toArray();
		return Arrays.stream(sorted, 0, sorted.length * 19 / 20).average().orElseThrow();
	}
}
