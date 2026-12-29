package com.vailor.dread.infrastructure.trophy;

import com.vailor.dread.infrastructure.DreadItems;
import net.minecraft.world.entity.LivingEntity;

/** Whoever carries one in either hand passes for a bearer. */
public final class CortegeLantern {
	private CortegeLantern() {
	}

	public static boolean isCarriedBy(LivingEntity holder) {
		return holder.getMainHandItem().is(DreadItems.CORTEGE_LANTERN.asItem())
				|| holder.getOffhandItem().is(DreadItems.CORTEGE_LANTERN.asItem());
	}
}
