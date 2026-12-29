package com.vailor.kingdom.domain.person;

import com.vailor.kingdom.domain.Spot;
import com.vailor.kingdom.domain.mind.Activity;
import com.vailor.kingdom.domain.realm.Wish;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/**
 * A person of the realm. This record of them is the person; the body walking about in the world is
 * looked after by the game, and can be made again if it is lost.
 */
public final class Subject {
	/** Where someone lives. */
	public record Bed(UUID building, Spot spot) {
	}

	/** @param chosen whether the ruler picked it. Those are never changed for them. */
	public record Job(UUID building, String post, boolean chosen) {
	}

	/** Where their body last was. */
	public record Whereabouts(String dimension, Spot spot, long at) {
	}

	private final UUID id;
	private final PersonName name;
	private final Looks looks;
	private final Personality personality;
	private final long arrivedAt;

	private Needs needs = Needs.ON_ARRIVAL;
	private Skills skills = new Skills();
	private Memories memories = new Memories();
	private Bonds bonds = new Bonds();
	private @Nullable Bed bed;
	private @Nullable Job job;
	/** The ruler told them to take no post. */
	private boolean excused;
	private Orders orders = Orders.NONE;
	private @Nullable Spot waitingAt;
	private @Nullable Injury injury;
	private int provisions;
	private @Nullable Whereabouts whereabouts;
	/** Counts the bodies they have had, so an old one that turns up later can be told apart. */
	private int body;
	private long livedUntil;
	private Service service = Service.NONE;
	/** The patrol route they walk, or 0 to go round the town as they see fit. */
	private int route;
	private @Nullable Wish wish;
	/** When they last asked for something, or 0. */
	private long wishedAt;

	public Subject(UUID id, PersonName name, Looks looks, Personality personality, long arrivedAt) {
		this.id = id;
		this.name = name;
		this.looks = looks;
		this.personality = personality;
		this.arrivedAt = arrivedAt;
		this.livedUntil = arrivedAt;
	}

	/** A person as they were saved. */
	public static Subject restore(UUID id, PersonName name, Looks looks, Personality personality, long arrivedAt, State state) {
		var subject = new Subject(id, name, looks, personality, arrivedAt);
		subject.needs = state.needs;
		subject.skills = state.skills;
		subject.memories = state.memories;
		subject.bonds = state.bonds;
		subject.bed = state.bed;
		subject.job = state.job;
		subject.excused = state.excused;
		subject.orders = state.orders;
		subject.waitingAt = state.waitingAt;
		subject.injury = state.injury;
		subject.provisions = state.provisions;
		subject.whereabouts = state.whereabouts;
		subject.body = state.body;
		subject.livedUntil = state.livedUntil;
		subject.service = state.service;
		subject.route = state.route;
		subject.wish = state.wish;
		subject.wishedAt = state.wishedAt;
		return subject;
	}

	/** Everything about a person that changes. */
	public record State(Needs needs, Skills skills, Memories memories, Bonds bonds, @Nullable Bed bed, @Nullable Job job, boolean excused,
			Orders orders, @Nullable Spot waitingAt, @Nullable Injury injury, int provisions, @Nullable Whereabouts whereabouts, int body,
			long livedUntil, Service service, int route, @Nullable Wish wish, long wishedAt) {
	}

	public State state() {
		return new State(needs, skills, memories, bonds, bed, job, excused, orders, waitingAt, injury, provisions, whereabouts, body, livedUntil,
				service, route, wish, wishedAt);
	}

	// ---- Living

	/**
	 * Time passing for someone whose body is in the world.
	 *
	 * @param skill the post being practised, if they are working
	 */
	public void live(int ticks, long now, Activity doing, Temper temper, double bedComfort, boolean threatened, @Nullable String skill) {
		needs = needs.after(ticks, doing, temper, bedComfort, threatened);
		memories.fade(ticks, temper);
		bonds.forgive(ticks, temper);
		if (skill != null && doing == Activity.WORK) {
			skills.practise(skill, ticks, temper);
		}
		livedUntil = now;
	}

	/** Makes up for time their part of the world was not loaded. */
	public void catchUp(long now, Temper temper) {
		long missed = now - livedUntil;
		if (missed > 0) {
			needs = needs.unwatched(missed);
			memories.fade(missed, temper);
			bonds.forgive(missed, temper);
		}
		livedUntil = now;
	}

	public void eat(double nourishment) {
		needs = needs.fed(nourishment);
	}

	public void cheer(double amount) {
		needs = needs.cheered(amount);
	}

	/** @return false if they have nothing with them */
	public boolean eatProvisions() {
		if (provisions == 0) {
			return false;
		}
		provisions--;
		return true;
	}

	public void pack(int meals) {
		provisions = Math.max(0, meals);
	}

	// ---- Harm

	public boolean isDown() {
		return injury != null;
	}

	public void goDown() {
		injury = Injury.fresh();
		orders = Orders.NONE;
		waitingAt = null;
	}

	/** @param held see {@link Injury#after} */
	public void lieHurt(int ticks, boolean held) {
		if (injury != null) {
			injury = injury.after(ticks, held);
		}
	}

	/** @return whether that was enough to get them back on their feet */
	public boolean tend(int ticks) {
		if (injury == null) {
			return false;
		}
		injury = injury.tend(ticks);
		if (injury.isRescued()) {
			injury = null;
			return true;
		}
		return false;
	}

	public @Nullable Injury injury() {
		return injury;
	}

	// ---- Keeping watch

	public Service service() {
		return service;
	}

	public Rank rank() {
		return Rank.of(service);
	}

	/** @return whether it earned them a higher rank */
	public boolean served(Service more) {
		Rank before = rank();
		service = more;
		return rank() != before;
	}

	public int route() {
		return route;
	}

	public void walkRoute(int number) {
		route = number;
	}

	// ---- What they ask of the ruler

	public @Nullable Wish wish() {
		return wish;
	}

	public long wishedAt() {
		return wishedAt;
	}

	public void ask(Wish forThis) {
		wish = forThis;
		wishedAt = forThis.since();
	}

	/** It was done, or there is no longer any sense in it. */
	public void wishIsOver(long now) {
		wish = null;
		wishedAt = now;
	}

	// ---- What the ruler asks

	public void follow() {
		orders = Orders.FOLLOW;
		waitingAt = null;
	}

	public void waitAt(Spot spot) {
		orders = Orders.WAIT;
		waitingAt = spot;
	}

	public void dismiss() {
		orders = Orders.NONE;
		waitingAt = null;
	}

	public Orders orders() {
		return orders;
	}

	public @Nullable Spot waitingAt() {
		return waitingAt;
	}

	// ---- Home and work. Only the realm changes these, because it knows what is taken.

	public @Nullable Bed bed() {
		return bed;
	}

	public void moveInto(@Nullable Bed newBed) {
		bed = newBed;
	}

	public @Nullable Job job() {
		return job;
	}

	public void takeUp(@Nullable Job newJob) {
		job = newJob;
		excused = false;
	}

	/** Takes away their post and offers them no other. */
	public void excuse() {
		job = null;
		excused = true;
	}

	public boolean isExcused() {
		return excused;
	}

	// ---- The body

	public int body() {
		return body;
	}

	/** @return the number of the new body. Any earlier one is no longer them. */
	public int newBody() {
		return ++body;
	}

	public @Nullable Whereabouts whereabouts() {
		return whereabouts;
	}

	public void seenAt(Whereabouts where) {
		whereabouts = where;
	}

	// ---- Who they are

	public UUID id() {
		return id;
	}

	public PersonName name() {
		return name;
	}

	public Looks looks() {
		return looks;
	}

	public Personality personality() {
		return personality;
	}

	public long arrivedAt() {
		return arrivedAt;
	}

	public Needs needs() {
		return needs;
	}

	public void setNeeds(Needs changed) {
		needs = changed;
	}

	public Skills skills() {
		return skills;
	}

	public Memories memories() {
		return memories;
	}

	public Bonds bonds() {
		return bonds;
	}

	public int provisions() {
		return provisions;
	}
}
