package com.vailor.stonewake.infrastructure.base;

import com.vailor.stonewake.infrastructure.Golem;
import com.vailor.stonewake.infrastructure.StonewakeTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.animal.golem.AbstractGolem;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.player.Player;

/** Who never fights with whom. */
public final class Peace {
	private Peace() {
	}

	/** Whom no golem ever hits: people, villagers, elves, golems, and whatever belongs to somebody. */
	public static boolean isFriend(LivingEntity one) {
		return one instanceof Player || one instanceof AbstractVillager || one instanceof AbstractGolem || one.is(StonewakeTags.AMETHYST_GOLEM_FOLLOWS) || isPet(one);
	}

	/** Belongs to a person. A monster may belong to another monster. */
	private static boolean isPet(LivingEntity one) {
		return one instanceof OwnableEntity owned && owned.getOwnerReference() != null && (!(one instanceof Enemy) || owned.getOwner() instanceof Player);
	}

	/** Asked before any creature chooses a target. A dog follows its owner's hand, which may slip. */
	public static boolean leavesAlone(Mob one, LivingEntity target) {
		return target instanceof Golem && isFriend(one);
	}
}
