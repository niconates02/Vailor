package com.vailor.dread.infrastructure;

import com.vailor.dread.domain.Presence;
import net.minecraft.server.level.ServerPlayer;

/** An entity that frightens players just by being there. */
public interface DreadSource {
	/** No source is felt from further away than this, in blocks. */
	double MAX_REACH = 40;

	Presence presenceTo(ServerPlayer player);

	/** Whether it passes for something harmless at this moment. */
	default boolean isInDisguise() {
		return false;
	}
}
