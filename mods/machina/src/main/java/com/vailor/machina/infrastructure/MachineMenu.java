package com.vailor.machina.infrastructure;

import java.util.function.Predicate;
import com.vailor.machina.domain.drive.DriveState;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** Shared screen logic: machine slots first, then the player's inventory, plus the synced numbers of {@link ScreenData}. */
public abstract class MachineMenu extends AbstractContainerMenu {
	protected static final int DATA_COUNT = 7;
	private static final int PLAYER_SLOTS = 36;
	private static final int BACKPACK_SLOTS = 27;
	private final Container machine;
	private final ContainerData data;

	protected MachineMenu(MenuType<?> type, int containerId, Container machine, int slots, ContainerData data) {
		super(type, containerId);
		checkContainerSize(machine, slots);
		checkContainerDataCount(data, DATA_COUNT);
		this.machine = machine;
		this.data = data;
	}

	protected void addPlayerSlotsAndData(Inventory inventory) {
		addStandardInventorySlots(inventory, 8, 84);
		addDataSlots(data);
	}

	/** Turns a minute. */
	public double speed() {
		return data.get(0) / 10.0;
	}

	/** Load of the whole train, as felt at this machine's shaft. */
	public double load() {
		return data.get(1) / 10.0;
	}

	public double strength() {
		return data.get(2) / 10.0;
	}

	public DriveState driveState() {
		DriveState[] all = DriveState.values();
		return all[Math.clamp(data.get(3), 0, all.length - 1)];
	}

	/** How much of the strength is used. Full when overloaded. */
	public int loadScaled(int pixels) {
		return scaled(data.get(1), data.get(2), pixels);
	}

	/** Ticks of the current fuel left, or work on the current job done. */
	public int workScaled(int pixels) {
		return scaled(data.get(4), data.get(5), pixels);
	}

	public int workPercent() {
		return scaled(data.get(4), data.get(5), 100);
	}

	protected int statusIndex() {
		return data.get(6);
	}

	/** Translation key of the line that says what the machine is doing or waiting for. */
	public final String statusKey() {
		return switch (driveState()) {
			case STALLED -> "screen.vailor_machina.drive.stalled";
			case FIGHTING, LOCKED, TOO_FAST -> "screen.vailor_machina.drive.jammed";
			case STILL, TURNING -> machineStatusKey();
		};
	}

	protected abstract String machineStatusKey();

	private static int scaled(int value, int max, int pixels) {
		return max <= 0 ? 0 : Math.clamp((long) value * pixels / max, 0, pixels);
	}

	@Override
	public boolean stillValid(Player player) {
		return machine.stillValid(player);
	}

	/** Shift-click: out of the machine, or into it if it wants the item, or else across the inventory. */
	@Override
	public ItemStack quickMoveStack(Player player, int index) {
		Slot slot = slots.get(index);
		if (!slot.hasItem()) {
			return ItemStack.EMPTY;
		}
		ItemStack stack = slot.getItem();
		ItemStack before = stack.copy();
		int machineSlots = machine.getContainerSize();
		int hotbar = machineSlots + BACKPACK_SLOTS;
		int end = machineSlots + PLAYER_SLOTS;
		boolean moved;
		if (index < machineSlots) {
			moved = moveItemStackTo(stack, machineSlots, end, true);
		} else {
			moved = moveIntoMachine(stack, machineSlots)
					|| (index < hotbar ? moveItemStackTo(stack, hotbar, end, false) : moveItemStackTo(stack, machineSlots, hotbar, false));
		}
		if (!moved) {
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

	private boolean moveIntoMachine(ItemStack stack, int machineSlots) {
		for (int i = 0; i < machineSlots; i++) {
			if (slots.get(i).mayPlace(stack) && moveItemStackTo(stack, i, i + 1, false)) {
				return true;
			}
		}
		return false;
	}

	/** A machine slot that takes only what the machine can use. */
	protected static final class MachineSlot extends Slot {
		private final Predicate<ItemStack> accepts;

		public MachineSlot(Container container, int slot, int x, int y, Slot.Section section, Predicate<ItemStack> accepts) {
			super(container, slot, x, y, section);
			this.accepts = accepts;
		}

		@Override
		public boolean mayPlace(ItemStack stack) {
			return accepts.test(stack);
		}
	}
}
