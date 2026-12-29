package com.vailor.encore.domain.rascal;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * One rascal's game. It hides, is found, tells where it is off to, and runs to the next place. Whoever finds it
 * three times has earned its present, and it has only one.
 */
public final class HideAndSeek {
	public enum Stage { HIDES, TELLS, RUNS, DONE }

	public enum Find { NOTHING, COUNTS, EARNS_PRESENT }

	public static final int FINDS_FOR_PRESENT = 3;
	/** How long it giggles and points before every move. */
	public static final int TICKS_TO_TELL = 50;
	public static final int TICKS_BETWEEN_HINTS = 140;
	static final int TICKS_BEFORE_TRYING_AGAIN = 100;
	static final int TICKS_TO_RUN = 500;
	static final int TICKS_TO_FORGET = 12_000;

	private final Map<UUID, Integer> finds = new HashMap<>();
	private Stage stage = Stage.HIDES;
	private int ticks;
	private int sinceFind;
	/** Standing beside it is not finding it again: it must have moved since. */
	private boolean freshlyHidden = true;

	public static HideAndSeek resume(boolean done, boolean freshlyHidden, Map<UUID, Integer> finds) {
		HideAndSeek game = new HideAndSeek();
		game.stage = done ? Stage.DONE : Stage.HIDES;
		game.freshlyHidden = freshlyHidden;
		finds.forEach((seeker, count) -> game.finds.put(seeker, Math.clamp(count, 0, FINDS_FOR_PRESENT - 1)));
		return game;
	}

	/** @param watched whether anyone is near enough to play with */
	public void tick(boolean watched) {
		ticks++;
		if (!finds.isEmpty() && ++sinceFind >= TICKS_TO_FORGET) {
			finds.clear();
		}
		if (stage == Stage.RUNS && ticks >= TICKS_TO_RUN) {
			gaveUp();
		} else if (stage == Stage.HIDES && !freshlyHidden && watched && ticks >= TICKS_BEFORE_TRYING_AGAIN) {
			enter(Stage.TELLS);
		}
	}

	public Find foundBy(UUID seeker) {
		if (stage != Stage.HIDES || !freshlyHidden) {
			return Find.NOTHING;
		}
		freshlyHidden = false;
		sinceFind = 0;
		int count = finds.merge(seeker, 1, Integer::sum);
		if (count >= FINDS_FOR_PRESENT) {
			return Find.EARNS_PRESENT;
		}
		enter(Stage.TELLS);
		return Find.COUNTS;
	}

	/** The answer to {@link Find#EARNS_PRESENT}. A seeker who had one lately must wait, but may play on. */
	public void settle(UUID seeker, boolean given) {
		if (given) {
			finds.clear();
			enter(Stage.DONE);
		} else {
			finds.put(seeker, FINDS_FOR_PRESENT - 1);
			enter(Stage.TELLS);
		}
	}

	/** Hitting it loses what that seeker had. */
	public void hurtBy(UUID seeker) {
		finds.remove(seeker);
		if (stage == Stage.HIDES) {
			freshlyHidden = false;
			enter(Stage.TELLS);
		}
	}

	public boolean hasTold() {
		return stage == Stage.TELLS && ticks >= TICKS_TO_TELL;
	}

	public void run() {
		if (!hasTold()) {
			throw new IllegalStateException("It must tell before it runs");
		}
		enter(Stage.RUNS);
	}

	public void arrived() {
		if (stage == Stage.RUNS) {
			freshlyHidden = true;
			enter(Stage.HIDES);
		}
	}

	/** No fair place, or it got stuck: it stays where it is, uncounted, and tries again later. */
	public void gaveUp() {
		if (stage != Stage.DONE) {
			freshlyHidden = false;
			enter(Stage.HIDES);
		}
	}

	public boolean hintIsDue() {
		return stage == Stage.HIDES && freshlyHidden && ticks > 0 && ticks % TICKS_BETWEEN_HINTS == 0;
	}

	private void enter(Stage next) {
		stage = next;
		ticks = 0;
	}

	public Stage stage() {
		return stage;
	}

	public int ticks() {
		return ticks;
	}

	public boolean isFreshlyHidden() {
		return freshlyHidden;
	}

	public boolean isUnderWay() {
		return stage != Stage.DONE && !finds.isEmpty();
	}

	public int findsOf(UUID seeker) {
		return finds.getOrDefault(seeker, 0);
	}

	public Map<UUID, Integer> finds() {
		return Map.copyOf(finds);
	}
}
