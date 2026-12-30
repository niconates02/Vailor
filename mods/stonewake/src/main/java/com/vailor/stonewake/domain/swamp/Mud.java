package com.vailor.stonewake.domain.swamp;

/** What mud, roots and vines can take. */
public final class Mud {
	private static final float ROOTS_ARE_CUT = 1.5F;
	private static final float MUD_DRIES = 1.5F;

	private Mud() {
	}

	/** An axe cuts its roots and fire dries it out, but not while it stands in water. */
	public static float damage(float damage, boolean byAxe, boolean byFire, boolean inWater) {
		if (inWater) {
			return damage;
		}
		return damage * (byAxe ? ROOTS_ARE_CUT : 1) * (byFire ? MUD_DRIES : 1);
	}
}
