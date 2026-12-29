package com.vailor.machina.infrastructure;

import com.vailor.machina.domain.machine.FuelFire;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;

public final class CinderwheelMenu extends MachineMenu {
	public CinderwheelMenu(int containerId, Inventory inventory) {
		this(containerId, inventory, new SimpleContainer(1), new SimpleContainerData(DATA_COUNT));
	}

	CinderwheelMenu(int containerId, Inventory inventory, Container machine, ContainerData data) {
		super(MachinaContent.CINDERWHEEL_MENU, containerId, machine, 1, data);
		addSlot(new MachineSlot(machine, CinderwheelBlockEntity.FUEL, 80, 48, Slot.Section.FUEL, CinderwheelBlockEntity::isFuel));
		addPlayerSlotsAndData(inventory);
	}

	@Override
	protected String machineStatusKey() {
		FuelFire.Status[] all = FuelFire.Status.values();
		return "screen.vailor_machina.fire." + switch (all[Math.clamp(statusIndex(), 0, all.length - 1)]) {
			case NO_FUEL -> "no_fuel";
			case BANKED -> "banked";
			case BURNING -> "burning";
		};
	}
}
