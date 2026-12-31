package com.vailor.wilds.infrastructure.coast;

import com.vailor.wilds.infrastructure.river.RiverFood;
import net.minecraft.world.item.Item;

/** What the coast has to eat. More than a cod, less than beef. */
public final class CoastFood {
	public static final Item RAW_TUNA = RiverFood.food("raw_tuna", 2, 0.2F);
	public static final Item COOKED_TUNA = RiverFood.food("cooked_tuna", 7, 0.7F);

	private CoastFood() {
	}

	/** Loads this class, which registers its items. */
	static void register() {
	}
}
