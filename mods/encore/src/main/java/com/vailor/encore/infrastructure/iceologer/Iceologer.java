package com.vailor.encore.infrastructure.iceologer;

import com.vailor.encore.infrastructure.EncoreSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.illager.AbstractIllager;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.raid.Raider;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.AABB;

/** An illager of the cold peaks that drops ice on people. It keeps out of raids and patrols. */
public final class Iceologer extends AbstractIllager {
	private static final double AREA = 96;
	private static final int XP = 10;
	private static final float ARMS_PER_TICK = 0.12F;

	private static final EntityDataAccessor<Boolean> DATA_CASTING = SynchedEntityData.defineId(Iceologer.class, EntityDataSerializers.BOOLEAN);

	private float arms;
	private float armsBefore;

	public Iceologer(EntityType<? extends Iceologer> type, Level level) {
		super(type, level);
		xpReward = XP;
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 24).add(Attributes.MOVEMENT_SPEED, 0.5).add(Attributes.FOLLOW_RANGE, 20);
	}

	/** By night or in shade, under the open sky, one to an area. */
	public static boolean canSpawn(EntityType<Iceologer> type, ServerLevelAccessor level, EntitySpawnReason reason, BlockPos pos, RandomSource random) {
		return Monster.checkMonsterSpawnRules(type, level, reason, pos, random) && (reason != EntitySpawnReason.NATURAL
				|| level.canSeeSky(pos) && level.getEntitiesOfClass(Iceologer.class, new AABB(pos).inflate(AREA)).isEmpty());
	}

	@Override
	protected void registerGoals() {
		super.registerGoals();
		goalSelector.addGoal(0, new FloatGoal(this));
		goalSelector.addGoal(1, new DropIceGoal(this));
		goalSelector.addGoal(2, new AvoidEntityGoal<>(this, Player.class, 7, 0.6, 0.9));
		goalSelector.addGoal(8, new RandomStrollGoal(this, 0.6));
		goalSelector.addGoal(9, new LookAtPlayerGoal(this, Player.class, 10));
		targetSelector.addGoal(1, new HurtByTargetGoal(this, Raider.class).setAlertOthers());
		targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true).setUnseenMemoryTicks(200));
		targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, AbstractVillager.class, true));
		targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, IronGolem.class, true));
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder data) {
		super.defineSynchedData(data);
		data.define(DATA_CASTING, false);
	}

	public boolean isCasting() {
		return entityData.get(DATA_CASTING);
	}

	void setCasting(boolean casting) {
		entityData.set(DATA_CASTING, casting);
	}

	// ---- No raids, no patrols, no banner

	@Override
	public boolean canJoinRaid() {
		return false;
	}

	@Override
	public boolean canJoinPatrol() {
		return false;
	}

	@Override
	public boolean canBeLeader() {
		return false;
	}

	@Override
	public void applyRaidBuffs(ServerLevel level, int wave, boolean captain) {
	}

	@Override
	public SoundEvent getCelebrateSound() {
		return EncoreSounds.ICEOLOGER_AMBIENT;
	}

	// ----

	@Override
	public void tick() {
		super.tick();
		if (level().isClientSide()) {
			armsBefore = arms;
			arms = Mth.approach(arms, isCasting() ? 1 : 0, ARMS_PER_TICK);
		}
	}

	/** 0 folded, 1 raised over its head. */
	public float arms(float partialTick) {
		return Mth.lerp(partialTick, armsBefore, arms);
	}

	@Override
	protected SoundEvent getAmbientSound() {
		return EncoreSounds.ICEOLOGER_AMBIENT;
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return EncoreSounds.ICEOLOGER_HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return EncoreSounds.ICEOLOGER_DEATH;
	}
}
