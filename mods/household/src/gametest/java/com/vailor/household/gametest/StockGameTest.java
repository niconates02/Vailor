package com.vailor.household.gametest;

import static com.vailor.household.gametest.TestHouse.some;
import static com.vailor.household.gametest.TestHouse.top;

import com.vailor.household.domain.chore.Snag;
import com.vailor.household.infrastructure.elf.Elf;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

/** Keeps so and so many of a thing, from whatever is in the larder, by the game's own recipes. */
public final class StockGameTest {
	static final BlockPos BENCH = new BlockPos(16, 1, 12);
	private static final BlockPos LARDER = new BlockPos(13, 1, 10);
	private static final BlockPos SECOND = new BlockPos(13, 1, 12);
	private static final BlockPos STORE = new BlockPos(20, 1, 10);

	/** A slip with a recipe on it: nine items, row by row, with nothing for an empty square. */
	static ItemStack order(TestHouse t, int keep, BlockPos store, Item... grid) {
		List<String> recipe = new ArrayList<>();
		for (int i = 0; i < 9; i++) {
			recipe.add(i < grid.length && grid[i] != null ? BuiltInRegistries.ITEM.getKey(grid[i]).toString() : "");
		}
		return store == null ? t.slip(chore -> chore.withRecipe(recipe).withLimits(0, keep), top(BENCH))
				: t.slip(chore -> chore.withRecipe(recipe).withLimits(0, keep), top(BENCH), top(store));
	}

	private static TestHouse workshop(GameTestHelper helper, ItemStack... goods) {
		var t = new TestHouse(helper);
		helper.setBlock(BENCH, Blocks.CRAFTING_TABLE);
		t.chest(LARDER, goods);
		t.chest(SECOND);
		t.chest(STORE);
		return t;
	}

	/** Torches want sticks, sticks want planks, planks want logs. */
	@GameTest(structure = TestHouse.YARD, environment = TestHouse.NIGHT, padding = TestHouse.APART, skyAccess = true, maxTicks = 3000)
	public void whatIsMissingForTorchesIsMadeFirst(GameTestHelper helper) {
		TestHouse t = workshop(helper, some(Items.COAL, 20), some(Items.BIRCH_LOG, 3));
		Elf elf = t.elf();
		t.give(elf, top(TestHouse.NOOK), top(LARDER), top(SECOND));
		t.give(elf, order(t, 64, STORE, Items.COAL, null, null, Items.STICK));
		t.give(elf, order(t, 8, null, Items.OAK_PLANKS, null, null, Items.OAK_PLANKS));
		t.give(elf, order(t, 4, null, Items.BIRCH_LOG));
		t.each(() -> {
			var goods = t.goods();
			int torches = goods.getOrDefault("torch", 0);
			helper.assertValueEqual(goods.getOrDefault("coal", 0) * 4 + torches, 80, "coal, burnt into torches or not");
			helper.assertValueEqual(goods.getOrDefault("birch_log", 0) * 32 + goods.getOrDefault("birch_planks", 0) * 8 + goods.getOrDefault("stick", 0) * 4 + torches, 96, "wood in any shape");
			t.nothingOnTheGround();
		});
		t.until(2800, () -> helper.assertTrue(t.count(STORE, Items.TORCH) >= 64, t.count(STORE, Items.TORCH) + " torches, " + t.about(elf)), t::finish);
	}

	/** Three buckets go in full and come out empty. */
	@GameTest(structure = TestHouse.YARD, environment = TestHouse.NIGHT, padding = TestHouse.APART, skyAccess = true, maxTicks = 1500)
	public void bucketsComeBackFromACake(GameTestHelper helper) {
		TestHouse t = workshop(helper, some(Items.MILK_BUCKET, 1), some(Items.MILK_BUCKET, 1), some(Items.MILK_BUCKET, 1), some(Items.SUGAR, 2), some(Items.EGG, 1), some(Items.WHEAT, 3));
		Elf elf = t.elf();
		t.give(elf, top(TestHouse.NOOK), top(LARDER));
		t.give(elf, order(t, 1, STORE, Items.MILK_BUCKET, Items.MILK_BUCKET, Items.MILK_BUCKET, Items.SUGAR, Items.EGG, Items.SUGAR, Items.WHEAT, Items.WHEAT, Items.WHEAT));
		t.each(() -> helper.assertValueEqual(t.goods().getOrDefault("milk_bucket", 0) + t.goods().getOrDefault("bucket", 0), 3, "buckets"));
		t.until(1300, () -> {
			t.mustHold(STORE, Items.CAKE, 1);
			t.mustHold(LARDER, Items.BUCKET, 3);
			t.mustHold(LARDER, Items.WHEAT, 0);
		}, t::finish);
	}

	@GameTest(structure = TestHouse.YARD, environment = TestHouse.NIGHT, padding = TestHouse.APART, skyAccess = true, maxTicks = 1700)
	public void impossibleOrdersAreExplained(GameTestHelper helper) {
		TestHouse t = workshop(helper, some(Items.STICK, 5));
		Elf elf = t.elf();
		ItemStack torches = order(t, 64, STORE, Items.COAL, null, null, Items.STICK);
		t.give(elf, torches);
		t.until(200, () -> says(helper, elf, 0, Snag.Why.NO_LARDER), () -> {
			t.give(elf, top(TestHouse.NOOK), top(LARDER));
			t.until(300, () -> {
				says(helper, elf, 0, Snag.Why.LACKING);
				helper.assertValueEqual(elf.duties().getFirst().snag().item(), "minecraft:coal", "what is lacking");
			}, () -> {
				t.give(elf, order(t, 9, null, Items.COAL_BLOCK));
				t.give(elf, order(t, 1, null, Items.COAL, Items.COAL, Items.COAL, Items.COAL, Items.COAL, Items.COAL, Items.COAL, Items.COAL, Items.COAL));
				t.give(elf, order(t, 1, null, Items.STICK));
				t.until(400, () -> {
					says(helper, elf, 0, Snag.Why.GOES_ROUND);
					says(helper, elf, 2, Snag.Why.GOES_ROUND);
					says(helper, elf, 4, Snag.Why.NO_RECIPE);
				}, () -> {
					t.mustHold(LARDER, Items.STICK, 5);
					t.finish();
				});
			});
		});
	}

	private static void says(GameTestHelper helper, Elf elf, int slip, Snag.Why why) {
		Snag snag = elf.duties().get(slip).snag();
		helper.assertTrue(snag != null && snag.why() == why, "slip " + slip + " says " + snag + " and not " + why);
	}

	/** Killed between the larder and the table, or at the table: either the ingredients or what was made is there. */
	@GameTest(structure = TestHouse.YARD, environment = TestHouse.NIGHT, padding = TestHouse.APART, skyAccess = true, maxTicks = 1200)
	public void nothingIsLostWhenItIsInterruptedAtTheTable(GameTestHelper helper) {
		TestHouse t = workshop(helper, some(Items.IRON_INGOT, 64));
		Elf elf = t.elf();
		t.give(elf, top(TestHouse.NOOK), top(LARDER));
		Item iron = Items.IRON_INGOT;
		t.give(elf, order(t, 7, STORE, iron, iron, iron, iron, iron, iron, iron, iron, iron));
		t.each(() -> helper.assertValueEqual(t.goods().getOrDefault("iron_ingot", 0) + 9 * t.goods().getOrDefault("iron_block", 0), 64, "iron"));
		t.until(600, () -> helper.assertTrue(elf.bag().countItem(iron) >= 9, "it took nothing"), () -> {
			helper.setBlock(BENCH, Blocks.AIR);
			t.until(500, () -> {
				t.mustHold(LARDER, iron, 64);
				helper.assertTrue(elf.duties().get(1).snag() != null && elf.duties().get(1).snag().why() == Snag.Why.GONE, "it says " + elf.duties().get(1).snag());
			}, t::finish);
		});
	}
}
