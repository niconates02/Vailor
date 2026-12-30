package com.vailor.machina.infrastructure.gremlin;

import com.vailor.machina.domain.gremlin.Portion;
import java.util.stream.IntStream;
import net.minecraft.core.Direction;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.Container;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.item.ItemStack;

/**
 * How goods get into a machine and out of it. A machine is known only by its slots, as hoppers know it: in from above,
 * out below, and what is open on both sides is for fuel.
 */
final class Hands {
	private static final int NONE = -1;

	private Hands() {
	}

	/** How many of these the machine should get now, or 0. */
	static int wanted(WorldlyContainer machine, ItemStack goods) {
		int slot = slotFor(machine, goods);
		return slot == NONE ? 0 : Portion.toBring(machine.getItem(slot).getCount(), limit(machine, goods));
	}

	/** Puts in what fits and shrinks the stack by that. */
	static void putIn(WorldlyContainer machine, ItemStack goods) {
		int slot = slotFor(machine, goods);
		if (slot == NONE) {
			return;
		}
		int before = machine.getItem(slot).getCount();
		int moved = Math.min(goods.getCount(), limit(machine, goods) - before);
		if (moved > 0) {
			machine.setItem(slot, goods.copyWithCount(before + moved));
			machine.setChanged();
			goods.shrink(moved);
		}
	}

	private static int limit(Container machine, ItemStack goods) {
		return Math.min(goods.getMaxStackSize(), machine.getMaxStackSize(goods));
	}

	private static int slotFor(WorldlyContainer machine, ItemStack goods) {
		for (int slot : machine.getSlotsForFace(Direction.UP)) {
			ItemStack held = machine.getItem(slot);
			if ((held.isEmpty() || ItemStack.isSameItemSameComponents(held, goods)) && (!isForFuel(machine, slot) || !held.isEmpty() || goods.is(ItemTags.COALS))
					&& machine.canPlaceItemThroughFace(slot, goods, Direction.UP)) {
				return slot;
			}
		}
		return NONE;
	}

	/** Doors and chests burn too. Unasked, only coal goes on the fire. */
	private static boolean isForFuel(WorldlyContainer machine, int slot) {
		return IntStream.of(machine.getSlotsForFace(Direction.DOWN)).anyMatch(there -> there == slot);
	}

	/** What the machine is done with, or nothing. */
	static ItemStack finished(WorldlyContainer machine) {
		int slot = finishedSlot(machine);
		return slot == NONE ? ItemStack.EMPTY : machine.getItem(slot);
	}

	static ItemStack takeFinished(WorldlyContainer machine) {
		int slot = finishedSlot(machine);
		ItemStack taken = slot == NONE ? ItemStack.EMPTY : machine.removeItem(slot, Portion.MOST);
		machine.setChanged();
		return taken;
	}

	private static int finishedSlot(WorldlyContainer machine) {
		for (int slot : machine.getSlotsForFace(Direction.DOWN)) {
			ItemStack held = machine.getItem(slot);
			if (!held.isEmpty() && machine.canTakeItemThroughFace(slot, held, Direction.DOWN)) {
				return slot;
			}
		}
		return NONE;
	}

	/** One thing out of any slot, or nothing. */
	static ItemStack snatch(Container machine) {
		for (int slot = machine.getContainerSize() - 1; slot >= 0; slot--) {
			if (!machine.getItem(slot).isEmpty()) {
				ItemStack taken = machine.removeItem(slot, 1);
				machine.setChanged();
				return taken;
			}
		}
		return ItemStack.EMPTY;
	}
}
