package com.vailor.kingdom.infrastructure.person;

import com.vailor.kingdom.domain.person.Subject;
import com.vailor.kingdom.infrastructure.realm.Town;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.util.LandRandomPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Goes for whatever threatens the town. Practice makes for quicker blows. */
final class FightErrand extends DutyErrand {
	private static final int SLOWEST = 22;
	private static final int FASTEST = 12;

	private static final int RAISES_SHIELD_BEFORE = 6;
	private static final double SHOOTS_WITHIN = 32;
	private static final double KEEPS_OFF = 6;
	private static final int DRAWS_FOR = 20;
	private static final int STEPS_FOR = 30;
	/** Nobody turns their back on a monster nearer than this to look through a chest. */
	private static final double TOO_NEAR_TO_FETCH = 8;

	/** This many are too many for one. */
	private static final int A_CROWD = 3;
	private static final int BELL_WITHIN = 16;
	private static final int BELL_WITHIN_REACH = 5;
	private static final int RUNS_FOR_THE_BELL = 160;

	private boolean shoots;
	private @Nullable BlockPos bell;
	private @Nullable Climb lastSteps;
	private @Nullable DescendErrand down;
	private int runningForBell;
	private int untilBlow;
	private int untilPath;
	private @Nullable BlockPos nearSide;
	private int stepping;

	FightErrand(Settler who, Town town, Subject subject) {
		super(who, town, subject);
	}

	@Override
	void start() {
		shoots = who.gear().canShoot();
		// An archer without arrows is still no coward, but needs something else in hand.
		who.hold(!who.isFighter() ? ItemStack.EMPTY : who.isArcher() && !shoots ? new ItemStack(Items.WOODEN_SWORD) : who.weapon());
		who.setAggressive(true);
		Towers.Place tower = Towers.under(level(), town, who.blockPosition());
		if (tower != null && tower.isUp(who.blockPosition()) && isOnLadder()) {
			// Nobody fights from inside the hatch.
			lastSteps = new Climb(who, tower.wayUp(level(), town));
		}
		who.say("fight", null);
		if (!town.realm().defence().isAlarmed() && level().getEntitiesOfClass(Mob.class, who.getBoundingBox().inflate(16, 24, 16), Peace::isDangerous).size() >= A_CROWD) {
			bell = Bells.near(level(), town, who.blockPosition(), BELL_WITHIN).orElse(null);
		}
	}

	private boolean isOnLadder() {
		BlockPos at = who.blockPosition();
		return level().getBlockState(at).is(BlockTags.CLIMBABLE) || level().getBlockState(at.below()).is(BlockTags.CLIMBABLE);
	}

	/** One person against many calls the others first. @return true while on the way to the bell */
	private boolean isCalling(boolean aloft) {
		if (bell == null || town.realm().defence().isAlarmed()) {
			return false;
		}
		if (Vec3.atCenterOf(bell).distanceTo(who.position()) <= BELL_WITHIN_REACH) {
			Bells.ring(who, town, subject, bell);
			bell = null;
			return false;
		}
		if (aloft || ++runningForBell > RUNS_FOR_THE_BELL || go(bell, 3, RUN) != Walk.Progress.WALKING) {
			bell = null;
			return false;
		}
		return true;
	}

	@Override
	Status tick() {
		LivingEntity foe = who.seen() == null ? null : who.seen().danger();
		if (foe == null || !foe.isAlive() || Peace.isSpared(foe)) {
			return Status.DONE;
		}
		who.getLookControl().setLookAt(foe, 30, 30);
		untilBlow--;
		if (lastSteps != null) {
			if (lastSteps.tick() == Walk.Progress.WALKING) {
				return Status.RUNNING;
			}
			lastSteps = null;
		}
		boolean aloft = who.situation() != null && who.situation().aloft();
		if (isCalling(aloft)) {
			return Status.RUNNING;
		}
		if (shoots != who.gear().canShoot()) {
			start();
		}
		if (down != null) {
			if (down.tick() == Status.RUNNING) {
				return Status.RUNNING;
			}
			down = null;
		}
		if (shoots) {
			return shoot(foe, aloft);
		}
		if (aloft && isUpStill()) {
			// Of no use up here without arrows. If there is no way down, there is nothing for it but to wait.
			down = DescendErrand.from(who, town, subject);
			return Status.RUNNING;
		}
		if (who.isArcher() && who.distanceTo(foe) > TOO_NEAR_TO_FETCH && isArming()) {
			return Status.RUNNING;
		}
		if (who.isWithinMeleeAttackRange(foe) && who.getSensing().hasLineOfSight(foe)) {
			who.getNavigation().stop();
			if (untilBlow <= 0) {
				who.stopUsingItem();
				who.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT);
				who.doHurtTarget(level(), foe);
				untilBlow = (int) (SLOWEST - (SLOWEST - FASTEST) * skill());
			} else if (untilBlow > RAISES_SHIELD_BEFORE && !who.isUsingItem() && who.getOffhandItem().has(DataComponents.BLOCKS_ATTACKS)) {
				who.startUsingItem(InteractionHand.OFF_HAND);
			}
		} else if (--untilPath <= 0) {
			untilPath = 8;
			who.getNavigation().moveTo(foe, RUN * who.pace() * (0.95 + 0.25 * Math.clamp(who.situation() == null ? 0 : who.situation().temper().nerve(), 0, 1)));
		}
		return Status.RUNNING;
	}

	/** They think only now and then where they are, and may be down already. */
	private boolean isUpStill() {
		Towers.Place tower = Towers.under(level(), town, who.blockPosition());
		return tower != null && !tower.isOnTheGround(who.blockPosition());
	}

	private double skill() {
		return subject.skills().at(subject.job() == null ? "" : subject.job().post());
	}

	/** Up on a tower they go to the wall nearest the danger, between two arrows. @return true while they step there */
	private boolean isSteppingUp(LivingEntity foe) {
		if (nearSide == null) {
			nearSide = Towers.towards(level(), who.blockPosition(), foe.position());
			stepping = 0;
		}
		if (nearSide == null) {
			return false;
		}
		if (Vec3.atBottomCenterOf(nearSide).distanceToSqr(who.position()) < 0.09 || ++stepping > STEPS_FOR || who.getBlockY() != nearSide.getY()) {
			nearSide = null;
			return false;
		}
		who.getMoveControl().setWantedPosition(nearSide.getX() + 0.5, nearSide.getY(), nearSide.getZ() + 0.5, WALK);
		return true;
	}

	private Status shoot(LivingEntity foe, boolean aloft) {
		if (aloft && !who.isUsingItem() && isSteppingUp(foe)) {
			return Status.RUNNING;
		}
		Vec3 from = who.distanceTo(foe) <= SHOOTS_WITHIN ? Arrows.stance(who, foe, aloft) : null;
		if (from == null || !Arrows.isClear(who, from, foe)) {
			who.stopUsingItem();
			if (!aloft && --untilPath <= 0) {
				untilPath = 10;
				if (from == null || who.distanceTo(foe) > 2 * KEEPS_OFF) {
					who.getNavigation().moveTo(foe, WALK * who.pace());
				} else if (who.getNavigation().isDone()) {
					// Someone is in the way. A few steps aside may do.
					Vec3 aside = LandRandomPos.getPosAway(who, 5, 2, foe.position());
					if (aside != null) {
						who.getNavigation().moveTo(aside.x, aside.y, aside.z, WALK * who.pace());
					}
				}
			}
			return Status.RUNNING;
		}
		if (!aloft) {
			if (who.distanceTo(foe) >= KEEPS_OFF) {
				who.getNavigation().stop();
			} else if (who.getNavigation().isDone()) {
				Vec3 back = LandRandomPos.getPosAway(who, 10, 4, foe.position());
				if (back != null) {
					who.getNavigation().moveTo(back.x, back.y, back.z, RUN * who.pace());
				}
			}
		}
		if (!who.isUsingItem()) {
			if (untilBlow <= 0) {
				who.startUsingItem(InteractionHand.MAIN_HAND);
			}
		} else if (who.getTicksUsingItem() >= DRAWS_FOR) {
			who.stopUsingItem();
			Arrows.shoot(who, town, from, foe, skill());
			untilBlow = (int) (SLOWEST - (SLOWEST - FASTEST) * skill());
		}
		return Status.RUNNING;
	}

	@Override
	void stop() {
		who.stopUsingItem();
		who.setAggressive(false);
		who.hold(ItemStack.EMPTY);
	}
}
