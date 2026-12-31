package com.vailor.wilds.infrastructure.pets.home;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.level.Level;

/** The rabbit with hanging ears. So gentle that even a wild one lets people come near. */
public final class LopRabbit extends PetRabbit {
	public LopRabbit(EntityType<? extends LopRabbit> type, Level level) {
		super(type, level);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return build();
	}

	@Override
	protected float shyWithin() {
		return 3;
	}
}
