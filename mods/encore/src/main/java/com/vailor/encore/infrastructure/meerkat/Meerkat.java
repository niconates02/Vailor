package com.vailor.encore.infrastructure.meerkat;

import com.vailor.encore.EncoreMod;
import com.vailor.encore.domain.meerkat.WatchDuty;
import com.vailor.encore.infrastructure.EncoreContent;
import com.vailor.encore.infrastructure.EncoreSounds;
import com.vailor.encore.infrastructure.Honours;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.Nullable;

/** Lives in groups in the desert. One always stands guard, and warns everyone near when a monster comes. */
public final class Meerkat extends Animal {
	public enum Pose { FORAGES, STANDS, UNDERGROUND }

	static final TagKey<Item> FOOD = TagKey.create(Registries.ITEM, EncoreMod.id("meerkat_food"));
	static final TagKey<EntityType<?>> PREY = TagKey.create(Registries.ENTITY_TYPE, EncoreMod.id("meerkat_prey"));
	static final TagKey<EntityType<?>> FEARS = TagKey.create(Registries.ENTITY_TYPE, EncoreMod.id("meerkat_fears"));
	private static final TagKey<Block> SPAWNS_ON = TagKey.create(Registries.BLOCK, EncoreMod.id("meerkat_digs_in"));
	static final double GROUP = 16;
	private static final double SEES = 24;
	private static final double HEARD = 24;
	private static final int TICKS_BETWEEN_LOOKS = 10;
	private static final int MARKED_FOR = 100;
	private static final int HIDES_FOR = WatchDuty.TICKS_BETWEEN_CALLS + 40;
	private static final double AREA = 48;
	private static final int MOST_IN_AREA = 5;
	private static final int STAYS_WITHIN = 14;
	private static final float VERMIN_MENDS = 4;
	private static final float POSE_PER_TICK = 0.16F;

	private static final EntityDataAccessor<Integer> DATA_POSE = SynchedEntityData.defineId(Meerkat.class, EntityDataSerializers.INT);

	private WatchDuty duty = new WatchDuty();
	private @Nullable LivingEntity danger;
	private long hidesUntil;
	private float upright;
	private float uprightBefore;
	private float under;
	private float underBefore;

	public Meerkat(EntityType<? extends Meerkat> type, Level level) {
		super(type, level);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return createAnimalAttributes().add(Attributes.MAX_HEALTH, 8).add(Attributes.MOVEMENT_SPEED, 0.28).add(Attributes.ATTACK_DAMAGE, 3);
	}

	public static boolean canSpawn(EntityType<Meerkat> type, ServerLevelAccessor level, EntitySpawnReason reason, BlockPos pos, RandomSource random) {
		return EntitySpawnReason.isSpawner(reason) || level.getBlockState(pos.below()).is(SPAWNS_ON) && level.getBrightness(LightLayer.SKY, pos) > 8
				&& (reason != EntitySpawnReason.NATURAL
				|| level.getEntitiesOfClass(Meerkat.class, new AABB(pos).inflate(AREA)).size() < MOST_IN_AREA);
	}

	@Override
	protected void registerGoals() {
		goalSelector.addGoal(0, new FloatGoal(this));
		goalSelector.addGoal(1, new TakeCoverGoal(this));
		goalSelector.addGoal(2, new PanicGoal(this, 1.5));
		goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.4, true));
		goalSelector.addGoal(4, new BreedGoal(this, 1));
		goalSelector.addGoal(5, new TemptGoal(this, 1.2, stack -> stack.is(FOOD), false));
		goalSelector.addGoal(6, new StandWatchGoal(this));
		goalSelector.addGoal(7, new FollowParentGoal(this, 1.2));
		goalSelector.addGoal(8, new DigBurrowGoal(this));
		goalSelector.addGoal(9, new WaterAvoidingRandomStrollGoal(this, 1));
		goalSelector.addGoal(10, new LookAtPlayerGoal(this, Player.class, 6));
		goalSelector.addGoal(11, new RandomLookAroundGoal(this));
		targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, LivingEntity.class, 20, true, false,
				(target, level) -> target.is(PREY) && !isBaby() && !duty.isOnWatch()));
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder data) {
		super.defineSynchedData(data);
		data.define(DATA_POSE, Pose.FORAGES.ordinal());
	}

	// ---- The watch

	public WatchDuty duty() {
		return duty;
	}

	@Nullable LivingEntity danger() {
		return danger;
	}

	List<Meerkat> group() {
		return level().getEntitiesOfClass(Meerkat.class, getBoundingBox().inflate(GROUP), other -> other != this && other.isAlive());
	}

	@Override
	protected void customServerAiStep(ServerLevel level) {
		super.customServerAiStep(level);
		duty.tick();
		if (duty.isOnWatch() && tickCount % TICKS_BETWEEN_LOOKS == 0) {
			lookOut(level);
		} else if (!duty.isOnWatch()) {
			danger = null;
		}
	}

	private boolean isDangerous(LivingEntity other) {
		return other.isAlive() && (other instanceof Enemy || other.is(FEARS)) && !other.is(PREY) && !other.isInvisible();
	}

	private void lookOut(ServerLevel level) {
		danger = level.getEntitiesOfClass(Mob.class, getBoundingBox().inflate(SEES, SEES / 2, SEES), this::isDangerous).stream()
				.filter(other -> closerThan(other, SEES) && hasLineOfSight(other))
				.min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
		if (danger != null && duty.spot()) {
			warn(level, danger);
		}
	}

	/** Everyone hears it, the danger is outlined as raiders are by a bell, and the group takes cover. */
	private void warn(ServerLevel level, LivingEntity danger) {
		playSound(EncoreSounds.MEERKAT_ALARM, 2, getVoicePitch());
		level.sendParticles(ParticleTypes.NOTE, getX(), getY() + getBbHeight() + 0.5, getZ(), 1, 0, 0, 0, 0);
		List<ServerPlayer> warned = level.getEntitiesOfClass(ServerPlayer.class, getBoundingBox().inflate(HEARD), player -> !player.isSpectator());
		if (!warned.isEmpty()) {
			danger.addEffect(new MobEffectInstance(MobEffects.GLOWING, MARKED_FOR, 0, false, false), this);
			warned.forEach(player -> Honours.grant(player, "warned_by_meerkat"));
		}
		group().forEach(other -> other.hidesUntil = level.getGameTime() + HIDES_FOR);
		if (closerThan(danger, 6)) {
			// Too close: even the guard runs. It looks out again once it is back up.
			hidesUntil = level.getGameTime() + HIDES_FOR;
		}
	}

	boolean isTakingCover() {
		return level().getGameTime() < hidesUntil;
	}

	// ---- The burrow

	/** Its burrow, if that is still there. */
	@Nullable BlockPos burrow() {
		return hasHome() && isBurrow(getHomePosition()) ? getHomePosition() : null;
	}

	boolean isBurrow(BlockPos pos) {
		return level().isLoaded(pos) && level().getBlockState(pos).is(EncoreContent.BURROW);
	}

	void settleAt(BlockPos burrow) {
		setHomeTo(burrow, STAYS_WITHIN);
	}

	public Pose pose() {
		return Pose.values()[Math.clamp(entityData.get(DATA_POSE), 0, Pose.values().length - 1)];
	}

	void take(Pose pose) {
		entityData.set(DATA_POSE, pose.ordinal());
	}

	private boolean isUnderground() {
		return pose() == Pose.UNDERGROUND;
	}

	/** Underground nothing reaches it but what reaches everyone. */
	@Override
	public boolean isInvulnerableTo(ServerLevel level, DamageSource source) {
		return isUnderground() && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || super.isInvulnerableTo(level, source);
	}

	@Override
	public boolean canBeSeenAsEnemy() {
		return !isUnderground() && super.canBeSeenAsEnemy();
	}

	@Override
	public boolean isPickable() {
		return !isUnderground() && super.isPickable();
	}

	@Override
	public boolean isPushable() {
		return !isUnderground() && super.isPushable();
	}

	// ---- Everything else

	@Override
	public boolean killedEntity(ServerLevel level, LivingEntity victim, DamageSource source) {
		if (victim.is(PREY)) {
			heal(VERMIN_MENDS);
			playSound(EncoreSounds.MEERKAT_EAT, 1, getVoicePitch());
		}
		return super.killedEntity(level, victim, source);
	}

	@Override
	public boolean isFood(ItemStack stack) {
		return stack.is(FOOD);
	}

	@Override
	public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob partner) {
		return EncoreContent.MEERKAT.create(level, EntitySpawnReason.BREEDING);
	}

	@Override
	public void tick() {
		super.tick();
		if (level().isClientSide()) {
			boolean first = tickCount <= 1;
			uprightBefore = upright;
			upright = Mth.approach(upright, pose() == Pose.STANDS ? 1 : 0, first ? 1 : POSE_PER_TICK);
			underBefore = under;
			under = Mth.approach(under, isUnderground() ? 1 : 0, first ? 1 : POSE_PER_TICK);
			if (first) {
				uprightBefore = upright;
				underBefore = under;
			}
		}
	}

	/** 0 on all fours, 1 on its hind legs. */
	public float upright(float partialTick) {
		return Mth.lerp(partialTick, uprightBefore, upright);
	}

	/** 0 out, 1 down the hole. */
	public float underground(float partialTick) {
		return Mth.lerp(partialTick, underBefore, under);
	}

	@Override
	protected @Nullable SoundEvent getAmbientSound() {
		return isUnderground() ? null : EncoreSounds.MEERKAT_AMBIENT;
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return EncoreSounds.MEERKAT_HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return EncoreSounds.MEERKAT_DEATH;
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.putBoolean("on_watch", duty.isOnWatch());
		output.putInt("watch_ticks", duty.ticks());
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);
		duty = WatchDuty.resume(input.getBooleanOr("on_watch", false), input.getIntOr("watch_ticks", WatchDuty.REST));
	}
}
