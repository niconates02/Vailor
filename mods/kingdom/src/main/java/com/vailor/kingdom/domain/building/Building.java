package com.vailor.kingdom.domain.building;

import com.vailor.kingdom.domain.Spot;
import com.vailor.kingdom.domain.building.Cell.Matter;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/** A place the player built and chartered, with what the last full survey of it found. */
public final class Building {
	public static final int HERD = 6;

	private final UUID id;
	private final String kind;
	private final Spot charter;
	private Survey survey;
	private int meals;
	private @Nullable Blueprint blueprint;
	/** Gaps the ruler has asked to have filled in again. */
	private final Set<Spot> repairs = new LinkedHashSet<>();
	/** How many animals of a kind to keep, where animals are kept. */
	private int herd = HERD;

	public Building(UUID id, String kind, Spot charter, Survey survey, int meals) {
		this.id = id;
		this.kind = kind;
		this.charter = charter;
		this.survey = survey;
		this.meals = meals;
	}

	/**
	 * Takes in a new survey. One that could not finish changes nothing. One that found a hole in the
	 * wall saw nothing past it, so beds and chests known from before still count if they are there.
	 *
	 * @return whether anything about the building changed
	 */
	public boolean surveyed(Survey latest, SurveySite site) {
		if (!latest.complete()) {
			return false;
		}
		Survey known = latest.bounds() != null ? latest : new Survey(true, latest.shortfalls(), survey.bounds(),
				remaining(survey.beds(), Matter.BED, site), remaining(survey.storage(), Matter.STORAGE, site),
				remaining(survey.workstations(), Matter.WORKSTATION, site), survey.entrances(),
				survey.floor(), survey.comfort(), survey.style());
		boolean changed = !known.equals(survey);
		survey = known;
		return changed;
	}

	private static List<Spot> remaining(List<Spot> spots, Matter matter, SurveySite site) {
		return spots.stream().filter(spot -> {
			Matter now = site.at(spot).matter();
			return now == matter || now == Matter.UNKNOWN;
		}).toList();
	}

	public UUID id() {
		return id;
	}

	public String kind() {
		return kind;
	}

	public Spot charter() {
		return charter;
	}

	public Survey survey() {
		return survey;
	}

	public boolean isSound() {
		return survey.isSound();
	}

	public @Nullable Blueprint blueprint() {
		return blueprint;
	}

	public void drawn(@Nullable Blueprint latest) {
		blueprint = latest;
	}

	public Set<Spot> repairs() {
		return Collections.unmodifiableSet(repairs);
	}

	public void repair(Collection<Spot> gaps) {
		repairs.addAll(gaps);
	}

	/** A gap was filled, or its owner wants it as it is. */
	public void settled(Collection<Spot> places) {
		repairs.removeAll(places);
	}

	public int herd() {
		return herd;
	}

	public void keepHerd(int animals) {
		herd = Math.clamp(animals, 2, 64);
	}

	/** Meals lying in its storage when it was last counted. */
	public int meals() {
		return meals;
	}

	public void counted(int mealsFound) {
		meals = Math.max(0, mealsFound);
	}
}
