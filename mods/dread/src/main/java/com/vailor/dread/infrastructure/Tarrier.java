package com.vailor.dread.infrastructure;

import com.vailor.core.CoreMod;
import com.vailor.core.game.Positions;
import com.vailor.dread.domain.Observation;
import com.vailor.dread.domain.Presence;
import com.vailor.dread.domain.Stalk;
import com.vailor.dread.domain.StalkIntent;
import com.vailor.dread.domain.StalkPhase;
import com.vailor.dread.domain.StalkProfile;
import com.vailor.dread.infrastructure.trophy.BorrowedCloak;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * The Tarrier: a stooped, three-legged thing of reeds that stands about in the dark and waits.
 * It feeds what it sees to a {@link Stalk} and {@link StalkGoal} carries out the answer.
 */
public final class Tarrier extends Monster implements DreadSource, Haunts.Haunter {
	/** Four looks a second is quick enough to catch a glance and cheap enough for many stalkers. */
	private static final int TICKS_BETWEEN_LOOKS = 5;
	private static final double NOTICE_RANGE = 48;
	private static final double SPACING = 64;
	/** Outlasts the gap between two noises from the same source. */
	private static final int TICKS_NOISE_IS_REMEMBERED = 60;
	private static final String PHASE_KEY = "stalk_phase";
	private static final String REST_KEY = "stalk_rest";

	private Stalk stalk = new Stalk(StalkProfile.TARRIER);
	private @Nullable ServerPlayer quarry;
	private StalkIntent intent = StalkIntent.WATCH;
	private @Nullable Vec3 noise;
	private int noiseForgottenAt;

	public Tarrier(EntityType<? extends Tarrier> type, Level level) {
		super(type, level);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return createMonsterAttributes()
				.add(Attributes.MAX_HEALTH, 30)
				.add(Attributes.MOVEMENT_SPEED, 0.3)
				.add(Attributes.ATTACK_DAMAGE, 6)
				.add(Attributes.FOLLOW_RANGE, NOTICE_RANGE)
				.add(Attributes.STEP_HEIGHT, 1);
	}

	/** Open ground on a dark night, and never two in the same area. */
	public static boolean canSpawn(EntityType<Tarrier> type, ServerLevelAccessor level, EntitySpawnReason reason,
			BlockPos pos, RandomSource random) {
		if (!checkSurfaceMonstersSpawnRules(type, level, reason, pos, random)) {
			return false;
		}
		return reason != EntitySpawnReason.NATURAL || !level.getLevel().isBrightOutside()
				&& level.getEntitiesOfClass(Tarrier.class, new AABB(pos).inflate(SPACING)).isEmpty();
	}

	@Override
	protected void registerGoals() {
		goalSelector.addGoal(0, new FloatGoal(this));
		goalSelector.addGoal(1, new StalkGoal(this));
		goalSelector.addGoal(2, new InvestigateGoal(this));
		goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.7));
	}

	@Override
	protected void customServerAiStep(ServerLevel level) {
		super.customServerAiStep(level);
		if ((tickCount + getId()) % TICKS_BETWEEN_LOOKS == 0) {
			look(level);
		}
	}

	private void look(ServerLevel level) {
		if (quarry != null && !isValidQuarry(quarry)) {
			quarry = null;
			stalk.lostQuarry();
		}
		if (quarry == null) {
			quarry = (ServerPlayer) level.getNearestPlayer(getX(), getY(), getZ(), NOTICE_RANGE,
					e -> e instanceof ServerPlayer player && isValidQuarry(player) && !BorrowedCloak.hidesFrom(this, player, NOTICE_RANGE));
		}
		if (quarry != null) {
			var sanctuaries = CoreMod.sanctuaries();
			boolean repelled = isInDaylight() || sanctuaries.protects(Positions.of(this));
			boolean sheltered = sanctuaries.protects(Positions.of(quarry));
			var seen = new Observation(distanceTo(quarry), Gaze.sees(quarry, this), PlayerDread.of(quarry), repelled, sheltered);
			intent = stalk.advance(seen, TICKS_BETWEEN_LOOKS / 20.0);
		}
	}

	private boolean isInDaylight() {
		return level().isBrightOutside() && level().canSeeSky(blockPosition());
	}

	/** A noise only matters to a stalker with nobody to stalk. */
	void hear(Vec3 where) {
		noise = where;
		noiseForgottenAt = tickCount + TICKS_NOISE_IS_REMEMBERED;
	}

	/** The noise worth walking towards right now, if any. */
	@Nullable Vec3 noiseToInvestigate() {
		return quarry == null && tickCount < noiseForgottenAt && !isInDaylight() ? noise : null;
	}

	private boolean isValidQuarry(ServerPlayer player) {
		return player.isAlive() && !player.isRemoved() && player.level() == level()
				&& EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(player) && closerThan(player, NOTICE_RANGE)
				&& !Haunts.isTaken(player, this);
	}

	@Override
	public boolean haunts(ServerPlayer player) {
		return player == quarry;
	}

	@Nullable ServerPlayer quarry() {
		return quarry;
	}

	StalkIntent intent() {
		return intent;
	}

	public Stalk stalk() {
		return stalk;
	}

	/** It hit its quarry, so it leaves at once instead of waiting for the next look. */
	void struckQuarry() {
		stalk.struck();
		intent = StalkIntent.WITHDRAW;
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
		boolean hurt = super.hurtServer(level, source, damage);
		if (hurt) {
			stalk.wounded();
		}
		return hurt;
	}

	// ---- Dry wood and reed. Caught in the open, it makes no sound at all.

	@Override
	public int getAmbientSoundInterval() {
		return 200;
	}

	@Override
	protected @Nullable SoundEvent getAmbientSound() {
		return quarry != null && intent == StalkIntent.FREEZE ? null : DreadSounds.TARRIER_CREAK;
	}

	@Override
	protected void playStepSound(BlockPos pos, BlockState state) {
		playSound(DreadSounds.TARRIER_STEP, 0.3F, getVoicePitch());
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return DreadSounds.TARRIER_HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return DreadSounds.TARRIER_DEATH;
	}

	@Override
	public boolean doHurtTarget(ServerLevel level, Entity target) {
		playSound(DreadSounds.TARRIER_STRIKE, 1, getVoicePitch());
		return super.doHurtTarget(level, target);
	}

	@Override
	public Presence presenceTo(ServerPlayer player) {
		double distance = distanceTo(player);
		return distance >= MAX_REACH ? Presence.NONE : Presence.at(distance, MAX_REACH, Gaze.sees(player, this));
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.putString(PHASE_KEY, stalk.phase().name());
		output.putDouble(REST_KEY, stalk.restLeft());
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);
		stalk = Stalk.resume(StalkProfile.TARRIER, StalkPhase.byName(input.getStringOr(PHASE_KEY, "")),
				input.getDoubleOr(REST_KEY, 0));
	}
}
