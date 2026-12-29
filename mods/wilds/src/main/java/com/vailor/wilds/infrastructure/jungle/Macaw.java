package com.vailor.wilds.infrastructure.jungle;

import com.vailor.wilds.domain.animal.DailyRhythm;
import com.vailor.wilds.domain.animal.Habits;
import com.vailor.wilds.domain.animal.Trust;
import com.vailor.wilds.infrastructure.kit.AnimalType;
import com.vailor.wilds.infrastructure.pets.Sentinel;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;

/** Repeats the voice of any monster that comes near, from its owner's shoulder or wherever it sits. */
public class Macaw extends JungleBird {
	private static final int LOOKS = 4;
	private static final Habits HABITS = Habits.active(DailyRhythm.BY_DAY).livingWithin(40).wonBy(new Trust.Rules(4, 2));
	private static final Map<ServerPlayer, Sentinel> ON_SHOULDER = new WeakHashMap<>();

	private static final SoundEvent SQUAWK = AnimalType.sound("entity.macaw.squawk");
	private static final SoundEvent ALARM = AnimalType.sound("entity.macaw.alarm");
	private static final SoundEvent HURT = AnimalType.sound("entity.macaw.hurt");
	private static final SoundEvent DEATH = AnimalType.sound("entity.macaw.death");

	private final Sentinel sentinel = new Sentinel();
	private EntityType<?> lastWarnedOf;

	public Macaw(EntityType<? extends Macaw> type, Level level) {
		super(type, level);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return birdAttributes();
	}

	@Override
	protected Habits habits() {
		return HABITS;
	}

	/** Scarlet, blue and gold, green, hyacinth. */
	@Override
	protected int chooseVariant(ServerLevelAccessor level, RandomSource random) {
		return random.nextInt(LOOKS);
	}

	@Override
	protected void customServerAiStep(ServerLevel level) {
		super.customServerAiStep(level);
		if (isTame()) {
			sentinel.watch(this, (kind, voice) -> {
				lastWarnedOf = kind;
				call(this, voice.orElse(null));
			});
		}
	}

	/** While it rides, the player's ears are its perch. */
	static void warnFromShoulder(ServerPlayer owner) {
		ON_SHOULDER.computeIfAbsent(owner, o -> new Sentinel()).watch(owner, (kind, voice) -> call(owner, voice.orElse(null)));
	}

	private static void call(Entity from, SoundEvent voice) {
		ServerLevel level = (ServerLevel) from.level();
		// Higher than the real thing, so nobody mistakes the bird for the beast.
		level.playSound(null, from.getX(), from.getEyeY(), from.getZ(), ALARM, SoundSource.NEUTRAL, 0.5F, 1.1F);
		if (voice != null) {
			level.playSound(null, from.getX(), from.getEyeY(), from.getZ(), voice, SoundSource.NEUTRAL, 0.9F, 1.7F);
		}
		level.sendParticles(ParticleTypes.NOTE, from.getX(), from.getY() + from.getBbHeight() + 0.2, from.getZ(), 1, 0.2, 0, 0.2, 1);
	}

	/** The last kind of monster it called out, or null. Server only. */
	public EntityType<?> lastWarnedOf() {
		return lastWarnedOf;
	}

	@Override
	protected SoundEvent getAmbientSound() {
		return SQUAWK;
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return DEATH;
	}
}
