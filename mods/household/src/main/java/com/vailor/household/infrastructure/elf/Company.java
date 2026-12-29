package com.vailor.household.infrastructure.elf;

import com.vailor.core.game.Journeys;
import com.vailor.household.domain.elf.Wish;
import com.vailor.household.domain.way.AirStep;
import com.vailor.household.infrastructure.HouseholdContent;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** An elf away from its chores, at its householder's heels or waiting where it was told to. */
final class Company {
	private static final int THINKS_EVERY = 5;
	private static final double CLOSE = 2.5;
	private static final double FAR = 9;
	/** Further away than this, it has been left behind. It goes home then, or waits if home is in another world. */
	private static final double LEFT_BEHIND = 40;
	/** Somebody who has just gone may come back through the same door. */
	private static final int WAITS_FOR = 1200;
	private static final double SEES_DANGER = 9;
	private static final double SEES_THINGS = 8;
	private static final double IN_REACH = 1.4;
	/** As far as it can lean, when it can walk no closer. */
	private static final double STRETCH = 2;
	/** What it could not get at it leaves alone for so long. */
	private static final int LEAVES_ALONE = 400;
	private static final int DARK = 7;

	private final Elf elf;
	private int alone;
	private int untilStep = -1;
	private boolean lit;
	/** The thrown thing it is walking to. */
	private @Nullable ItemEntity seeks;
	/** Where that lay when it set out. Things drift. */
	private Vec3 lay = Vec3.ZERO;
	private final Map<UUID, Integer> outOfReach = new HashMap<>();

	Company(Elf elf) {
		this.elf = elf;
	}

	boolean holdsLight() {
		return lit;
	}

	void tick(ServerLevel level, UUID householder) {
		if (untilStep >= 0) {
			gather(level, householder);
			return;
		}
		if ((elf.tickCount + elf.getId()) % THINKS_EVERY != 0) {
			return;
		}
		Player player = level.getPlayerByUUID(householder);
		boolean here = player != null && player.isAlive() && !player.isSpectator() && elf.distanceTo(player) < LEFT_BEHIND;
		light(level);
		if (elf.wish() == Wish.WAIT) {
			elf.getNavigation().stop();
			if (here && elf.distanceTo(player) < FAR) {
				elf.getLookControl().setLookAt(player);
			}
			return;
		}
		// Whoever is dead or watches the credits is not gone: a new life takes the elf along.
		alone = here ? 0 : isBetweenLives(level, householder) ? alone : alone + THINKS_EVERY;
		if (!here) {
			elf.getNavigation().stop();
			if (alone > WAITS_FOR) {
				if (elf.isHoused() && !elf.isAbroad()) {
					elf.wish(Wish.WORK);
				} else {
					Journeys.tell(ElvesComeAlong.ELVES, elf);
				}
			}
			return;
		}
		Entity danger = level.getEntities(elf, elf.getBoundingBox().inflate(SEES_DANGER), other -> other instanceof Enemy && other.isAlive()).stream()
				.min(Comparator.comparingDouble(elf::distanceToSqr)).orElse(null);
		if (danger != null) {
			seeks = null;
			hide(level, player, danger);
		} else if (!elf.picksUp() || !pickUp(level, player)) {
			seeks = null;
			follow(level, player);
		}
	}

	/** Whether somebody is dead or watches the credits, and will be back. */
	private static boolean isBetweenLives(ServerLevel level, UUID who) {
		ServerPlayer player = level.getServer().getPlayerList().getPlayer(who);
		return player != null && (player.isRemoved() || !player.isAlive());
	}

	private void follow(ServerLevel level, Player player) {
		double apart = elf.distanceTo(player);
		elf.getLookControl().setLookAt(player);
		if (apart < CLOSE) {
			elf.getNavigation().stop();
			return;
		}
		go(level, player.position(), apart);
	}

	private void go(ServerLevel level, Vec3 to, double apart) {
		if (!elf.getNavigation().isDone() && elf.tickCount % (THINKS_EVERY * 2) != 0) {
			return;
		}
		Path way = elf.getNavigation().createPath(to.x, to.y, to.z, 1);
		boolean leadsThere = way != null && way.canReach();
		if (AirStep.isBetter(leadsThere, way == null ? 0 : way.getNodeCount()) && elf.onGround() && isAtHome(elf.blockPosition()) && isAtHome(BlockPos.containing(to))
				&& landing(level, BlockPos.containing(to)) != null) {
			elf.getNavigation().stop();
			untilStep = AirStep.ticks(apart);
			elf.gathers(true);
			return;
		}
		if (way != null) {
			elf.getNavigation().moveTo(way, apart > FAR ? 1.7 : 1.25);
		}
	}

	private boolean isAtHome(BlockPos pos) {
		return elf.isHoused() && elf.looksAfter(pos);
	}

	/** Beside somebody, not on their toes. */
	private static @Nullable Vec3 landing(ServerLevel level, BlockPos by) {
		for (BlockPos pos : BlockPos.withinBoxByManhattanDistance(by, 2, 1, 2)) {
			Vec3 feet = pos.equals(by) ? null : Standing.feet(level, pos);
			if (feet != null) {
				return feet;
			}
		}
		return null;
	}

	private void gather(ServerLevel level, UUID householder) {
		if (--untilStep >= 0) {
			return;
		}
		elf.gathers(false);
		Player player = level.getPlayerByUUID(householder);
		Vec3 feet = player == null || !isAtHome(player.blockPosition()) ? null : landing(level, player.blockPosition());
		if (feet != null) {
			elf.stepTo(level, feet);
		}
	}

	/** The householder is between it and whatever comes. */
	private void hide(ServerLevel level, Player player, Entity danger) {
		Vec3 away = player.position().subtract(danger.position()).multiply(1, 0, 1);
		Vec3 behind = player.position().add(away.lengthSqr() < 0.01 ? Vec3.ZERO : away.normalize().scale(1.8));
		elf.getLookControl().setLookAt(danger);
		if (elf.position().distanceTo(behind) > 0.9) {
			elf.getNavigation().moveTo(behind.x, behind.y, behind.z, 1.7);
		}
	}

	/** Only what its householder has thrown down. */
	private boolean pickUp(ServerLevel level, Player player) {
		outOfReach.values().removeIf(until -> until <= elf.tickCount);
		ItemEntity thing = level.getEntitiesOfClass(ItemEntity.class, elf.getBoundingBox().inflate(SEES_THINGS), item -> item.isAlive() && !item.hasPickUpDelay()
				&& item.getOwner() == player && !outOfReach.containsKey(item.getUUID()) && elf.bag().roomFor(item.getItem(), null, null) > 0).stream().min(Comparator.comparingDouble(elf::distanceToSqr)).orElse(null);
		if (thing == null) {
			return false;
		}
		double apart = elf.distanceTo(thing);
		if (apart > IN_REACH) {
			if (!elf.onGround() && !elf.isInLiquid() && !elf.isPassenger()) {
				// It finds no way while it falls or jumps, though there may be one.
				return true;
			}
			if (seeks != thing || elf.getNavigation().isDone() && lay.distanceTo(thing.position()) > 0.5) {
				seeks = thing;
				lay = thing.position();
				// Right up to it. The usual walk to a thing ends a block short, too far to pick it up.
				elf.getNavigation().moveTo(thing, 0, 1.25);
				return true;
			}
			if (!elf.getNavigation().isDone()) {
				return true;
			}
			if (apart > STRETCH || !elf.hasLineOfSight(thing)) {
				outOfReach.put(thing.getUUID(), elf.tickCount + LEAVES_ALONE);
				return false;
			}
		}
		seeks = null;
		ItemStack lying = thing.getItem();
		ItemStack taken = lying.copyWithCount(Math.min(lying.getCount(), elf.bag().roomFor(lying, null, null)));
		ItemStack left = lying.copyWithCount(lying.getCount() - taken.getCount());
		elf.keep(elf.bag().add(taken, null, null));
		if (left.isEmpty()) {
			thing.discard();
		} else {
			thing.setItem(left);
		}
		elf.playSound(SoundEvents.ITEM_PICKUP, 0.3F, 1.6F);
		return true;
	}

	/** In the dark it holds up its lantern, and there is light where it goes. */
	private void light(ServerLevel level) {
		BlockPos at = elf.blockPosition();
		int sky = level.getBrightness(LightLayer.SKY, at) - level.getSkyDarken(), lamps = level.getBrightness(LightLayer.BLOCK, at);
		boolean mine = level.getBlockState(at).is(HouseholdContent.GLOW);
		lit = lit ? sky <= DARK && (mine || lamps <= GlowBlock.LIGHT) : Math.max(sky, lamps) <= DARK;
		elf.showsLantern(lit);
		if (lit && level.getBlockState(at).isAir() && !mine) {
			level.setBlockAndUpdate(at, HouseholdContent.GLOW.defaultBlockState());
		}
	}

	void stop() {
		seeks = null;
		untilStep = -1;
		alone = 0;
		lit = false;
		elf.gathers(false);
		elf.showsLantern(false);
		elf.getNavigation().stop();
	}
}
