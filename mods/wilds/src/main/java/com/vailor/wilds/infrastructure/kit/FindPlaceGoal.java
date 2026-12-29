package com.vailor.wilds.infrastructure.kit;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.goal.MoveToBlockGoal;

/**
 * Goes to the nearest fitting block, like the game's own goal, but searches one layer of blocks at a
 * time with a pause between them, so that no single tick pays for the whole search. When there is
 * nothing to find it lets some 20 seconds pass before it looks again.
 */
public abstract class FindPlaceGoal extends MoveToBlockGoal {
	private static final int GIVES_UP_FOR = 300;
	private static final int GIVES_UP_FOR_UP_TO_MORE = 200;
	private static final int BETWEEN_LAYERS = 4;
	protected final WildAnimal animal;
	private final int range;
	private final int height;
	private final int firstLayer;
	private int layer;

	/** @param firstLayer 0 to begin with the block it stands on, -1 to begin two below its feet */
	protected FindPlaceGoal(WildAnimal animal, double speed, int range, int height, int firstLayer) {
		super(animal, speed, range, height);
		this.animal = animal;
		this.range = range;
		this.height = height;
		this.firstLayer = firstLayer;
		this.layer = firstLayer;
	}

	@Override
	public boolean canUse() {
		if (nextStartTick > 0) {
			nextStartTick--;
			return false;
		}
		if (searchLayer(layer - 1)) {
			layer = firstLayer;
			nextStartTick = nextStartTick(mob);
			return true;
		}
		// The game's order: 0, 1, -1, 2, -2 and so on.
		layer = layer > 0 ? -layer : 1 - layer;
		if (layer <= height) {
			nextStartTick = reducedTickDelay(BETWEEN_LAYERS) - 1;
		} else {
			layer = firstLayer;
			nextStartTick = reducedTickDelay(GIVES_UP_FOR + mob.getRandom().nextInt(GIVES_UP_FOR_UP_TO_MORE));
		}
		return false;
	}

	/** Ring by ring, so the first that fits is among the nearest. */
	private boolean searchLayer(int up) {
		BlockPos from = mob.blockPosition();
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		for (int ring = 0; ring < range; ring++) {
			for (int x = -ring; x <= ring; x++) {
				int step = Math.abs(x) == ring ? 1 : 2 * ring;
				for (int z = -ring; z <= ring; z += step) {
					pos.setWithOffset(from, x, up, z);
					if (mob.isWithinHome(pos) && isValidTarget(mob.level(), pos)) {
						blockPos = pos.immutable();
						return true;
					}
				}
			}
		}
		return false;
	}
}
