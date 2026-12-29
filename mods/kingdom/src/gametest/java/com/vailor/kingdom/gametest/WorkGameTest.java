package com.vailor.kingdom.gametest;

import com.vailor.kingdom.infrastructure.ui.Texts;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import static com.vailor.kingdom.gametest.TestTown.APART;
import static com.vailor.kingdom.gametest.TestTown.DAY;
import static com.vailor.kingdom.gametest.TestTown.FIELD;
import static com.vailor.kingdom.gametest.TestTown.about;

import com.vailor.kingdom.domain.building.Building;
import com.vailor.kingdom.domain.mind.Reason;
import com.vailor.kingdom.domain.person.Needs;
import com.vailor.kingdom.infrastructure.KingdomContent;
import com.vailor.kingdom.infrastructure.person.Settler;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Goods on their way from where they grow to where they are eaten, and the people who move and make them. */
public final class WorkGameTest {
	/** Sowing later from the chest would hide it if this were left out, so it looks at the very moment of the harvest. */
	@GameTest(structure = FIELD, environment = DAY, padding = APART, skyAccess = true, maxTicks = 1340)
	public void aReapedPlantIsSownAgainAtOnce(GameTestHelper helper) {
		TestTown t = TestTown.found(helper);
		t.farm(30, 14);
		t.ready(() -> {
			Settler farmer = t.settle(new BlockPos(28, 1, 18), "hard_working");
			Map<String, Integer> before = t.goods();
			Set<BlockPos> ripe = new HashSet<>();
			BlockPos.betweenClosed(32, 1, 16, 36, 1, 19).forEach(pos -> ripe.add(pos.immutable()));
			int[] reaped = new int[1];
			t.each(() -> {
				for (BlockPos pos : List.copyOf(ripe)) {
					BlockState now = helper.getBlockState(pos);
					if (now.is(Blocks.WHEAT) && now.getValue(CropBlock.AGE) == 7) {
						continue;
					}
					helper.assertTrue(now.is(Blocks.WHEAT), "reaped at " + pos + " and left bare");
					ripe.remove(pos);
					reaped[0]++;
				}
				t.mustAddUp(before);
				if (reaped[0] >= 8) {
					t.finish();
				}
			});
			t.after(1290, () -> helper.fail("only " + reaped[0] + " reaped, " + about(farmer)));
		});
	}

	/** Goods lie wherever the last ones left room, not always in the first place of a chest. */
	@GameTest(structure = FIELD, environment = "vailor_kingdom_test:days", padding = APART, skyAccess = true, maxTicks = 2600)
	public void theHaulerFindsGoodsBehindAnEmptyPlace(GameTestHelper helper) {
		TestTown t = TestTown.found(helper);
		t.farm(30, 14);
		t.workplace("storehouse", 14, 14, Blocks.BARREL, Blocks.BARREL, Blocks.BARREL);
		BlockPos barrel = TestTown.barrel(30, 14);
		helper.getBlockEntity(barrel, BarrelBlockEntity.class).setItem(5, new ItemStack(Items.WHEAT_SEEDS, 64));
		helper.getBlockEntity(barrel, BarrelBlockEntity.class).setItem(9, new ItemStack(Items.WHEAT_SEEDS, 20));
		t.ready(() -> {
			Settler hauler = t.settle(new BlockPos(24, 1, 20), "brisk");
			hauler.subject().orElseThrow().takeUp(null);
			assign(t, hauler, "hauler");
			t.until(1500, () -> {
				int brought = 0;
				for (int i = 0; i < 3; i++) {
					brought += t.count(new BlockPos(15 + i, 1, 15), Items.WHEAT_SEEDS);
				}
				helper.assertTrue(brought >= 20, "brought " + brought + " seeds, " + about(hauler) + " " + hauler.snag());
				helper.assertTrue(t.count(barrel, Items.WHEAT_SEEDS) >= 16, "left nothing to sow with");
				t.finish();
			});
		});
	}

	/** Wheat from the farm, by way of the baker and the hauler, to the storehouse, and into someone's mouth. */
	// From seven in the morning: the baker goes home at two.
	@GameTest(structure = FIELD, environment = "vailor_kingdom_test:days", padding = APART, skyAccess = true, maxTicks = 7000)
	public void breadGoesFromFieldToTable(GameTestHelper helper) {
		TestTown t = TestTown.found(helper);
		t.farm(30, 14);
		t.workplace("bakery", 14, 6, Blocks.BARREL, Blocks.CRAFTING_TABLE);
		t.workplace("storehouse", 4, 14, Blocks.BARREL, Blocks.BARREL, Blocks.BARREL);
		t.ready(() -> {
			List<Settler> people = List.of(t.settle(new BlockPos(26, 1, 18), "early_riser", "loves_rain"), t.settle(new BlockPos(20, 1, 16), "gluttonous"),
					t.settle(new BlockPos(14, 1, 18), "brisk", "restless"));
			// Excused, or the town would find them something as soon as the first has a post.
			people.forEach(who -> who.subject().orElseThrow().excuse());
			assign(t, people.get(0), "farmer");
			assign(t, people.get(1), "baker");
			assign(t, people.get(2), "hauler");
			Map<String, Integer> before = t.goods();
			boolean[] hungry = new boolean[1];
			t.each(() -> {
				t.mustAddUp(before);
				int bread = 0;
				for (int i = 0; i < 3; i++) {
					bread += t.count(new BlockPos(5 + i, 1, 15), Items.BREAD);
				}
				if (bread >= 2 && !hungry[0]) {
					hungry[0] = true;
					var eater = people.get(0).subject().orElseThrow();
					while (eater.eatProvisions()) {
						// Nothing left in their pockets.
					}
					eater.setNeeds(new Needs(0.1, 0.9, 0.9, 1, 0.9));
					t.town.realm().buildings().forEach(building -> t.town.survey(t.level(), building));
					people.get(0).reconsider();
				}
				if (hungry[0] && t.town.realm().ledger().balance().getOrDefault("minecraft:bread", 0) < made(t, "minecraft:bread")) {
					t.finish();
				}
			});
			t.after(6800, () -> helper.fail("goods " + t.goods() + ", " + people.stream().map(who -> about(who) + " " + who.snag()).toList()));
		});
	}

	/** Nobody should have to guess why a baker sits about. */
	@GameTest(structure = FIELD, environment = DAY, padding = APART, skyAccess = true, maxTicks = 1500)
	public void aBakerWithBreadEnoughSaysHowMuch(GameTestHelper helper) {
		TestTown t = TestTown.found(helper);
		t.workplace("bakery", 20, 10, Blocks.BARREL, Blocks.CRAFTING_TABLE);
		t.put(new BlockPos(21, 1, 11), new ItemStack(Items.BREAD, 40), new ItemStack(Items.WHEAT, 30));
		t.ready(() -> {
			Settler baker = t.settle(new BlockPos(24, 1, 20), "hard_working");
			t.until(1400, () -> {
				helper.assertTrue(baker.decision().notWorking() == Reason.ENOUGH_MADE, "not idle: " + about(baker) + " " + baker.snag());
				String said = Texts.notWorking(baker.decision().notWorking(), baker.snag()).getString();
				helper.assertTrue(said.matches(".*(39|40) .*24.*"), "it says " + said);
				t.finish();
			});
		});
	}

	static int made(TestTown t, String item) {
		var ledger = t.town.realm().ledger();
		return ledger.today().made().getOrDefault(item, 0) + ledger.yesterday().made().getOrDefault(item, 0);
	}

	static void assign(TestTown t, Settler who, String post) {
		for (Building building : t.town.realm().buildings()) {
			t.command("realm person " + who.subjectId() + " post " + building.id() + " " + post);
		}
		var job = who.subject().orElseThrow().job();
		t.helper.assertTrue(job != null && job.post().equals(post), "could not be made a " + post + ", is " + job);
	}

	@GameTest(structure = FIELD, environment = DAY, padding = APART, skyAccess = true, maxTicks = 2400)
	public void theSmithSmeltsAndMendsAndKeepsWhatIsAsked(GameTestHelper helper) {
		TestTown t = TestTown.found(helper);
		t.workplace("smithy", 20, 10, Blocks.BARREL, Blocks.FURNACE, Blocks.CRAFTING_TABLE, Blocks.ANVIL);
		BlockPos barrel = new BlockPos(21, 1, 11);
		ItemStack worn = new ItemStack(Items.IRON_AXE);
		worn.setDamageValue(200);
		t.put(barrel, new ItemStack(Items.RAW_IRON, 20), new ItemStack(Items.COAL, 10), worn);
		t.ready(() -> {
			t.command("realm keep minecraft:coal 6");
			Settler smith = t.settle(new BlockPos(24, 1, 20), "hard_working");
			Map<String, Integer> before = t.goods();
			t.each(() -> {
				t.mustAddUp(before);
				helper.assertTrue(t.count(barrel, Items.COAL) >= 6, "took coal that was to be kept");
			});
			t.until(2300, () -> {
				helper.assertTrue(t.count(barrel, Items.IRON_INGOT) >= 4, "ingots: " + t.count(barrel, Items.IRON_INGOT) + ", " + about(smith) + " " + smith.snag());
				var chest = helper.getBlockEntity(barrel, BarrelBlockEntity.class);
				helper.assertTrue(chest.hasAnyMatching(stack -> stack.is(Items.IRON_AXE) && stack.getDamageValue() < 70), "the axe was not mended");
				t.finish();
			});
		});
	}

	@GameTest(structure = FIELD, environment = DAY, padding = APART, skyAccess = true, maxTicks = 1800)
	public void theCookCooks(GameTestHelper helper) {
		TestTown t = TestTown.found(helper);
		t.workplace("kitchen", 20, 10, Blocks.BARREL, Blocks.SMOKER, Blocks.CRAFTING_TABLE);
		BlockPos barrel = new BlockPos(21, 1, 11);
		t.put(barrel, new ItemStack(Items.BEEF, 5), new ItemStack(Items.COAL, 3), new ItemStack(Items.BOWL, 2), new ItemStack(Items.BEETROOT, 12));
		t.ready(() -> {
			Settler cook = t.settle(new BlockPos(24, 1, 20), "gluttonous");
			Map<String, Integer> before = t.goods();
			t.each(() -> t.mustAddUp(before));
			t.until(1700, () -> {
				helper.assertTrue(t.count(barrel, Items.COOKED_BEEF) >= 5 && t.count(barrel, Items.BEETROOT_SOUP) >= 2,
						"in the barrel " + t.goods() + ", " + about(cook) + " " + cook.snag());
				t.finish();
			});
		});
	}

	/** Closed with the book while sneaking, a chest is left alone, though it is the only one with wheat. Opened again, it is used. */
	@GameTest(structure = FIELD, environment = DAY, padding = APART, skyAccess = true, maxTicks = 2400)
	public void aPrivateChestIsLeftAlone(GameTestHelper helper) {
		TestTown t = TestTown.found(helper);
		t.workplace("bakery", 20, 10, Blocks.BARREL, Blocks.CRAFTING_TABLE, Blocks.AIR, Blocks.BARREL);
		BlockPos own = new BlockPos(24, 1, 11);
		t.put(own, new ItemStack(Items.WHEAT, 30), new ItemStack(Items.BREAD, 5));
		t.ready(() -> {
			var inside = helper.absoluteVec(new Vec3(23.5, 1, 12.5));
			t.ruler.teleportTo(inside.x, inside.y, inside.z);
			t.ruler.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(KingdomContent.REALM_BOOK));
			t.ruler.setShiftKeyDown(true);
			t.rulerUses(own);
			helper.assertValueEqual(t.town.realm().privateChests().size(), 1, "private chests");
			Settler baker = t.settle(new BlockPos(22, 1, 20), "gluttonous");
			baker.subject().orElseThrow().setNeeds(new Needs(0.2, 0.9, 0.9, 1, 0.9));
			t.after(900, () -> {
				helper.assertTrue(t.count(own, Items.WHEAT) == 30 && t.count(own, Items.BREAD) == 5, "someone was at the private chest");
				helper.assertTrue(baker.snag() != null && baker.snag().why() == Reason.NO_MATERIALS, "the baker does not say what is missing: " + baker.snag());
				t.rulerUses(own);
				t.until(1200, () -> {
					helper.assertTrue(t.count(own, Items.WHEAT) < 30, "the shared chest is not used, " + about(baker) + " " + baker.snag());
					t.finish();
				});
			});
		});
	}

	/** With nowhere to put the harvest, they keep hold of it and say so. */
	@GameTest(structure = FIELD, environment = DAY, padding = APART, skyAccess = true, maxTicks = 2400)
	public void nobodyDropsGoodsWhenTheStoreIsFull(GameTestHelper helper) {
		TestTown t = TestTown.found(helper);
		t.farm(30, 14);
		BlockPos barrel = TestTown.barrel(30, 14);
		for (int i = 0; i < 26; i++) {
			t.put(barrel, new ItemStack(Items.STONE, 64));
		}
		// Room for a little of the harvest, so that the rest of a load is left over.
		t.put(barrel, new ItemStack(Items.WHEAT, 62));
		t.ready(() -> {
			Settler farmer = t.settle(new BlockPos(28, 1, 18), "hard_working");
			Map<String, Integer> before = t.goods();
			t.each(() -> t.mustAddUp(before));
			t.until(2300, () -> {
				helper.assertTrue(farmer.snag() != null && farmer.snag().why() == Reason.STORE_FULL, "no word of the full store: " + farmer.snag() + " " + about(farmer));
				helper.assertFalse(farmer.carried().isEmpty(), "the harvest is not in their hands");
				helper.assertEntityNotPresent(EntityTypes.ITEM);
				t.finish();
			});
		});
	}
}
