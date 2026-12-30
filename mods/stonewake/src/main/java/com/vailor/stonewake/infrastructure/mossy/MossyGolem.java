package com.vailor.stonewake.infrastructure.mossy;

import com.vailor.stonewake.domain.mossy.Vigor;
import com.vailor.stonewake.infrastructure.Golem;
import com.vailor.stonewake.infrastructure.StonewakeSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/** Old stone that mends whoever is hurt. */
public final class MossyGolem extends Golem {
	private static final EntityDataAccessor<Boolean> DATA_HEALING = SynchedEntityData.defineId(MossyGolem.class, EntityDataSerializers.BOOLEAN);
	private static final int MENDS_ITSELF_EVERY = 80;

	private Vigor vigor = Vigor.full();
	/** Set by {@link #addWork}, before any field here would get a value. */
	private HealGoal healing;

	public MossyGolem(EntityType<? extends MossyGolem> type, Level level) {
		super(type, level);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return createAttributes(40, 0.2);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder data) {
		super.defineSynchedData(data);
		data.define(DATA_HEALING, false);
	}

	public boolean isHealing() {
		return entityData.get(DATA_HEALING);
	}

	void setHealing(boolean now) {
		entityData.set(DATA_HEALING, now);
	}

	Vigor vigor() {
		return vigor;
	}

	/** It has given all it had, and heals nobody until it has recovered. */
	public boolean isTired() {
		return vigor.isTired();
	}

	/** Whom it is healing, or on its way to. */
	@Nullable LivingEntity patient() {
		return healing.patient();
	}

	@Override
	protected void addWork() {
		healing = new HealGoal(this);
		goalSelector.addGoal(FIRST_WORK, new StandBehindGoal(this));
		goalSelector.addGoal(FIRST_WORK + 1, healing);
	}

	@Override
	protected void customServerAiStep(ServerLevel level) {
		super.customServerAiStep(level);
		setHealing(healing.touches());
		if (!isHealing()) {
			vigor.rest();
		}
		if (tickCount % MENDS_ITSELF_EVERY == 0 && getHealth() < getMaxHealth() && (level.isRainingAt(BlockPos.containing(getX(), getBoundingBox().maxY, getZ())) || isOnMoss(level))) {
			heal(1);
			level.sendParticles(ParticleTypes.HAPPY_VILLAGER, getX(), getY(0.6), getZ(), 2, 0.4, 0.5, 0.4, 0);
		}
	}

	private boolean isOnMoss(ServerLevel level) {
		return isMoss(level.getBlockState(blockPosition())) || isMoss(level.getBlockState(getOnPos()));
	}

	private static boolean isMoss(BlockState state) {
		return state.is(Blocks.MOSS_BLOCK) || state.is(Blocks.MOSS_CARPET) || state.is(Blocks.PALE_MOSS_BLOCK) || state.is(Blocks.PALE_MOSS_CARPET);
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.putBoolean("healing", isHealing());
		output.putInt("vigor", vigor.left());
		output.putBoolean("tired", vigor.isTired());
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);
		// Lasts only while its mind stands still, as in a photograph.
		setHealing(input.getBooleanOr("healing", false));
		vigor = new Vigor(input.getIntOr("vigor", Vigor.FULL), input.getBooleanOr("tired", false));
	}

	@Override
	protected StonewakeSounds.Voice voice() {
		return StonewakeSounds.MOSSY_GOLEM;
	}
}
