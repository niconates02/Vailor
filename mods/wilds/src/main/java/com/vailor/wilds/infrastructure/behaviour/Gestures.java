package com.vailor.wilds.infrastructure.behaviour;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.LivingEntity;

/**
 * What an animal's body is saying, eased so that it never snaps from one stance to the next. The
 * stance itself is the vanilla pose, which the game already sends to every player.
 */
public final class Gestures {
	/** Threatening: ears out, head down, feathers up. */
	public static final Pose THREAT = Pose.ROARING;
	/** Head to the ground: drinking, sniffing, or creeping up on something. */
	public static final Pose LOW = Pose.SNIFFING;
	/** Head up: spraying water, browsing a treetop. */
	public static final Pose HIGH = Pose.INHALING;
	private static final float SPEED = 0.12F;

	private final LivingEntity animal;
	private final float[] now = new float[4];
	private final float[] before = new float[4];

	/** The gestures an animal can hold. Client only. */
	public record Shown(float threat, float low, float high, float airborne) {
		public static final Shown NONE = new Shown(0, 0, 0, 0);
	}

	/** An animal with gestures. */
	public interface Owner {
		Gestures gestures();
	}

	public Gestures(LivingEntity animal) {
		this.animal = animal;
	}

	/** Call every tick. Only the client has anything to do. */
	public void tick() {
		if (animal.level().isClientSide()) {
			ease(0, animal.hasPose(THREAT));
			ease(1, animal.hasPose(LOW));
			ease(2, animal.hasPose(HIGH));
			ease(3, !animal.onGround() && !animal.isInWater());
		}
	}

	private void ease(int gesture, boolean on) {
		before[gesture] = now[gesture];
		now[gesture] = Math.clamp(now[gesture] + (on ? SPEED : -SPEED), 0F, 1F);
	}

	public Shown shown(float partialTick) {
		return new Shown(at(0, partialTick), at(1, partialTick), at(2, partialTick), at(3, partialTick));
	}

	private float at(int gesture, float partialTick) {
		return Mth.lerp(partialTick, before[gesture], now[gesture]);
	}

	/** Server side. Takes the stance, or goes back to standing if it was in it. */
	public static void set(LivingEntity animal, Pose stance, boolean on) {
		if (on) {
			animal.setPose(stance);
		} else if (animal.hasPose(stance)) {
			animal.setPose(Pose.STANDING);
		}
	}
}
