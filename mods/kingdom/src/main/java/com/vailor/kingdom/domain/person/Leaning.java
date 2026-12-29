package com.vailor.kingdom.domain.person;

import com.vailor.kingdom.domain.mind.Activity;
import com.vailor.kingdom.domain.mind.When;

/** A pull towards an activity, or away from it when negative, in some circumstance. */
public record Leaning(Activity toward, When when, double pull) {
}
