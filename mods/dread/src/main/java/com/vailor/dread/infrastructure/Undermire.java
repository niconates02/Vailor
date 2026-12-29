package com.vailor.dread.infrastructure;

import com.vailor.core.CoreMod;
import com.vailor.core.game.Positions;
import com.vailor.dread.domain.Lurk;
import com.vailor.dread.domain.LurkIntent;
import com.vailor.dread.domain.LurkProfile;
import com.vailor.dread.domain.LurkStage;
import com.vailor.dread.domain.Noise;
import com.vailor.dread.domain.Presence;
import com.vailor.dread.domain.Spot;
import com.vailor.dread.domain.Surroundings;
import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.navigation.AmphibiousPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.animal.frog.Frog;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.gameevent.DynamicGameEventListener;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * The Undermire: a hump in the swamp that is not mud. It is blind. {@link Ears} brings it noises, a
 * {@link Lurk} makes up its mind from those alone, and {@link LurkGoal} carries out the answer.
 */
public final class Undermire extends Monster implements DreadSource, Haunts.Haunter {
	private static final int TICKS_BETWEEN_LOOKS = 10;
	private static final int TICKS_BETWEEN_THOUGHTS_WHEN_SETTLED = 5;
	private static final double WATCHED_RANGE = 48;
	/** At most one of these in any area this far across in each direction. */
	private static final double SPACING = 96;
	/** Of all the chances the game gives it to appear, it takes one in this many. */
	private static final int SPAWN_RARITY = 60;
	private static final int DEEPEST_SPAWN = 3;
	private static final int FEARS_FIRE_WITHIN = 3;
	private static final int TICKS_A_BURN_IS_REMEMBERED = 40;
	private static final double SLAM_REACH = 1.6;
	/** How far around it a swamp goes quiet. The client uses this for insects. */
	public static final double HUSH_RANGE = 20;

	/** It cannot tell people apart, so once it stirs everyone this near has it on their hands. */
	private static final double BUSY_WITHIN = 16;

	static final EntityDimensions LOW = EntityDimensions.scalable(1.4F, 0.9F).withEyeHeight(0.5F);
	private static final EntityDimensions REARED = EntityDimensions.scalable(1.4F, 3.1F).withEyeHeight(2.6F);
	/** From this far into the rise it is tall enough to hit up there. */
	private static final double TALL_FROM = 0.4;

	private static final EntityDataAccessor<Integer> DATA_STAGE = SynchedEntityData.defineId(Undermire.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Float> DATA_PROGRESS = SynchedEntityData.defineId(Undermire.class, EntityDataSerializers.FLOAT);
	private static final EntityDataAccessor<Boolean> DATA_TALL = SynchedEntityData.defineId(Undermire.class, EntityDataSerializers.BOOLEAN);

	private static final String STAGE_KEY = "lurk_stage";
	private static final String TIME_KEY = "lurk_time";
	private static final String CERTAINTY_KEY = "lurk_certainty";
	private static final String WETNESS_KEY = "lurk_wetness";
	private static final String TARGET_KEY = "lurk_target";

	private final DynamicGameEventListener<Ears> ears = new DynamicGameEventListener<>(new Ears(this));
	private Lurk lurk = new Lurk(LurkProfile.UNDERMIRE);
	private LurkIntent intent = LurkIntent.LIE_STILL;
	private boolean driven;
	private boolean watched;
	private int burnForgottenAt;

	private final Posture posture = new Posture();

	public Undermire(EntityType<? extends Undermire> type, Level level) {
		super(type, level);
		xpReward = 12;
		setPathfindingMalus(PathType.WATER, 0);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return createMonsterAttributes()
				.add(Attributes.MAX_HEALTH, 44)
				.add(Attributes.MOVEMENT_SPEED, 0.3)
				.add(Attributes.WATER_MOVEMENT_EFFICIENCY, 1)
				.add(Attributes.ATTACK_DAMAGE, 9)
				.add(Attributes.KNOCKBACK_RESISTANCE, 1)
				.add(Attributes.STEP_HEIGHT, 1);
	}

	/** Shallow still water open to the sky or the treetops, at any hour, and never two in the same area. The biome is the caller's business. */
	public static boolean canSpawn(EntityType<Undermire> type, ServerLevelAccessor level, EntitySpawnReason reason,
			BlockPos pos, RandomSource random) {
		if (reason != EntitySpawnReason.NATURAL) {
			return true;
		}
		return random.nextInt(SPAWN_RARITY) == 0
				&& isShallows(level, pos)
				&& !CoreMod.sanctuaries().protects(Positions.of(level.getLevel(), pos))
				&& level.getEntitiesOfClass(Undermire.class, new AABB(pos).inflate(SPACING)).isEmpty();
	}

	private static boolean isShallows(LevelReader level, BlockPos pos) {
		BlockPos surface = pos;
		while (level.getFluidState(surface.above()).is(FluidTags.WATER)) {
			surface = surface.above();
			if (surface.getY() - pos.getY() >= DEEPEST_SPAWN) {
				return false;
			}
		}
		return level.getFluidState(surface).isSource()
				&& level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, surface.getX(), surface.getZ()) == surface.getY() + 1
				&& !level.getFluidState(surface.below(DEEPEST_SPAWN)).is(FluidTags.WATER);
	}

	/** Light and water put other monsters off. {@link #canSpawn} has already said what matters to this one. */
	@Override
	public float getWalkTargetValue(BlockPos pos, LevelReader level) {
		return 0;
	}

	@Override
	public boolean checkSpawnObstruction(LevelReader level) {
		return level.isUnobstructed(this);
	}

	/** Monsters grow sluggish in bright light. It cannot tell. */
	@Override
	protected void updateNoActionTime() {
	}

	@Override
	protected void registerGoals() {
		goalSelector.addGoal(0, new LurkGoal(this));
	}

	@Override
	protected PathNavigation createNavigation(Level level) {
		return new AmphibiousPathNavigation(this, level);
	}

	@Override
	public void updateDynamicGameEventListener(BiConsumer<DynamicGameEventListener<?>, ServerLevel> action) {
		if (level() instanceof ServerLevel level) {
			action.accept(ears, level);
		}
	}

	void hear(Noise noise) {
		lurk.hear(noise, spot(position()));
	}

	@Override
	protected void customServerAiStep(ServerLevel level) {
		super.customServerAiStep(level);
		int clock = tickCount + getId();
		if (clock % TICKS_BETWEEN_LOOKS == 0 || tickCount <= 1) {
			lookAround(level);
		}
		if (lurk.stage() != LurkStage.SETTLED) {
			think(level, 1);
		} else if (clock % TICKS_BETWEEN_THOUGHTS_WHEN_SETTLED == 0) {
			think(level, TICKS_BETWEEN_THOUGHTS_WHEN_SETTLED);
		}
		if (isInWater()) {
			keepDepth();
		}
	}

	/** The things that cost something to find out, a couple of times a second. */
	private void lookAround(ServerLevel level) {
		driven = CoreMod.sanctuaries().protects(Positions.of(this)) || isNearFire(level);
		watched = isWatched(level);
		if (lurk.stage() != LurkStage.SETTLED) {
			for (Frog frog : level.getEntitiesOfClass(Frog.class, getBoundingBox().inflate(HUSH_RANGE))) {
				frog.ambientSoundTime = -frog.getAmbientSoundInterval();
			}
		}
	}

	private boolean isNearFire(ServerLevel level) {
		if (isOnFire() || tickCount < burnForgottenAt) {
			return true;
		}
		for (BlockPos pos : BlockPos.betweenClosed(blockPosition().offset(-FEARS_FIRE_WITHIN, -2, -FEARS_FIRE_WITHIN),
				blockPosition().offset(FEARS_FIRE_WITHIN, 2, FEARS_FIRE_WITHIN))) {
			var state = level.getBlockState(pos);
			if (state.is(BlockTags.FIRE) || CampfireBlock.isLitCampfire(state) || state.getFluidState().is(FluidTags.LAVA)) {
				return true;
			}
		}
		return false;
	}

	private boolean isWatched(ServerLevel level) {
		for (ServerPlayer player : level.players()) {
			if (!player.isSpectator() && player.isAlive() && closerThan(player, WATCHED_RANGE) && Gaze.sees(player, this)) {
				return true;
			}
		}
		return false;
	}

	private void think(ServerLevel level, int ticks) {
		LurkStage before = lurk.stage();
		boolean headroom = before == LurkStage.CLOSING && hasRoomToRear();
		intent = lurk.advance(new Surroundings(spot(position()), isInWater(), driven, headroom, watched), ticks / 20.0);
		if (intent == LurkIntent.SLAM) {
			slam(level);
		}
		if (lurk.stage() != before) {
			announce(level, before);
		}
		tell(level);
		show();
	}

	private boolean hasRoomToRear() {
		return level().noCollision(this, REARED.makeBoundingBox(position()).deflate(1.0E-5));
	}

	private void announce(ServerLevel level, LurkStage before) {
		switch (lurk.stage()) {
			case LISTENING -> {
				if (before == LurkStage.SETTLED) {
					playSound(DreadSounds.UNDERMIRE_STIR, 0.8F, getVoicePitch());
				}
			}
			case RISING -> {
				DreadSounds.playPair(this, DreadSounds.UNDERMIRE_RISE, DreadSounds.UNDERMIRE_RISE_UNDER, 1.4F);
				level.sendParticles(ParticleTypes.SPLASH, getX(), surfaceAbove(), getZ(), 60, 0.8, 0.1, 0.8, 0.2);
			}
			case RETREATING -> playSound(DreadSounds.UNDERMIRE_SINK, 1, getVoicePitch());
			case SETTLED, CLOSING, SPENT -> {
			}
		}
	}

	/** Bubbles are all there is to see of it while it listens and while it comes. */
	private void tell(ServerLevel level) {
		int every = switch (lurk.stage()) {
			case LISTENING -> 12;
			case CLOSING -> 3;
			case SETTLED, RISING, SPENT, RETREATING -> 0;
		};
		if (every > 0 && tickCount % every == 0 && isInWater()) {
			level.sendParticles(ParticleTypes.BUBBLE_POP, getX(), surfaceAbove() + 0.02, getZ(), 2, 0.5, 0, 0.5, 0.01);
			level.sendParticles(ParticleTypes.BUBBLE, getX(), getY() + 0.3, getZ(), 3, 0.5, 0.2, 0.5, 0.05);
		}
	}

	/** Comes down on a place. Whoever is still there is hit, whether or not they made the noise. */
	private void slam(ServerLevel level) {
		Vec3 where = lurk.target().map(Undermire::point).orElse(position());
		AABB area = AABB.ofSize(where, 2 * SLAM_REACH, 4, 2 * SLAM_REACH);
		for (Entity struck : level.getEntities(this, area, entity -> entity instanceof LivingEntity || entity instanceof AbstractBoat)) {
			double off = Math.hypot(struck.getX() - where.x, struck.getZ() - where.z);
			if (off <= SLAM_REACH + struck.getBbWidth() / 2 && !CoreMod.sanctuaries().protects(Positions.of(struck))) {
				struck.hurtServer(level, damageSources().mobAttack(this), (float) getAttributeValue(Attributes.ATTACK_DAMAGE));
			}
		}
		DreadSounds.playPair(this, DreadSounds.UNDERMIRE_SLAM, DreadSounds.UNDERMIRE_SLAM_UNDER, 1.6F);
		level.sendParticles(ParticleTypes.SPLASH, where.x, where.y + 0.5, where.z, 120, 1.2, 0.2, 1.2, 0.3);
		level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.MUD.defaultBlockState()),
				where.x, where.y + 0.4, where.z, 50, 1.1, 0.2, 1.1, 0.1);
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
		boolean hurt = super.hurtServer(level, source, damage);
		if (hurt && source.is(DamageTypeTags.IS_FIRE)) {
			burnForgottenAt = tickCount + TICKS_A_BURN_IS_REMEMBERED;
			driven = true;
		} else if (hurt && source.getEntity() instanceof Player && source.getDirectEntity() != null) {
			lurk.feel(spot(source.getDirectEntity().position()));
		}
		return hurt;
	}

	// ---- Where it floats. Settled, its back just breaks the surface; on the move, it does not.

	private void keepDepth() {
		Vec3 speed = getDeltaMovement();
		double below = switch (lurk.stage()) {
			case SETTLED, LISTENING -> LOW.height() - 0.15;
			case CLOSING, RETREATING -> LOW.height() + 0.4;
			case RISING, SPENT -> 0.9;
		};
		double climb = Math.clamp((surfaceAbove() - below - getY()) * 0.3, -0.12, 0.12);
		boolean againstBank = horizontalCollision && getNavigation().isInProgress();
		setDeltaMovement(speed.x, againstBank ? 0.25 : climb, speed.z);
	}

	private double surfaceAbove() {
		BlockPos.MutableBlockPos pos = blockPosition().mutable();
		double surface = getY();
		for (FluidState fluid = level().getFluidState(pos); fluid.is(FluidTags.WATER); fluid = level().getFluidState(pos)) {
			surface = pos.getY() + fluid.getHeight(level(), pos);
			pos.move(0, 1, 0);
		}
		return surface;
	}

	void turnTowards(Spot spot) {
		float towards = (float) (Mth.atan2(spot.z() - getZ(), spot.x() - getX()) * Mth.RAD_TO_DEG) - 90;
		setYRot(Mth.approachDegrees(getYRot(), towards, 12));
		yBodyRot = getYRot();
		yHeadRot = getYRot();
	}

	static Spot spot(Vec3 point) {
		return new Spot(point.x, point.y, point.z);
	}

	static Vec3 point(Spot spot) {
		return new Vec3(spot.x(), spot.y(), spot.z());
	}

	public Lurk lurk() {
		return lurk;
	}

	public LurkIntent intent() {
		return intent;
	}

	@Override
	public boolean haunts(ServerPlayer player) {
		return lurk.stage() != LurkStage.SETTLED && lurk.stage() != LurkStage.RETREATING && closerThan(player, BUSY_WITHIN);
	}

	/** Fire or protected ground is too near. */
	boolean isDriven() {
		return driven;
	}

	@Override
	public Presence presenceTo(ServerPlayer player) {
		double distance = distanceTo(player);
		return distance >= MAX_REACH ? Presence.NONE : lurk.presence(distance, MAX_REACH, Gaze.sees(player, this));
	}

	// ---- What it shows. Works on both sides, from synced data alone.

	/** Anything but a patch of mud. */
	public boolean isStirring() {
		return shownStage() != LurkStage.SETTLED;
	}

	private LurkStage shownStage() {
		return LurkStage.values()[Math.floorMod(entityData.get(DATA_STAGE), LurkStage.values().length)];
	}

	public Posture posture() {
		if (tickCount == 0) {
			posture.set(shownStage(), entityData.get(DATA_PROGRESS));
		}
		return posture;
	}

	private void show() {
		entityData.set(DATA_STAGE, lurk.stage().ordinal());
		entityData.set(DATA_PROGRESS, (float) lurk.progress());
		boolean tall = isAlive() && lurk.stage() == LurkStage.RISING && lurk.progress() >= TALL_FROM;
		entityData.set(DATA_TALL, tall && (entityData.get(DATA_TALL) || hasRoomToRear()));
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder data) {
		super.defineSynchedData(data);
		data.define(DATA_STAGE, 0);
		data.define(DATA_PROGRESS, 0F);
		data.define(DATA_TALL, false);
	}

	@Override
	public void onSyncedDataUpdated(EntityDataAccessor<?> changed) {
		super.onSyncedDataUpdated(changed);
		if (DATA_TALL.equals(changed)) {
			refreshDimensions();
		}
	}

	@Override
	protected EntityDimensions getDefaultDimensions(Pose pose) {
		return entityData.get(DATA_TALL) ? REARED : LOW;
	}

	@Override
	public void tick() {
		super.tick();
		if (level().isClientSide()) {
			// The first tick a client knows of it, it may be halfway up already.
			if (tickCount <= 1) {
				posture.set(shownStage(), entityData.get(DATA_PROGRESS));
			} else {
				posture.follow(shownStage(), entityData.get(DATA_PROGRESS));
			}
		}
	}

	// ---- Mud is not pushed about, makes no footsteps and keeps nobody awake.

	@Override
	public boolean isPushable() {
		return false;
	}

	@Override
	public boolean isPushedByFluid() {
		return false;
	}

	@Override
	protected MovementEmission getMovementEmission() {
		return MovementEmission.NONE;
	}

	@Override
	public boolean canBeSeenAsEnemy() {
		return isStirring() && super.canBeSeenAsEnemy();
	}

	@Override
	public boolean isPreventingPlayerRest(ServerLevel level, Player player) {
		return isStirring();
	}

	@Override
	public int getAmbientSoundInterval() {
		return 60;
	}

	@Override
	protected @Nullable SoundEvent getAmbientSound() {
		LurkStage stage = lurk.stage();
		return stage == LurkStage.LISTENING || stage == LurkStage.CLOSING ? DreadSounds.UNDERMIRE_GURGLE : null;
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return DreadSounds.UNDERMIRE_HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return DreadSounds.UNDERMIRE_DEATH;
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.putString(STAGE_KEY, lurk.stage().name());
		output.putDouble(TIME_KEY, lurk.timeLeft());
		output.putDouble(CERTAINTY_KEY, lurk.certainty());
		output.putDouble(WETNESS_KEY, lurk.wetness());
		lurk.target().ifPresent(target -> output.store(TARGET_KEY, Vec3.CODEC, point(target)));
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);
		lurk = Lurk.resume(LurkProfile.UNDERMIRE, LurkStage.byName(input.getStringOr(STAGE_KEY, "")),
				input.getDoubleOr(TIME_KEY, Double.NaN), input.getDoubleOr(CERTAINTY_KEY, Double.NaN),
				input.getDoubleOr(WETNESS_KEY, Double.NaN), input.read(TARGET_KEY, Vec3.CODEC).map(Undermire::spot));
		show();
	}
}
