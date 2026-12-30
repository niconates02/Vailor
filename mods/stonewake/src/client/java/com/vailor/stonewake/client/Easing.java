package com.vailor.stonewake.client;

import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;

/** The server only says that something is so or not. This turns each yes and no into a movement. */
final class Easing {
	/** Seen again after longer than this, a creature is simply in its new pose. */
	private static final float FORGETS_AFTER = 40;

	private final Map<Entity, Value> values = new WeakHashMap<>();

	private static final class Value {
		float now;
		float age;
	}

	/** @param ticks how long the whole way from 0 to 1 takes */
	float towards(Entity entity, boolean goal, float ticks, float age) {
		return Mth.smoothstep(move(entity, goal ? 1 : 0, goal ? 1 : 0, ticks, age));
	}

	/** Without rounding off either end. @param first where a creature starts that was not seen before */
	float move(Entity entity, float goal, float first, float ticks, float age) {
		Value value = values.get(entity);
		if (value == null || age < value.age - 1 || age - value.age > FORGETS_AFTER) {
			value = new Value();
			value.now = first;
			values.put(entity, value);
		} else {
			value.now = Mth.approach(value.now, goal, Math.max(0, age - value.age) / ticks);
		}
		value.age = age;
		return value.now;
	}

	/** Where it was when last seen. */
	float last(Entity entity, float unknown) {
		Value value = values.get(entity);
		return value == null ? unknown : value.now;
	}
}
