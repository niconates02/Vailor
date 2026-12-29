package com.vailor.wilds.infrastructure.desert;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;

/** A bite or sting with poison in it. Vanilla poison stops at half a heart, so the venom itself never kills. */
final class Venom {
	private Venom() {
	}

	static void strike(Mob animal, LivingEntity victim) {
		animal.swingForAttack(InteractionHand.MAIN_HAND);
		animal.doHurtTarget((ServerLevel) animal.level(), victim);
	}

	/** Call when a bite has gone through the skin. */
	static void inject(Mob animal, LivingEntity victim, int ticks) {
		victim.addEffect(new MobEffectInstance(MobEffects.POISON, ticks), animal);
	}
}
