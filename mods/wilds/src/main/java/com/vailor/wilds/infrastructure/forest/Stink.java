package com.vailor.wilds.infrastructure.forest;

import com.vailor.wilds.infrastructure.kit.AnimalType;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.phys.Vec3;

/**
 * Smells for a while: animals keep away, and a monster notices only what is right in front of it.
 * Nothing worse, and water washes it off.
 */
public final class Stink extends MobEffect {
	public static final Holder<MobEffect> STINK = Registry.registerForHolder(BuiltInRegistries.MOB_EFFECT, AnimalType.id("stink"), new Stink());
	private static final int COLOUR = 0xB4BE3C;
	private static final double SMELT_WITHIN = 7;
	private static final int EVERY = 20;

	private Stink() {
		super(MobEffectCategory.HARMFUL, COLOUR, ColorParticleOption.create(ParticleTypes.ENTITY_EFFECT, 0xFF000000 | COLOUR));
		// Clearing its target is not enough: the goal that chose it remembers it, and sets it again.
		addAttributeModifier(Attributes.FOLLOW_RANGE, AnimalType.id("stink"), -0.9, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
	}

	/** Loads this class, which registers the effect. */
	static void register() {
	}

	@Override
	public boolean shouldApplyEffectTickThisTick(int remaining, int amplifier) {
		return remaining % EVERY == 0;
	}

	/** @return false to end it */
	@Override
	public boolean applyEffectTick(ServerLevel level, LivingEntity smelly, int amplifier) {
		if (smelly.isInWaterOrRain()) {
			return false;
		}
		level.getEntitiesOfClass(Animal.class, smelly.getBoundingBox().inflate(SMELT_WITHIN, 3, SMELT_WITHIN),
				animal -> animal != smelly && !(animal instanceof Skunk) && minds(animal)).forEach(animal -> backAway(animal, smelly));
		return true;
	}

	/** Pets put up with it, and so does whoever is busy, tied up or carrying somebody. */
	private static boolean minds(Animal animal) {
		return !(animal instanceof TamableAnimal pet && pet.isTame()) && animal.getTarget() == null && !animal.isLeashed()
				&& !animal.isPassenger() && !animal.isVehicle() && !animal.isNoAi();
	}

	private static void backAway(PathfinderMob animal, LivingEntity smelly) {
		Vec3 away = DefaultRandomPos.getPosAway(animal, 8, 3, smelly.position());
		if (away != null) {
			animal.getNavigation().moveTo(away.x, away.y, away.z, 1.2);
		}
	}
}
