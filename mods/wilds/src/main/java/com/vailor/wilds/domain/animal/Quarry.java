package com.vailor.wilds.domain.animal;

/**
 * A possible meal.
 *
 * @param keptByPlayer named, leashed, tamed, saddled, ridden or released from a bucket
 * @param othersNearby animals of the same kind around it, not counting itself
 */
public record Quarry(boolean keptByPlayer, boolean young, int othersNearby) {
}
