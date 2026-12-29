package com.vailor.dread.infrastructure;

import com.vailor.dread.domain.LurkStage;
import net.minecraft.util.Mth;

/**
 * How an {@link Undermire} holds itself, kept by each client from the little the server tells it and
 * eased from tick to tick, so that being driven under halfway up a rise does not make it jump.
 */
public final class Posture {
	private static final float SETTLES = 0.05F;
	private static final float REARS = 0.2F;
	private static final float FALLS = 0.35F;
	/** Of the recovery, this much is the fall itself. The body stays down until {@link #DOWN_UNTIL}. */
	private static final float FALL_OVER_BY = 0.08F;
	private static final float DOWN_UNTIL = 0.35F;

	private float rear;
	private float rearBefore;
	private float fall;
	private float fallBefore;
	private float alert;
	private float alertBefore;

	void set(LurkStage stage, float progress) {
		rear = rearBefore = rearFor(stage, progress);
		fall = fallBefore = fallFor(stage, progress);
		alert = alertBefore = alertFor(stage);
	}

	void follow(LurkStage stage, float progress) {
		rearBefore = rear;
		fallBefore = fall;
		alertBefore = alert;
		rear = Mth.approach(rear, rearFor(stage, progress), REARS);
		fall = Mth.approach(fall, fallFor(stage, progress), FALLS);
		alert = Mth.approach(alert, alertFor(stage), SETTLES);
	}

	private static float rearFor(LurkStage stage, float progress) {
		return switch (stage) {
			// Quickly up, and then it hangs there.
			case RISING -> Mth.smoothstep(Math.min(1, progress * 1.4F));
			case SPENT -> 1 - gathered(progress);
			case SETTLED, LISTENING, CLOSING, RETREATING -> 0;
		};
	}

	private static float fallFor(LurkStage stage, float progress) {
		return stage != LurkStage.SPENT ? 0
				: progress < FALL_OVER_BY ? progress / FALL_OVER_BY : 1 - gathered(progress);
	}

	private static float gathered(float progress) {
		return Mth.smoothstep(Math.clamp((progress - DOWN_UNTIL) / (1 - DOWN_UNTIL), 0F, 1F));
	}

	private static float alertFor(LurkStage stage) {
		return stage == LurkStage.SETTLED ? 0 : 1;
	}

	/** 0 a hump in the mud, 1 standing over you. */
	public float rear(float partialTick) {
		return Mth.lerp(partialTick, rearBefore, rear);
	}

	/** 0 upright, 1 flat on the ground in front of it. */
	public float fall(float partialTick) {
		return Mth.lerp(partialTick, fallBefore, fall);
	}

	/** 0 asleep, 1 listening. */
	public float alert(float partialTick) {
		return Mth.lerp(partialTick, alertBefore, alert);
	}
}
