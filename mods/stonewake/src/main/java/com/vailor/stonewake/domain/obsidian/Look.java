package com.vailor.stonewake.domain.obsidian;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/** The faces obsidian takes when it comes to life. Which one is chance. Saved by name: never rename them. */
public enum Look {
	KID(Bulk.SMALL),
	CUBE(Bulk.SMALL),
	RAMLING(Bulk.SMALL),
	BULL(Bulk.MIDDLE),
	STACK(Bulk.MIDDLE),
	RAM(Bulk.MIDDLE),
	LONGHORN(Bulk.GREAT),
	YOKE(Bulk.GREAT),
	DEMON(Bulk.GREAT);

	private final Bulk bulk;

	Look(Bulk bulk) {
		this.bulk = bulk;
	}

	public Bulk bulk() {
		return bulk;
	}

	public String id() {
		return name().toLowerCase(Locale.ROOT);
	}

	public static List<Look> of(Bulk bulk) {
		return Arrays.stream(values()).filter(look -> look.bulk == bulk).toList();
	}

	/** @param chance from 0 up to, but not, 1 */
	public static Look any(Bulk bulk, double chance) {
		List<Look> all = of(bulk);
		return all.get((int) (chance * all.size()));
	}

	/** The one of that name, or the first of its size: those built before there were others were bulls without horns. */
	public static Look named(String id, Bulk bulk) {
		return of(bulk).stream().filter(look -> look.id().equals(id)).findFirst().orElseGet(() -> of(bulk).getFirst());
	}
}
