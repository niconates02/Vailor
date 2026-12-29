package com.vailor.wilds.infrastructure.kit;

import java.util.UUID;
import net.minecraft.world.entity.AgeableMob;

/** Animals that arrive in the world together. Each asks it who came before. */
public class AnimalGroup extends AgeableMob.AgeableMobGroupData {
	private static final float USUAL_SHARE_OF_YOUNG = 0.05F;
	private final UUID id = UUID.randomUUID();
	private int firstVariant = -1;

	public AnimalGroup() {
		this(USUAL_SHARE_OF_YOUNG);
	}

	/** @param young chance that any but the first is young */
	public AnimalGroup(float young) {
		super(young);
	}

	/** One id for all of them, for animals that remember their company. */
	public UUID id() {
		return id;
	}

	/** How many arrived before this one: 0 for the first, which is always an adult. */
	public int place() {
		return getGroupSize();
	}

	/** The look of the first. -1 while the first is still choosing. */
	public int firstVariant() {
		return firstVariant;
	}

	void chose(int variant) {
		if (firstVariant < 0) {
			firstVariant = variant;
		}
	}
}
