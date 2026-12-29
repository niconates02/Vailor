package com.vailor.kingdom.gametest;

import static com.vailor.kingdom.gametest.TestTown.APART;
import static com.vailor.kingdom.gametest.TestTown.FIELD;
import static com.vailor.kingdom.gametest.TestTown.about;

import com.vailor.kingdom.KingdomMod;
import com.vailor.kingdom.domain.person.Memory;
import com.vailor.kingdom.domain.realm.Decree;
import com.vailor.kingdom.domain.realm.Feasts;
import com.vailor.kingdom.infrastructure.person.Settler;
import com.vailor.kingdom.infrastructure.realm.Feasting;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;

/** A small town left to itself for some days. Slow, so it is one test that checks everything that only shows with time. */
public final class DaysGameTest {
	private static final int DAY = 24000;
	private static final int DAYS = 3;
	private static final int PEOPLE = 16;
	/** Two farms just feed them all. What a feast takes, and a tenth for the ruler, has to come from somewhere. */
	private static final int FOR_THE_FEAST = 32;

	/** Every item there is at any time was there at the start, or is in the ledger. Nobody starves on the way. */
	@GameTest(structure = FIELD, environment = "vailor_kingdom_test:days", padding = APART, skyAccess = true, maxTicks = DAYS * DAY + 1200)
	public void nothingIsCreatedOrLostInThreeDays(GameTestHelper helper) {
		TestTown t = TestTown.found(helper);
		t.home(2, 2, 5);
		t.home(11, 2, 5);
		t.farm(2, 34);
		t.farm(14, 34);
		t.workplace("storehouse", 26, 9, Blocks.BARREL, Blocks.BARREL, Blocks.BARREL);
		t.workplace("bakery", 2, 14, Blocks.BARREL, Blocks.CRAFTING_TABLE);
		t.workplace("kitchen", 10, 14, Blocks.BARREL, Blocks.SMOKER, Blocks.CRAFTING_TABLE);
		t.workplace("smithy", 34, 9, Blocks.BARREL, Blocks.FURNACE, Blocks.CRAFTING_TABLE, Blocks.ANVIL);
		t.plot("lumber_yard", 38, 34);
		GatherGameTest.oak(t, 40, 36);
		GatherGameTest.oak(t, 44, 40);
		t.plot("pasture", 36, 20);
		GatherGameTest.fence(helper, 36, 20);
		for (int i = 0; i < 3; i++) {
			helper.spawn(EntityTypes.SHEEP, new BlockPos(38 + i, 1, 23)).setBaby(false);
		}
		t.barracks(26, 33, 3);
		t.put(new BlockPos(31, 1, 34), new ItemStack(Items.IRON_SWORD), new ItemStack(Items.STONE_SWORD), new ItemStack(Items.SHIELD), new ItemStack(Items.IRON_CHESTPLATE),
				new ItemStack(Items.LEATHER_CHESTPLATE), new ItemStack(Items.BOW), new ItemStack(Items.ARROW, 40));
		t.tower(20, 16);
		t.throneHall(30, 2);
		BlockPos store = new BlockPos(27, 1, 10);
		t.put(store, new ItemStack(Items.WHEAT, 64), new ItemStack(Items.WHEAT, 64), new ItemStack(Items.WHEAT, 64), new ItemStack(Items.RAW_IRON, 40), new ItemStack(Items.COAL, 16), new ItemStack(Items.BEEF, 40),
				new ItemStack(Items.STONE_AXE), new ItemStack(Items.OAK_LOG, 8), new ItemStack(Items.SHEARS), new ItemStack(Items.BREAD, FOR_THE_FEAST));
		t.ready(() -> {
			for (int i = 0; i < PEOPLE; i++) {
				t.settle(new BlockPos(14 + i % 10 * 2, 1, 27 + i / 10), i % 2 == 0 ? "hard_working" : "kind");
			}
			Map<String, Integer> before = t.goods();
			int[] awayFor = new int[1];
			t.town.realm().decrees().proclaim(Decree.TAXES);
			t.town.realm().decrees().proclaim(Decree.SHARED_MEALS);
			// They are still eating when everyone leaves the world and comes back.
			t.after(4000, () -> helper.assertTrue(Feasting.call(t.level(), t.town).isEmpty(), "no feast"));
			t.after(4000 + Feasts.LASTS + 100, () -> helper.assertTrue(t.town.realm().subjects().stream()
					.filter(who -> who.memories().strongest(Memory.Kind.FEASTED).isPresent()).count() >= PEOPLE - 4, "hardly anyone was at the feast"));
			var made = new TreeMap<String, Integer>();
			for (int day = 0; day < DAYS; day++) {
				// In the middle of the working day, when most hands are full, everyone leaves the world and comes back.
				t.after(day * DAY + 14000, () -> t.monster(EntityTypes.HUSK, new BlockPos(36, 1, 45)));
				t.after(day * DAY + 5000, () -> reload(helper, t));
			}
			t.each(() -> {
				boolean away = t.town.bodies().size() < PEOPLE;
				awayFor[0] = away ? awayFor[0] + 1 : 0;
				helper.assertTrue(awayFor[0] < 20, "someone is gone");
				if (!away && helper.getTick() % 20 == 0) {
					t.mustAddUp(before);
					// The most of each on any one day. Days in the books do not begin with the test.
					t.town.realm().ledger().today().made().forEach((item, count) -> made.merge(item, count, Math::max));
				}
			});
			t.after(DAYS * DAY, () -> {
				List<String> people = t.town.bodies().stream().map(who -> who.postWorn() + " " + about(who) + " " + who.snag()).toList();
				KingdomMod.LOGGER.info("Three days: made at most {} in one of them, now {}", made, t.goods());
				helper.assertValueEqual(t.town.bodies().size(), PEOPLE, "people left");
				helper.assertTrue(t.town.realm().subjects().stream().mapToInt(who -> who.service().beaten()).sum() > 0, "nobody fought; " + people);
				helper.assertTrue(t.town.realm().ledger().balance().getOrDefault("minecraft:arrow", 0) < 0 || t.town.bodies().stream().anyMatch(who -> !who.arms().isEmpty()), "no arms were used; " + people);
				var hall = helper.getBlockEntity(TestTown.treasury(30, 2), BarrelBlockEntity.class);
				var paid = new ArrayList<ItemStack>();
				hall.forEach(paid::add);
				paid.removeIf(ItemStack::isEmpty);
				KingdomMod.LOGGER.info("Three days: paid in taxes {}", paid);
				helper.assertFalse(hall.isEmpty(), "nobody paid taxes");
				for (String item : List.of("bread", "wheat", "cooked_beef", "iron_ingot", "oak_log", "white_wool", "iron_axe")) {
					helper.assertTrue(made.containsKey("minecraft:" + item), "no " + item + " was made, only " + made + "; " + people);
				}
				t.town.realm().subjects().forEach(who -> helper.assertTrue(who.needs().food() > 0.1, "someone starves, hunger " + t.town.realm().subjects().stream().map(one -> String.format("%.2f", one.needs().food())).toList() + " " + t.goods() + "; " + people));
				t.finish();
			});
		});
	}

	/** Between two counts, since goods in the hands of someone who is not loaded cannot be seen. */
	private static void reload(GameTestHelper helper, TestTown t) {
		List<CompoundTag> saved = List.copyOf(t.town.bodies()).stream().map(body -> {
			CompoundTag tag = TestTown.save(helper, body);
			body.remove(Entity.RemovalReason.UNLOADED_TO_CHUNK);
			return tag;
		}).toList();
		t.after(8, () -> saved.forEach(tag -> {
			Settler back = TestTown.load(helper, tag);
			helper.assertTrue(helper.getLevel().addFreshEntity(back), "someone could not come back");
		}));
	}
}
