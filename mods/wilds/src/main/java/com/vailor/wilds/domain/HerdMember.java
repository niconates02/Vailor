package com.vailor.wilds.domain;

import java.util.UUID;

/** One animal as the herd sees it right now. */
public record HerdMember(UUID id, Spot at, boolean young, Temperament temperament) {
}
