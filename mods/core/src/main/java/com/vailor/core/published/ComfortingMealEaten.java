package com.vailor.core.published;

import com.vailor.core.event.DomainEvent;
import java.util.UUID;

/** @param benefitPercent 100 for a welcome meal, less when the player is tired of it */
public record ComfortingMealEaten(UUID player, int benefitPercent) implements DomainEvent {
}
