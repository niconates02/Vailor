package com.vailor.kingdom.domain.person;

import com.vailor.kingdom.domain.mind.Activity;

/** How well each need is met, from 0 (desperate) to 1 (content). A desperate person suffers but never dies of it. */
public record Needs(double food, double rest, double company, double safety, double purpose) {
	public static final Needs CONTENT = new Needs(1, 1, 1, 1, 1);
	/** Someone who has been on the road for a while. */
	public static final Needs ON_ARRIVAL = new Needs(0.7, 0.75, 0.4, 0.8, 0.5);

	/** Ticks for a need to run from full to empty. A day is 24000. */
	private static final double FOOD_LASTS = 20000;
	private static final double REST_LASTS = 24000;
	private static final double COMPANY_LASTS = 22000;
	private static final double PURPOSE_LASTS = 40000;
	/** Ticks for it to fill again. */
	private static final double SLEEP_TAKES = 8500;
	private static final double WORK_TAKES = 14000;
	private static final double TALK_TAKES = 1200;
	private static final double CALMING_TAKES = 1500;
	private static final double FRIGHT_TAKES = 120;
	private static final double SLEEPING_HUNGER = 0.4;

	public Needs {
		food = clamp(food);
		rest = clamp(rest);
		company = clamp(company);
		safety = clamp(safety);
		purpose = clamp(purpose);
	}

	private static double clamp(double value) {
		return Double.isNaN(value) ? 1 : Math.clamp(value, 0, 1);
	}

	public double of(Need need) {
		return switch (need) {
			case FOOD -> food;
			case REST -> rest;
			case COMPANY -> company;
			case SAFETY -> safety;
			case PURPOSE -> purpose;
		};
	}

	/** The need that is worst met. */
	public Need greatest() {
		Need worst = Need.FOOD;
		for (Need need : Need.values()) {
			if (of(need) < of(worst)) {
				worst = need;
			}
		}
		return worst;
	}

	/**
	 * @param doing what they spent the time on
	 * @param bedComfort how good their bed is, 0 for bare ground
	 * @param threatened whether something dangerous was near
	 */
	public Needs after(double ticks, Activity doing, Temper temper, double bedComfort, boolean threatened) {
		boolean asleep = doing == Activity.SLEEP;
		double hunger = ticks / FOOD_LASTS * temper.rate(Need.FOOD) * (asleep ? SLEEPING_HUNGER : 1);
		double tired = asleep ? -ticks / SLEEP_TAKES * (0.7 + 0.4 * bedComfort) : ticks / REST_LASTS * temper.rate(Need.REST);
		double lonely = doing == Activity.TALK ? -ticks / TALK_TAKES : asleep ? 0 : ticks / COMPANY_LASTS * temper.rate(Need.COMPANY);
		double aimless = doing == Activity.WORK ? -ticks / WORK_TAKES : asleep ? 0 : ticks / PURPOSE_LASTS * temper.rate(Need.PURPOSE);
		double afraid = threatened ? ticks / FRIGHT_TAKES : -ticks / CALMING_TAKES;
		return new Needs(food - hunger, rest - tired, company - lonely, safety - afraid, purpose - aimless);
	}

	/**
	 * For time nobody watched, while the place was not loaded. People look after themselves, so they
	 * end up neither better nor worse than an ordinary day leaves them.
	 */
	public Needs unwatched(double ticks) {
		double share = Math.min(1, ticks / 12000);
		return new Needs(toward(food, share), toward(rest, share), toward(company, share), toward(safety, share), toward(purpose, share));
	}

	private static double toward(double value, double share) {
		return value + (0.75 - value) * share;
	}

	public Needs fed(double amount) {
		return new Needs(food + amount, rest, company, safety, purpose);
	}

	public Needs cheered(double amount) {
		return new Needs(food, rest, company + amount, safety, purpose);
	}
}
