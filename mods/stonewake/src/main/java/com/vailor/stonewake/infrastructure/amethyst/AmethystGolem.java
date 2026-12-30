package com.vailor.stonewake.infrastructure.amethyst;

import com.vailor.stonewake.domain.amethyst.Humming;
import com.vailor.stonewake.infrastructure.Golem;
import com.vailor.stonewake.infrastructure.StonewakeSounds;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/** Hums, sees elves and has allays in its train. */
public final class AmethystGolem extends Golem {
	private static final EntityDataAccessor<Boolean> DATA_HUMMING = SynchedEntityData.defineId(AmethystGolem.class, EntityDataSerializers.BOOLEAN);
	private static final int LOOKS_EVERY = 20;
	private static final double OWNER_IS_NEAR = 24;
	private static final int REMEMBERS = 16;

	private final AllayTrain train = new AllayTrain(this);
	private final Humming humming = new Humming();
	private @Nullable LivingEntity elf;
	/** Elves its owner was told of, the latest last. */
	private final List<UUID> told = new ArrayList<>();

	public AmethystGolem(EntityType<? extends AmethystGolem> type, Level level) {
		super(type, level);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return createAttributes(30, 0.24);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder data) {
		super.defineSynchedData(data);
		data.define(DATA_HUMMING, false);
	}

	public boolean isHumming() {
		return entityData.get(DATA_HUMMING);
	}

	public static void register() {
		AllayTrain.register();
	}

	/** The elf it sees and points at. */
	public @Nullable LivingEntity elf() {
		return elf;
	}

	AllayTrain train() {
		return train;
	}

	@Override
	protected void addWork() {
		goalSelector.addGoal(FIRST_WORK, new FollowElfGoal(this));
	}

	@Override
	protected void customServerAiStep(ServerLevel level) {
		super.customServerAiStep(level);
		if (isResting()) {
			elf = null;
		} else if ((tickCount + getId()) % LOOKS_EVERY == 0) {
			elf = Elves.look(level, this, elf);
		} else if (!Elves.isThere(this, elf)) {
			elf = null;
		}
		if (elf != null) {
			if (getNavigation().isDone()) {
				getLookControl().setLookAt(elf);
			}
			tellOf(level, elf);
		}
		if (humming.pass(elf != null, !isResting())) {
			playSound(StonewakeSounds.AMETHYST_GOLEM_HUM, 1, 1);
		}
		entityData.set(DATA_HUMMING, humming.hums());
		train.tick(level);
		if (isHumming()) {
			train.dance();
			if (tickCount % 10 == 0) {
				level.sendParticles(ParticleTypes.NOTE, getX(), getY() + getBbHeight() + 0.3, getZ(), 0, getRandom().nextInt(25) / 24.0, 0, 0, 1);
			}
		}
	}

	/** Once for each elf, when its owner is there to hear it. */
	private void tellOf(ServerLevel level, LivingEntity seen) {
		if (!told.contains(seen.getUUID()) && ownerHere() instanceof ServerPlayer owner && closerThan(owner, OWNER_IS_NEAR)) {
			told.add(seen.getUUID());
			if (told.size() > REMEMBERS) {
				told.removeFirst();
			}
			playSound(StonewakeSounds.AMETHYST_GOLEM_CHIME, 1, 1);
			owner.sendOverlayMessage(says("elf"));
		}
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.putBoolean("humming", isHumming());
		output.store("told_of", UUIDUtil.CODEC.listOf(), List.copyOf(told));
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);
		// Lasts only while its mind stands still, as in a photograph.
		entityData.set(DATA_HUMMING, input.getBooleanOr("humming", false));
		told.clear();
		told.addAll(input.read("told_of", UUIDUtil.CODEC.listOf()).orElse(List.of()));
	}

	@Override
	protected StonewakeSounds.Voice voice() {
		return StonewakeSounds.AMETHYST_GOLEM;
	}
}
