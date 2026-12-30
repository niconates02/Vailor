package com.vailor.stonewake.infrastructure.mossy;

import com.vailor.stonewake.domain.Order;
import com.vailor.stonewake.domain.mossy.Need;
import com.vailor.stonewake.infrastructure.StonewakeTags;
import java.util.Comparator;
import java.util.List;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.animal.golem.AbstractGolem;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Whom a mossy golem heals, and whom it keeps away from. */
final class Patients {
	private static final double WITHIN = 16;
	/** Nobody is healed so near to an enemy that the healer would have to go into the fight. */
	private static final double OUT_OF_THE_FIGHT = 9;
	/** Less than half a heart is not worth the way. */
	private static final float WORTH_IT = 1;

	private Patients() {
	}

	/** All it could go to now, the most urgent first. */
	static List<LivingEntity> of(MossyGolem golem) {
		List<LivingEntity> hurt = golem.level().getEntitiesOfClass(LivingEntity.class, golem.getBoundingBox().inflate(WITHIN), one -> needs(golem, one));
		if (hurt.isEmpty()) {
			return hurt;
		}
		List<LivingEntity> enemies = enemies(golem, WITHIN + OUT_OF_THE_FIGHT);
		return hurt.stream().filter(one -> isOutOfTheFight(one, enemies) && !hasAnother(golem, one)).sorted(Comparator.comparing(one -> need(golem, one), Need.MOST_URGENT_FIRST)).toList();
	}

	/** Whether it may go on with somebody it is healing. */
	static boolean stillNeeds(MossyGolem golem, LivingEntity one) {
		return one.level() == golem.level() && one.getHealth() < one.getMaxHealth() && isWithin(golem, one) && isTended(one) && isOutOfTheFight(one, enemies(golem, WITHIN + OUT_OF_THE_FIGHT));
	}

	private static Need need(MossyGolem golem, LivingEntity one) {
		return new Need(golem.isOwnedBy(one), one.getHealth() / one.getMaxHealth(), golem.distanceTo(one));
	}

	private static boolean needs(MossyGolem golem, LivingEntity one) {
		return one != golem && one.getHealth() <= one.getMaxHealth() - WORTH_IT && isWithin(golem, one) && isTended(one);
	}

	/** It neither strays from its home nor stays behind when its owner walks on. */
	private static boolean isWithin(MossyGolem golem, LivingEntity one) {
		LivingEntity owner = golem.ownerHere();
		Vec3 middle = golem.order() == Order.HOME ? Vec3.atBottomCenterOf(golem.home()) : owner != null ? owner.position() : golem.position();
		return one.position().closerThan(middle, WITHIN) && golem.closerThan(one, WITHIN);
	}

	private static boolean isTended(LivingEntity one) {
		if (!one.isAlive() || one instanceof Enemy || one instanceof Mob mob && mob.getTarget() instanceof Player) {
			return false;
		}
		if (one instanceof Player player) {
			return !player.isCreative() && !player.isSpectator();
		}
		return one instanceof AbstractVillager || one instanceof AbstractGolem || one instanceof OwnableEntity pet && pet.getOwnerReference() != null || one.is(StonewakeTags.MOSSY_GOLEM_HEALS);
	}

	/** One healer at a time is enough. */
	private static boolean hasAnother(MossyGolem golem, LivingEntity one) {
		return !golem.level().getEntitiesOfClass(MossyGolem.class, one.getBoundingBox().inflate(WITHIN), other -> other != golem && other.patient() == one).isEmpty();
	}

	private static boolean isOutOfTheFight(LivingEntity one, List<LivingEntity> enemies) {
		return enemies.stream().noneMatch(enemy -> enemy.closerThan(one, OUT_OF_THE_FIGHT));
	}

	/** Enemies it knows of: those behind a wall are none of its business. */
	private static List<LivingEntity> enemies(MossyGolem golem, double within) {
		return golem.level().getEntitiesOfClass(LivingEntity.class, golem.getBoundingBox().inflate(within), one -> one instanceof Enemy && one.isAlive() && one.canBeSeenAsEnemy()
				&& !(one instanceof NeutralMob neutral && !neutral.isAngry()) && golem.getSensing().hasLineOfSight(one));
	}

	static @Nullable LivingEntity nearestEnemy(MossyGolem golem, double within) {
		return enemies(golem, within).stream().filter(enemy -> enemy.closerThan(golem, within)).min(Comparator.comparingDouble(golem::distanceToSqr)).orElse(null);
	}
}
