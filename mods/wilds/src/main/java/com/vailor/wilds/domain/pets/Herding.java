package com.vailor.wilds.domain.pets;

import com.vailor.wilds.domain.Spot;

/** How a sheepdog moves a flock without touching it: it goes to the far side, and they walk away from it. */
public final class Herding {
	/** Close enough to the shepherd to count as brought. */
	static final double BROUGHT = 5;
	/** Blocks between the dog and the animal it drives. */
	static final double BEHIND = 2.5;
	static final double PRESSURE = 5;

	private Herding() {
	}

	private static double flat(Spot a, Spot b) {
		return Math.hypot(a.x() - b.x(), a.z() - b.z());
	}

	public static boolean isBrought(Spot animal, Spot shepherd) {
		return flat(animal, shepherd) <= BROUGHT;
	}

	/** Where the dog has to stand: on the line from the shepherd through the animal, just past it. */
	public static Spot behind(Spot animal, Spot shepherd) {
		double away = flat(animal, shepherd);
		if (away < 1e-3) {
			return animal;
		}
		double further = BEHIND / away;
		return new Spot(animal.x() + (animal.x() - shepherd.x()) * further, animal.y(),
				animal.z() + (animal.z() - shepherd.z()) * further);
	}

	/** Whether the animal feels the dog at its back, and so walks towards the shepherd. */
	public static boolean drives(Spot dog, Spot animal, Spot shepherd) {
		return flat(dog, animal) <= PRESSURE && flat(dog, shepherd) > flat(animal, shepherd);
	}
}
