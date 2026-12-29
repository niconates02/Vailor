package com.vailor.household.infrastructure.slip;

import com.vailor.household.domain.chore.Chore;
import com.vailor.household.domain.chore.Filter;
import com.vailor.household.infrastructure.HouseholdContent;
import com.vailor.household.infrastructure.goods.Items;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.level.block.CrafterBlock;

/**
 * The one screen for a slip. Its nine squares show things without taking them: what a chore is about, or,
 * at a crafting table, what lies where. The numbers are changed by buttons.
 */
public final class SlipMenu extends AbstractContainerMenu {
	public static final int WIDTH = 176;
	public static final int HEIGHT = 186;
	private static final int GRID_X = 14;
	private static final int GRID_Y = 34;
	public static final int RESULT_X = 78;
	public static final int RESULT_Y = 38;
	private static final int INVENTORY_Y = 104;
	/** Buttons 0 to 5 change how many to leave, 6 to 11 how many to bring. */
	public static final int[] STEPS = {-64, -8, -1, 1, 8, 64};
	public static final int LEAVE = 0;
	public static final int MOST = LEAVE + STEPS.length;
	public static final int TURN_FILTER = MOST + STEPS.length;
	public static final int WIPE = TURN_FILTER + 1;

	private final Player reader;
	private final int held;
	private final Container shown = new SimpleContainer(Chore.GRID + 1);

	public SlipMenu(int id, Inventory inventory) {
		super(HouseholdContent.SLIP_MENU, id);
		reader = inventory.player;
		held = inventory.getSelectedSlot();
		for (int i = 0; i < Chore.GRID; i++) {
			addSlot(new Shown(shown, i, GRID_X + i % 3 * 18, GRID_Y + i / 3 * 18));
		}
		addSlot(new Shown(shown, Chore.GRID, RESULT_X, RESULT_Y));
		for (int i = 0; i < 27; i++) {
			addSlot(new Pocket(inventory, 9 + i, 8 + i % 9 * 18, INVENTORY_Y + i / 9 * 18));
		}
		for (int i = 0; i < 9; i++) {
			addSlot(new Pocket(inventory, i, 8 + i * 18, INVENTORY_Y + 58));
		}
		refresh();
	}

	static void open(ServerPlayer player) {
		player.openMenu(new SimpleMenuProvider((id, inventory, whose) -> new SlipMenu(id, inventory), player.getMainHandItem().getHoverName()));
	}

	/** The slip being read must not wander off. */
	private final class Pocket extends Slot {
		Pocket(Container container, int slot, int x, int y) {
			super(container, slot, x, y, Section.INVENTORY);
		}

		@Override
		public boolean mayPickup(Player player) {
			return getContainerSlot() != held && super.mayPickup(player);
		}

		@Override
		public boolean mayPlace(ItemStack stack) {
			return getContainerSlot() != held && super.mayPlace(stack);
		}
	}

	private static final class Shown extends Slot {
		Shown(Container container, int slot, int x, int y) {
			super(container, slot, x, y, Section.INPUT);
		}

		@Override
		public boolean mayPickup(Player player) {
			return false;
		}

		@Override
		public boolean mayPlace(ItemStack stack) {
			return false;
		}

		@Override
		public boolean isFake() {
			return true;
		}
	}

	public ItemStack slip() {
		return reader.getInventory().getItem(held);
	}

	public Chore chore() {
		return SlipItem.read(slip());
	}

	private boolean isRecipe() {
		return chore().kind() == Chore.Kind.STOCK;
	}

	private void change(Chore chore) {
		SlipItem.write(slip(), chore);
		refresh();
		broadcastChanges();
	}

	private void refresh() {
		Chore chore = chore();
		List<String> things = isRecipe() ? chore.recipe() : chore.filter().items();
		for (int i = 0; i < Chore.GRID; i++) {
			shown.setItem(i, i < things.size() ? Items.stack(things.get(i)) : ItemStack.EMPTY);
		}
		if (reader.level() instanceof ServerLevel level) {
			shown.setItem(Chore.GRID, isRecipe() ? madeFrom(level, chore.recipe()) : ItemStack.EMPTY);
		}
	}

	private static ItemStack madeFrom(ServerLevel level, List<String> recipe) {
		if (recipe.isEmpty()) {
			return ItemStack.EMPTY;
		}
		var input = CraftingInput.of(3, 3, recipe.stream().map(Items::stack).toList());
		return CrafterBlock.getPotentialResults(level, input).map(found -> found.value().assemble(input)).orElse(ItemStack.EMPTY);
	}

	/** A click on a square puts the picture of what is held there, or takes the picture away. Nothing changes hands. */
	@Override
	public void clicked(int slot, int button, ContainerInput input, Player player) {
		if (slot >= 0 && slot <= Chore.GRID) {
			if (slot < Chore.GRID && player instanceof ServerPlayer && (input == ContainerInput.PICKUP || input == ContainerInput.QUICK_MOVE)) {
				draw(slot, getCarried());
			}
			return;
		}
		// Swapping with a number key could take the slip out of the hand that reads it.
		if (input == ContainerInput.SWAP && button == held) {
			return;
		}
		super.clicked(slot, button, input, player);
	}

	private void draw(int square, ItemStack thing) {
		Chore chore = chore();
		if (isRecipe()) {
			var grid = new ArrayList<>(chore.recipe());
			while (grid.size() < Chore.GRID) {
				grid.add("");
			}
			grid.set(square, Items.id(thing));
			change(chore.withRecipe(grid));
			return;
		}
		Filter filter = chore.filter();
		if (square < filter.items().size()) {
			filter = filter.without(filter.items().get(square));
		}
		change(chore.with(thing.isEmpty() ? filter : filter.with(Items.id(thing))));
	}

	/** A quick click on something in the pocket names it. */
	@Override
	public ItemStack quickMoveStack(Player player, int index) {
		if (index > Chore.GRID && player instanceof ServerPlayer) {
			ItemStack thing = slots.get(index).getItem();
			if (!thing.isEmpty() && !isRecipe() && slots.get(index).getContainerSlot() != held) {
				change(chore().with(chore().filter().with(Items.id(thing))));
			}
		}
		return ItemStack.EMPTY;
	}

	@Override
	public boolean clickMenuButton(Player player, int button) {
		Chore chore = chore();
		if (button >= LEAVE && button < MOST) {
			change(chore.withLimits(Math.max(0, chore.leave() + STEPS[button - LEAVE]), chore.most()));
		} else if (button >= MOST && button < TURN_FILTER) {
			change(chore.withLimits(chore.leave(), Math.max(0, chore.most() + STEPS[button - MOST])));
		} else if (button == TURN_FILTER) {
			change(chore.with(chore.filter().turned()));
		} else if (button == WIPE) {
			change(Chore.BLANK);
		} else {
			return false;
		}
		return true;
	}

	@Override
	public boolean stillValid(Player player) {
		return player.getInventory().getSelectedSlot() == held && slip().is(HouseholdContent.CHORE_SLIP);
	}
}
