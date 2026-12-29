package com.vailor.machina.infrastructure;

import com.vailor.machina.domain.machine.MachineStatus;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.level.Level;

public final class GristjawMenu extends MachineMenu {
	public GristjawMenu(int containerId, Inventory inventory) {
		this(containerId, inventory, new SimpleContainer(2), new SimpleContainerData(DATA_COUNT));
	}

	GristjawMenu(int containerId, Inventory inventory, Container machine, ContainerData data) {
		super(MachinaContent.GRISTJAW_MENU, containerId, machine, 2, data);
		Level level = inventory.player.level();
		addSlot(new MachineSlot(machine, WorkingBlockEntity.INPUT, 56, 35, Slot.Section.INPUT,
				stack -> MachineRecipe.work(MachineRecipe.Kind.GRISTING, level, stack).isPresent()));
		addSlot(new MachineSlot(machine, WorkingBlockEntity.OUTPUT, 116, 35, Slot.Section.RESULT, stack -> false));
		addPlayerSlotsAndData(inventory);
	}

	@Override
	protected String machineStatusKey() {
		MachineStatus[] all = MachineStatus.values();
		return "screen.vailor_machina.machine." + switch (all[Math.clamp(statusIndex(), 0, all.length - 1)]) {
			case NO_INPUT -> "no_input";
			case OUTPUT_FULL -> "output_full";
			case NOT_TURNING -> "not_turning";
			case WORKING, FINISHED -> "working";
		};
	}
}
