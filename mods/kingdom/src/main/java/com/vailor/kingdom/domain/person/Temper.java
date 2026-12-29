package com.vailor.kingdom.domain.person;

import com.vailor.kingdom.domain.mind.Activity;
import com.vailor.kingdom.domain.mind.When;
import java.util.List;
import java.util.Set;
import java.util.function.ToDoubleFunction;

/** Everything someone's traits add up to. */
public final class Temper {
	public static final Temper ORDINARY = new Temper(List.of());

	private final List<Trait> traits;

	private Temper(List<Trait> traits) {
		this.traits = List.copyOf(traits);
	}

	public static Temper of(List<Trait> traits) {
		return traits.isEmpty() ? ORDINARY : new Temper(traits);
	}

	public boolean has(String traitId) {
		return traits.stream().anyMatch(trait -> trait.id().equals(traitId));
	}

	public List<Trait> traits() {
		return traits;
	}

	public double pull(Activity toward, Set<When> circumstances) {
		double pull = 0;
		for (Trait trait : traits) {
			for (Leaning leaning : trait.leanings()) {
				if (leaning.toward() == toward && circumstances.contains(leaning.when())) {
					pull += leaning.pull();
				}
			}
		}
		return pull;
	}

	public double rate(Need need) {
		return product(trait -> trait.needs().getOrDefault(need, 1.0));
	}

	public double rise() {
		return sum(Trait::rise);
	}

	public double retire() {
		return sum(Trait::retire);
	}

	public double nerve() {
		return sum(Trait::nerve);
	}

	public double notice() {
		return product(Trait::notice);
	}

	public double pace() {
		return product(Trait::pace);
	}

	public double warmth() {
		return product(Trait::warmth);
	}

	public double learning() {
		return product(Trait::learning);
	}

	public double grudge() {
		return product(Trait::grudge);
	}

	public double gratitude() {
		return product(Trait::gratitude);
	}

	private double sum(ToDoubleFunction<Trait> part) {
		double sum = 0;
		for (Trait trait : traits) {
			sum += part.applyAsDouble(trait);
		}
		return sum;
	}

	private double product(ToDoubleFunction<Trait> part) {
		double product = 1;
		for (Trait trait : traits) {
			product *= part.applyAsDouble(trait);
		}
		return product;
	}
}
