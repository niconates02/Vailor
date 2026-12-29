package com.vailor.wilds.plants.infrastructure;

import net.minecraft.world.level.block.LilyPadBlock;

/** Lies on still water and spreads across it with bone meal. */
public final class FloatingPlantBlock extends LilyPadBlock implements SpreadingPlant {
	public FloatingPlantBlock(Properties properties) {
		super(properties);
	}
}
