package com.vailor.wilds.domain.animal;

import java.util.Optional;

/**
 * An animal holding a victim in its jaws: first it drags the victim to water, then it rolls.
 * Every grab ends by itself, and a player who starts at full health always survives one.
 */
public final class Grab {
	/**
	 * @param longestDrag ticks of dragging before it lets go without having rolled
	 * @param roll        ticks of rolling
	 * @param hurtEvery   ticks between wounds while rolling
	 * @param mostHarm    share of a player's full health one grab may cost
	 * @param struggles   sneak presses that break a player free
	 * @param blows       hits on the holder that break the victim free
	 * @param mercy       ticks after a grab in which nothing can grab the same victim
	 */
	public record Rules(int longestDrag, int roll, int hurtEvery, double mostHarm, int struggles, int blows, int mercy) {
		public Rules {
			if (longestDrag <= 0 || roll <= 0 || hurtEvery <= 0 || struggles <= 0 || blows <= 0) {
				throw new IllegalArgumentException("a grab must be able to end");
			}
			if (!(mostHarm > 0 && mostHarm <= 0.5)) {
				throw new IllegalArgumentException("a grab may cost at most half of a player's health");
			}
		}
	}

	/**
	 * Someone about to be held.
	 *
	 * @param untouchable creative or spectator mode, or otherwise beyond harm
	 * @param mounted     in a boat, on an animal, or carrying a rider
	 * @param girth       width times height, compared with the holder's
	 */
	public record Victim(boolean alive, boolean untouchable, boolean mounted, boolean inMercy, double girth) {
	}

	public enum Phase {
		DRAGGING,
		ROLLING
	}

	public enum Ending {
		STRUGGLED_FREE,
		BEATEN_OFF,
		HARM_LIMIT,
		TIRED,
		/** The victim died, teleported or otherwise left the jaws. */
		VICTIM_GONE
	}

	/** Largest victim, as a multiple of the holder's own girth. */
	static final double BIGGEST = 1.6;

	private final Rules rules;
	private final boolean player;
	private final double fullHealth;
	private Phase phase = Phase.DRAGGING;
	private int ticks;
	private double harm;
	private int struggles;
	private int blows;
	private boolean sneaking;

	/** @param player players are protected by the harm limit, prey is not */
	public Grab(Rules rules, boolean player, double fullHealth, boolean sneakingAlready) {
		this.rules = rules;
		this.player = player;
		this.fullHealth = fullHealth;
		this.sneaking = sneakingAlready;
	}

	public static boolean canHold(Victim victim, double holderGirth) {
		return victim.alive() && !victim.untouchable() && !victim.mounted() && !victim.inMercy()
				&& victim.girth() <= holderGirth * BIGGEST;
	}

	/** One tick passes. */
	public Optional<Ending> tick(boolean inDeepWater) {
		if (struggles >= rules.struggles()) {
			return Optional.of(Ending.STRUGGLED_FREE);
		}
		if (blows >= rules.blows()) {
			return Optional.of(Ending.BEATEN_OFF);
		}
		if (harmLeft() <= 0) {
			return Optional.of(Ending.HARM_LIMIT);
		}
		ticks++;
		if (phase == Phase.DRAGGING && inDeepWater) {
			phase = Phase.ROLLING;
			ticks = 0;
		}
		int longest = phase == Phase.DRAGGING ? rules.longestDrag() : rules.roll();
		return ticks > longest ? Optional.of(Ending.TIRED) : Optional.empty();
	}

	/** Whether the roll wounds the victim on this tick. */
	public boolean hurtsNow() {
		return phase == Phase.ROLLING && ticks > 0 && ticks % rules.hurtEvery() == 0 && harmLeft() > 0;
	}

	/** Most damage the next wound may do. */
	public double harmLeft() {
		return player ? rules.mostHarm() * fullHealth - harm : Double.MAX_VALUE;
	}

	public void harmed(double healthLost) {
		harm += Math.max(0, healthLost);
	}

	/** Reports the sneak key every tick. Only pressing counts; holding it down does nothing. */
	public void sneak(boolean down) {
		if (down && !sneaking) {
			struggles++;
		}
		sneaking = down;
	}

	/** The victim, or anyone helping it, hit the holder. */
	public void blow() {
		blows++;
	}

	public Phase phase() {
		return phase;
	}
}
