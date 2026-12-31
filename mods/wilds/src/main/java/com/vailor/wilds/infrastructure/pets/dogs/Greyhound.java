package com.vailor.wilds.infrastructure.pets.dogs;

import com.vailor.wilds.domain.pets.Fetching;
import com.vailor.wilds.infrastructure.kit.AnimalType;
import com.vailor.wilds.infrastructure.pets.FetchForOwner;
import com.vailor.wilds.infrastructure.pets.HuntVermin;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

/** The fastest of them all. It runs down wild rabbits and lays them at the feet of its owner, then rests on its laurels. */
public final class Greyhound extends Purebred {
	private static final Voice VOICE = Voice.of("greyhound");
	private static final TagKey<EntityType<?>> HARES = AnimalType.animalTag("greyhounds_catch");
	private static final TagKey<Item> BRINGS = AnimalType.itemTag("greyhounds_bring");
	private static final int RESTS_FOR = 2400;
	private long restsUntil;

	public Greyhound(EntityType<? extends Greyhound> type, Level level) {
		super(type, level, VOICE, 4);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return build(16, 0.42, 3);
	}

	@Override
	protected void registerGoals() {
		super.registerGoals();
		goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.4, true));
		goalSelector.addGoal(5, new FetchForOwner(this, mouth(), 1.2, lying -> lying.getItem().is(BRINGS), Fetching.Manners.HELPFUL));
		targetSelector.addGoal(2, new HuntVermin(this, HARES, () -> comesAlong() && level().getGameTime() >= restsUntil));
	}

	@Override
	public boolean killedEntity(ServerLevel level, LivingEntity entity, DamageSource source) {
		if (entity.is(HARES)) {
			restsUntil = level.getGameTime() + RESTS_FOR;
		}
		return super.killedEntity(level, entity, source);
	}
}
