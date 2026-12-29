package com.vailor.core.published;

import com.vailor.core.event.DomainEvent;

/**
 * Something was loud. Anything that stays loud publishes this about once a second, so listeners
 * need no memory of what is running.
 *
 * @param reach how far away it can be heard, in blocks
 */
public record NoiseMade(WorldPosition where, double reach) implements DomainEvent {
}
