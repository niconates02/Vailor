package com.vailor.wilds.infrastructure.pets.birds;

import com.vailor.wilds.infrastructure.kit.AnimalType;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import org.jspecify.annotations.Nullable;

/** Chatters all day, and a tame one mixes in the voices of the animals and villagers around it. */
public final class Budgie extends CageBird {
	public static final int COATS = 3;
	private static final TagKey<EntityType<?>> COPIES = AnimalType.animalTag("budgies_copy");
	private static final Voice VOICE = Voice.of("budgie");
	private static final double HEARS_WITHIN = 12;
	private static final int COPIES_EVERY = 500;
	private @Nullable EntityType<?> lastCopied;

	public Budgie(EntityType<? extends Budgie> type, Level level) {
		super(type, level);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return build();
	}

	@Override
	Voice voice() {
		return VOICE;
	}

	/** Green, blue, yellow. In the wild most are green. */
	@Override
	protected int chooseVariant(ServerLevelAccessor level, RandomSource random) {
		int roll = random.nextInt(10);
		return roll < 6 ? 0 : roll < 8 ? 1 : 2;
	}

	@Override
	protected void customServerAiStep(ServerLevel level) {
		super.customServerAiStep(level);
		if (isTame() && !isResting() && random.nextInt(COPIES_EVERY) == 0) {
			copySomebody();
		}
	}

	/** Says something in the voice of an animal nearby. */
	public void copySomebody() {
		copyFor(this, this).ifPresent(type -> lastCopied = type);
	}

	/** What it copied last, or null. Server only. */
	public @Nullable EntityType<?> lastCopied() {
		return lastCopied;
	}

	private static Optional<EntityType<?>> copyFor(Entity from, @Nullable Entity except) {
		List<LivingEntity> around = from.level().getEntitiesOfClass(LivingEntity.class, from.getBoundingBox().inflate(HEARS_WITHIN),
				other -> other != except && other.isAlive() && other.is(COPIES) && voiceOf(other.getType()).isPresent());
		if (around.isEmpty()) {
			return Optional.empty();
		}
		EntityType<?> type = around.get(from.level().getRandom().nextInt(around.size())).getType();
		// Small and high, so that nobody looks for the cow.
		say(from, voiceOf(type).orElseThrow(), 0.35F, 1.9F);
		return Optional.of(type);
	}

	private static Optional<SoundEvent> voiceOf(EntityType<?> type) {
		Identifier id = EntityType.getKey(type);
		return BuiltInRegistries.SOUND_EVENT.getOptional(id.withPath(path -> "entity." + path + ".ambient"));
	}

	static void chatFromShoulder(ServerPlayer owner) {
		RandomSource random = owner.getRandom();
		if (isTimeToChatter(random) && (random.nextInt(3) != 0 || copyFor(owner, owner).isEmpty())) {
			say(owner, VOICE.chirp(), 0.4F, 0.95F + random.nextFloat() * 0.15F);
		}
	}
}
