package com.vailor.kingdom.domain.building;

import com.vailor.kingdom.domain.style.Grade.Judgement;
import com.vailor.kingdom.domain.Spot;
import java.util.List;
import org.jspecify.annotations.Nullable;

/**
 * What was found when a building was walked through.
 *
 * @param complete false when part of it was not loaded. Such a survey proves nothing and must not
 *     replace an earlier one.
 * @param shortfalls everything still missing; a sound building has none
 * @param comfort how pleasant it is, from 0 to 1
 * @param style how well it is built. Null for plots, towers and what could not be judged.
 */
public record Survey(boolean complete, List<Shortfall> shortfalls, @Nullable Box bounds, List<Spot> beds, List<Spot> storage,
		List<Spot> workstations, List<Spot> entrances, int floor, double comfort, @Nullable Judgement style) {
	public static final Survey UNFINISHED = new Survey(false, List.of(), null, List.of(), List.of(), List.of(), List.of(), 0, 0);

	public Survey(boolean complete, List<Shortfall> shortfalls, @Nullable Box bounds, List<Spot> beds, List<Spot> storage,
			List<Spot> workstations, List<Spot> entrances, int floor, double comfort) {
		this(complete, shortfalls, bounds, beds, storage, workstations, entrances, floor, comfort, null);
	}

	public Survey {
		shortfalls = List.copyOf(shortfalls);
		beds = List.copyOf(beds);
		storage = List.copyOf(storage);
		workstations = List.copyOf(workstations);
		entrances = List.copyOf(entrances);
	}

	static Survey failed(Shortfall why) {
		return new Survey(true, List.of(why), null, List.of(), List.of(), List.of(), List.of(), 0, 0);
	}

	public boolean isSound() {
		return complete && shortfalls.isEmpty();
	}
}
