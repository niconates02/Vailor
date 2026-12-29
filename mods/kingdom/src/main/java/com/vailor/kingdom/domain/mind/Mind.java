package com.vailor.kingdom.domain.mind;

import com.vailor.kingdom.domain.person.Needs;
import com.vailor.kingdom.domain.person.Orders;
import java.util.EnumMap;
import java.util.Map;
import java.util.Set;
import org.jspecify.annotations.Nullable;

/**
 * Chooses what someone does. Everything they could do now gets a score from their needs, traits and
 * surroundings, and the best wins. What they are already doing gets a head start, so they finish
 * things instead of dithering.
 */
public final class Mind {
	/** Someone keeps at a thing for at least this many ticks unless something urgent comes up. */
	private static final int SETTLED_AFTER = 200;
	/** Meals and conversations are seen through, walk there included. The game ends them sooner when they are over. */
	private static final int SEEN_THROUGH_AFTER = 900;
	private static final double HEAD_START = 0.12;
	private static final double UNSETTLED_HEAD_START = 0.5;
	/** How much more a sense of duty weighs than the wish to stroll about, when it stirs at all. */
	private static final double DUTY = 0.2;
	/** How much sooner the happy get up to work, and how much later the miserable. */
	private static final double WILLING = 0.08;

	/** How much better a bed is at bedtime than sitting up at home: more than the head start of someone who already does. */
	private static final double BED = 0.2;

	/** Danger outranks everything, then the hurt, then what the ruler asked. */
	private static final double DANGER = 10;
	private static final double RESCUE = 5;
	private static final double ORDER = 3.5;
	private static final double CURFEW = 2.8;
	private static final double MEALTIME = 2.2;
	private static final double HAS_ROOM_BELOW = 0.8;
	/** Everything of one's own waits for a feast. */
	private static final double FEAST = 3;
	private static final double BELL = 4.5;
	/** Going indoors when the bell rings comes before orders, but not before someone lying hurt. */
	private static final double INDOORS = 4;

	private static final double NOTICES_WITHIN = 10;
	private static final double ON_WATCH_WITHIN = 24;
	private static final double ARCHERS_WITHIN = 36;
	private static final double ASLEEP_NOTICES_WITHIN = 5;
	private static final double HELPS_WITHIN = 24;
	private static final double NERVE_NEEDED = 0.6;
	/** What it does for someone's courage when a friend is in danger. */
	private static final double FOR_A_FRIEND = 0.35;
	/** Waiting ends when they are this hungry or tired. */
	private static final double PATIENCE_ENDS = 0.12;

	private Mind() {
	}

	/** @param current what they are doing now, or null after finishing something; {@code held} for how many ticks */
	public static Decision decide(Situation now, @Nullable Activity current, int held) {
		Map<Activity, Option> options = options(now, current);
		Activity best = Activity.WANDER;
		double bestScore = Double.NEGATIVE_INFINITY;
		for (var entry : options.entrySet()) {
			Activity activity = entry.getKey();
			double score = entry.getValue().score + quirk(now.seed(), activity);
			if (activity == current) {
				score += held < settledAfter(activity) ? UNSETTLED_HEAD_START : HEAD_START;
			}
			if (score > bestScore) {
				best = activity;
				bestScore = score;
			}
		}
		return new Decision(best, options.get(best).because, best == Activity.WORK ? null : whyNotWork(now, best, options));
	}

	private static int settledAfter(Activity activity) {
		return activity == Activity.EAT || activity == Activity.TALK ? SEEN_THROUGH_AFTER : SETTLED_AFTER;
	}

	private record Option(double score, Reason because) {
	}

	/** Everything that can be done now. Always has at least wandering in it. */
	private static Map<Activity, Option> options(Situation now, @Nullable Activity current) {
		var options = new EnumMap<Activity, Option>(Activity.class);
		Set<When> circumstances = now.circumstances();
		Needs needs = now.needs();
		Hours hours = now.hours();
		boolean bedtime = hours.isBedtime(now.hour());

		double restless = 0.15;
		options.put(Activity.WANDER, option(now, circumstances, Activity.WANDER, restless, Reason.NOTHING_PRESSING));
		if (now.food()) {
			options.put(Activity.EAT, option(now, circumstances, Activity.EAT, urgency(needs.food()), Reason.HUNGRY));
		}
		double sleepy = bedtime ? 0.8 + 0.4 * (1 - needs.rest()) : 1.3 * Math.pow(1 - needs.rest(), 4) - 0.1;
		if (current == Activity.SLEEP && bedtime) {
			sleepy += 0.3;
		}
		options.put(Activity.SLEEP, option(now, circumstances, Activity.SLEEP, sleepy, bedtime ? Reason.BEDTIME : Reason.TIRED));
		if (now.post() != null && now.workplaceSound() && hours.isWorktime(now.hour())) {
			double willing = 0.6 + 0.2 * (1 - needs.purpose()) - 0.5 * now.grief() + WILLING * now.spirits();
			Option work = option(now, circumstances, Activity.WORK, willing, Reason.WORKTIME);
			// Idle and restless at once would otherwise mean never working at all.
			boolean excused = now.raining() || now.grief() > 0.3;
			options.put(Activity.WORK, !excused && isTheirTurn(now)
					? new Option(Math.max(work.score, options.get(Activity.WANDER).score + DUTY), Reason.WORKTIME) : work);
		}
		if (now.company() > 0) {
			double sociable = urgency(needs.company()) + 0.15 * now.liking();
			Option talk = option(now, circumstances, Activity.TALK, sociable, Reason.LONELY);
			// Whoever has let themselves in for a chat does not walk off after the first word.
			options.put(Activity.TALK, current == Activity.TALK ? new Option(Math.max(talk.score, options.get(Activity.WANDER).score), Reason.LONELY) : talk);
		}
		if (now.home()) {
			boolean uneasy = needs.safety() < 0.6;
			double homely = 0.05 + (now.raining() ? 0.2 : 0) + (now.isNight() ? 0.2 : 0) + 0.6 * urgency(needs.safety());
			options.put(Activity.SHELTER, option(now, circumstances, Activity.SHELTER, homely,
					uneasy ? Reason.UNEASY : now.raining() ? Reason.RAIN : now.isNight() ? Reason.DARK : Reason.NOTHING_PRESSING));
			if (bedtime && !uneasy) {
				// Whoever is in for the night may as well lie down. Else the fearful who love their home would sit up until morning.
				options.put(Activity.SLEEP, new Option(Math.max(options.get(Activity.SLEEP).score, options.get(Activity.SHELTER).score + BED), Reason.BEDTIME));
			}
		}
		if (now.grief() > 0.15 && now.hour() >= 17 && now.hour() < 21) {
			options.put(Activity.MOURN, option(now, circumstances, Activity.MOURN, 0.3 + 0.7 * now.grief(), Reason.GRIEF));
		}
		addDecrees(options, now, bedtime);
		// The watch goes on. Whoever is about to drop goes to bed instead.
		if (now.feast() && now.onLand() && needs.rest() > PATIENCE_ENDS && !(now.post() != null && now.post().fights() && hours.isWorktime(now.hour()))) {
			options.put(Activity.FEAST, new Option(FEAST, Reason.FEAST));
		}
		addOrders(options, now);
		addAlarm(options, now, current);
		addEmergencies(options, now, current, circumstances);
		options.keySet().removeIf(activity -> activity != Activity.WANDER && activity != Activity.FLEE && now.blocked().contains(activity));
		return options;
	}

	/** Those who keep watch keep their own hours. */
	private static void addDecrees(Map<Activity, Option> options, Situation now, boolean bedtime) {
		if (now.post() != null && now.post().fights() || !now.onLand()) {
			return;
		}
		boolean peckish = now.food() && now.needs().food() < HAS_ROOM_BELOW;
		if (now.isMealtime() && peckish) {
			options.put(Activity.EAT, new Option(MEALTIME, Reason.MEALTIME));
		}
		// Nobody is sent to bed hungry.
		if (now.isPastCurfew() && now.home() && !bedtime && !(now.food() && now.needs().food() < 0.35)) {
			options.put(Activity.SHELTER, new Option(CURFEW, Reason.CURFEW));
		}
	}

	/** Every other hour of the working day even the least willing do some of it. Not all of them in the same hour. */
	private static boolean isTheirTurn(Situation now) {
		return ((long) now.hour() + now.seed() & 1) == 0;
	}

	private static Option option(Situation now, Set<When> circumstances, Activity activity, double score, Reason because) {
		return new Option(score + now.temper().pull(activity, circumstances), because);
	}

	/** Rises ever faster as a need runs out: barely there at two thirds, overwhelming at nothing. */
	private static double urgency(double need) {
		double lacking = 1 - need;
		return 1.6 * lacking * lacking;
	}

	private static void addOrders(Map<Activity, Option> options, Situation now) {
		boolean rulerAround = Double.isFinite(now.rulerDistance());
		if (now.orders() == Orders.FOLLOW && rulerAround) {
			options.put(Activity.FOLLOW, new Option(ORDER, Reason.ORDERED));
		} else if (now.orders() == Orders.WAIT && now.needs().food() > PATIENCE_ENDS && now.needs().rest() > PATIENCE_ENDS) {
			options.put(Activity.WAIT, new Option(ORDER, Reason.ORDERED));
		} else if (!now.onLand()) {
			options.put(Activity.RETURN, new Option(ORDER - 1, Reason.FAR_FROM_HOME));
		}
	}

	private static void addEmergencies(Map<Activity, Option> options, Situation now, @Nullable Activity current, Set<When> circumstances) {
		Threat threat = now.threat();
		boolean bold = threat != null && !threat.untouchable() && (now.aloft() || nerve(now) + (current == Activity.FIGHT ? 0.15 : 0) >= NERVE_NEEDED * threat.strength());
		boolean threatened = threat != null && threat.distance() <= noticeRange(now, current);
		boolean guards = now.post() != null && now.post().fights();
		// Nobody lifts a hand against a player. A guard stays and says so, the others get away.
		if (threatened && !(threat.untouchable() && (guards || now.aloft()))) {
			options.put(bold ? Activity.FIGHT : Activity.FLEE, new Option(DANGER, bold ? Reason.DEFENDING : Reason.DANGER));
		}
		if (now.hurtNearby() <= HELPS_WITHIN && (!threatened || bold)) {
			options.put(Activity.HELP, new Option(RESCUE + now.temper().pull(Activity.HELP, circumstances), Reason.SOMEONE_HURT));
		}
	}

	/** Those who fight gather, the rest go in. Whoever has to end the alarm goes out to look, when nobody else is there for it. */
	private static void addAlarm(Map<Activity, Option> options, Situation now, @Nullable Activity current) {
		if (!now.alarm() || now.orders() != Orders.NONE || !now.onLand()) {
			return;
		}
		if (now.post() != null && now.post().fights() || now.leads()) {
			options.put(Activity.MUSTER, new Option(BELL, Reason.ALARM));
		} else if (current != Activity.SLEEP) {
			options.put(Activity.SHELTER, new Option(INDOORS, Reason.ALARM));
		}
	}

	/** How much danger someone will face, 0.6 being enough for a zombie. */
	static double nerve(Situation now) {
		boolean fighter = now.post() != null && now.post().fights();
		return 0.1 + now.temper().nerve() + (fighter ? 0.9 + 0.3 * now.skill() : 0) + 0.15 * Math.min(3, now.allies())
				+ (now.orders() == Orders.FOLLOW ? 0.2 : 0) + (now.friendInDanger() ? FOR_A_FRIEND : 0) - 0.8 * (1 - now.health());
	}

	private static double noticeRange(Situation now, @Nullable Activity current) {
		if (current == Activity.SLEEP) {
			return ASLEEP_NOTICES_WITHIN;
		}
		boolean onWatch = now.post() != null && now.post().fights();
		double range = onWatch ? now.post().work().way().equals("shoot") ? ARCHERS_WITHIN : ON_WATCH_WITHIN : NOTICES_WITHIN * now.temper().notice();
		// Neither running nor fighting stops the moment the danger is a step further off.
		return current == Activity.FLEE || current == Activity.FIGHT ? range * 1.6 : range;
	}

	/** Small lasting preferences, so two people alike in everything else still differ. */
	private static double quirk(long seed, Activity activity) {
		long mixed = (seed + activity.ordinal() + 1) * 0x9E3779B97F4A7C15L;
		mixed ^= mixed >>> 32;
		mixed *= 0xD6E8FEB86659FD93L;
		return ((mixed >>> 40) & 0xFF) / 255.0 * 0.06;
	}

	private static Reason whyNotWork(Situation now, Activity instead, Map<Activity, Option> options) {
		if (now.post() == null) {
			return Reason.NO_POST;
		}
		if (options.get(instead).because == Reason.ALARM || instead.isUrgent() || instead == Activity.FOLLOW || instead == Activity.WAIT) {
			return options.get(instead).because;
		}
		if (!now.hours().isWorktime(now.hour())) {
			return Reason.OFF_HOURS;
		}
		if (!now.workplaceSound()) {
			return Reason.WORKPLACE_LACKING;
		}
		if (now.blocked().contains(Activity.WORK)) {
			return now.snag() == null ? Reason.CANNOT_REACH : now.snag().why();
		}
		return switch (instead) {
			case EAT, SLEEP, MOURN, RETURN, TALK, FEAST -> options.get(instead).because;
			case SHELTER -> options.get(instead).because == Reason.CURFEW ? Reason.CURFEW : now.raining() ? Reason.RAIN : options.get(instead).because;
			default -> now.raining() ? Reason.RAIN : now.grief() > 0.3 ? Reason.GRIEF : Reason.NOT_IN_THE_MOOD;
		};
	}
}
