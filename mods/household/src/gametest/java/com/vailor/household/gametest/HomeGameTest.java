package com.vailor.household.gametest;

import com.vailor.household.domain.elf.Day;
import com.vailor.household.domain.elf.Spirits;
import com.vailor.household.domain.elf.Wish;
import com.vailor.household.infrastructure.HouseholdContent;
import com.vailor.household.infrastructure.elf.Elf;
import com.vailor.household.infrastructure.elf.ElfMenu;
import com.vailor.household.infrastructure.nook.NookBlockEntity;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.clock.WorldClocks;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Living in a nook, eating, sleeping, and being somebody. */
public final class HomeGameTest {
	private static final BlockPos FROM = new BlockPos(10, 1, 12);
	private static final BlockPos TO = new BlockPos(20, 1, 12);

	@GameTest(structure = TestHouse.YARD, environment = "vailor_household_test:dawn", padding = TestHouse.APART, skyAccess = true, maxTicks = 400)
	public void supperOvernightBringsNobody(GameTestHelper helper) {
		TestHouse t = new TestHouse(helper);
		t.owner.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BREAD, 2));
		t.click(t.owner, TestHouse.top(TestHouse.NOOK));
		helper.assertTrue(t.nook().hasMeal(), "the bread did not go onto the shelf");
		t.after(60, () -> {
			t.level().getServer().clockManager().setTotalTicks(t.level().registryAccess().getOrThrow(WorldClocks.OVERWORLD), 4L * Day.LENGTH);
			t.after(120, () -> {
				helper.assertTrue(t.elves().isEmpty(), "somebody came");
				t.mustHold(TestHouse.NOOK, Items.BREAD, 2);
				t.finish();
			});
		});
	}

	@GameTest(structure = TestHouse.YARD, environment = "vailor_household_test:talk", padding = TestHouse.APART, skyAccess = true, maxTicks = 1600)
	public void neighboursTakeTurnsToTalkOfTheirRoof(GameTestHelper helper) {
		TestHouse t = new TestHouse(helper);
		List<Elf> elves = List.of(t.elf(), t.elf(t.nook(TestHouse.NOOK.offset(-3, 0, 0))), t.elf(t.nook(TestHouse.NOOK.offset(3, 0, 0))));
		for (BlockPos pos : BlockPos.betweenClosed(TestHouse.NOOK.offset(-5, 3, 0), TestHouse.NOOK.offset(5, 3, 1))) {
			helper.setBlock(pos, Blocks.AIR);
		}
		var server = t.level().getServer();
		// The test world is a desert, where it never rains.
		t.isIn("plains");
		server.setWeatherParameters(6000, 0, false, false);
		var heard = new HashSet<Elf>();
		var said = new HashSet<String>();
		var together = new int[1];
		t.each(() -> {
			List<Elf> talking = elves.stream().filter(elf -> elf.speech().isPresent()).toList();
			if (helper.getTick() < 120) {
				// A rain from before takes its time to end.
				return;
			}
			talking.forEach(elf -> said.add(((TranslatableContents) elf.speech().get().getContents()).getKey()));
			heard.addAll(talking);
			boolean over = talking.stream().anyMatch(one -> talking.stream().anyMatch(other -> other != one && other.distanceTo(one) < 6));
			together[0] = over ? together[0] + 1 : 0;
			helper.assertTrue(together[0] <= 40, "they talk at the same time");
		});
		t.until(1000, () -> {
			helper.assertTrue(heard.size() == 3, "not heard: " + elves.stream().filter(elf -> !heard.contains(elf)).map(elf -> t.about(elf) + (elf.isAsleep() ? " asleep" : "") + ", others " + elves.stream().map(other -> "%.1f %s".formatted(other.distanceTo(elf), other.speech().isPresent())).toList()).toList());
			// If all began at once they would be heard at once, and nobody would notice.
			helper.assertTrue(helper.getTick() > 420, "too soon to tell");
		}, () -> {
			helper.assertValueEqual(said, Set.of("vailor_household.trouble.no_roof"), "what is said in dry weather");
			server.setWeatherParameters(0, 6000, true, false);
			t.until(400, () -> helper.assertTrue(said.contains("vailor_household.trouble.rain"), "nobody minds the rain: " + said), () -> {
				server.setWeatherParameters(6000, 0, false, false);
				t.finish();
			});
		});
	}

	@GameTest(structure = TestHouse.YARD, environment = TestHouse.NIGHT, padding = TestHouse.APART, skyAccess = true, maxTicks = 100)
	public void aNookHasRoomForOne(GameTestHelper helper) {
		TestHouse t = new TestHouse(helper);
		Elf first = t.elf(), second = t.wild(t.nook().inside());
		second.putShacklesOn(t.owner, new ItemStack(HouseholdContent.SHACKLES));
		helper.assertTrue(!t.nook().takeIn(second) && !second.isHoused(), "two live in one nook");
		helper.assertTrue(first.isHoused() && first.getUUID().equals(t.nook().occupant()), "the first was turned out");
		t.finish();
	}

	@GameTest(structure = TestHouse.YARD, environment = TestHouse.NIGHT, padding = TestHouse.APART, skyAccess = true, maxTicks = 700)
	public void aHungryOneEatsAndLeavesTheBowl(GameTestHelper helper) {
		TestHouse t = new TestHouse(helper);
		t.nook().setItem(0, new ItemStack(Items.MUSHROOM_STEW));
		Elf elf = t.elf();
		elf.spirits(new Spirits(0.1, 1, 1));
		double slow = elf.spirits().pace();
		t.until(600, () -> {
			helper.assertTrue(elf.spirits().food() > 0.6, "still hungry, " + t.about(elf));
			helper.assertTrue(elf.spirits().pace() > slow, "supper did not help");
			helper.assertTrue(elf.bag().isEmpty(), "it still holds the bowl");
			t.mustHold(TestHouse.NOOK, Items.BOWL, 1);
			t.mustHold(TestHouse.NOOK, Items.MUSHROOM_STEW, 0);
		}, t::finish);
	}

	@GameTest(structure = TestHouse.YARD, environment = "vailor_household_test:noon", padding = TestHouse.APART, skyAccess = true, maxTicks = 3200)
	public void itNapsInItsNookAtNoonAndGetsUpAgain(GameTestHelper helper) {
		TestHouse t = new TestHouse(helper);
		Elf elf = t.elf();
		// Each has its own hour. This test is about one of the first shift.
		while (Math.floorMod(elf.getUUID().hashCode(), 3) != 0) {
			t.nook().leave(elf.getUUID());
			elf.discard();
			elf = t.elf();
		}
		Elf sleeper = elf;
		sleeper.spirits(new Spirits(1, 0.3, 1));
		t.until(500, () -> helper.assertTrue(sleeper.isAsleep(), "awake, " + t.about(sleeper)), () -> {
			helper.assertTrue(sleeper.position().distanceTo(t.nook().inside()) < 0.1, "it sleeps on the floor");
			t.until(2600, () -> helper.assertTrue(!sleeper.isAsleep(), "still asleep"), () -> {
				helper.assertTrue(sleeper.spirits().rest() > 0.95, "the nap was no use: " + sleeper.spirits());
				helper.assertTrue(sleeper.position().distanceTo(t.nook().inside()) > 0.7, "it stands in its cupboard");
				t.finish();
			});
		});
	}

	@GameTest(structure = TestHouse.YARD, environment = TestHouse.NIGHT, padding = TestHouse.APART, skyAccess = true, maxTicks = 100)
	public void everythingAboutItIsSaved(GameTestHelper helper) {
		TestHouse t = new TestHouse(helper);
		t.chest(FROM, TestHouse.some(Items.STONE, 3));
		t.chest(TO);
		Elf elf = t.elf();
		t.give(elf, TestHouse.top(FROM), TestHouse.top(TO));
		elf.spirits(new Spirits(0.42, 0.31, 1));
		Elf again = t.reload(elf);
		helper.assertValueEqual(again.looks(), elf.looks(), "looks");
		helper.assertValueEqual(again.getPlainTextName(), elf.getPlainTextName(), "name");
		helper.assertTrue(again.isOwnedBy(t.owner) && again.nook().isPresent(), "it forgot where it lives");
		helper.assertValueEqual(again.spirits().food(), 0.42, "food");
		helper.assertValueEqual(again.spirits().rest(), 0.31, "rest");
		helper.assertValueEqual(again.duties().size(), 1, "slips");
		helper.assertValueEqual(again.duties().getFirst().chore(), elf.duties().getFirst().chore(), "chore");
		t.finish();
	}

	@GameTest(structure = TestHouse.YARD, environment = TestHouse.NIGHT, padding = TestHouse.APART, skyAccess = true, maxTicks = 200)
	public void onlyItsHouseholderGivesAndTakesSlips(GameTestHelper helper) {
		TestHouse t = new TestHouse(helper);
		t.chest(FROM);
		t.chest(TO);
		Elf elf = t.elf();
		ItemStack slip = t.slip(chore -> chore, TestHouse.top(FROM), TestHouse.top(TO));
		ServerPlayer other = TestHouse.player(helper, new Vec3(16.5, 1, 8.5));
		other.setItemInHand(InteractionHand.MAIN_HAND, slip.copy());
		t.use(elf, other);
		helper.assertTrue(elf.duties().isEmpty() && other.getMainHandItem().getCount() == 1, "it took a stranger's slip");
		other.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
		t.use(elf, other);
		helper.assertTrue(!(other.containerMenu instanceof ElfMenu), "a stranger looked into its bag");
		t.level().getServer().getPlayerList().remove(other);

		t.owner.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(HouseholdContent.CHORE_SLIP));
		t.use(elf, t.owner);
		helper.assertTrue(elf.duties().isEmpty(), "it took an empty slip");
		ItemStack written = slip.copy();
		t.give(elf, slip);
		Vec3 beside = helper.absoluteVec(new Vec3(16.5, 1, 7.5));
		t.owner.teleportTo(beside.x, beside.y, beside.z);
		t.use(elf, t.owner);
		helper.assertTrue(t.owner.containerMenu instanceof ElfMenu, "its screen did not open");
		t.owner.containerMenu.clicked(0, 0, ContainerInput.QUICK_MOVE, t.owner);
		helper.assertTrue(elf.duties().isEmpty(), "it kept the slip");
		helper.assertTrue(t.owner.getInventory().contains(written), "the slip did not come back");
		t.finish();
	}

	/** It comes along with what it has, and takes its chores up again in the next one. */
	@GameTest(structure = TestHouse.YARD, environment = TestHouse.NIGHT, padding = TestHouse.APART, skyAccess = true, maxTicks = 1600)
	public void withoutANookItFollowsAndWorksAgainInTheNext(GameTestHelper helper) {
		TestHouse t = new TestHouse(helper);
		t.chest(FROM, TestHouse.some(Items.STONE, 40));
		t.chest(TO);
		Elf elf = t.elf();
		t.give(elf, TestHouse.top(FROM), TestHouse.top(TO));
		t.until(300, () -> helper.assertTrue(!elf.bag().isEmpty(), "it took nothing"), () -> {
			helper.setBlock(TestHouse.NOOK, Blocks.AIR);
			Vec3 away = helper.absoluteVec(new Vec3(16.5, 1, 26.5));
			t.owner.teleportTo(away.x, away.y, away.z);
			t.until(400, () -> {
				helper.assertTrue(!elf.isHoused() && elf.wish() == Wish.FOLLOW, "it thinks it has a nook");
				helper.assertTrue(elf.distanceTo(t.owner) < 3.5, "it does not come, " + t.about(elf));
			}, () -> {
				elf.wish(Wish.WORK);
				helper.assertValueEqual(elf.wish(), Wish.FOLLOW, "work without a nook");
				NookBlockEntity nook = t.nook(new BlockPos(22, 1, 20));
				helper.assertTrue(elf.nook().filter(home -> home == nook).isPresent(), "it does not see the new nook");
				t.until(700, () -> t.mustHold(TO, Items.STONE, 40), t::finish);
			});
		});
	}

	@GameTest(structure = TestHouse.YARD, environment = TestHouse.NIGHT, padding = TestHouse.APART, skyAccess = true, maxTicks = 300)
	public void whenItDiesNothingItHadIsLost(GameTestHelper helper) {
		TestHouse t = new TestHouse(helper);
		t.chest(FROM, TestHouse.some(Items.DIAMOND, 7));
		t.chest(TO);
		Elf elf = t.elf();
		t.give(elf, TestHouse.top(FROM), TestHouse.top(TO));
		var before = t.goods();
		t.until(280, () -> helper.assertTrue(!elf.bag().isEmpty(), "it took nothing"), () -> {
			elf.kill(t.level());
			helper.assertValueEqual(t.goods(), before, "goods");
			helper.assertTrue(t.nook().occupant() == null, "a dead elf still holds the nook");
			t.finish();
		});
	}
}
