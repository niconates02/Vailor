package com.vailor.household.gametest;

import static com.vailor.household.gametest.TestHouse.some;
import static com.vailor.household.gametest.TestHouse.top;

import com.vailor.household.domain.chore.Filter;
import com.vailor.household.domain.chore.Snag;
import com.vailor.household.gametest.TestHouse.Click;
import com.vailor.household.infrastructure.elf.Elf;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ContainerStorage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** From one container to another, and not one item lost on the way. */
public final class CarryGameTest {
	private static final BlockPos FROM = new BlockPos(8, 1, 14);
	private static final BlockPos TO = new BlockPos(22, 1, 14);

	@GameTest(structure = TestHouse.YARD, environment = TestHouse.NIGHT, padding = TestHouse.APART, skyAccess = true, maxTicks = 1500)
	public void itBringsWhatTheSlipNamesAndNoMore(GameTestHelper helper) {
		TestHouse t = new TestHouse(helper);
		t.chest(FROM, some(Items.OAK_LOG, 50), some(Items.DIRT, 30), some(Items.OAK_LOG, 50));
		t.chest(TO, some(Items.OAK_LOG, 5));
		BlockPos notNamed = FROM.east();
		t.chest(notNamed, some(Items.OAK_LOG, 64));
		Elf elf = t.elf();
		t.give(elf, t.slip(chore -> chore.with(new Filter(List.of("minecraft:oak_log"), false)).withLimits(20, 80), top(FROM), top(TO)));
		t.nothingIsLost();
		t.each(() -> {
			helper.assertTrue(t.count(FROM, Items.OAK_LOG) >= 20, "it left too few");
			helper.assertTrue(t.count(TO, Items.OAK_LOG) <= 80, "it brought too many");
			t.mustHold(FROM, Items.DIRT, 30);
			t.mustHold(notNamed, Items.OAK_LOG, 64);
		});
		t.until(1200, () -> t.mustHold(TO, Items.OAK_LOG, 80), () -> t.after(200, () -> {
			helper.assertValueEqual(elf.duties().getFirst().snag().why(), Snag.Why.ENOUGH, "what it says");
			helper.assertTrue(elf.bag().isEmpty(), "it still holds " + elf.bag().loads());
			t.nothingOnTheGround();
			t.finish();
		}));
	}

	/** Shown at the side, a furnace takes fuel; shown from above, things to cook; and what is done comes out. */
	@GameTest(structure = TestHouse.YARD, environment = TestHouse.NIGHT, padding = TestHouse.APART, skyAccess = true, maxTicks = 2600)
	public void itKnowsTheSidesOfAFurnace(GameTestHelper helper) {
		TestHouse t = new TestHouse(helper);
		BlockPos furnace = new BlockPos(15, 1, 16);
		BlockPos coal = new BlockPos(11, 1, 18), iron = new BlockPos(19, 1, 18);
		helper.setBlock(furnace, Blocks.FURNACE);
		t.chest(coal, some(Items.COAL, 4));
		t.chest(iron, some(Items.BONE, 9), some(Items.RAW_IRON, 6));
		t.chest(TO);
		Elf elf = t.elf();
		// The first place shown is where it comes from, and a furnace after a chest means to tend it. Carrying into one is written with the sides alone.
		t.give(elf, t.slip(chore -> TestHouse.carryTo(chore, helper.absolutePos(furnace), Direction.NORTH), top(coal)));
		t.give(elf, t.slip(chore -> TestHouse.carryTo(chore, helper.absolutePos(furnace), Direction.UP), top(iron)));
		t.give(elf, new Click(furnace, Direction.SOUTH), top(TO));
		t.each(() -> {
			helper.assertTrue(!t.container(furnace).getItem(0).is(Items.BONE) && !t.container(furnace).getItem(1).is(Items.BONE), "bones went in");
			int all = t.goods().getOrDefault("raw_iron", 0) + t.goods().getOrDefault("iron_ingot", 0);
			helper.assertValueEqual(all, 6, "iron");
		});
		// The furnace is empty then, and would take anything.
		t.until(2000, () -> t.mustHold(TO, Items.IRON_INGOT, 6), () -> t.after(300, t::finish));
	}

	@GameTest(structure = TestHouse.YARD, environment = TestHouse.NIGHT, padding = TestHouse.APART, skyAccess = true, maxTicks = 1400)
	public void aFullChestIsNoReasonToDropAnything(GameTestHelper helper) {
		TestHouse t = new TestHouse(helper);
		t.chest(FROM, some(Items.STONE, 64));
		Container to = t.chest(TO);
		for (int slot = 0; slot < to.getContainerSize(); slot++) {
			to.setItem(slot, some(Items.DIRT, 64));
		}
		to.setItem(0, some(Items.STONE, 60));
		Elf elf = t.elf();
		t.give(elf, top(FROM), top(TO));
		var before = t.goods();
		boolean[] watching = {true};
		t.each(() -> {
			if (watching[0]) {
				helper.assertValueEqual(t.goods(), before, "goods");
				t.nothingOnTheGround();
			}
		});
		t.until(500, () -> t.mustHold(TO, Items.STONE, 64), () -> t.until(300, () -> {
			Snag snag = elf.snag();
			helper.assertTrue(snag != null && snag.why() == Snag.Why.FULL, "it says " + snag);
			t.mustHold(FROM, Items.STONE, 60);
		}, () -> {
			watching[0] = false;
			to.setItem(5, ItemStack.EMPTY);
			t.until(500, () -> helper.assertTrue(t.count(TO, Items.STONE) > 64, "it does not go on, " + t.about(elf)), t::finish);
		}));
	}

	/** Runs one accident while the elf is on its way with something in its hands. */
	private static void accident(GameTestHelper helper, Consumer<Accident> what) {
		TestHouse t = new TestHouse(helper);
		t.chest(FROM, some(Items.GOLD_INGOT, 64), some(Items.DIAMOND, 11));
		t.chest(TO);
		Elf elf = t.elf();
		t.give(elf, top(FROM), top(TO));
		t.nothingIsLost();
		t.until(300, () -> helper.assertTrue(!elf.bag().isEmpty(), "it took nothing, " + t.about(elf)), () -> t.after(12, () -> {
			helper.assertTrue(!elf.bag().isEmpty(), "too late");
			what.accept(new Accident(t, elf));
		}));
	}

	private record Accident(TestHouse t, Elf elf) {
	}

	@GameTest(structure = TestHouse.YARD, environment = TestHouse.NIGHT, padding = TestHouse.APART, skyAccess = true, maxTicks = 1400)
	public void nothingIsLostWhenTheTargetIsBroken(GameTestHelper helper) {
		accident(helper, now -> {
			helper.destroyBlock(TO);
			now.t.until(600, () -> {
				helper.assertTrue(now.elf.bag().isEmpty(), "it keeps the goods, " + now.t.about(now.elf));
				now.t.mustHold(FROM, Items.GOLD_INGOT, 64);
				helper.assertValueEqual(now.elf.duties().getFirst().snag().why(), Snag.Why.GONE, "what it says");
			}, now.t::finish);
		});
	}

	@GameTest(structure = TestHouse.YARD, environment = TestHouse.NIGHT, padding = TestHouse.APART, skyAccess = true, maxTicks = 1400)
	public void nothingIsLostWhenTheTargetFillsUpOnTheWay(GameTestHelper helper) {
		TestHouse t = new TestHouse(helper);
		t.chest(FROM, some(Items.GOLD_INGOT, 64));
		Container to = t.chest(TO);
		int[] added = new int[1];
		Elf elf = t.elf();
		t.give(elf, top(FROM), top(TO));
		t.each(() -> {
			helper.assertValueEqual(t.goods().get("gold_ingot"), 64 + added[0], "gold");
			t.nothingOnTheGround();
		});
		t.until(300, () -> helper.assertTrue(!elf.bag().isEmpty(), "it took nothing, " + t.about(elf)), () -> {
			for (int slot = 0; slot < to.getContainerSize(); slot++) {
				to.setItem(slot, some(Items.DIRT, 64));
			}
			// Room for a few is left, so that some go in and the rest does not.
			to.setItem(3, some(Items.GOLD_INGOT, 60));
			added[0] = 60;
			t.until(700, () -> {
				helper.assertTrue(elf.bag().isEmpty(), "it keeps the goods, " + t.about(elf));
				t.mustHold(TO, Items.GOLD_INGOT, 64);
				t.mustHold(FROM, Items.GOLD_INGOT, 60);
				helper.assertValueEqual(elf.snag().why(), Snag.Why.FULL, "what it says");
			}, t::finish);
		});
	}

	@GameTest(structure = TestHouse.YARD, environment = TestHouse.NIGHT, padding = TestHouse.APART, skyAccess = true, maxTicks = 1400)
	public void nothingIsLostWhenBothChestsAreBroken(GameTestHelper helper) {
		accident(helper, now -> {
			helper.destroyBlock(TO);
			helper.destroyBlock(FROM);
			now.t.after(400, () -> {
				helper.assertTrue(!now.elf.bag().isEmpty(), "it threw the goods away");
				helper.assertTrue(now.elf.snag() != null && now.elf.snag().why().isTrouble(), "it does not say why");
				now.t.finish();
			});
		});
	}

	@GameTest(structure = TestHouse.YARD, environment = TestHouse.NIGHT, padding = TestHouse.APART, skyAccess = true, maxTicks = 1400)
	public void nothingIsLostWhenTheSlipIsTakenAway(GameTestHelper helper) {
		accident(helper, now -> {
			now.t.owner.getInventory().add(now.elf.slips().removeItem(0, 1));
			now.t.until(600, () -> {
				helper.assertTrue(now.elf.bag().isEmpty(), "it keeps the goods, " + now.t.about(now.elf));
				now.t.mustHold(FROM, Items.GOLD_INGOT, 64);
			}, now.t::finish);
		});
	}

	@GameTest(structure = TestHouse.YARD, environment = TestHouse.NIGHT, padding = TestHouse.APART, skyAccess = true, maxTicks = 1700)
	public void nothingIsLostWhenItIsSavedOnTheWay(GameTestHelper helper) {
		accident(helper, now -> {
			Elf again = now.t.reload(now.elf);
			helper.assertTrue(!again.bag().isEmpty(), "its bag was not saved");
			now.t.until(1200, () -> {
				now.t.mustHold(TO, Items.GOLD_INGOT, 64);
				now.t.mustHold(TO, Items.DIAMOND, 11);
			}, now.t::finish);
		});
	}

	@GameTest(structure = TestHouse.YARD, environment = TestHouse.NIGHT, padding = TestHouse.APART, skyAccess = true, maxTicks = 1400)
	public void nothingIsLostWhenItIsKilledOnTheWay(GameTestHelper helper) {
		accident(helper, now -> {
			now.elf.kill(now.t.level());
			now.t.after(40, now.t::finish);
		});
	}

	@GameTest(structure = TestHouse.YARD, environment = TestHouse.NIGHT, padding = TestHouse.APART, skyAccess = true, maxTicks = 1400)
	public void nothingIsLostWhenItsHouseholderTakesItFromTheBag(GameTestHelper helper) {
		accident(helper, now -> {
			var at = now.elf.position();
			now.t.owner.teleportTo(at.x + 1, at.y, at.z);
			now.t.use(now.elf, now.t.owner);
			now.t.owner.containerMenu.clicked(Elf.SLIPS, 0, ContainerInput.QUICK_MOVE, now.t.owner);
			helper.assertTrue(now.elf.bag().isEmpty(), "the bag cannot be emptied");
			now.t.owner.closeContainer();
			now.t.until(700, () -> now.t.mustHold(TO, Items.DIAMOND, 11), now.t::finish);
		});
	}

	/** Where no feet can go, it steps through the air, if it was given a chore there. Elsewhere it never goes. */
	@GameTest(structure = TestHouse.YARD, environment = TestHouse.NIGHT, padding = TestHouse.APART, skyAccess = true, maxTicks = 1500)
	public void itStepsThroughTheAirIntoASealedRoomItHasAChoreIn(GameTestHelper helper) {
		TestHouse t = new TestHouse(helper);
		for (int x : new int[] {4, 22}) {
			for (BlockPos pos : BlockPos.betweenClosed(x, 1, 20, x + 4, 4, 24)) {
				boolean inside = pos.getX() > x && pos.getX() < x + 4 && pos.getZ() > 20 && pos.getZ() < 24 && pos.getY() < 4;
				helper.setBlock(pos, inside ? Blocks.AIR : Blocks.STONE);
			}
		}
		BlockPos sealed = new BlockPos(5, 1, 21);
		t.chest(FROM, some(Items.EMERALD, 10));
		t.chest(sealed);
		Elf elf = t.elf();
		t.give(elf, top(FROM), top(sealed));
		boolean[] trembled = new boolean[1];
		t.nothingIsLost();
		t.each(() -> {
			trembled[0] |= elf.isGathering();
			BlockPos at = t.place(elf);
			helper.assertTrue(at.getX() <= 22 || at.getZ() <= 20, "it is in a room nobody showed it");
		});
		t.until(1200, () -> t.mustHold(sealed, Items.EMERALD, 10), () -> t.until(200, () ->
				helper.assertTrue(t.place(elf).getZ() < 20, "it did not come out again, " + t.about(elf)), () -> {
			helper.assertTrue(trembled[0], "it took no time over it");
			t.finish();
		}));
	}

	@GameTest(structure = TestHouse.YARD, environment = TestHouse.NIGHT, padding = TestHouse.APART, skyAccess = true, maxTicks = 500)
	public void aLockedChestStaysShut(GameTestHelper helper) {
		TestHouse t = new TestHouse(helper);
		Container from = t.chest(FROM, some(Items.EMERALD, 10));
		t.chest(TO);
		Elf elf = t.elf();
		t.give(elf, top(FROM), top(TO));
		TestHouse.lock(t.level(), helper.absolutePos(FROM));
		t.after(400, () -> {
			helper.assertValueEqual(from.countItem(Items.EMERALD), 10, "emeralds");
			helper.assertValueEqual(elf.snag().why(), Snag.Why.LOCKED, "what it says");
			t.finish();
		});
	}

	private static final Map<BlockPos, SimpleContainer> ODD = new HashMap<>();
	private static boolean registered;

	/** A block no mod here knows, which only speaks the common language for moving items. */
	@GameTest(structure = TestHouse.YARD, environment = TestHouse.NIGHT, padding = TestHouse.APART, skyAccess = true, maxTicks = 1100)
	public void itUsesWhateverMovesItemsTheCommonWay(GameTestHelper helper) {
		Block odd = Blocks.LODESTONE;
		if (!registered) {
			registered = true;
			ItemStorage.SIDED.registerForBlocks((level, pos, state, entity, side) -> ODD.containsKey(pos) ? ContainerStorage.of(ODD.get(pos), side) : null, odd);
		}
		TestHouse t = new TestHouse(helper);
		helper.setBlock(FROM, odd);
		helper.setBlock(TO, odd);
		var from = new SimpleContainer(some(Items.APPLE, 30));
		var to = new SimpleContainer(3);
		ODD.put(helper.absolutePos(FROM), from);
		ODD.put(helper.absolutePos(TO), to);
		Elf elf = t.elf();
		t.give(elf, top(FROM), top(TO));
		t.each(() -> helper.assertValueEqual(from.countItem(Items.APPLE) + to.countItem(Items.APPLE) + elf.bag().countItem(Items.APPLE), 30, "apples"));
		t.until(1000, () -> helper.assertValueEqual(to.countItem(Items.APPLE), 30, "apples there"), t::finish);
	}
}
