package com.vailor.wilds.infrastructure.pets.dogs;

import com.vailor.wilds.domain.pets.Trick;
import com.vailor.wilds.infrastructure.pets.Sentinel;
import java.util.Comparator;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.level.Level;

/** A handful of fur with the ears of a watchdog. It yaps at monsters before anybody else has noticed them, walls or no walls. */
public final class Pomeranian extends Purebred {
	private static final Voice VOICE = Voice.of("pomeranian");
	private static final double LOOKS_FOR_IT_WITHIN = 18;
	private static final double HEARD_WITHIN = 24;
	private final Sentinel sentinel = new Sentinel();

	public Pomeranian(EntityType<? extends Pomeranian> type, Level level) {
		super(type, level, VOICE, 4);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return build(8, 0.3, 1);
	}

	@Override
	protected void customServerAiStep(ServerLevel level) {
		super.customServerAiStep(level);
		if (isTame() && !isBaby()) {
			sentinel.watch(this, (kind, voice) -> warnOf(level, kind));
		}
	}

	/** Barks towards it, so its owner knows where to look. */
	private void warnOf(ServerLevel level, EntityType<?> kind) {
		level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(LOOKS_FOR_IT_WITHIN), e -> e.getType() == kind && e.isAlive()).stream()
				.min(Comparator.comparingDouble(this::distanceToSqr)).ifPresent(monster -> perform(Trick.SPEAK, monster));
		ServerPlayer owner = owner();
		if (owner != null && distanceTo(owner) < HEARD_WITHIN) {
			owner.sendOverlayMessage(Component.translatable("vailor_wilds.pet.warns_of", getDisplayName(), kind.getDescription()));
		}
	}
}
