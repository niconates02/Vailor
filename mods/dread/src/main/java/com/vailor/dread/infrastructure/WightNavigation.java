package com.vailor.dread.infrastructure;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.PathNavigationRegion;
import net.minecraft.world.level.pathfinder.PathFinder;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;

/** Finds only ways that have room for the wight's own body, also while it looks smaller, so that it never gets stuck when it drops a shape. */
final class WightNavigation extends GroundPathNavigation {
	WightNavigation(Wight mob, Level level) {
		super(mob, level);
	}

	@Override
	protected PathFinder createPathFinder(int maxVisitedNodes) {
		nodeEvaluator = new WalkNodeEvaluator() {
			@Override
			public void prepare(PathNavigationRegion level, Mob entity) {
				super.prepare(level, entity);
				WightKind kind = ((Wight) entity).kind();
				entityWidth = entityDepth = Math.max(entityWidth, Mth.floor(kind.width() + 1));
				entityHeight = Math.max(entityHeight, Mth.floor(kind.height() + 1));
			}
		};
		return new PathFinder(nodeEvaluator, maxVisitedNodes);
	}
}
