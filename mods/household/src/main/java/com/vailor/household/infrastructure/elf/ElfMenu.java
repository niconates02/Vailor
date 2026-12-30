package com.vailor.household.infrastructure.elf;

import com.vailor.household.domain.elf.Wish;
import com.vailor.household.infrastructure.HouseholdContent;
import com.vailor.household.infrastructure.HouseholdTags;
import com.vailor.household.infrastructure.slip.SlipItem;
import java.util.function.IntSupplier;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/** What an elf shows its householder: its slips, what it has on it, and how it is getting on. */
public final class ElfMenu extends AbstractContainerMenu {
	public static final int WIDTH = 176;
	public static final int HEIGHT = 233;
	public static final int SLIPS_X = 8;
	public static final int SLIPS_Y = 18;
	public static final int BAG_Y = 108;
	public static final int INVENTORY_Y = 151;
	public static final int LANTERN_X = 152;
	public static final int LANTERN_Y = 129;
	public static final int FOLLOW = 0;
	public static final int WAIT = 1;
	public static final int WORK = 2;
	public static final int PICK_UP = 3;
	public static final int LET_GO = 4;
	public static final int KEEP = 5;
	private static final double WITHIN = 8;

	/** On a client that has lost sight of it, nobody. */
	private final @Nullable Elf elf;
	private final DataSlot wish;
	private final DataSlot picksUp;
	/** Whether it only asks if the shackles are to come off. */
	private final DataSlot asks;

	/** On the client. */
	public ElfMenu(int id, Inventory inventory, Integer who) {
		this(id, inventory, inventory.player.level().getEntity(who) instanceof Elf elf ? elf : null, new SimpleContainer(Elf.SLIPS), new SimpleContainer(Bag.SIZE), new SimpleContainer(1), false);
	}

	private ElfMenu(int id, Inventory inventory, @Nullable Elf elf, Container slips, Container bag, Container lantern, boolean asking) {
		super(HouseholdContent.ELF_MENU, id);
		this.elf = elf;
		for (int i = 0; i < Elf.SLIPS; i++) {
			addSlot(new SlipSlot(slips, i, SLIPS_X + i * 18, SLIPS_Y));
		}
		for (int i = 0; i < Bag.SIZE; i++) {
			addSlot(new BagSlot(bag, i, 8 + i * 18, BAG_Y));
		}
		addSlot(new LanternSlot(lantern, 0, LANTERN_X, LANTERN_Y));
		boolean isReal = elf != null && !inventory.player.level().isClientSide();
		wish = addDataSlot(isReal ? asked(() -> elf.wish().ordinal()) : DataSlot.standalone());
		picksUp = addDataSlot(isReal ? asked(() -> elf.picksUp() ? 1 : 0) : DataSlot.standalone());
		asks = addDataSlot(isReal ? asked(() -> asking ? 1 : 0) : DataSlot.standalone());
		addStandardInventorySlots(inventory, 8, INVENTORY_Y);
		if (isReal) {
			elf.visit(inventory.player);
		}
	}

	/** @param asking whether it is about taking the shackles off */
	static void open(ServerPlayer player, Elf elf, boolean asking) {
		player.openMenu(new ExtendedMenuProvider<Integer>() {
			@Override
			public Integer getScreenOpeningData(ServerPlayer reader) {
				return elf.getId();
			}

			@Override
			public Component getDisplayName() {
				return elf.getName();
			}

			@Override
			public AbstractContainerMenu createMenu(int id, Inventory inventory, Player reader) {
				return new ElfMenu(id, inventory, elf, elf.slips(), elf.bag(), elf.lamp().place(), asking);
			}
		});
	}

	private static DataSlot asked(IntSupplier what) {
		return new DataSlot() {
			@Override
			public int get() {
				return what.getAsInt();
			}

			@Override
			public void set(int value) {
			}
		};
	}

	public Wish wish() {
		return Wish.values()[Math.clamp(wish.get(), 0, Wish.values().length - 1)];
	}

	public boolean picksUp() {
		return picksUp.get() == 1;
	}

	public boolean asks() {
		return asks.get() == 1;
	}

	@Override
	public boolean clickMenuButton(Player player, int button) {
		if (elf == null || button >= LET_GO && !asks()) {
			return false;
		}
		switch (button) {
			case FOLLOW -> elf.wish(Wish.FOLLOW);
			case WAIT -> elf.wish(Wish.WAIT);
			case WORK -> elf.wish(Wish.WORK);
			case PICK_UP -> elf.picksUp(!elf.picksUp());
			case LET_GO, KEEP -> {
				if (player instanceof ServerPlayer someone) {
					someone.closeContainer();
					if (button == LET_GO) {
						elf.letGo(someone.level(), someone);
					}
				}
			}
			default -> {
				return false;
			}
		}
		return true;
	}

	public @Nullable Elf elf() {
		return elf;
	}

	/** Only slips that say something, and one in each. */
	private static final class SlipSlot extends Slot {
		SlipSlot(Container container, int slot, int x, int y) {
			super(container, slot, x, y, Section.INPUT);
		}

		@Override
		public boolean mayPlace(ItemStack stack) {
			return stack.is(HouseholdContent.CHORE_SLIP) && SlipItem.read(stack).isComplete();
		}

		@Override
		public int getMaxStackSize() {
			return 1;
		}
	}

	private static final class LanternSlot extends Slot {
		LanternSlot(Container container, int slot, int x, int y) {
			super(container, slot, x, y, Section.INPUT);
		}

		@Override
		public boolean mayPlace(ItemStack stack) {
			return stack.is(HouseholdTags.LANTERNS);
		}

		@Override
		public int getMaxStackSize() {
			return 1;
		}
	}

	/** At work, what it carries is in the middle of a chore: that can be taken from it, but not added to. Along the way its bag is anybody's bag. */
	private final class BagSlot extends Slot {
		BagSlot(Container container, int slot, int x, int y) {
			super(container, slot, x, y, Section.RESULT);
		}

		@Override
		public boolean mayPlace(ItemStack stack) {
			return wish() != Wish.WORK;
		}
	}

	@Override
	public ItemStack quickMoveStack(Player player, int index) {
		Slot slot = slots.get(index);
		if (!slot.hasItem()) {
			return ItemStack.EMPTY;
		}
		ItemStack stack = slot.getItem();
		ItemStack before = stack.copy();
		int lantern = Elf.SLIPS + Bag.SIZE, own = lantern + 1;
		// A lantern goes into its hand before it goes into the bag.
		if (!(index < own ? moveItemStackTo(stack, own, slots.size(), true) : moveItemStackTo(stack, lantern, own, false) || moveItemStackTo(stack, 0, lantern, false))) {
			return ItemStack.EMPTY;
		}
		if (stack.isEmpty()) {
			slot.setByPlayer(ItemStack.EMPTY);
		} else {
			slot.setChanged();
		}
		slot.onTake(player, stack);
		return before;
	}

	@Override
	public boolean stillValid(Player player) {
		return elf != null && elf.isAlive() && elf.isOwnedBy(player) && elf.distanceToSqr(player) < WITHIN * WITHIN;
	}

	@Override
	public void removed(Player player) {
		super.removed(player);
		if (elf != null && !player.level().isClientSide()) {
			elf.visit(null);
		}
	}
}
