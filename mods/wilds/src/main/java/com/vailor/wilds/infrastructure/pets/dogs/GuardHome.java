package com.vailor.wilds.infrastructure.pets.dogs;

import com.vailor.wilds.domain.pets.Guarding;
import com.vailor.wilds.domain.pets.Order;
import com.vailor.wilds.infrastructure.kit.AnimalType;
import com.vailor.wilds.infrastructure.kit.FairGame;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Told to stay home, it watches over that home, asleep with one ear open. It barks at every monster that comes
 * near, and drives out those it can beat, first of all one that is after somebody. Monsters that mind their own
 * business, that belong to somebody or that explode are not bitten.
 */
final class GuardHome extends Goal {
	private static final TagKey<EntityType<?>> ONLY_BARKED_AT = AnimalType.animalTag("dobermans_only_bark_at");
	private static final int LOOKS_EVERY = 20;
	private static final int BARKS_EVERY = 60;
	/** What it does not see it still hears within this. */
	private static final double KEEN_EARS = 8;
	private final Dog dog;
	private @Nullable LivingEntity intruder;
	private int barkedAt = -BARKS_EVERY;

	GuardHome(Dog dog) {
		this.dog = dog;
		setFlags(EnumSet.of(Flag.TARGET));
	}

	private boolean isOnDuty() {
		return dog.isTame() && !dog.isBaby() && !dog.isLeashed() && !dog.isPassenger() && dog.keeping().order() == Order.STAY_HOME && dog.hasHome();
	}

	private Guarding.Answer answer(LivingEntity monster) {
		return Guarding.answer(new Guarding.Intruder(Math.sqrt(monster.distanceToSqr(Vec3.atCenterOf(dog.getHomePosition()))), monster.getMaxHealth(),
				monster.is(ONLY_BARKED_AT)), dog.getHomeRadius(), dog.getHealth() / dog.getMaxHealth());
	}

	private static boolean meansHarm(LivingEntity creature) {
		return creature instanceof Enemy && creature.isAlive() && !FairGame.isKept(creature)
				&& !(creature instanceof NeutralMob calm && !calm.isAngry());
	}

	private static boolean isAfterSomebody(LivingEntity monster) {
		return monster instanceof Mob mob && mob.getTarget() != null;
	}

	@Override
	public boolean canUse() {
		if (dog.getRandom().nextInt(reducedTickDelay(LOOKS_EVERY)) != 0 || !isOnDuty()) {
			return false;
		}
		BlockPos home = dog.getHomePosition();
		List<LivingEntity> monsters = dog.level().getEntitiesOfClass(LivingEntity.class,
				new AABB(home).inflate(Guarding.HEARS, Guarding.HEARS / 2, Guarding.HEARS), GuardHome::meansHarm).stream()
				.sorted(Comparator.comparing((LivingEntity monster) -> !isAfterSomebody(monster)).thenComparingDouble(dog::distanceToSqr)).limit(6)
				.filter(monster -> dog.distanceTo(monster) < KEEN_EARS || dog.getSensing().hasLineOfSight(monster)).toList();
		intruder = null;
		for (LivingEntity monster : monsters) {
			Guarding.Answer answer = answer(monster);
			if (answer != Guarding.Answer.IGNORE) {
				barkAt(monster);
			}
			if (answer == Guarding.Answer.FIGHT && dog.canAttack(monster)) {
				intruder = monster;
				break;
			}
		}
		return intruder != null;
	}

	private void barkAt(LivingEntity monster) {
		if (dog.tickCount - barkedAt >= BARKS_EVERY) {
			barkedAt = dog.tickCount;
			dog.getLookControl().setLookAt(monster, 30, 30);
			dog.makeSound(dog.voice());
		}
	}

	@Override
	public void start() {
		dog.setTarget(intruder);
	}

	@Override
	public boolean canContinueToUse() {
		return intruder != null && intruder.isAlive() && dog.getTarget() == intruder && isOnDuty() && answer(intruder) == Guarding.Answer.FIGHT;
	}

	@Override
	public void stop() {
		if (dog.getTarget() == intruder) {
			dog.setTarget(null);
		}
		intruder = null;
	}
}
