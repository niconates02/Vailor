package com.vailor.household.gametest;

import static com.vailor.household.gametest.TestHouse.some;
import static com.vailor.household.gametest.TestHouse.top;

import com.vailor.household.domain.elf.Wish;
import com.vailor.household.infrastructure.HouseholdContent;
import com.vailor.household.infrastructure.elf.Elf;
import com.vailor.household.infrastructure.elf.ElfMenu;
import com.vailor.household.infrastructure.nook.NookBlockEntity;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/** How an elf comes to a house, and how it leaves one. */
public final class ShacklesGameTest {
	private static final BlockPos FROM = new BlockPos(10, 1, 12);
	private static final BlockPos TO = new BlockPos(20, 1, 12);

	private static void hold(ServerPlayer player, ItemStack stack) {
		player.setItemInHand(InteractionHand.MAIN_HAND, stack);
	}

	private static ItemStack shackles(int count) {
		return new ItemStack(HouseholdContent.SHACKLES, count);
	}

	@GameTest(structure = TestHouse.YARD, environment = TestHouse.NIGHT, padding = TestHouse.APART, skyAccess = true, maxTicks = 1600)
	public void withShacklesOnItFollowsUntilItIsShownANook(GameTestHelper helper) {
		TestHouse t = new TestHouse(helper);
		Elf tenant = t.elf();
		BlockPos second = new BlockPos(24, 1, 24);
		Elf elf = t.wild(helper.absoluteVec(new Vec3(16.5, 1, 12.5)));
		t.chest(FROM, some(Items.STONE, 20));
		t.chest(TO);
		ItemStack slip = t.slip(chore -> chore, top(FROM), top(TO));
		hold(t.owner, ItemStack.EMPTY);
		t.use(elf, t.owner);
		helper.assertTrue(elf.rights().isEmpty() && !elf.wearsShackles(), "it is somebody's without shackles");
		helper.assertTrue(!(t.owner.containerMenu instanceof ElfMenu), "a wild elf shows its bag");

		double before = elf.spirits().pace();
		hold(t.owner, shackles(3));
		t.use(elf, t.owner);
		helper.assertValueEqual(t.owner.getMainHandItem().getCount(), 2, "shackles left");
		helper.assertTrue(elf.isOwnedBy(t.owner) && elf.wearsShackles(), "it does not wear them");
		helper.assertTrue(elf.spirits().pace() < before, "it is as glad as before");
		ServerPlayer other = TestHouse.player(helper, new Vec3(16.5, 1, 14.5));
		hold(other, shackles(1));
		t.use(elf, other);
		helper.assertTrue(elf.isOwnedBy(t.owner) && other.getMainHandItem().getCount() == 1, "somebody else put shackles on it");
		t.level().getServer().getPlayerList().remove(other);

		hold(t.owner, slip);
		t.use(elf, t.owner);
		helper.assertTrue(elf.duties().isEmpty(), "it takes slips without a nook");
		hold(t.owner, ItemStack.EMPTY);
		Vec3 far = helper.absoluteVec(new Vec3(22.5, 1, 26.5));
		t.owner.teleportTo(far.x, far.y, far.z);
		t.until(500, () -> helper.assertTrue(elf.distanceTo(t.owner) < 3.5, "it does not follow, " + t.about(elf)), () -> {
			t.click(t.owner, top(TestHouse.NOOK));
			helper.assertTrue(!elf.isHoused() && tenant.nook().isPresent(), "two in one nook");
			t.owner.closeContainer();
			// Put up by nobody, as by a command. Then it is not seen before it is shown.
			helper.setBlock(second, HouseholdContent.NOOK);
			t.click(t.owner, top(second));
			NookBlockEntity nook = helper.getBlockEntity(second, NookBlockEntity.class);
			helper.assertTrue(elf.nook().filter(home -> home == nook).isPresent(), "it does not take the nook it is shown");
			helper.assertValueEqual(elf.wish(), Wish.WORK, "what it does now");
			t.click(t.owner, top(second));
			helper.assertTrue(t.owner.containerMenu != t.owner.inventoryMenu, "the shelf does not open");
			t.owner.closeContainer();
			t.give(elf, slip);
			t.until(900, () -> t.mustHold(TO, Items.STONE, 20), t::finish);
		});
	}

	@GameTest(structure = TestHouse.YARD, environment = TestHouse.NIGHT, padding = TestHouse.APART, skyAccess = true, maxTicks = 700)
	public void withShacklesOffItGoesAndLeavesTheGoods(GameTestHelper helper) {
		TestHouse t = new TestHouse(helper);
		t.chest(FROM, some(Items.DIAMOND, 7));
		t.chest(TO);
		Elf elf = t.elf();
		String name = elf.getPlainTextName();
		t.give(elf, top(FROM), top(TO));
		t.nothingIsLost();
		t.until(300, () -> helper.assertTrue(!elf.bag().isEmpty(), "it took nothing"), () -> {
			Vec3 beside = elf.position();
			t.owner.teleportTo(beside.x + 1, beside.y, beside.z);
			hold(t.owner, ItemStack.EMPTY);
			t.use(elf, t.owner);
			t.owner.containerMenu.clickMenuButton(t.owner, ElfMenu.LET_GO);
			helper.assertTrue(elf.wearsShackles(), "they came off without a question");
			t.owner.closeContainer();

			t.owner.setShiftKeyDown(true);
			t.use(elf, t.owner);
			helper.assertTrue(t.owner.containerMenu instanceof ElfMenu asked && asked.asks() && elf.wearsShackles(), "it does not ask");
			t.owner.containerMenu.clickMenuButton(t.owner, ElfMenu.KEEP);
			helper.assertTrue(elf.wearsShackles() && t.owner.containerMenu == t.owner.inventoryMenu, "no was not taken for an answer");

			t.use(elf, t.owner);
			t.owner.containerMenu.clickMenuButton(t.owner, ElfMenu.LET_GO);
			t.owner.setShiftKeyDown(false);
			helper.assertTrue(!elf.wearsShackles() && elf.rights().isEmpty() && !elf.isHoused(), "it is not free");
			helper.assertValueEqual(t.owner.getInventory().countItem(HouseholdContent.SHACKLES), 1, "shackles given back");
			helper.assertTrue(elf.bag().isEmpty() && elf.duties().isEmpty(), "it takes the household's goods along");
			helper.assertValueEqual(elf.getPlainTextName(), name, "its name");
			helper.assertTrue(t.nook().occupant() == null, "its nook is not free");
			Elf again = t.reload(elf);
			helper.assertTrue(!again.wearsShackles() && again.rights().isEmpty(), "it was caught by being saved");
			t.after(100, t::finish);
		});
	}

	@GameTest(structure = TestHouse.YARD, environment = TestHouse.NIGHT, padding = TestHouse.APART, skyAccess = true, maxTicks = 300)
	public void theShacklesAreSavedAndLeftBehindInDeath(GameTestHelper helper) {
		TestHouse t = new TestHouse(helper);
		Elf elf = t.wild(helper.absoluteVec(new Vec3(16.5, 1, 12.5)));
		ItemStack pair = shackles(1);
		pair.set(DataComponents.CUSTOM_NAME, Component.literal("Mother's"));
		hold(t.owner, pair);
		t.nothingIsLost();
		t.use(elf, t.owner);
		Elf again = t.reload(elf);
		helper.assertTrue(again.wearsShackles() && again.isOwnedBy(t.owner) && again.wish() == Wish.FOLLOW, "it forgot whose it is");
		t.after(20, () -> {
			again.kill(t.level());
			var left = t.level().getEntitiesOfClass(ItemEntity.class, helper.getBounds());
			helper.assertTrue(left.size() == 1 && left.getFirst().getItem().getHoverName().getString().equals("Mother's"), "not the pair it was given: " + left);
			t.after(20, t::finish);
		});
	}

	/** As worlds were saved before there were shackles. */
	@GameTest(structure = TestHouse.YARD, environment = TestHouse.NIGHT, padding = TestHouse.APART, skyAccess = true, maxTicks = 700)
	public void whoLivedSomewhereBeforeKeepsEverything(GameTestHelper helper) {
		TestHouse t = new TestHouse(helper);
		t.chest(FROM, some(Items.STONE, 20));
		t.chest(TO);
		Elf elf = t.elf();
		t.give(elf, top(FROM), top(TO));
		t.until(300, () -> helper.assertTrue(!elf.bag().isEmpty(), "it took nothing"), () -> {
			int load = elf.bag().countItem(Items.STONE);
			Elf again = t.reload(elf, saved -> {
				helper.assertTrue(saved.contains("shackles"), "shackles are not saved");
				saved.remove("shackles");
			});
			helper.assertTrue(again.wearsShackles() && again.isOwnedBy(t.owner), "it wears no shackles");
			helper.assertValueEqual(again.getPlainTextName(), elf.getPlainTextName(), "name");
			helper.assertValueEqual(again.looks(), elf.looks(), "looks");
			helper.assertValueEqual(again.bag().countItem(Items.STONE), load, "load");
			helper.assertValueEqual(again.duties().size(), 1, "slips");
			helper.assertValueEqual(again.wish(), Wish.WORK, "wish");
			helper.assertTrue(again.nook().filter(nook -> nook == t.nook()).isPresent(), "it lost its nook");
			t.until(350, () -> t.mustHold(TO, Items.STONE, 20), t::finish);
		});
	}
}
