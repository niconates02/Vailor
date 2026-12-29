package com.vailor.encore.domain.meerkat;

/** One meerkat's part in the watch: forage, take a turn standing guard, and call when something dangerous comes. */
public final class WatchDuty {
	public static final int TURN = 1_200;
	public static final int REST = 600;
	/** While the same danger stays in sight. Any more often and nobody would want them near a base. */
	public static final int TICKS_BETWEEN_CALLS = 200;
	/** Between one danger and the next. */
	static final int CATCHES_BREATH = 50;
	/** Danger that slips behind a rock for a moment is still there. */
	static final int STAYS_ALERT = 60;

	private boolean onWatch;
	private int ticks = REST;
	private int sinceDanger = STAYS_ALERT;
	private int sinceCall = TICKS_BETWEEN_CALLS;

	public static WatchDuty resume(boolean onWatch, int ticks) {
		WatchDuty duty = new WatchDuty();
		duty.onWatch = onWatch;
		duty.ticks = Math.max(0, ticks);
		return duty;
	}

	public void tick() {
		ticks++;
		sinceCall++;
		sinceDanger = Math.min(STAYS_ALERT, sinceDanger + 1);
		// Nobody hands over while something is out there.
		if (onWatch && ticks >= TURN && !isAlarmed()) {
			standDown();
		}
	}

	public boolean mayTakeOver(boolean someoneWatches) {
		return !onWatch && !someoneWatches && ticks >= REST;
	}

	public void takeOver() {
		onWatch = true;
		ticks = 0;
	}

	public void standDown() {
		onWatch = false;
		ticks = 0;
		sinceDanger = STAYS_ALERT;
	}

	/** Danger is in sight. Returns whether to call out now. */
	public boolean spot() {
		if (!onWatch) {
			return false;
		}
		boolean isNew = !isAlarmed();
		sinceDanger = 0;
		if (sinceCall < (isNew ? CATCHES_BREATH : TICKS_BETWEEN_CALLS)) {
			return false;
		}
		sinceCall = 0;
		return true;
	}

	public boolean isOnWatch() {
		return onWatch;
	}

	public boolean isAlarmed() {
		return onWatch && sinceDanger < STAYS_ALERT;
	}

	public int ticks() {
		return ticks;
	}
}
