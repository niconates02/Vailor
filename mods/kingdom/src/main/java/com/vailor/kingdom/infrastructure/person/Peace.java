package com.vailor.kingdom.infrastructure.person;

import com.vailor.kingdom.infrastructure.KingdomTags;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.animal.golem.AbstractGolem;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.player.Player;

/** Whom the people of a realm may raise a hand against. Everyone else is safe from them, even from an arrow gone astray. */
public final class Peace {
	private Peace() {
	}

	public static void register() {
		ServerLivingEntityEvents.ALLOW_DAMAGE.register((victim, source, amount) -> !(source.getEntity() instanceof Settler who) || mayHarm(who, victim));
	}

	/** A monster that would harm people. Not one that minds its own business until it is provoked. */
	static boolean isDangerous(Mob mob) {
		return mob.isAlive() && mob.canBeSeenAsEnemy() && isMonster(mob);
	}

	/** The same of one that may be dead by now. */
	static boolean isMonster(Mob mob) {
		if (mob.is(KingdomTags.IGNORED_BY_PEOPLE) || isSpared(mob)) {
			return false;
		}
		if (mob instanceof NeutralMob && !(mob.getTarget() instanceof Settler) && !(mob.getTarget() instanceof Player)) {
			return false;
		}
		return mob instanceof Enemy || mob.is(KingdomTags.THREATENS_PEOPLE);
	}

	/** Players, people, villagers, golems, and whatever belongs to someone or was given a name. */
	static boolean isSpared(Entity entity) {
		return entity instanceof Player || entity instanceof Settler || entity instanceof AbstractVillager || entity instanceof AbstractGolem && !(entity instanceof Enemy)
				|| entity instanceof OwnableEntity owned && owned.getOwnerReference() != null || entity.hasCustomName();
	}

	/** Besides monsters, only what attacked them first. */
	static boolean mayHarm(Settler who, LivingEntity victim) {
		return !isSpared(victim) && (victim instanceof Mob mob && isDangerous(mob) || victim == who.getLastHurtByMob());
	}
}
