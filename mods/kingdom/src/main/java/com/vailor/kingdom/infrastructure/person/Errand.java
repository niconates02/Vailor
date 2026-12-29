package com.vailor.kingdom.infrastructure.person;

import com.vailor.kingdom.infrastructure.realm.Roofs;
import com.vailor.kingdom.domain.building.Box;
import com.vailor.kingdom.domain.building.Building;
import com.vailor.kingdom.domain.building.Post;
import com.vailor.kingdom.domain.mind.Activity;
import com.vailor.kingdom.domain.person.Subject;
import com.vailor.kingdom.domain.work.Work;
import com.vailor.kingdom.infrastructure.realm.Places;
import com.vailor.kingdom.infrastructure.realm.Town;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import org.jspecify.annotations.Nullable;

/** Carries out one activity in the world, a tick at a time, until it is done, impossible or no longer wanted. */
abstract class Errand {
	enum Status { RUNNING, DONE, FAILED }

	static final double STROLL = 0.62;
	static final double WALK = 0.8;
	static final double RUN = 1.15;

	final Settler who;
	final Town town;
	final Subject subject;
	private @Nullable Walk walk;

	Errand(Settler who, Town town, Subject subject) {
		this.who = who;
		this.town = town;
		this.subject = subject;
	}

	static Errand of(Activity activity, Settler who, Town town, Subject subject) {
		return switch (activity) {
			case SLEEP -> new SleepErrand(who, town, subject);
			case EAT -> new EatErrand(who, town, subject);
			case WORK -> work(who, town, subject);
			case TALK -> new TalkErrand(who, town, subject, null);
			case WANDER -> new WanderErrand(who, town, subject);
			case SHELTER -> new ShelterErrand(who, town, subject);
			case FLEE -> new FleeErrand(who, town, subject);
			case FIGHT -> new FightErrand(who, town, subject);
			case HELP -> new HelpErrand(who, town, subject);
			case FOLLOW -> new FollowErrand(who, town, subject);
			case WAIT -> new WaitErrand(who, town, subject);
			case RETURN -> new ReturnErrand(who, town, subject);
			case MUSTER -> new MusterErrand(who, town, subject);
			case FEAST -> new FeastErrand(who, town, subject);
			case MOURN -> new MournErrand(who, town, subject);
		};
	}

	/** Posts are data, but how to do one is not. One this version does not know is spent at the workplace. */
	private static Errand work(Settler who, Town town, Subject subject) {
		who.snagged(null);
		Work work = town.postOf(subject).map(Post::work).orElse(Work.ATTEND);
		return switch (work.way()) {
			case "farm" -> new FarmErrand(who, town, subject, work);
			case "patrol" -> new PatrolErrand(who, town, subject);
			case "shoot" -> new WatchErrand(who, town, subject);
			case "haul" -> new HaulErrand(who, town, subject, work);
			case "fell" -> new FellErrand(who, town, subject, work);
			case "fish" -> new FishErrand(who, town, subject, work);
			case "herd" -> new HerdErrand(who, town, subject, work);
			case "mine" -> new MineErrand(who, town, subject, work);
			case "build" -> new BuildErrand(who, town, subject, work);
			case "sell" -> new ShopErrand(who, town, subject, work);
			case "make" -> new MakeErrand(who, town, subject, work);
			default -> new AttendErrand(who, town, subject);
		};
	}

	void start() {
	}

	abstract Status tick();

	/** Tidies up, however it ended. */
	void stop() {
	}

	/** Whether they have got there and are at it. The walk to work is not work. */
	boolean isUnderWay() {
		return true;
	}

	final ServerLevel level() {
		return (ServerLevel) who.level();
	}

	/** Walks somewhere across as many ticks as it takes. */
	final Walk.Progress go(BlockPos target, double reach, double pace) {
		if (walk == null || !walk.target().equals(target)) {
			walk = new Walk(who, target, reach, pace * who.pace());
		}
		Walk.Progress progress = walk.tick();
		if (progress != Walk.Progress.WALKING) {
			walk = null;
		}
		return progress;
	}

	/** One of so many places in a circle around something. Null if nobody can stand there. */
	final @Nullable BlockPos inCircle(BlockPos middle, int index, int count, double radius) {
		double angle = 2 * Math.PI * index / count;
		BlockPos ideal = BlockPos.containing(middle.getX() + 0.5 + Math.cos(angle) * radius, middle.getY(), middle.getZ() + 0.5 + Math.sin(angle) * radius);
		if (Places.canStand(level(), ideal) && !Roofs.isRoof(level(), town, ideal)) {
			return ideal;
		}
		return Places.standingNear(level(), ideal).filter(spot -> spot.distSqr(ideal) <= 9 && !Roofs.isRoof(level(), town, spot)).orElse(null);
	}

	final void lookAt(BlockPos pos) {
		who.getLookControl().setLookAt(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
	}

	/** Somewhere to stand inside a building's bounds. */
	final Optional<BlockPos> spotIn(Building building) {
		Box bounds = building.survey().bounds();
		if (bounds == null) {
			return Places.standingNear(level(), Settler.pos(building.charter()));
		}
		for (int i = 0; i < 20; i++) {
			var pos = new BlockPos(bounds.min().x() + who.random().nextInt(bounds.width()),
					bounds.min().y() + who.random().nextInt(bounds.max().y() - bounds.min().y() + 1),
					bounds.min().z() + who.random().nextInt(bounds.depth()));
			if (canStay(pos)) {
				return Optional.of(pos);
			}
		}
		// Bad luck, or hardly any room. A guess that failed is no reason to say there is none.
		return BlockPos.betweenClosedStream(Settler.pos(bounds.min()), Settler.pos(bounds.max())).filter(this::canStay).map(BlockPos::immutable).findFirst();
	}

	private boolean canStay(BlockPos pos) {
		return Places.canStand(level(), pos) && !Roofs.isRoof(level(), town, pos);
	}

	/** Looks at whoever is near, as people do when they have nothing else to look at. */
	final void lookAbout() {
		if (who.random().nextInt(60) == 0) {
			double angle = who.random().nextDouble() * Math.PI * 2;
			who.gazeAt(who.getX() + Math.cos(angle) * 6, who.getEyeY() + who.random().nextDouble() - 0.4, who.getZ() + Math.sin(angle) * 6, 40);
			return;
		}
		var player = level().getNearestPlayer(who, 5);
		if (player != null) {
			who.getLookControl().setLookAt(player);
		}
	}
}
