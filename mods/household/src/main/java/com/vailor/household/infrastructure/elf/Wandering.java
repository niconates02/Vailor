package com.vailor.household.infrastructure.elf;

import com.vailor.core.game.Footing;
import com.vailor.household.domain.Spot;
import com.vailor.household.domain.band.Haunt;
import com.vailor.household.domain.band.Hours;
import com.vailor.household.domain.band.Journey;
import com.vailor.household.domain.band.Nerve;
import com.vailor.household.domain.band.Party;
import com.vailor.household.domain.band.Rarity;
import com.vailor.household.domain.band.Ring;
import com.vailor.household.domain.band.Tune;
import com.vailor.household.domain.elf.Kind;
import com.vailor.household.infrastructure.Spots;
import com.vailor.household.infrastructure.band.FireplaceBlock;
import com.vailor.household.infrastructure.band.Land;
import com.vailor.household.infrastructure.goods.Items;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.creaking.Creaking;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** The life of an elf that belongs to nobody: on the way by day, at a tiny fire by night, and away from everybody at any time. */
public final class Wandering {
	private static final int THINKS_EVERY = 5;
	private static final double KEEPS_TOGETHER = 48;
	private static final double NEAR_THE_OTHERS = 4;
	private static final double LEFT_BEHIND = 16;
	private static final double FEARS_WITHIN = 10;
	/** Fear makes it quick. At home it takes its time over this. */
	private static final int GATHERS = 18;
	private static final int STEPS_AGAIN_AFTER = 110;
	private static final int ALARM = 400;
	private static final double SAFE = 40;
	private static final int TRUST = 2400;
	private static final double SIDE_BY_SIDE = 1.3;
	/** The first in the line waits for the last. */
	private static final double STRAGGLES = 24;
	private static final int LEANS_WITHIN = 8;
	private static final double WATCHES_FROM = 24;
	private static final int SEAT_TRIES = 20;
	/** To look for a way costs much, and where there is none now there is none in the next moment. */
	private static final int SEEKS_AGAIN_AFTER = 40;
	private static final double LAST_STEP = 1.6;
	private static final double PUSHED_AWAY = 1;
	private static final double ELBOW_ROOM = 0.8;
	private static final double BY_THE_FIRE = 3.5;
	private static final double UNSEEN_FROM = 32;
	private static final double GONE_FROM = 64;
	private static final double CARRIES = 2.5;

	private final Elf elf;
	private @Nullable Journey journey;
	private @Nullable BlockPos camp;
	/** Whoever named it wants to find it again. */
	private boolean named;
	/** Where it lost the other one of two, and until when it keeps coming back there. */
	private @Nullable BlockPos vigil;
	private long vigilEnds;

	private int untilStep = -1;
	private int stepsAgainAt;
	private int alarmedUntil;
	private Vec3 alarm = Vec3.ZERO;
	private int trustsUntil;
	private int restsUntil;
	private boolean hasWalked;
	private int beat = -1;
	private int playsAt;
	private int seatTries;
	private int seatAgainAt;
	private Vec3 stood = Vec3.ZERO;

	Wandering(Elf elf) {
		this.elf = elf;
	}

	public void goOn(@Nullable Journey journey) {
		this.journey = journey;
	}

	public @Nullable Journey journey() {
		return journey;
	}

	public @Nullable BlockPos camp() {
		return camp;
	}

	/** Has a name from somebody now, and stays about. */
	void named() {
		named = true;
	}

	/** Goes back to where it came from. */
	void setFree(ServerLevel level, Vec3 from) {
		stop();
		Vec3 away = elf.position().subtract(from);
		journey = named ? null : new Journey(UUID.randomUUID(), Haunt.SURFACE, Party.SINGLE, Spots.of(elf.blockPosition()), Math.atan2(away.z, away.x), 0, level.getGameTime());
		takeFright(from);
	}

	/** One of them was caught, or hurt. The others are off. */
	void warnTheOthers(ServerLevel level, Vec3 of) {
		others(level).stream().filter(other -> other != elf).forEach(other -> other.wandering().takeFright(of));
	}

	/** Shackles were put on it. Of two, the other cannot quite leave it. */
	void isCaught(ServerLevel level, Vec3 by) {
		warnTheOthers(level, by);
		if (party() == Party.PAIR) {
			others(level).stream().filter(other -> other != elf).forEach(other -> {
				other.wandering().vigil = elf.blockPosition();
				other.wandering().vigilEnds = level.getGameTime() + Hours.untilMorning(level.getOverworldClockTime());
			});
		}
	}

	private Party party() {
		return journey == null ? Party.GROUP : journey.party();
	}

	void takeFright(Vec3 of) {
		alarmedUntil = elf.tickCount + ALARM;
		alarm = of;
		trustsUntil = 0;
		stepsAgainAt = 0;
		getUp();
	}

	/** Somebody gave it something to eat. */
	void trust() {
		trustsUntil = elf.tickCount + TRUST;
		alarmedUntil = 0;
	}

	void stop() {
		untilStep = -1;
		beat = -1;
		camp = null;
		vigil = null;
		elf.lamp().bringsItsOwn(false);
		getUp();
		elf.gathers(false);
		elf.getNavigation().stop();
	}

	private void getUp() {
		elf.sits(false);
		if (elf.level() instanceof ServerLevel level) {
			elf.wake(level);
		}
	}

	// ---- The band

	private List<Elf> others(ServerLevel level) {
		if (journey == null) {
			return List.of(elf);
		}
		return level.getEntitiesOfClass(Elf.class, elf.getBoundingBox().inflate(KEEPS_TOGETHER), other -> other.isAlive() && other.rights().isEmpty() && other.wandering().journey != null
				&& other.wandering().journey.band().equals(journey.band())).stream().sorted(Comparator.comparing(Entity::getUUID)).toList();
	}

	// ---- What it does

	void tick(ServerLevel level) {
		if (untilStep >= 0) {
			gather(level);
			return;
		}
		if (beat >= 0) {
			play(level);
		}
		if ((elf.tickCount + elf.getId()) % THINKS_EVERY != 0 || goesForGood(level) || isAfraid(level)) {
			return;
		}
		List<Elf> band = others(level);
		if (journey != null && !journey.isMet() && level.hasNearbyAlivePlayer(elf.getX(), elf.getY(), elf.getZ(), Rarity.MET)) {
			// From now on their days here are counted.
			journey = journey.met(level.getGameTime());
			band.forEach(other -> other.wandering().journey = journey);
		}
		boolean leads = band.getFirst() == elf;
		if (named && journey != null && journey.isOver(level.getGameTime())) {
			journey = null;
		}
		Hours.Doing now = journey != null && journey.isOver(level.getGameTime()) ? Hours.Doing.TRAVEL : Hours.at(level.getOverworldClockTime(), leads && party() != Party.SINGLE);
		if (keepsWatch(level, now)) {
			return;
		}
		if (now == Hours.Doing.TRAVEL) {
			camp = null;
			beat = -1;
			elf.lamp().bringsItsOwn(false);
			getUp();
			goOn(level, band, leads);
		} else if (party() == Party.SINGLE) {
			passTheNightAlone(level, now);
		} else {
			camp(level, band, leads, now);
		}
	}

	/** @return whether it is no more */
	private boolean goesForGood(ServerLevel level) {
		if (journey == null || named || !journey.isOver(level.getGameTime())) {
			return false;
		}
		Player near = level.getNearestPlayer(elf, -1);
		double apart = near == null ? Double.MAX_VALUE : elf.distanceTo(near);
		if (apart > GONE_FROM || apart > UNSEEN_FROM && !near.hasLineOfSight(elf)) {
			elf.discard();
			return true;
		}
		return false;
	}

	/** @return whether it has no time for anything else */
	private boolean isAfraid(ServerLevel level) {
		Entity monster = level.getEntities(elf, elf.getBoundingBox().inflate(FEARS_WITHIN), this::isDangerous).stream()
				.min(Comparator.comparingDouble(elf::distanceToSqr)).orElse(null);
		if (monster != null) {
			flee(level, monster.position(), true);
			return true;
		}
		if (elf.tickCount < alarmedUntil) {
			if (elf.position().distanceTo(alarm) < SAFE) {
				flee(level, alarm, true);
				return true;
			}
			alarmedUntil = 0;
		}
		Player player = level.getNearestPlayer(elf.getX(), elf.getY(), elf.getZ(), SAFE, EntitySelector.NO_CREATIVE_OR_SPECTATOR);
		if (player == null) {
			return false;
		}
		double apart = Nerve.seems(elf.distanceTo(player), party() == Party.SINGLE);
		if (elf.isAsleep()) {
			if (Nerve.isWokenBy(apart, player.isDiscrete(), player.isSprinting())) {
				takeFright(player.position());
				return true;
			}
			return false;
		}
		switch (Nerve.about(apart, player.isDiscrete(), player.isSprinting(), elf.tickCount < trustsUntil)) {
			case STEPS_AWAY -> flee(level, player.position(), true);
			case WALKS_OFF -> flee(level, player.position(), false);
			case WATCHES -> {
				elf.getNavigation().stop();
				elf.getLookControl().setLookAt(player);
				// At the fire it looks up and stays where it is.
				if (elf.isSitting()) {
					return false;
				}
			}
			case CALM -> {
				return false;
			}
		}
		return true;
	}

	/** Endermen and their like do nothing to anybody unless they are angry, and creakings are the neighbours of pale elves. */
	private boolean isDangerous(Entity other) {
		return !(other instanceof Creaking && elf.looks().kind() == Kind.PALE) && other instanceof Enemy && other.isAlive() && !(other instanceof NeutralMob neutral && !neutral.isAngry());
	}

	private void flee(ServerLevel level, Vec3 from, boolean quickly) {
		getUp();
		beat = -1;
		if (quickly && elf.tickCount >= stepsAgainAt && elf.onGround()) {
			alarm = from;
			untilStep = GATHERS;
			elf.getNavigation().stop();
			elf.gathers(true);
			return;
		}
		if (elf.getNavigation().isDone()) {
			Vec3 away = DefaultRandomPos.getPosAway(elf, 14, 6, from);
			if (away != null) {
				elf.getNavigation().moveTo(away.x, away.y, away.z, quickly ? 1.6 : 1.1);
			}
		}
	}

	/** Its own magic: no nook ties it, and nothing weighs it down. */
	private void gather(ServerLevel level) {
		if (--untilStep >= 0) {
			return;
		}
		elf.gathers(false);
		stepsAgainAt = elf.tickCount + STEPS_AGAIN_AFTER;
		Vec3 away = elf.position().subtract(alarm);
		double straight = away.horizontalDistanceSqr() < 0.01 ? elf.getRandom().nextDouble() * 2 * Math.PI : Math.atan2(away.z, away.x);
		for (int i = 0; i < 16; i++) {
			double way = straight + (elf.getRandom().nextDouble() - 0.5) * (0.6 + i * 0.25), far = 14 + elf.getRandom().nextInt(9) - i * 0.5;
			Vec3 feet = floor(level, BlockPos.containing(elf.getX() + Math.cos(way) * far, elf.getY(), elf.getZ() + Math.sin(way) * far));
			if (feet != null && feet.distanceTo(alarm) > elf.position().distanceTo(alarm)) {
				elf.stepTo(level, feet);
				return;
			}
		}
	}

	private static @Nullable Vec3 floor(ServerLevel level, BlockPos pos) {
		return floor(level, pos, 6, 6);
	}

	private static @Nullable Vec3 floor(ServerLevel level, BlockPos pos, int up, int down) {
		BlockPos there = Land.floor(level, pos, up, down);
		return there == null || !Footing.isSafe(level, there) ? null : Standing.feet(level, there);
	}

	// ---- By day

	private void goOn(ServerLevel level, List<Elf> band, boolean leads) {
		if (!leads) {
			follow(band.getFirst(), band.get(band.indexOf(elf) - 1));
		} else if (elf.getNavigation().isDone() && band.stream().anyMatch(other -> elf.distanceTo(other) > STRAGGLES) && elf.getRandom().nextInt(8) != 0) {
			elf.getLookControl().setLookAt(band.getLast());
		} else {
			lead(level);
		}
	}

	private void lead(ServerLevel level) {
		// In the air no way can be found, though there may be one.
		if (!elf.getNavigation().isDone() || elf.tickCount < restsUntil || !elf.onGround() && !elf.isInLiquid()) {
			return;
		}
		if (journey == null) {
			// Alone, and about the place where it was put.
			restsUntil = elf.tickCount + 60 + elf.getRandom().nextInt(120);
			walk(level, elf.getRandom().nextDouble() * 2 * Math.PI, 4);
			return;
		}
		boolean leaving = journey.isOver(level.getGameTime());
		if (!leaving && hasWalked && elf.getRandom().nextInt(5) == 0) {
			hasWalked = false;
			restsUntil = elf.tickCount + 120 + elf.getRandom().nextInt(200);
			return;
		}
		double way = journey.heading() + (elf.getRandom().nextDouble() - 0.5) * 0.7;
		double far = Math.min(14, journey.haunt().roams() * 0.6), x = elf.getX() + Math.cos(way) * far, z = elf.getZ() + Math.sin(way) * far;
		boolean leadsOn = leaving || journey.leadsTo(x, z) && !Land.isNearHomes(level, BlockPos.containing(x, elf.getY(), z));
		if (!leadsOn || !walk(level, way, far)) {
			double back = leaving || journey.leadsTo(x, z) ? journey.heading() + Math.PI / 2 : journey.back(elf.getX(), elf.getZ());
			journey = journey.towards(back + (elf.getRandom().nextDouble() - 0.5));
		}
	}

	private boolean walk(ServerLevel level, double way, double far) {
		Vec3 feet = floor(level, BlockPos.containing(elf.getX() + Math.cos(way) * far, elf.getY(), elf.getZ() + Math.sin(way) * far));
		hasWalked = feet != null && elf.getNavigation().moveTo(feet.x, feet.y, feet.z, 0.7);
		return hasWalked;
	}

	/** Two walk side by side, and more in a line, each behind the one before it. */
	private void follow(Elf leader, Elf before) {
		journey = leader.wandering().journey;
		if (party() == Party.PAIR && !leader.getNavigation().isDone()) {
			double way = Math.toRadians(leader.getYRot());
			Vec3 beside = leader.position().add(Math.cos(way) * SIDE_BY_SIDE, 0, Math.sin(way) * SIDE_BY_SIDE);
			double behind = elf.position().distanceTo(beside);
			if (behind < 0.6 || behind < LEFT_BEHIND && elf.getNavigation().moveTo(beside.x, beside.y, beside.z, 0, behind > 2 ? 1 : 0.75)) {
				return;
			}
		}
		double apart = elf.distanceTo(before);
		if (apart < NEAR_THE_OTHERS) {
			if (apart < NEAR_THE_OTHERS / 2) {
				elf.getNavigation().stop();
			}
		} else if (elf.getNavigation().isDone() || elf.tickCount % 20 < THINKS_EVERY) {
			elf.getNavigation().moveTo(before, apart > LEFT_BEHIND ? 1.3 : 0.8);
		}
	}

	// ---- By night

	private void camp(ServerLevel level, List<Elf> band, boolean leads, Hours.Doing now) {
		if (leads && camp == null) {
			camp = settle(level);
		} else if (!leads) {
			camp = band.getFirst().wandering().camp;
			journey = band.getFirst().wandering().journey;
		}
		if (camp == null) {
			goOn(level, band, leads);
			return;
		}
		if (elf.isAsleep()) {
			return;
		}
		Ring ring = Ring.seat(band.indexOf(elf), band.size());
		double fromFire = elf.position().distanceTo(Vec3.atBottomCenterOf(camp));
		Vec3 seat = new Vec3(camp.getX() + 0.5 + Math.cos(ring.way()) * ring.far(), camp.getY(), camp.getZ() + 0.5 + Math.sin(ring.way()) * ring.far());
		// Not higher than a step, or a seat in a wall would be on the roof.
		Vec3 ground = floor(level, BlockPos.containing(seat), 1, 2);
		if (ground != null) {
			seat = new Vec3(seat.x, ground.y, seat.z);
		}
		if (elf.isSitting() && (fromFire > ring.far() + PUSHED_AWAY || ground != null && sitsInAnothers(band, seat))) {
			elf.sits(false);
		}
		if (elf.isSitting()) {
			eat(level, band);
			elf.getLookControl().setLookAt(camp.getX() + 0.5, camp.getY() + 0.3, camp.getZ() + 0.5);
			if (now == Hours.Doing.SLEEP) {
				beat = -1;
				elf.sits(false);
				elf.liesDown();
			} else if (leads && beat < 0 && elf.tickCount >= playsAt) {
				beat = 0;
				playsAt = elf.tickCount;
			}
			return;
		}
		boolean stopped = elf.getNavigation().isDone();
		// Where its seat is no ground, any place in the circle will do. Otherwise it would sit down in another's.
		double off = elf.position().distanceTo(seat);
		if (off < 0.3 || off < 0.7 && seatTries > SEAT_TRIES / 2 || stopped && ground == null && fromFire > ring.far() - 0.6 && fromFire < ring.far() + 0.8) {
			seatTries = 0;
			elf.getNavigation().stop();
			elf.facesTo(Vec3.atCenterOf(camp));
			elf.sits(true);
		} else if (getsNowhere() && ++seatTries > SEAT_TRIES && Standing.feet(level, BlockPos.containing(seat)) instanceof Vec3 feet) {
			// Something is in the way that it cannot walk around.
			seatTries = 0;
			elf.getNavigation().stop();
			elf.stepTo(level, feet);
		} else if (stopped && off < LAST_STEP) {
			// A way ends in the right block, and not always at the right place in it.
			elf.getMoveControl().setWantedPosition(seat.x, seat.y, seat.z, 0.6);
		} else if (stopped && seeksAgain()) {
			elf.getNavigation().moveTo(seat.x, seat.y, seat.z, 0, 0.8);
		}
	}

	/** Seats are counted by who is there. When a straggler comes, it may be on the place of somebody else by now. */
	private boolean sitsInAnothers(List<Elf> band, Vec3 seat) {
		return elf.position().distanceTo(seat) > PUSHED_AWAY
				&& band.stream().anyMatch(other -> other != elf && other.isSitting() && other.distanceTo(elf) < ELBOW_ROOM);
	}

	/** Where they are, or a step beside it. Without a fire if the ground does not allow one, and not yet if others camp close by. */
	private @Nullable BlockPos settle(ServerLevel level) {
		if (!level.getEntitiesOfClass(Elf.class, elf.getBoundingBox().inflate(Rarity.CLEAR_OF_CAMPS), other -> other.isAlive() && other.wandering().camp != null
				&& other.wandering().camp.closerThan(elf.blockPosition(), Rarity.CLEAR_OF_CAMPS)).isEmpty()) {
			return null;
		}
		double heading = journey == null ? 0 : journey.heading();
		if (!Land.isNearHomes(level, elf.blockPosition())) {
			for (BlockPos pos : BlockPos.withinBoxByManhattanDistance(elf.blockPosition(), 3, 1, 3)) {
				if (Standing.feet(level, pos) != null && FireplaceBlock.lay(level, pos, heading, true)) {
					return pos.immutable();
				}
			}
		}
		return elf.blockPosition();
	}

	/** It goes about with a lantern, and later dozes with its back to a tree or a wall. */
	private void passTheNightAlone(ServerLevel level, Hours.Doing now) {
		elf.lamp().bringsItsOwn(now == Hours.Doing.SIT);
		if (now == Hours.Doing.SIT) {
			camp = null;
			lead(level);
			return;
		}
		if (elf.isAsleep()) {
			return;
		}
		if (camp == null) {
			camp = seatAlone(level);
			seatTries = 0;
			elf.getNavigation().stop();
		}
		Vec3 seat = Vec3.atBottomCenterOf(camp);
		boolean stopped = elf.getNavigation().isDone();
		if (elf.blockPosition().equals(camp) || getsNowhere() && ++seatTries > SEAT_TRIES) {
			seatTries = 0;
			Direction wall = wall(level, elf.blockPosition());
			if (wall != null) {
				elf.facesTo(elf.position().subtract(wall.getUnitVec3()));
			}
			elf.sits(true);
			elf.liesDown();
		} else if (stopped && seeksAgain()) {
			elf.getNavigation().moveTo(seat.x, seat.y, seat.z, 0, 0.7);
		}
	}

	/** Whether it is where it was when it last thought of its seat. Two who want past each other are still on their way, for all they know. */
	private boolean getsNowhere() {
		boolean stands = elf.position().distanceTo(stood) < 0.1;
		stood = elf.position();
		return stands;
	}

	private boolean seeksAgain() {
		if (elf.tickCount < seatAgainAt) {
			return false;
		}
		seatAgainAt = elf.tickCount + SEEKS_AGAIN_AFTER + elf.getRandom().nextInt(SEEKS_AGAIN_AFTER / 2);
		return true;
	}

	private BlockPos seatAlone(ServerLevel level) {
		for (BlockPos pos : BlockPos.withinBoxByManhattanDistance(elf.blockPosition(), LEANS_WITHIN, 3, LEANS_WITHIN)) {
			if (Standing.feet(level, pos) != null && wall(level, pos) != null && Footing.isSafe(level, pos)) {
				return pos.immutable();
			}
		}
		return elf.blockPosition();
	}

	/** On which side there is something to lean on. */
	private static @Nullable Direction wall(ServerLevel level, BlockPos pos) {
		for (Direction side : Direction.Plane.HORIZONTAL) {
			BlockPos there = pos.relative(side);
			if (level.isLoaded(there) && level.getBlockState(there).isFaceSturdy(level, there, side.getOpposite())) {
				return side;
			}
		}
		return null;
	}

	/** For one night, it stands where it can see the place at which it lost the other. @return whether it does */
	private boolean keepsWatch(ServerLevel level, Hours.Doing now) {
		if (vigil == null || now == Hours.Doing.TRAVEL) {
			return false;
		}
		if (level.getGameTime() > vigilEnds) {
			vigil = null;
			return false;
		}
		camp = null;
		beat = -1;
		getUp();
		Vec3 there = Vec3.atBottomCenterOf(vigil), off = elf.position().subtract(there);
		double apart = off.horizontalDistance();
		if (apart > WATCHES_FROM - 3 && apart < WATCHES_FROM + 5) {
			elf.getNavigation().stop();
			elf.getLookControl().setLookAt(there.x, there.y + 0.5, there.z);
		} else if (elf.getNavigation().isDone()) {
			double way = Math.atan2(off.z, off.x) + (elf.getRandom().nextDouble() - 0.5) * 1.6;
			Vec3 feet = floor(level, BlockPos.containing(there.x + Math.cos(way) * WATCHES_FROM, elf.getY(), there.z + Math.sin(way) * WATCHES_FROM));
			if (feet != null) {
				elf.getNavigation().moveTo(feet.x, feet.y, feet.z, 0.8);
			}
		}
		return true;
	}

	/** What somebody has laid down by their fire. */
	private void eat(ServerLevel level, List<Elf> band) {
		if (elf.tickCount % 20 >= THINKS_EVERY) {
			return;
		}
		ItemEntity gift = level.getEntitiesOfClass(ItemEntity.class, new AABB(camp).inflate(BY_THE_FIRE, 2, BY_THE_FIRE), item -> item.isAlive() && !item.hasPickUpDelay() && Items.isMeal(item.getItem()))
				.stream().findFirst().orElse(null);
		if (gift == null) {
			return;
		}
		elf.keep(elf.feed(gift.getItem().split(1)));
		if (gift.getItem().isEmpty()) {
			gift.discard();
		} else {
			gift.setItem(gift.getItem().copy());
		}
		level.sendParticles(ParticleTypes.HAPPY_VILLAGER, elf.getX(), elf.getY() + 0.8, elf.getZ(), 4, 0.2, 0.1, 0.2, 0);
		band.forEach(other -> other.wandering().trust());
	}

	private void play(ServerLevel level) {
		if (elf.tickCount < playsAt) {
			return;
		}
		int which = journey == null ? 0 : journey.band().hashCode();
		if (beat >= Tune.beats(which)) {
			beat = -1;
			playsAt = elf.tickCount + 240 + elf.getRandom().nextInt(400);
			return;
		}
		float pitch = Tune.pitch(which, beat++);
		playsAt = elf.tickCount + Tune.BEAT;
		if (pitch > 0) {
			level.playSound(null, elf.getX(), elf.getY() + 0.6, elf.getZ(), SoundEvents.NOTE_BLOCK_FLUTE, elf.getSoundSource(), (float) CARRIES, pitch);
			level.sendParticles(ParticleTypes.NOTE, elf.getX(), elf.getY() + 0.9, elf.getZ(), 0, pitch / 2, 0, 0, 1);
		}
	}

	// ---- Staying in the world

	void save(ValueOutput output) {
		output.putBoolean("named", named);
		if (journey != null) {
			output.store("band", UUIDUtil.CODEC, journey.band());
			output.store("band_start", BlockPos.CODEC, Spots.pos(journey.start()));
			output.putDouble("band_heading", journey.heading());
			output.putString("band_haunt", journey.haunt().name());
			output.putString("band_party", journey.party().name());
			output.putLong("band_stay", journey.stay());
			output.putLong("band_leaves", journey.leaves());
		}
		output.storeNullable("camp", BlockPos.CODEC, camp);
		output.storeNullable("vigil", BlockPos.CODEC, vigil);
		output.putLong("vigil_ends", vigilEnds);
	}

	private static <T extends Enum<T>> T read(ValueInput input, String key, T otherwise) {
		String saved = input.getStringOr(key, "");
		return Arrays.stream(otherwise.getDeclaringClass().getEnumConstants()).filter(one -> one.name().equals(saved)).findFirst().orElse(otherwise);
	}

	void load(ValueInput input) {
		named = input.getBooleanOr("named", false);
		Spot start = input.read("band_start", BlockPos.CODEC).map(Spots::of).orElse(null);
		journey = start == null ? null : input.read("band", UUIDUtil.CODEC).map(band -> new Journey(band, read(input, "band_haunt", Haunt.SURFACE), read(input, "band_party", Party.GROUP), start, input.getDoubleOr("band_heading", 0), input.getLongOr("band_stay", 0), input.getLongOr("band_leaves", 0))).orElse(null);
		camp = input.read("camp", BlockPos.CODEC).orElse(null);
		vigil = input.read("vigil", BlockPos.CODEC).orElse(null);
		vigilEnds = input.getLongOr("vigil_ends", 0);
	}
}
