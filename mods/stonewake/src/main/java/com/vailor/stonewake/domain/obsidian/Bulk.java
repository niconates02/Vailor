package com.vailor.stonewake.domain.obsidian;

/** How much obsidian went into one, and what that makes of it. */
public enum Bulk {
	/** One block. The quickest of them, and no match for a crowd. */
	SMALL(50, 0.23, 7, 0.5, 20, 1, 1.4F, 4, 2.6),
	/** Two blocks, one on the other. */
	MIDDLE(80, 0.21, 10, 0.9, 30, 2, 1, 5, 3.3),
	/** Four blocks, one of them weeping. Stronger than an iron golem, and slower to strike. */
	GREAT(160, 0.2, 20, 1, 40, 4, 0.75F, 6.5, 4.3);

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

	/** Whoever is told to go at n times this moves at n times n times the pace: both count twice in the game. */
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

	/** So many blocks of obsidian make it whole: as many as a new one costs. */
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
