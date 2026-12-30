package com.vailor.stonewake.infrastructure.clay;

import com.vailor.stonewake.domain.Order;
import com.vailor.stonewake.domain.clay.Leads;
import com.vailor.stonewake.infrastructure.base.Stores;
import java.util.EnumSet;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.LandRandomPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Fetches a lead if it has none, then animals, and brings them home. Told to follow, it takes its flock on leads and goes. */
final class LeadGoal extends Goal {
	private static final int LOOKS_EVERY = 100;
	private static final int PATH_EVERY = 15;
	private static final int GIVES_UP_AFTER = 500;
	/** So long after it was told to follow it still gathers animals. */
	private static final int GATHERS_FOR = 400;
	private static final double ARM = 3;
	private static final double CHEST_ARM = 2.3;
	private static final double ON_THE_WAY = 20;
	private static final double AT_HOME = 1.5;
	/** Not sooner than a lead pulls, or a camel would sit on and it would wait for nothing. A lead tears at 12. */
	private static final double WAITS_FROM = 8.5;
	private static final int WAITS_FOR = 300;
	private static final int HANGS_FOR = 60;
	private static final int CHEST_TAKES = 14;
	private static final int REACHES_IN_AT = 8;

	private final ClayGolem golem;

	private @Nullable Mob animal;
	private @Nullable BlockPos chest;
	private int missing;
	private int nextLook;
	private int walked;
	private int waited;
	/** It has arrived, but a gate is still open behind it. */
	private boolean makesRoom;
	private int hangs;
	private int working;
	private int gathersUntil;

	LeadGoal(ClayGolem golem) {
		this.golem = golem;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	/** Its owner sets out. */
	void gather() {
		gathersUntil = golem.tickCount + GATHERS_FOR;
		nextLook = 0;
	}

	void lookAgain() {
		gathersUntil = 0;
		nextLook = 0;
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	private boolean isAllowed() {
		return golem.isFree() && (golem.order() == Order.HOME || golem.order() == Order.FOLLOW && golem.tickCount < gathersUntil);
	}

	@Override
	public boolean canUse() {
		return isAllowed() && (golem.order() == Order.HOME && !golem.led().isEmpty() || golem.tickCount >= nextLook && choose());
	}

	@Override
	public boolean canContinueToUse() {
		return isAllowed() && (animal != null || chest != null || golem.order() == Order.HOME && !golem.led().isEmpty() || golem.tickCount >= nextLook && choose());
	}

	@Override
	public void start() {
		walked = 0;
		waited = 0;
	}

	@Override
	public void stop() {
		golem.closeLid();
		golem.shepherd().end();
		golem.getNavigation().stop();
		animal = null;
		chest = null;
		makesRoom = false;
		walked = 0;
		waited = 0;
		working = 0;
	}

	private boolean choose() {
		if (!golem.onGround()) {
			// In the air there is no way to anywhere.
			return false;
		}
		nextLook = golem.tickCount + LOOKS_EVERY;
		walked = 0;
		waited = 0;
		working = 0;
		int led = golem.led().size();
		if (led >= Leads.MOST) {
			return false;
		}
		List<Mob> wanted = golem.animals().wanted();
		if (wanted.isEmpty()) {
			return false;
		}
		missing = Leads.missing(golem.leads(), led, wanted.size());
		chest = missing > 0 && led == 0 ? golem.stores().holding(stack -> stack.is(Items.LEAD)) : null;
		if (chest != null) {
			return true;
		}
		animal = golem.leads() > 0 ? golem.animals().choose(wanted) : null;
		if (animal != null) {
			nextLook = 0;
		}
		return animal != null;
	}

	@Override
	public void tick() {
		if (chest != null) {
			takeLeads(chest);
		} else if (animal != null) {
			fetch(animal);
		} else if (golem.order() == Order.HOME && !golem.led().isEmpty()) {
			bringHome(golem.led());
		}
	}

	/** @return whether to go on walking */
	private boolean walk(Vec3 to, double pace) {
		if (walked++ % PATH_EVERY == 0 && !golem.getNavigation().moveTo(to.x, to.y, to.z, pace)) {
			walked += 2 * PATH_EVERY;
		}
		return walked < GIVES_UP_AFTER;
	}

	private void takeLeads(BlockPos pos) {
		Vec3 middle = Vec3.atCenterOf(pos);
		golem.getLookControl().setLookAt(middle);
		if (golem.position().subtract(middle).horizontalDistance() > CHEST_ARM) {
			if (!walk(middle, 1)) {
				golem.shunChest(pos);
				chest = null;
			}
			return;
		}
		golem.getNavigation().stop();
		Container container = Stores.open((ServerLevel) golem.level(), pos);
		if (container == null) {
			golem.closeLid();
			chest = null;
			return;
		}
		if (working++ == 0) {
			golem.openLid(pos, container);
		}
		if (working == REACHES_IN_AT) {
			for (; missing > 0; missing--) {
				ItemStack lead = Stores.take(container, stack -> stack.is(Items.LEAD), 1);
				if (lead.isEmpty()) {
					break;
				}
				golem.coil(1);
			}
		}
		if (working >= CHEST_TAKES) {
			golem.closeLid();
			chest = null;
			nextLook = 0;
		}
	}

	private void fetch(Mob one) {
		golem.getLookControl().setLookAt(one);
		if (golem.leads() == 0 || !golem.animals().isWanted(one)) {
			animal = null;
			return;
		}
		if (golem.distanceTo(one) > ARM && walked % PATH_EVERY == 1) {
			// Somebody else it wants is within reach, and perhaps in its way.
			Mob nearer = golem.animals().wanted().stream().filter(other -> golem.distanceTo(other) <= ARM).findFirst().map(other -> golem.animals().choose(List.of(other))).orElse(null);
			if (nearer != null) {
				animal = nearer;
				return;
			}
		}
		if (golem.distanceTo(one) <= ARM && golem.hasLineOfSight(one)) {
			golem.leash(one);
			// A tug, so that one that sits gets up.
			one.onElasticLeashPull();
			golem.getNavigation().stop();
			golem.playSound(SoundEvents.LEAD_TIED, 1, 1);
			walked = 0;
			waited = 0;
			// Another one close by comes along as well.
			animal = golem.leads() == 0 || golem.led().size() >= Leads.MOST || !golem.onGround() ? null
					: golem.animals().choose(golem.animals().wanted().stream().filter(other -> golem.distanceTo(other) < ON_THE_WAY).toList());
			return;
		}
		if (!waitsForAnimals() && !walk(one.position(), 1.1)) {
			golem.animals().shun(one);
			animal = null;
		}
	}

	/** Not for ever: one that hangs behind a tree is pulled along in the end. */
	private boolean waitsForAnimals() {
		if (waited >= WAITS_FOR || golem.led().stream().noneMatch(one -> golem.distanceTo(one) > WAITS_FROM)) {
			return false;
		}
		golem.getNavigation().stop();
		waited++;
		// The next step looks for the way anew.
		walked = walked / PATH_EVERY * PATH_EVERY;
		return true;
	}

	/** An animal stops two steps behind it, perhaps in the gate. It goes on a little, so that all come through. */
	private void makeRoom() {
		List<BlockPos> open = golem.gates().opened();
		makesRoom = !open.isEmpty();
		if (makesRoom && walked % (3 * PATH_EVERY) == 0) {
			Vec3 spot = LandRandomPos.getPosAway(golem, 6, 2, Vec3.atCenterOf(open.getFirst()));
			if (spot != null && golem.animals().isHome(spot)) {
				golem.getNavigation().moveTo(spot.x, spot.y, spot.z, 0.9);
			}
		}
		walked++;
	}

	private void bringHome(List<Mob> led) {
		if (golem.shepherd().tick((ServerLevel) golem.level(), led)) {
			return;
		}
		Vec3 home = Vec3.atBottomCenterOf(golem.home());
		boolean there = golem.position().closerThan(home, AT_HOME) || makesRoom || golem.animals().isFenced() && golem.animals().isHome(golem) && led.stream().allMatch(golem.animals()::isHome);
		boolean inTime = walked < GIVES_UP_AFTER * 2;
		if (there && led.stream().allMatch(golem.animals()::isHome) && golem.gates().opened().isEmpty() || !inTime) {
			for (Mob one : led) {
				if (!inTime && !golem.animals().isHome(one) && golem.animals().isHome(golem)) {
					golem.pullAlong(one);
				}
				golem.release(one);
			}
			makesRoom = false;
			golem.playSound(SoundEvents.LEAD_UNTIED, 1, 1);
			golem.getNavigation().stop();
			walked = 0;
			waited = 0;
			nextLook = golem.tickCount + LOOKS_EVERY;
			return;
		}
		// The gate is shut, and one hangs at the fence outside: it has leapt over. It has to be fetched through the gate.
		hangs = there && golem.animals().isFenced() && golem.animals().isHome(golem) && golem.gates().opened().isEmpty() ? hangs + 1 : 0;
		if (hangs > HANGS_FOR) {
			led.forEach(golem::release);
			hangs = 0;
			walked = 0;
			nextLook = 0;
			makesRoom = false;
			return;
		}
		if (there) {
			makeRoom();
		} else if (!waitsForAnimals()) {
			walk(home, 0.9);
		}
	}
}
