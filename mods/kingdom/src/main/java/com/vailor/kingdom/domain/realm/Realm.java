package com.vailor.kingdom.domain.realm;

import com.vailor.kingdom.domain.Spot;
import com.vailor.kingdom.domain.building.Building;
import com.vailor.kingdom.domain.person.Subject;
import com.vailor.kingdom.domain.work.Ledger;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/**
 * One player's settlement. The only thing allowed to give out beds and posts, so no two people ever
 * hold the same one.
 */
public final class Realm {
	/** How far the land reaches from the hearthstone along the ground, in blocks. */
	public static final int REACH = 64;
	/** The kind of building decrees are made in. */
	public static final String THRONE = "throne_hall";
	/** A realm keeps this much clear between its land and another's. */
	private static final int GAP = 16;

	/** Someone who died, for the last pages of the book. */
	public record Departed(String name, long arrivedAt, long diedAt, String cause) {
	}

	private final UUID id;
	private final UUID ruler;
	private final long foundedAt;
	private final Map<UUID, Building> buildings = new LinkedHashMap<>();
	private final Map<UUID, Subject> subjects = new LinkedHashMap<>();
	private final List<Departed> departed = new ArrayList<>();
	private final Lore lore;
	private String rulerName;
	private String name;
	private String colour;
	private String dimension;
	private Spot hearth;
	/** False while the hearthstone is missing. Nothing else about the realm changes. */
	private boolean lit;
	private @Nullable Long newcomerAt;
	private long lastTrouble;
	/** How many of an item the ruler wants to have in store, by the item's id. */
	private final Map<String, Integer> keeps = new TreeMap<>();
	/** Chests nobody but players touches. */
	private final Set<Spot> privateChests = new LinkedHashSet<>();
	private Ledger ledger = new Ledger();
	private Defence defence = new Defence();
	private Quarrels quarrels = new Quarrels();
	private Feasts feasts = new Feasts();
	private Decrees decrees = new Decrees();

	public Realm(UUID id, UUID ruler, String rulerName, String name, String colour, String dimension, Spot hearth, boolean lit, long foundedAt,
			@Nullable Long newcomerAt, long lastTrouble, Collection<Building> buildings, Collection<Subject> subjects,
			Collection<Departed> departed, Lore lore) {
		this.id = id;
		this.ruler = ruler;
		this.rulerName = rulerName;
		this.name = name;
		this.colour = colour;
		this.dimension = dimension;
		this.hearth = hearth;
		this.lit = lit;
		this.foundedAt = foundedAt;
		this.newcomerAt = newcomerAt;
		this.lastTrouble = lastTrouble;
		buildings.forEach(building -> this.buildings.put(building.id(), building));
		subjects.forEach(subject -> this.subjects.put(subject.id(), subject));
		this.departed.addAll(departed);
		this.lore = lore;
	}

	public static Realm found(UUID ruler, String rulerName, String name, String colour, String dimension, Spot hearth, long now) {
		return new Realm(UUID.randomUUID(), ruler, rulerName, name, colour, dimension, hearth, true, now, null, Long.MIN_VALUE / 2,
				List.of(), List.of(), List.of(), new Lore());
	}

	// ---- Land

	public boolean contains(String where, Spot spot) {
		return dimension.equals(where) && Math.abs(spot.x() - hearth.x()) <= REACH && Math.abs(spot.z() - hearth.z()) <= REACH;
	}

	/** Whether a hearthstone here would leave the two realms without room between them. */
	public boolean isTooCloseTo(String where, Spot spot) {
		int apart = 2 * REACH + GAP;
		return dimension.equals(where) && Math.abs(spot.x() - hearth.x()) < apart && Math.abs(spot.z() - hearth.z()) < apart;
	}

	public void hearthLost() {
		lit = false;
	}

	/** @return false if the realm has a hearthstone, or stands too far from here to be moved to this one */
	public boolean relight(String where, Spot spot) {
		boolean empty = buildings.isEmpty() && subjects.isEmpty();
		if (lit || !empty && !contains(where, spot)) {
			return false;
		}
		dimension = where;
		hearth = spot;
		lit = true;
		return true;
	}

	// ---- Buildings

	public void add(Building building) {
		buildings.put(building.id(), building);
	}

	public @Nullable Building remove(UUID building) {
		return buildings.remove(building);
	}

	public Collection<Building> buildings() {
		return List.copyOf(buildings.values());
	}

	public Optional<Building> building(@Nullable UUID building) {
		return Optional.ofNullable(building == null ? null : buildings.get(building));
	}

	public Optional<Building> buildingAt(Spot charter) {
		return buildings.values().stream().filter(building -> building.charter().equals(charter)).findFirst();
	}

	/** The sound building someone lives in. */
	public Optional<Building> homeOf(Subject subject) {
		return subject.bed() == null ? Optional.empty() : building(subject.bed().building());
	}

	// ---- Goods

	public Map<String, Integer> keeps() {
		return Map.copyOf(keeps);
	}

	/** @param amount none to leave it to the workers */
	public void keep(String item, int amount) {
		if (amount > 0) {
			keeps.put(item, amount);
		} else {
			keeps.remove(item);
		}
	}

	public Set<Spot> privateChests() {
		return Collections.unmodifiableSet(privateChests);
	}

	public void setPrivate(Spot chest, boolean closed) {
		if (closed) {
			privateChests.add(chest);
		} else {
			privateChests.remove(chest);
		}
	}

	public Ledger ledger() {
		return ledger;
	}

	/** Takes over what was saved about its goods. */
	public Realm withGoods(Map<String, Integer> savedKeeps, Collection<Spot> savedPrivate, Ledger savedLedger) {
		savedKeeps.forEach(this::keep);
		privateChests.addAll(savedPrivate);
		ledger = savedLedger;
		return this;
	}

	public Defence defence() {
		return defence;
	}

	public Realm withDefence(Defence saved) {
		defence = saved;
		return this;
	}

	public Quarrels quarrels() {
		return quarrels;
	}

	public Realm withQuarrels(Quarrels saved) {
		quarrels = saved;
		return this;
	}

	public Feasts feasts() {
		return feasts;
	}

	public Realm withFeasts(Feasts saved) {
		feasts = saved;
		return this;
	}

	public Decrees decrees() {
		return decrees;
	}

	public Realm withDecrees(Decrees saved) {
		decrees = saved;
		return this;
	}

	/** A place the ruler built to rule from. */
	public Optional<Building> throne() {
		return buildings.values().stream().filter(building -> building.kind().equals(THRONE) && building.isSound()).findFirst();
	}

	/** Without a throne to speak from, the ruler's words are only words. */
	public boolean inForce(Decree decree) {
		return decrees.standing().contains(decree) && throne().isPresent();
	}

	// ---- People

	public Collection<Subject> subjects() {
		return List.copyOf(subjects.values());
	}

	public Optional<Subject> subject(UUID subject) {
		return Optional.ofNullable(subjects.get(subject));
	}

	public int population() {
		return subjects.size();
	}

	public void welcome(Subject subject) {
		subjects.put(subject.id(), subject);
	}

	public Optional<Subject> sleeperIn(Subject.Bed bed) {
		return subjects.values().stream().filter(subject -> bed.equals(subject.bed())).findFirst();
	}

	/** @return false, changing nothing, if someone else has it */
	public boolean giveBed(Subject subject, Subject.Bed bed) {
		if (sleeperIn(bed).filter(sleeper -> sleeper != subject).isPresent()) {
			return false;
		}
		subject.moveInto(bed);
		return true;
	}

	public long holders(UUID building, String post) {
		return subjects.values().stream().filter(subject -> subject.job() != null && subject.job().building().equals(building)
				&& subject.job().post().equals(post)).count();
	}

	/** @return false, changing nothing, if every place is taken */
	public boolean givePost(Subject subject, Subject.Job job, int places) {
		boolean already = subject.job() != null && subject.job().building().equals(job.building()) && subject.job().post().equals(job.post());
		if (!already && holders(job.building(), job.post()) >= places) {
			return false;
		}
		subject.takeUp(job);
		return true;
	}

	/** @return who died, or null if nobody here has that id */
	public @Nullable Subject bury(UUID who, long now, String cause) {
		Subject dead = subjects.remove(who);
		if (dead != null) {
			departed.add(new Departed(dead.name().full(), dead.arrivedAt(), now, cause));
			lore.forget(who);
			quarrels.forget(who);
			lastTrouble = now;
		}
		return dead;
	}

	public List<Departed> departed() {
		return List.copyOf(departed);
	}

	// ---- Newcomers

	public @Nullable Long newcomerAt() {
		return newcomerAt;
	}

	public void expectNewcomer(@Nullable Long at) {
		newcomerAt = at;
	}

	/** When someone of the realm last went down or died. */
	public long lastTrouble() {
		return lastTrouble;
	}

	public void troubled(long now) {
		lastTrouble = now;
	}

	// ---- About it

	public UUID id() {
		return id;
	}

	public UUID ruler() {
		return ruler;
	}

	public String rulerName() {
		return rulerName;
	}

	public void rulerIsCalled(String current) {
		rulerName = current;
	}

	public String name() {
		return name;
	}

	public void rename(String newName) {
		name = newName;
	}

	public String colour() {
		return colour;
	}

	public void recolour(String newColour) {
		colour = newColour;
	}

	public String dimension() {
		return dimension;
	}

	public Spot hearth() {
		return hearth;
	}

	public boolean isLit() {
		return lit;
	}

	public long foundedAt() {
		return foundedAt;
	}

	public Lore lore() {
		return lore;
	}
}
