package com.vailor.dread.domain;

/**
 * What the body of a lurking thing can tell. Note what is missing: it never knows where a player is.
 *
 * @param here     where it lies
 * @param wet      it is in water
 * @param driven   fire is on it or beside it, or it lies on protected ground
 * @param headroom there is space above it to rear up in
 * @param watched  a player has it in view
 */
public record Surroundings(Spot here, boolean wet, boolean driven, boolean headroom, boolean watched) {
}
