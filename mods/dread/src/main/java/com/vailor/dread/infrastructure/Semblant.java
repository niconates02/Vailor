package com.vailor.dread.infrastructure;

import com.vailor.core.CoreMod;
import com.vailor.core.game.Positions;
import com.vailor.dread.domain.Disguise;
import com.vailor.dread.domain.DisguiseIntent;
import com.vailor.dread.domain.DisguiseProfile;
import com.vailor.dread.domain.DisguiseStage;
import com.vailor.dread.domain.Encounter;
import com.vailor.dread.domain.Presence;
import com.vailor.dread.infrastructure.trophy.BorrowedCloak;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.OpenDoorGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.Nullable;

/**
 * The Semblant: an animal that is not one. It feeds what it sees to a {@link Disguise} and
 * {@link DisguiseGoal} carries out the answer. While the shape is worn, everything the game or a
 * player can ask of it has to come out the way it would for the animal.
 */
public final class Semblant extends Monster implements DreadSource, Haunts.Haunter {
	private static final int TICKS_BETWEEN_LOOKS = 5;
	private static final double NOTICE_RANGE = 48;
	/** Further than this nobody could tell what they are looking at. */
	private static final double WATCHED_RANGE = 64;
	/** At most one of these in any area this far across in each direction. */
	private static final double SPACING = 128;
	/** Animals do not blink out of existence, so it only goes once it is out of everyone's sight. */
	private static final double FORGOTTEN_BEYOND = 160;
	/** Of all the chances the game gives it to appear, it takes one in this many. */
	private static final int SPAWN_RARITY = 600;
	private static final double TRUE_SPEED = 0.32;

	/** Low, and narrow enough to clear the leaf of an open door. */
	static final EntityDimensions RISEN = EntityDimensions.scalable(0.6F, 1.35F).withEyeHeight(1);
	/** Fits wherever a pig fitted, for when it sheds under a low roof. */
	private static final EntityDimensions FLAT = EntityDimensions.scalable(0.6F, 0.9F).withEyeHeight(0.6F);

	private static final EntityDataAccessor<WornShape> DATA_SHAPE = SynchedEntityData.defineId(Semblant.class, WornShape.SERIALIZER);
	/** How much of the shape is gone, which is all a client needs to know: 0 is worn and 1 the true form. */
	private static final EntityDataAccessor<Float> DATA_SHED = SynchedEntityData.defineId(Semblant.class, EntityDataSerializers.FLOAT);
	private static final float FIRST_SIGN = 0.01F;

	private static final String STAGE_KEY = "disguise_stage";
	private static final String TIME_KEY = "disguise_time";
	private static final String BLOWS_KEY = "disguise_blows";
	private static final String SHAPE_KEY = "shape";

	private Disguise disguise = new Disguise(DisguiseProfile.SEMBLANT);
	private DisguiseIntent intent = DisguiseIntent.ACT_NATURAL;
	private @Nullable ServerPlayer quarry;

	private @Nullable Mob costume;
	private float shownShed;
	private float shownShedBefore;

	public Semblant(EntityType<? extends Semblant> type, Level level) {
		super(type, level);
		xpReward = 10;
		refreshDimensions();
	}

	public static AttributeSupplier.Builder createAttributes() {
		return createMonsterAttributes()
				.add(Attributes.MAX_HEALTH, 36)
				.add(Attributes.MOVEMENT_SPEED, TRUE_SPEED)
				.add(Attributes.ATTACK_DAMAGE, 5)
				.add(Attributes.FOLLOW_RANGE, NOTICE_RANGE);
	}

	/** Grazing land where an animal it can pass for lives, at any hour, and never two in the same area. */
	public static boolean canSpawn(EntityType<Semblant> type, ServerLevelAccessor level, EntitySpawnReason reason,
			BlockPos pos, RandomSource random) {
		if (!checkMobSpawnRules(type, level, reason, pos, random)) {
			return false;
		}
		return reason != EntitySpawnReason.NATURAL || random.nextInt(SPAWN_RARITY) == 0
				&& level.getBlockState(pos.below()).is(BlockTags.ANIMALS_SPAWNABLE_ON)
				&& !CoreMod.sanctuaries().protects(Positions.of(level.getLevel(), pos))
				&& !Wardrobe.localTo(level.getLevel(), pos).isEmpty()
				&& level.getEntitiesOfClass(Semblant.class, new AABB(pos).inflate(SPACING)).isEmpty();
	}

	/** Monsters shun the light, and the game will not let one appear where it would not walk. Animals do not mind. */
	@Override
	public float getWalkTargetValue(BlockPos pos, LevelReader level) {
		return isWorn() ? 0 : super.getWalkTargetValue(pos, level);
	}

	@Override
	public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
			EntitySpawnReason reason, @Nullable SpawnGroupData group) {
		Wardrobe.choose(level, blockPosition(), null, this::fitsAs).ifPresent(this::wear);
		return super.finalizeSpawn(level, difficulty, reason, group);
	}

	@Override
	protected void registerGoals() {
		goalSelector.addGoal(0, new FloatGoal(this));
		goalSelector.addGoal(1, new OpenDoorGoal(this, true) {
			@Override
			public boolean canUse() {
				return !isWorn() && super.canUse();
			}
		});
		goalSelector.addGoal(1, new PanicGoal(this, 1.6) {
			@Override
			protected boolean shouldPanic() {
				return isWorn() && super.shouldPanic();
			}
		});
		goalSelector.addGoal(2, new DisguiseGoal(this));
		// From here on it is any animal: this runs when it is watched, or there is nobody to fool.
		goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 1));
		goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 6));
		goalSelector.addGoal(7, new RandomLookAroundGoal(this));
	}

	@Override
	protected void customServerAiStep(ServerLevel level) {
		super.customServerAiStep(level);
		if ((tickCount + getId()) % TICKS_BETWEEN_LOOKS == 0) {
			look(level);
		}
	}

	private void look(ServerLevel level) {
		// Once it has picked someone it keeps to them; an animal has no reason to prefer anyone.
		if (disguise.isWorn() || quarry == null || !isValidQuarry(quarry)) {
			quarry = (ServerPlayer) level.getNearestPlayer(getX(), getY(), getZ(), NOTICE_RANGE,
					e -> e instanceof ServerPlayer player && isValidQuarry(player) && !BorrowedCloak.hidesFrom(this, player, NOTICE_RANGE));
		}
		boolean wasWorn = disguise.isWorn();
		intent = disguise.advance(encounter(level), TICKS_BETWEEN_LOOKS / 20.0);
		if (wasWorn && !disguise.isWorn()) {
			breakLoose();
		}
		if (intent == DisguiseIntent.CHANGE_SHAPE) {
			Wardrobe.choose(level, blockPosition(), shape().type(), this::fitsAs).ifPresent(next -> {
				disguise.changedShape();
				wear(next);
				intent = DisguiseIntent.ACT_NATURAL;
			});
		}
		showForm();
	}

	private Encounter encounter(ServerLevel level) {
		var sanctuaries = CoreMod.sanctuaries();
		boolean daylight = level.isBrightOutside();
		boolean repelled = sanctuaries.protects(Positions.of(this));
		boolean watched = isWatched(level);
		return quarry == null ? Encounter.withNobody(watched, daylight, repelled)
				: new Encounter(distanceTo(quarry), watched, PlayerDread.of(quarry), daylight, repelled,
						// It keeps its shape beside somebody another horror is busy with, as it does beside a sheltered one.
						sanctuaries.protects(Positions.of(quarry)) || disguise.isWorn() && Haunts.isTaken(quarry, this));
	}

	/** Anyone's eyes count, even those of players it cannot harm. */
	private boolean isWatched(ServerLevel level) {
		for (ServerPlayer player : level.players()) {
			if (!player.isSpectator() && player.isAlive() && closerThan(player, WATCHED_RANGE) && Gaze.sees(player, this)) {
				return true;
			}
		}
		return false;
	}

	private boolean isValidQuarry(ServerPlayer player) {
		return player.isAlive() && !player.isRemoved() && player.level() == level()
				&& EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(player) && closerThan(player, NOTICE_RANGE);
	}

	@Override
	public boolean haunts(ServerPlayer player) {
		return player == quarry && !disguise.isWorn();
	}

	@Nullable ServerPlayer quarry() {
		return quarry;
	}

	public DisguiseIntent intent() {
		return intent;
	}

	public Disguise disguise() {
		return disguise;
	}

	/** Called for every hit that gets through, before it can kill, so what dies is not a cow. */
	@Override
	protected void actuallyHurt(ServerLevel level, DamageSource source, float damage) {
		if (source.getEntity() instanceof Player player && isAlive()) {
			hurtBy(player);
		}
		super.actuallyHurt(level, source, damage);
	}

	private void hurtBy(Player player) {
		if (disguise.isWorn()) {
			disguise.hurtByPlayer();
			intent = DisguiseIntent.SHED;
			breakLoose();
			showForm();
		}
		if (player instanceof ServerPlayer attacker && isValidQuarry(attacker)) {
			quarry = attacker;
		}
	}

	/** The end of the act. A lead or a boat holds an animal, not this. */
	private void breakLoose() {
		DreadSounds.playPair(this, DreadSounds.SEMBLANT_SHED, DreadSounds.SEMBLANT_SHED_UNDER, 1);
		getNavigation().stop();
		if (isLeashed()) {
			dropLeash();
		}
		stopRiding();
	}

	@Override
	public boolean doHurtTarget(ServerLevel level, Entity target) {
		if (!disguise.canStrike()) {
			return false;
		}
		playSound(DreadSounds.SEMBLANT_STRIKE, 1, getVoicePitch());
		boolean hurt = super.doHurtTarget(level, target);
		disguise.struck();
		if (!disguise.canStrike()) {
			intent = DisguiseIntent.FLEE;
		}
		return hurt;
	}

	@Override
	public Presence presenceTo(ServerPlayer player) {
		double distance = distanceTo(player);
		return isWorn() || distance >= MAX_REACH ? Presence.NONE
				: disguise.presence(distance, MAX_REACH, Gaze.sees(player, this));
	}

	// ---- The shape it shows. Works on both sides, from synced data alone.

	public WornShape shape() {
		return entityData.get(DATA_SHAPE);
	}

	/** Passing for an animal, with nothing amiss yet. */
	public boolean isWorn() {
		return entityData.get(DATA_SHED) == 0;
	}

	@Override
	public boolean isInDisguise() {
		return isWorn();
	}

	private boolean isTrueForm() {
		return entityData.get(DATA_SHED) == 1;
	}

	private void wear(WornShape shape) {
		entityData.set(DATA_SHAPE, shape);
		showForm();
	}

	private boolean fitsAs(EntityType<?> animal) {
		return hasRoomFor(animal.getDimensions());
	}

	private boolean hasRoomFor(EntityDimensions size) {
		return level().noCollision(this, size.makeBoundingBox(position()).deflate(1.0E-5));
	}

	/** Makes the body match the disguise: what clients draw, its size, its speed and what it can open. */
	private void showForm() {
		boolean trueForm = disguise.shedProgress() == 1;
		if (trueForm && isAlive()) {
			// Settled before the size changes, so it never rises into a ceiling.
			setPose(hasRoomFor(RISEN) ? Pose.STANDING : Pose.CROUCHING);
		}
		entityData.set(DATA_SHED, disguise.isWorn() ? 0 : Math.max(FIRST_SIGN, (float) disguise.shedProgress()));
		if (!trueForm && isAlive()) {
			setPose(Pose.STANDING);
		}
		getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(trueForm ? TRUE_SPEED : shape().walkingSpeed());
		getNavigation().setCanOpenDoors(trueForm);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder data) {
		super.defineSynchedData(data);
		data.define(DATA_SHAPE, WornShape.FALLBACK);
		data.define(DATA_SHED, 0F);
	}

	@Override
	public void onSyncedDataUpdated(EntityDataAccessor<?> changed) {
		super.onSyncedDataUpdated(changed);
		if (DATA_SHAPE.equals(changed)) {
			costume = null;
			refreshDimensions();
		} else if (DATA_SHED.equals(changed)) {
			refreshDimensions();
		}
	}

	@Override
	protected EntityDimensions getDefaultDimensions(Pose pose) {
		if (!isTrueForm()) {
			return shape().type().getDimensions();
		}
		return pose == Pose.CROUCHING ? FLAT : RISEN;
	}

	/** The animal to draw. Kept from frame to frame, never ticked and never part of the world. */
	public Mob costume() {
		if (costume == null) {
			costume = shape().model(level());
		}
		return costume;
	}

	/** Clients hear about shedding a few times a second and fill in the frames between. */
	public float shedProgress(float partialTick) {
		return tickCount == 0 ? entityData.get(DATA_SHED) : Mth.lerp(partialTick, shownShedBefore, shownShed);
	}

	@Override
	public void tick() {
		super.tick();
		if (level().isClientSide()) {
			float shed = entityData.get(DATA_SHED);
			// The first tick a client knows of it, it may be halfway through already.
			boolean catchUp = tickCount <= 1 || shed < shownShed;
			shownShedBefore = catchUp ? shed : shownShed;
			shownShed = catchUp ? shed : Math.min(shed, shownShed + (float) (1 / (20 * DisguiseProfile.SEMBLANT.shedTime())));
		}
	}

	// ---- While worn, the game and other creatures must take it for an animal.

	@Override
	protected Component getTypeName() {
		return isWorn() ? shape().type().getDescription() : super.getTypeName();
	}

	@Override
	public @Nullable ItemStack getPickResult() {
		return isWorn() ? SpawnEggItem.byId(shape().type()).map(ItemStack::new).orElse(null) : super.getPickResult();
	}

	@Override
	public boolean isPreventingPlayerRest(ServerLevel level, Player player) {
		return !isWorn();
	}

	/** Golems hunt monsters and rabbits run from them. Neither may point it out. */
	@Override
	public boolean canBeSeenAsEnemy() {
		return !isWorn() && super.canBeSeenAsEnemy();
	}

	@Override
	public boolean canBeLeashed() {
		return isWorn();
	}

	@Override
	public boolean removeWhenFarAway(double distanceSquared) {
		return distanceSquared > FORGOTTEN_BEYOND * FORGOTTEN_BEYOND;
	}

	/** Monsters grow sluggish in bright light. Animals do not. */
	@Override
	protected void updateNoActionTime() {
		if (!isWorn()) {
			super.updateNoActionTime();
		}
	}

	@Override
	public SoundSource getSoundSource() {
		return isWorn() ? SoundSource.NEUTRAL : super.getSoundSource();
	}

	/** It has the voices but not the sense of them, so while it passes for an animal it says nothing. */
	@Override
	protected @Nullable SoundEvent getAmbientSound() {
		return isTrueForm() ? DreadSounds.SEMBLANT_VOICE : null;
	}

	@Override
	protected @Nullable SoundEvent getHurtSound(DamageSource source) {
		return isWorn() ? null : DreadSounds.SEMBLANT_HURT;
	}

	@Override
	protected @Nullable SoundEvent getDeathSound() {
		return isWorn() ? null : DreadSounds.SEMBLANT_DEATH;
	}

	@Override
	protected SoundEvent getSwimSound() {
		return isWorn() ? SoundEvents.GENERIC_SWIM : super.getSwimSound();
	}

	@Override
	protected SoundEvent getSwimSplashSound() {
		return isWorn() ? SoundEvents.GENERIC_SPLASH : super.getSwimSplashSound();
	}

	@Override
	public Fallsounds getFallSounds() {
		return isWorn() ? new Fallsounds(SoundEvents.GENERIC_SMALL_FALL, SoundEvents.GENERIC_BIG_FALL) : super.getFallSounds();
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.putString(STAGE_KEY, disguise.stage().name());
		output.putDouble(TIME_KEY, disguise.timeLeft());
		output.putInt(BLOWS_KEY, disguise.blowsLanded());
		output.store(SHAPE_KEY, WornShape.CODEC, shape());
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);
		disguise = Disguise.resume(DisguiseProfile.SEMBLANT, DisguiseStage.byName(input.getStringOr(STAGE_KEY, "")),
				input.getDoubleOr(TIME_KEY, Double.NaN), input.getIntOr(BLOWS_KEY, 0));
		wear(input.read(SHAPE_KEY, WornShape.CODEC).filter(shape -> WornShape.canWear(shape.type())).orElse(WornShape.FALLBACK));
	}
}
