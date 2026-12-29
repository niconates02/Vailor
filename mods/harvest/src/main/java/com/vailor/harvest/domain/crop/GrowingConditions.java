package com.vailor.harvest.domain.crop;

/**
 * What a plant finds where it stands.
 *
 * @param companions plants of its own kind in the eight squares around it
 */
public record GrowingConditions(float temperature, boolean watered, int companions) {
}
