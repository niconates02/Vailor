package com.vailor.harvest.domain;

/**
 * One patch of soil. Recovery is worked out from the clock when someone looks, so resting soil
 * costs nothing while it rests. Times are game ticks.
 *
 * @param stored  fertility at the moment {@code since}
 * @param since   when {@code stored} was last true
 * @param planted a depleting crop stands here, so the soil is not resting
 */
public record Soil(Fertility stored, long since, boolean planted) {
	public static final int HARVEST_COST = 20;
	public static final int COMPOST_GAIN = 30;
	/** One point per in-game twentieth of a day: a day's rest repays one harvest. */
	public static final long REST_TICKS_PER_POINT = 1200;

	public static Soil natural(long now) {
		return new Soil(Fertility.NATURAL, now, false);
	}

	public Fertility fertility(long now) {
		return stored.plus((int) pointsRested(now));
	}

	public Soil planted(long now) {
		return new Soil(fertility(now), now, true);
	}

	/** The crop is gone, however that happened. Rest starts now. */
	public Soil cleared(long now) {
		return planted ? new Soil(stored, now, false) : this;
	}

	public Soil harvested(long now) {
		return harvested(now, HARVEST_COST);
	}

	public Soil harvested(long now, int cost) {
		return new Soil(fertility(now).plus(-cost), now, false);
	}

	/** Fruit was taken but the plant still stands, so the soil pays and does not start to rest. */
	public Soil picked(long now, int cost) {
		return new Soil(fertility(now).plus(-cost), now, true);
	}

	public Soil composted(long now) {
		long progressKept = planted ? now : Math.min(now, since + pointsRested(now) * REST_TICKS_PER_POINT);
		return new Soil(fertility(now).plus(COMPOST_GAIN), progressKept, planted);
	}

	/** No different from soil nobody ever farmed, so there is nothing worth remembering. */
	public boolean isUnremarkable(long now) {
		return fertility(now).equals(Fertility.NATURAL);
	}

	private long pointsRested(long now) {
		int missing = Fertility.NATURAL.points() - stored.points();
		if (planted || missing <= 0 || now <= since) {
			return 0;
		}
		return Math.min(missing, (now - since) / REST_TICKS_PER_POINT);
	}
}
