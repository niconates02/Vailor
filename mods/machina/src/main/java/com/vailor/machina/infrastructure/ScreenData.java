package com.vailor.machina.infrastructure;

import java.util.function.IntSupplier;
import net.minecraft.world.inventory.ContainerData;

/**
 * Read-only numbers a machine shows on its screen, in the order {@link MachineMenu} reads them.
 * The game sends each as a 16-bit number, so larger values are cut to fit.
 */
record ScreenData(IntSupplier... values) implements ContainerData {
	@Override
	public int get(int id) {
		return Math.min(values[id].getAsInt(), Short.MAX_VALUE);
	}

	@Override
	public void set(int id, int value) {
	}

	@Override
	public int getCount() {
		return values.length;
	}
}
