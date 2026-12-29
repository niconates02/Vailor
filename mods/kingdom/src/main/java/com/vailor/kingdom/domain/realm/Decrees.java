package com.vailor.kingdom.domain.realm;

import java.util.Collection;
import java.util.Collections;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/** What the ruler has ordered, and what is owed because of it. Whether it holds also takes a throne: see {@link Realm#inForce}. */
public final class Decrees {
	public static final int MOST = 2;
	/** One in so many of what people make. */
	public static final int TAX = 10;

	private final Set<Decree> standing = EnumSet.noneOf(Decree.class);
	/** What was made since the last of it was handed over, by item. */
	private final Map<String, Integer> made = new TreeMap<>();

	public Decrees() {
	}

	public Decrees(Collection<Decree> standing, Map<String, Integer> made) {
		this.standing.addAll(standing);
		this.made.putAll(made);
	}

	public Set<Decree> standing() {
		return Collections.unmodifiableSet(standing);
	}

	/** @return false, changing nothing, if there are as many as people can keep in mind */
	public boolean proclaim(Decree decree) {
		return standing.contains(decree) || standing.size() < MOST && standing.add(decree);
	}

	/** Debts go with the tax. */
	public void repeal(Decree decree) {
		standing.remove(decree);
		if (decree == Decree.TAXES) {
			made.clear();
		}
	}

	public Map<String, Integer> made() {
		return Collections.unmodifiableMap(made);
	}

	/** Counts goods as they are made. Nothing else is ever taxed. */
	public void made(String item, int count) {
		made.merge(item, count, Integer::sum);
	}

	public int owed(String item) {
		return made.getOrDefault(item, 0) / TAX;
	}

	public void paid(String item, int count) {
		made.computeIfPresent(item, (id, before) -> before - count * TAX > 0 ? before - count * TAX : null);
	}
}
