package com.vailor.machina.infrastructure;

import com.vailor.machina.domain.drive.Part;

/** A block entity that belongs to a drivetrain. */
public interface DrivePart {
	/** What this block is to the drivetrain right now. */
	Part part();

	Turning turning();

	/**
	 * The game stops ticking this block, though it stays in memory and in its train. Whatever costs
	 * something to do, such as burning fuel, must stop here; the block's next tick may start it again.
	 */
	default void rest() {
	}
}
