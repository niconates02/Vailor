package com.vailor.wilds.infrastructure.pets.dogs;

import com.vailor.wilds.infrastructure.kit.AnimalType;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.level.Level;

/** Low enough to nip at heels. Shown something, it gathers cattle and brings it to its owner. */
public final class Corgi extends Purebred {
	private static final Voice VOICE = Voice.of("corgi");
	private static final TagKey<EntityType<?>> CATTLE = AnimalType.animalTag("corgis_gather");

	public Corgi(EntityType<? extends Corgi> type, Level level) {
		super(type, level, VOICE, 3);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return build(14, 0.31, 2);
	}

	@Override
	protected boolean hasTrade() {
		return true;
	}

	@Override
	protected void registerGoals() {
		super.registerGoals();
		goalSelector.addGoal(3, new GatherFlock(this, CATTLE));
	}
}
