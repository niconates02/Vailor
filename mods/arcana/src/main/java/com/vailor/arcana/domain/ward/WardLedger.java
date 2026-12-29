package com.vailor.arcana.domain.ward;

import com.vailor.core.published.WorldPosition;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

/** Every ward in one dimension. An altar holds one ward at a time; wards of different altars may overlap. */
public final class WardLedger {
	private final List<Ward> wards = new ArrayList<>();

	public WardLedger() {
	}

	public WardLedger(List<Ward> wards) {
		this.wards.addAll(wards);
	}

	public List<Ward> wards() {
		return List.copyOf(wards);
	}

	public void raise(Ward ward, long now) {
		if (heldBy(ward.center(), now).isPresent()) {
			throw new IllegalStateException("This altar already holds a ward");
		}
		wards.add(ward);
	}

	public Optional<Ward> heldBy(WorldPosition altar, long now) {
		return wards.stream().filter(ward -> ward.isActive(now) && ward.center().equals(altar)).findFirst();
	}

	/** The active ward covering this place that will last longest. */
	public Optional<Ward> covering(WorldPosition position, long now) {
		return wards.stream().filter(ward -> ward.isActive(now) && ward.covers(position))
				.max((a, b) -> Long.compare(a.expiresAt(), b.expiresAt()));
	}

	/** Removes and returns wards whose time is up or whose altar is gone. */
	public List<WardFading> sweep(long now, Predicate<Ward> altarLost) {
		List<WardFading> faded = new ArrayList<>();
		for (Iterator<Ward> all = wards.iterator(); all.hasNext();) {
			Ward ward = all.next();
			if (!ward.isActive(now)) {
				faded.add(new WardFading(ward, WardFading.Reason.EXPIRED));
				all.remove();
			} else if (altarLost.test(ward)) {
				faded.add(new WardFading(ward, WardFading.Reason.ALTAR_LOST));
				all.remove();
			}
		}
		return faded;
	}
}
