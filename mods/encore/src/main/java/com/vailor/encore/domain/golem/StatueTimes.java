package com.vailor.encore.domain.golem;

import java.util.random.RandomGenerator;

/** How a statue spends its time, in ticks. */
public record StatueTimes(int stillAtLeast, int stillAtMost, int outAtLeast, int outAtMost, int waking, int settling, int patience) {
	public static final StatueTimes TUFF_GOLEM = new StatueTimes(900, 2400, 500, 900, 30, 20, 500);

	public StatueTimes {
		if (stillAtLeast < 1 || stillAtMost < stillAtLeast || outAtLeast < 1 || outAtMost < outAtLeast
				|| waking < 1 || settling < 1 || patience < 1) {
			throw new IllegalArgumentException("every stage takes some time");
		}
	}

	int in(StatueStage stage, RandomGenerator random) {
		return switch (stage) {
			case STILL -> random.nextInt(stillAtLeast, stillAtMost + 1);
			case WAKING -> waking;
			case OUT -> random.nextInt(outAtLeast, outAtMost + 1);
			case RETURNING -> patience;
			case SETTLING -> settling;
		};
	}

	int longest(StatueStage stage) {
		return switch (stage) {
			case STILL -> stillAtMost;
			case OUT -> outAtMost;
			case WAKING -> waking;
			case RETURNING -> patience;
			case SETTLING -> settling;
		};
	}
}
