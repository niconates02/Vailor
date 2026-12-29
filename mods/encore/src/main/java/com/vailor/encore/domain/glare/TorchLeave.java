package com.vailor.encore.domain.glare;

/**
 * Whether a glare may put down a torch. Everything has to be true, and the first thing is that it was
 * told it may. Whether the ground is guarded is asked last, and elsewhere.
 */
public record TorchLeave(boolean told, boolean hasTorch, boolean ownerNear, boolean ownerMayBuild, boolean mobsMayChangeBlocks) {
	public boolean isGiven() {
		return told && hasTorch && ownerNear && ownerMayBuild && mobsMayChangeBlocks;
	}
}
