package com.vailor.kingdom.domain.style;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.function.ToDoubleFunction;

/** How well a building is made, read from what its builder did. No style is better than another, and nothing has to be bought. */
public enum Grade {
	// The keys are kept in saves.
	HOVEL("hovel", 0),
	COTTAGE("cottage", 0.35),
	HOUSE("house", 0.58),
	FINE_HOUSE("fine_house", 0.85);

	private static final int STEPS_TOLD = 2;
	private static final double DONE = 0.99;

	private final String key;
	private final double from;

	Grade(String key, double from) {
		this.key = key;
		this.from = from;
	}

	public String key() {
		return key;
	}

	/** What a building is judged by. Each part counts up to a limit, so piling up one thing does not help. */
	public enum Step {
		FRAME("frame", 1.5, facts -> Math.max(share(facts.framedCorners(), facts.corners()) / Wanted.CORNERS, share(facts.posts(), facts.walls()) / Wanted.POSTS)),
		WALLS("walls", 1.5, facts -> (facts.wallMaterials().values().stream().filter(share -> share >= Wanted.MATERIAL).count() - 1) / Wanted.MORE_MATERIALS),
		ROOF("roof", 1.5, facts -> share(facts.slopes(), facts.roof()) >= Wanted.SLOPE ? 1 : facts.ownRoof() ? Wanted.FLAT_ROOF : 0),
		WINDOWS("windows", 1.5, facts -> 0.5 * upToOne(facts.windowSides() / Wanted.SIDES) + 0.5 * upToOne(facts.windows() / Math.clamp(facts.floor() / 8.0, 2, 8))),
		FOOTING("footing", 1, facts -> facts.footing() ? 1 : 0),
		FURNITURE("furniture", 1.5, facts -> facts.sorts() / Wanted.SORTS),
		LIGHT("light", 1, facts -> facts.light() / Wanted.LIGHT);

		private final String key;
		private final double weight;
		private final ToDoubleFunction<Facts> measure;

		Step(String key, double weight, ToDoubleFunction<Facts> measure) {
			this.key = key;
			this.weight = weight;
			this.measure = measure;
		}

		public String key() {
			return key;
		}

		/** From 0, not begun, to 1, nothing left to gain. */
		public double done(Facts facts) {
			return upToOne(measure.applyAsDouble(facts));
		}

		private double left(Facts facts) {
			return weight * (1 - done(facts));
		}
	}

	private static final class Wanted {
		private static final double CORNERS = 0.6;
		private static final double POSTS = 0.12;
		private static final double MATERIAL = 0.06;
		private static final double MORE_MATERIALS = 2;
		private static final double SLOPE = 0.5;
		/** A flat roof with a look of its own is nearly as good. */
		private static final double FLAT_ROOF = 0.75;
		private static final double SIDES = 3;
		private static final double SORTS = 6;
		private static final double LIGHT = 10;
	}

	/** @return the grade with this key, or a hovel for one that is no longer known */
	public static Grade of(String key) {
		return Arrays.stream(values()).filter(grade -> grade.key.equals(key)).findFirst().orElse(HOVEL);
	}

	/**
	 * @param score from 0 to 1
	 * @param next the keys of the {@link Step}s that would improve it most, the best first. Empty when there is nothing left to do.
	 */
	public record Judgement(Grade grade, double score, List<String> next) {
		public Judgement {
			next = List.copyOf(next);
		}
	}

	public static Judgement judge(Facts facts) {
		double all = Arrays.stream(Step.values()).mapToDouble(step -> step.weight).sum();
		double score = Arrays.stream(Step.values()).mapToDouble(step -> step.weight * step.done(facts)).sum() / all;
		Grade grade = Arrays.stream(values()).filter(each -> score >= each.from).reduce(HOVEL, (lower, higher) -> higher);
		List<String> next = Arrays.stream(Step.values()).filter(step -> step.done(facts) < DONE)
				.sorted(Comparator.comparingDouble((Step step) -> step.left(facts)).reversed()).limit(STEPS_TOLD).map(Step::key).toList();
		return new Judgement(grade, score, next);
	}

	private static double share(int part, int whole) {
		return whole == 0 ? 0 : (double) part / whole;
	}

	private static double upToOne(double value) {
		return Math.clamp(value, 0, 1);
	}
}
