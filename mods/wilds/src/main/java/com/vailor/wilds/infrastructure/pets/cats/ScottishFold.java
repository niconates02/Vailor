package com.vailor.wilds.infrastructure.pets.cats;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

/** Round and devoted: after a night on its owner's bed it never comes without a gift. */
public final class ScottishFold extends HouseCat {
	public ScottishFold(EntityType<? extends ScottishFold> type, Level level) {
		super(type, level);
	}

	@Override
	boolean alwaysBringsGifts() {
		return true;
	}

	@Override
	float depth() {
		return 0.95F;
	}
}
