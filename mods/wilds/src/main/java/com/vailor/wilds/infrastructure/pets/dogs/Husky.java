package com.vailor.wilds.infrastructure.pets.dogs;

import com.vailor.wilds.infrastructure.kit.AnimalType;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;

/** At home in the cold: it never freezes, runs faster over snow, and on a lead it pulls its owner along. */
public final class Husky extends Purebred {
	private static final Voice VOICE = Voice.of("husky");
	private static final Identifier SNOW_LEGS = AnimalType.id("husky_on_snow");
	private static final double FASTER_BY = 0.35;
	private static final int LOOKS_EVERY = 10;
	private static final int PULLS_FOR = 40;

	public Husky(EntityType<? extends Husky> type, Level level) {
		super(type, level, VOICE, 4);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return build(22, 0.31, 3);
	}

	private static boolean isOnSnow(Entity walker) {
		return isSnow(walker, walker.blockPosition()) || isSnow(walker, walker.getBlockPosBelowThatAffectsMyMovement());
	}

	private static boolean isSnow(Entity walker, BlockPos pos) {
		return walker.level().getBlockState(pos).is(BlockTags.SNOW) || walker.level().getBlockState(pos).is(BlockTags.ICE);
	}

	@Override
	protected void customServerAiStep(ServerLevel level) {
		super.customServerAiStep(level);
		if (tickCount % LOOKS_EVERY != 0) {
			return;
		}
		AttributeInstance speed = getAttribute(Attributes.MOVEMENT_SPEED);
		boolean snow = isOnSnow(this);
		if (speed != null && snow != speed.hasModifier(SNOW_LEGS)) {
			if (snow) {
				speed.addTransientModifier(new AttributeModifier(SNOW_LEGS, FASTER_BY, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
			} else {
				speed.removeModifier(SNOW_LEGS);
			}
		}
		if (snow && isTame() && !isBaby() && getLeashHolder() instanceof ServerPlayer owner && isOwnedBy(owner) && isOnSnow(owner)) {
			// Ends by itself soon after the snow, the lead or the husky does.
			owner.addEffect(new MobEffectInstance(MobEffects.SPEED, PULLS_FOR, 0, true, false, true));
		}
	}
}
