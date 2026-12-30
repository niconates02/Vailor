package com.vailor.stonewake.domain.obsidian;

/** How much obsidian went into one, and what that makes of it. */
public enum Bulk {
	/** One block. Quick, and no match for a crowd. */
	SMALL(30, 0.28, 4, 0.5, 20, 2, 1.4F, 4, 2.6),
	/** Two blocks, one on the other. */
	MIDDLE(80, 0.25, 10, 0.9, 30, 4, 1, 5, 3.3),
	/** Four blocks, one of them weeping. Stronger than an iron golem, and slower to strike. */
	GREAT(160, 0.25, 20, 1, 40, 8, 0.75F, 6.5, 4.3);

	private final double health;
	private final double speed;
	private final double blow;
	private final double steadiness;
	private final int blowEvery;
	private final int piecesToMend;
	private final float voice;
	private final double followsFrom;
	private final double comesWithin;

	Bulk(double health, double speed, double blow, double steadiness, int blowEvery, int piecesToMend, float voice, double followsFrom, double comesWithin) {
		this.health = health;
		this.speed = speed;
		this.blow = blow;
		this.steadiness = steadiness;
		this.blowEvery = blowEvery;
		this.piecesToMend = piecesToMend;
		this.voice = voice;
		this.followsFrom = followsFrom;
		this.comesWithin = comesWithin;
	}

	public double health() {
		return health;
	}

	public double speed() {
		return speed;
	}

	public double blow() {
		return blow;
	}

	/** From 0, pushed about by every blow, to 1. */
	public double steadiness() {
		return steadiness;
	}

	/** Ticks from one blow to the next. */
	public int blowEvery() {
		return blowEvery;
	}

	/** So many blocks of obsidian make it whole. */
	public int piecesToMend() {
		return piecesToMend;
	}

	/** Times the pitch of the middle one. */
	public float voice() {
		return voice;
	}

	/** How far its owner gets before it goes after them. */
	public double followsFrom() {
		return followsFrom;
	}

	public double comesWithin() {
		return comesWithin;
	}
}
