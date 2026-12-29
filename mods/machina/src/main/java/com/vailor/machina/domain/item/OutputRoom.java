package com.vailor.machina.domain.item;

/** Whether a whole batch fits on top of what an output slot holds. */
public final class OutputRoom {
	private OutputRoom() {
	}

	public static boolean fits(int held, boolean heldIsSameItem, int batch, int stackLimit) {
		return (held == 0 || heldIsSameItem) && held + batch <= stackLimit;
	}
}
