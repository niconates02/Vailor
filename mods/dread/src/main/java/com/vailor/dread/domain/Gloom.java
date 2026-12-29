package com.vailor.dread.domain;

/**
 * What a light-eater knows at one moment.
 *
 * @param hasPlayer there is somebody to come for
 * @param playerLit that player stands in good light, or holds one
 * @param light     block light where it is itself, or the light a player holds out to it
 * @param hasFlame  there is a light left that it may put out
 * @param inReach   that light is near enough to draw on
 * @param repelled  it is on protected ground, or under the open sky by day
 */
public record Gloom(boolean hasPlayer, boolean playerLit, int light, boolean hasFlame, boolean inReach, boolean repelled) {
}
