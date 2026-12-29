package com.vailor.wilds.infrastructure.kit;

import java.util.function.BooleanSupplier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.ItemStackWithSlot;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** What an animal carries for its owner: rows of slots that are opened, saved and spilled in one piece. Server only. */
public final class Baggage {
	private final WildAnimal animal;
	private final int rows;
	private final SimpleContainer items;

	/**
	 * @param wears whether the animal has its chest or bags on now
	 * @param reach blocks beyond the usual from which a player can look in
	 */
	public Baggage(WildAnimal animal, int rows, double reach, BooleanSupplier wears) {
		this.animal = animal;
		this.rows = rows;
		items = new SimpleContainer(rows * 9) {
			/** Also what closes the screen of everyone looking in when the animal dies, unloads or leaves the dimension. */
			@Override
			public boolean stillValid(Player player) {
				return wears.getAsBoolean() && animal.isAlive() && !animal.isRemoved() && player.level() == animal.level()
						&& player.isWithinEntityInteractionRange(animal, reach);
			}
		};
	}

	public SimpleContainer items() {
		return items;
	}

	public void open(Player player) {
		MenuType<?> size = switch (rows) {
			case 1 -> MenuType.GENERIC_9x1;
			case 3 -> MenuType.GENERIC_9x3;
			default -> throw new IllegalStateException("no screen for " + rows + " rows");
		};
		player.openMenu(new SimpleMenuProvider((id, inventory, opener) -> new ChestMenu(size, id, inventory, items, rows),
				animal.getDisplayName()));
	}

	public void spill(ServerLevel level) {
		items.removeAllItems().forEach(stack -> animal.spawnAtLocation(level, stack));
	}

	public void save(ValueOutput output, String name) {
		ValueOutput.TypedOutputList<ItemStackWithSlot> saved = output.list(name, ItemStackWithSlot.CODEC);
		for (int slot = 0; slot < items.getContainerSize(); slot++) {
			ItemStack stack = items.getItem(slot);
			if (!stack.isEmpty()) {
				saved.add(new ItemStackWithSlot(slot, stack));
			}
		}
	}

	public void load(ValueInput input, String name) {
		items.clearContent();
		for (ItemStackWithSlot item : input.listOrEmpty(name, ItemStackWithSlot.CODEC)) {
			if (item.isValidInContainer(items.getContainerSize())) {
				items.setItem(item.slot(), item.stack());
			}
		}
	}
}
