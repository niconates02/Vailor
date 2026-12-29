package com.vailor.encore.infrastructure.barnacle;

import com.vailor.encore.domain.barnacle.Prowl;
import com.vailor.encore.domain.barnacle.TongueLash.Stage;
import com.vailor.encore.domain.barnacle.TonguePull;
import com.vailor.encore.infrastructure.EncoreSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.SmoothSwimmingMoveControl;
import net.minecraft.world.entity.ai.goal.RandomSwimmingGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.ai.navigation.WaterBoundPathNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.jspecify.annotations.Nullable;

/** Drifts through the deep sea with its four jaws folded, until someone swims by. Then it comes after them. */
public final class Barnacle extends Monster {
	private static final double AREA = 48;
	private static final int XP = 10;
	private static final int STROLLS_EVERY = 60;
	private static final double GLIDES = 0.9;
	private static final float JAW_PER_TICK = 0.09F;
	private static final float SNAP_PER_TICK = 0.35F;

	private static final EntityDataAccessor<Integer> DATA_STAGE = SynchedEntityData.defineId(Barnacle.class, EntityDataSerializers.INT);
	/** From the mouth to the tip of the tongue. All zero when it is in. */
	private static final EntityDataAccessor<Vector3fc> DATA_TONGUE = SynchedEntityData.defineId(Barnacle.class, EntityDataSerializers.VECTOR3);

	private final LashGoal lash = new LashGoal(this);
	private float jaw;
	private float jawBefore;
	private Vec3 tongue = Vec3.ZERO;
	private Vec3 tongueBefore = Vec3.ZERO;

	public Barnacle(EntityType<? extends Barnacle> type, Level level) {
		super(type, level);
		setPathfindingMalus(PathType.WATER, 0);
		moveControl = new SmoothSwimmingMoveControl<>(this, 40, 10, 0.1F, 0.1F, false);
		xpReward = XP;
		// The goals are made before the fields of this class are set, so this one joins them here.
		goalSelector.addGoal(1, lash);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 36).add(Attributes.ARMOR, 6).add(Attributes.ATTACK_DAMAGE, 6)
				.add(Attributes.MOVEMENT_SPEED, 0.6).add(Attributes.FOLLOW_RANGE, 16).add(Attributes.KNOCKBACK_RESISTANCE, 0.8);
	}

	/** Deep down in water it can fall no farther in, whatever the light, one to an area. */
	public static boolean canSpawn(EntityType<Barnacle> type, ServerLevelAccessor level, EntitySpawnReason reason, BlockPos pos, RandomSource random) {
		if (level.getDifficulty() == Difficulty.PEACEFUL) {
			return false;
		}
		if (EntitySpawnReason.isSpawner(reason)) {
			return true;
		}
		return level.getFluidState(pos).is(FluidTags.WATER) && (reason != EntitySpawnReason.NATURAL || pos.getY() < level.getSeaLevel() - Prowl.DEEP
				&& level.getEntitiesOfClass(Barnacle.class, new AABB(pos).inflate(AREA)).isEmpty());
	}

	@Override
	protected void registerGoals() {
		goalSelector.addGoal(5, new DriftGoal(this));
		targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Player.class, 5, true, false, (foe, level) -> isCatchable(foe)));
	}

	/** Only swimmers. A boat is safe, and so is the shore. */
	static boolean isCatchable(LivingEntity foe) {
		return foe.isInWater() && !foe.isPassenger();
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder data) {
		super.defineSynchedData(data);
		data.define(DATA_STAGE, Stage.RESTS.ordinal());
		data.define(DATA_TONGUE, new Vector3f());
	}

	public Stage stage() {
		return Stage.values()[Math.clamp(entityData.get(DATA_STAGE), 0, Stage.values().length - 1)];
	}

	void show(Stage stage, Vec3 tongue) {
		entityData.set(DATA_STAGE, stage.ordinal());
		entityData.set(DATA_TONGUE, tongue.toVector3f());
	}

	/** The middle of its mouth, which is the middle of its body whichever way it looks. */
	public Vec3 mouth() {
		return position().add(0, getBbHeight() * 0.55, 0);
	}

	/** Who the tongue holds. */
	public @Nullable LivingEntity caught() {
		return lash.caught();
	}

	void cutLoose() {
		lash.cut();
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
		boolean hurt = super.hurtServer(level, source, damage);
		if (hurt && damage >= TonguePull.STARTLED_BY) {
			lash.letGo();
		}
		return hurt;
	}

	@Override
	public void onRemoval(RemovalReason reason) {
		super.onRemoval(reason);
		lash.letGo();
	}

	// ---- Water

	@Override
	protected PathNavigation createNavigation(Level level) {
		return new WaterBoundPathNavigation(this, level);
	}

	@Override
	public float getWalkTargetValue(BlockPos pos, LevelReader level) {
		return level.getFluidState(pos).is(FluidTags.WATER) ? 10 : -1;
	}

	@Override
	public boolean checkSpawnObstruction(LevelReader level) {
		return level.isUnobstructed(this);
	}

	@Override
	public boolean isPushedByFluid() {
		return false;
	}

	@Override
	protected void travelInWater(Vec3 input, double gravity, boolean falling, double oldY) {
		moveRelative(getSpeed(), input);
		move(MoverType.SELF, getDeltaMovement());
		setDeltaMovement(getDeltaMovement().scale(GLIDES));
	}

	private static final class DriftGoal extends RandomSwimmingGoal {
		DriftGoal(Barnacle barnacle) {
			super(barnacle, 0.5, STROLLS_EVERY);
		}

		@Override
		protected @Nullable Vec3 getPosition() {
			Vec3 spot = super.getPosition();
			if (spot == null) {
				return null;
			}
			// Too high up is brought down, not given up: otherwise it would hang still most of the time.
			Vec3 below = new Vec3(spot.x, Math.min(spot.y, Prowl.ceiling(mob.getY(), mob.level().getSeaLevel())), spot.z);
			return mob.level().getFluidState(BlockPos.containing(below)).is(FluidTags.WATER) ? below : null;
		}
	}

	// ---- For the eye

	@Override
	public void tick() {
		super.tick();
		if (level().isClientSide()) {
			jawBefore = jaw;
			boolean open = stage() == Stage.GAPES || stage() == Stage.SHOOTS || stage() == Stage.HOLDS;
			jaw = Mth.approach(jaw, open ? 1 : 0, open ? JAW_PER_TICK : SNAP_PER_TICK);
			tongueBefore = tongue;
			tongue = new Vec3(entityData.get(DATA_TONGUE));
			if (tongueBefore.equals(Vec3.ZERO)) {
				tongueBefore = tongue.scale(0.5);
			}
		}
	}

	/** 0 shut, 1 as wide as it goes. */
	public float jaw(float partialTick) {
		return Mth.lerp(partialTick, jawBefore, jaw);
	}

	/** From the mouth to the tip of its tongue. */
	public Vec3 tongue(float partialTick) {
		return tongue.equals(Vec3.ZERO) ? Vec3.ZERO : tongueBefore.lerp(tongue, partialTick);
	}

	@Override
	public int getAmbientSoundInterval() {
		return 240;
	}

	@Override
	protected SoundEvent getAmbientSound() {
		return EncoreSounds.BARNACLE_AMBIENT;
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return EncoreSounds.BARNACLE_HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return EncoreSounds.BARNACLE_DEATH;
	}
}
