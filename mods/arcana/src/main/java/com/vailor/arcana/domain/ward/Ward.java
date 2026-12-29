package com.vailor.arcana.domain.ward;

import com.vailor.core.published.WorldPosition;
import java.util.Objects;
import java.util.UUID;

/** A protected sphere around an altar that lasts until a fixed game time. */
public record Ward(UUID id, WorldPosition center, double radius, long expiresAt) {
	public Ward {
		Objects.requireNonNull(id, "id");
		Objects.requireNonNull(center, "center");
		if (!(radius > 0) || Double.isInfinite(radius)) {
			throw new IllegalArgumentException("Ward radius must be positive: " + radius);
		}
	}

	public boolean isActive(long now) {
		return now < expiresAt;
	}

	public long ticksLeft(long now) {
		return Math.max(0, expiresAt - now);
	}

	/** The edge itself counts as inside. */
	public boolean covers(WorldPosition position) {
		return center.distanceSquaredTo(position) <= radius * radius;
	}
}
