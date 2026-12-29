package com.vailor.household.gametest;

import static com.vailor.household.gametest.TestHouse.some;
import static com.vailor.household.gametest.TestHouse.top;

import com.vailor.household.domain.chore.Chore;
import com.vailor.household.domain.chore.Snag;
import com.vailor.household.domain.elf.Spirits;
import com.vailor.household.infrastructure.HouseholdContent;
import com.vailor.household.infrastructure.elf.Elf;
import com.vailor.household.infrastructure.slip.SlipItem;
import com.vailor.household.infrastructure.slip.SlipMenu;
import com.vailor.household.infrastructure.ui.Words;
import java.util.List;
import java.util.Locale;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.locale.Language;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

/** Writing slips, and the words for everything. */
public final class SlipGameTest {
	private static final BlockPos CHEST = new BlockPos(12, 1, 10);

	private static SlipMenu open(TestHouse t) {
		t.owner.getMainHandItem().use(t.level(), t.owner, InteractionHand.MAIN_HAND);
		t.helper.assertTrue(t.owner.containerMenu instanceof SlipMenu, "the slip did not open");
		return (SlipMenu) t.owner.containerMenu;
	}

	/** The squares hold pictures. What was in the hand stays there. */
	@GameTest(structure = TestHouse.YARD, environment = TestHouse.NIGHT, padding = TestHouse.APART, skyAccess = true)
	public void drawingARecipeCostsNothing(GameTestHelper helper) {
		TestHouse t = new TestHouse(helper);
		helper.setBlock(StockGameTest.BENCH, Blocks.CRAFTING_TABLE);
		t.owner.setItemInHand(InteractionHand.MAIN_HAND, some(HouseholdContent.CHORE_SLIP, 3));
		t.click(t.owner, top(StockGameTest.BENCH));
		helper.assertValueEqual(t.owner.getMainHandItem().getCount(), 1, "slips written on");
		helper.assertValueEqual(t.owner.getInventory().countItem(HouseholdContent.CHORE_SLIP), 3, "slips");
		SlipMenu menu = open(t);
		menu.setCarried(some(Items.COAL, 5));
		menu.clicked(0, 0, ContainerInput.PICKUP, t.owner);
		helper.assertValueEqual(menu.getCarried().getCount(), 5, "coal in the hand");
		menu.setCarried(some(Items.STICK, 1));
		menu.clicked(3, 0, ContainerInput.PICKUP, t.owner);
		menu.setCarried(ItemStack.EMPTY);
		helper.assertTrue(menu.getSlot(Chore.GRID).getItem().is(Items.TORCH), "it does not show torches");
		menu.clicked(Chore.GRID, 0, ContainerInput.PICKUP, t.owner);
		menu.clicked(0, 0, ContainerInput.QUICK_MOVE, t.owner);
		helper.assertTrue(menu.getCarried().isEmpty() && t.owner.getInventory().countItem(Items.TORCH) == 0, "a picture was taken for the thing");
		helper.assertTrue(SlipItem.read(t.owner.getMainHandItem()).recipe().getFirst().isEmpty(), "the coal was not wiped away");
		menu.clickMenuButton(t.owner, SlipMenu.MOST + 5);
		helper.assertValueEqual(SlipItem.read(t.owner.getMainHandItem()).most(), 64, "how many to keep");
		menu.clickMenuButton(t.owner, SlipMenu.WIPE);
		helper.assertTrue(SlipItem.read(t.owner.getMainHandItem()).equals(Chore.BLANK), "it is not blank");
		t.finish();
	}

	/** A click with a slip in the hand writes. It does not open the chest. */
	@GameTest(structure = TestHouse.YARD, environment = TestHouse.NIGHT, padding = TestHouse.APART, skyAccess = true)
	public void aChestIsWrittenDownAndNotOpened(GameTestHelper helper) {
		TestHouse t = new TestHouse(helper);
		t.chest(CHEST);
		t.owner.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(HouseholdContent.CHORE_SLIP));
		t.click(t.owner, top(CHEST));
		helper.assertTrue(t.owner.containerMenu == t.owner.inventoryMenu, "the chest opened");
		helper.assertValueEqual(SlipItem.read(t.owner.getMainHandItem()).missing(), Chore.Missing.TARGET, "what is missing");
		t.finish();
	}

	/** Nobody should ever read a key instead of a sentence. */
	@GameTest
	public void thereAreWordsForEverything(GameTestHelper helper) {
		for (var why : Snag.Why.values()) {
			known(helper, "snag", why);
		}
		for (var trouble : Spirits.Trouble.values()) {
			if (trouble != Spirits.Trouble.NONE) {
				known(helper, "trouble", trouble);
			}
		}
		helper.assertTrue(Language.getInstance().has("vailor_household.trouble.no_roof"), "no words for a nook without a roof");
		for (var kind : Chore.Kind.values()) {
			known(helper, "kind", kind);
			known(helper, "complete", kind);
		}
		for (var answer : Chore.Answer.values()) {
			known(helper, "answer", answer);
		}
		for (var missing : Chore.Missing.values()) {
			known(helper, "missing", missing);
		}
		for (Item item : List.of(HouseholdContent.NOOK_ITEM, HouseholdContent.CHORE_SLIP, HouseholdContent.ELF_SPAWN_EGG)) {
			helper.assertTrue(Language.getInstance().has(item.getDescriptionId()), item.getDescriptionId() + " has no name");
		}
		helper.assertTrue(Language.getInstance().has(HouseholdContent.ELF.getDescriptionId()), "the elf has no name");
		helper.succeed();
	}

	private static void known(GameTestHelper helper, String group, Enum<?> one) {
		String key = "vailor_household." + group + "." + one.name().toLowerCase(Locale.ROOT);
		helper.assertTrue(Language.getInstance().has(key), "no words for " + key);
	}

	@GameTest(structure = TestHouse.YARD, environment = TestHouse.NIGHT, padding = TestHouse.APART, skyAccess = true, maxTicks = 400)
	public void itSaysWhichChestIsFull(GameTestHelper helper) {
		TestHouse t = new TestHouse(helper);
		t.chest(CHEST, some(Items.STONE, 1));
		BlockPos full = new BlockPos(20, 1, 10);
		var to = t.chest(full);
		for (int slot = 0; slot < to.getContainerSize(); slot++) {
			to.setItem(slot, some(Items.DIRT, 64));
		}
		helper.setBlock(full.east(), Blocks.FURNACE);
		Elf elf = t.elf();
		t.give(elf, top(CHEST), top(full));
		t.until(300, () -> {
			helper.assertTrue(elf.snag() != null, "it says nothing");
			helper.assertValueEqual(Words.snag(t.level(), elf.snag()).getString(), "I cannot put more into the Barrel by the Furnace. It is full.", "what it says");
		}, t::finish);
	}
}
