package com.vailor.arcana.infrastructure.ritual;

import com.vailor.arcana.domain.ritual.Ritual;

/** A ritual's rules joined to its effect in the game. */
public record RitualDefinition(Ritual ritual, RitualEffect effect) {
}
