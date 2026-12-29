package com.vailor.dread.domain;

/**
 * What a visitor knows at one moment.
 *
 * @param welcome  the door is still there and not barred, and behind it is somebody awake whom it may visit
 * @param arrived  it stands beside the door
 * @param shut     the door is closed
 * @param opened   a person has opened the door since the last look
 * @param met      a person is outside with it and nothing stands between them
 * @param seen     a player can see it
 * @param repelled it is day, or it stands on protected ground
 * @param light    block light where it stands
 * @param hasPrey  whoever let it in is still about
 * @param cutOff   there is no way to them
 */
public record Doorstep(boolean welcome, boolean arrived, boolean shut, boolean opened, boolean met, boolean seen,
		boolean repelled, int light, boolean hasPrey, boolean cutOff) {
}
