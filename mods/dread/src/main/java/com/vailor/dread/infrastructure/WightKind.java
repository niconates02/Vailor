package com.vailor.dread.infrastructure;

import net.minecraft.world.entity.EntityDimensions;

/** The three builds. They think alike; how much each bears and how fast it is in a hunt differ a little. */
public enum WightKind {
	TALL("tall_wight", 0.7F, 3.3F, 2.75F, 40, 0.335),
	CRAWLING("crawling_wight", 1.4F, 1.7F, 1.05F, 30, 0.345),
	SQUATTING("squatting_wight", 0.9F, 2.8F, 2.35F, 36, 0.34);

	private final String id;
	private final float width;
	private final float height;
	private final float eyeHeight;
	private final double health;
	/** Between a walk and a sprint of a player. */
	private final double speed;

	WightKind(String id, float width, float height, float eyeHeight, double health, double speed) {
		this.id = id;
		this.width = width;
		this.height = height;
		this.eyeHeight = eyeHeight;
		this.health = health;
		this.speed = speed;
	}

	public String id() {
		return id;
	}

	public float width() {
		return width;
	}

	public float height() {
		return height;
	}

	public float eyeHeight() {
		return eyeHeight;
	}

	EntityDimensions size() {
		return EntityDimensions.scalable(width, height).withEyeHeight(eyeHeight);
	}

	public double health() {
		return health;
	}

	public double speed() {
		return speed;
	}
}
