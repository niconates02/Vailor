package com.vailor.wilds.infrastructure.dappled;

import com.vailor.wilds.infrastructure.river.RiverFood;
import net.minecraft.world.item.Item;

/** What the autumn woods and their river put on the table. */
public final class DappledFood {
	public static final Item CRAYFISH = RiverFood.food("crayfish", 1, 0.1F);
	public static final Item COOKED_CRAYFISH = RiverFood.food("cooked_crayfish", 4, 0.6F);
	public static final Item TURKEY = RiverFood.food("turkey", 3, 0.3F);
	public static final Item COOKED_TURKEY = RiverFood.food("cooked_turkey", 8, 0.8F);

	private DappledFood() {
	}

	/** Loads this class, which registers its items. */
	static void register() {
	}
}
