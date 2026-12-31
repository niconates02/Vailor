package com.vailor.wilds.infrastructure.pets;

import net.minecraft.world.item.ItemStack;

/** What a pet carries things with, be it hands or a mouth. */
public interface Hands {
	boolean isCarrying();

	/** Takes a whole stack. Only when empty. */
	void carry(ItemStack stack);

	/** Empties them and returns what was in them. */
	ItemStack handOver();

	void putDown();

	/** Whether what is in them is on its way to its owner. */
	default boolean bringsWhatItCarries() {
		return true;
	}

	/** Whether what is in them was taken from its owner, and so must never get lost. */
	default boolean holdsOwnersThing() {
		return false;
	}
}
