package com.vailor.encore.infrastructure.ostrich;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.vailor.core.game.Journeys;
import com.vailor.encore.EncoreMod;
import com.vailor.encore.domain.ostrich.Nerves;
import com.vailor.encore.domain.ostrich.Trust;
import com.vailor.encore.infrastructure.AnimalContent;
import com.vailor.encore.infrastructure.AnimalSounds;
import com.vailor.encore.infrastructure.animal.Brood;
import com.vailor.encore.infrastructure.animal.LayEggsGoal;
import com.vailor.encore.infrastructure.animal.PetsComeAlong;
import com.vailor.encore.infrastructure.animal.Places;
import com.vailor.encore.infrastructure.animal.StayTogetherGoal;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PlayerRideableJumping;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.Saddleable;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowOwnerGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.SitWhenOrderedToGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Nothing on two or four legs is faster. But ride it too near a monster for too long and it throws you. */
public final class Ostrich extends TamableAnimal implements Saddleable, PlayerRideableJumping, Brood.Parent {
	/** Wings out, feathers up. The game sends its own poses to every player, so these two stand in for ours. */
	public static final Pose RUFFLED = Pose.ROARING;
	/** What it cannot see is not there. */
	public static final Pose HEAD_DOWN = Pose.SNIFFING;
	/** Blocks it may stray from where its rider got off. */
	public static final int WAITS_WITHIN = 6;
	/** Carried further than this, by water or a boat, it waits where it ended up. */
	private static final double CARRIED_OFF = 32;
	private static final TagKey<Item> FOOD = TagKey.create(Registries.ITEM, EncoreMod.id("ostrich_food"));
	private static final TagKey<EntityType<?>> FEARED = TagKey.create(Registries.ENTITY_TYPE, EncoreMod.id("ostrich_fears"));
	private static final Trust.Rules WON_BY = new Trust.Rules(5, 2);
	private static final Codec<Map<UUID, Trust.Standing>> TRUST_CODEC = Codec.unboundedMap(UUIDUtil.STRING_CODEC, RecordCodecBuilder.create(i -> i.group(
			Codec.INT.fieldOf("meals").forGetter(Trust.Standing::meals),
			Codec.LONG.fieldOf("day").forGetter(Trust.Standing::day),
			Codec.INT.fieldOf("today").forGetter(Trust.Standing::today)).apply(i, Trust.Standing::new)));
	private static final int DAY = 24000;
	private static final int HOME = 40;
	private static final double FEARS_WITHIN = 7;
	/** A hunter slower than this lies in the grass or stands about. */
	private static final float STIRS = 0.05F;
	private static final float YOUNG = 0.4F;
	/** Forward push of a full leap, in blocks per tick. */
	private static final float LEAP = 0.4F;
	private static final float EASE = 0.12F;

	private final Brood brood = new Brood(this, AnimalContent.OSTRICH_EGG);
	private final Nerves nerves = new Nerves();
	private final Eased ruffled = new Eased();
	private final Eased headDown = new Eased();
	private final Eased sitting = new Eased();
	private Trust trust = new Trust(WON_BY, Map.of());
	private @Nullable BlockPos waitsAt;
	private boolean sensesDanger;
	/** The leap its rider asked for, waiting for the ground. 0 for none. */
	private float leap;

	/** A posture it glides into and out of. Client only. */
	private static final class Eased {
		private float now;
		private float before;

		private void tick(boolean on) {
			before = now;
			now = Math.clamp(now + (on ? EASE : -EASE), 0F, 1F);
		}

		private float at(float partialTick) {
			return Mth.lerp(partialTick, before, now);
		}
	}

	public Ostrich(EntityType<? extends Ostrich> type, Level level) {
		super(type, level);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return createAnimalAttributes().add(Attributes.MAX_HEALTH, 18).add(Attributes.MOVEMENT_SPEED, 0.38)
				.add(Attributes.JUMP_STRENGTH, 0.55).add(Attributes.STEP_HEIGHT, 1).add(Attributes.SAFE_FALL_DISTANCE, 5);
	}

	@Override
	protected void registerGoals() {
		goalSelector.addGoal(0, new FloatGoal(this));
		goalSelector.addGoal(1, new PanicGoal(this, 1.5));
		goalSelector.addGoal(1, new SitWhenOrderedToGoal(this));
		goalSelector.addGoal(2, new LayEggsGoal<>(this));
		goalSelector.addGoal(3, new AvoidEntityGoal<>(this, LivingEntity.class, 9, 0.9, 1.25, this::flees));
		goalSelector.addGoal(4, new HeadInSandGoal(this));
		goalSelector.addGoal(4, new BreedGoal(this, 1));
		goalSelector.addGoal(5, new TemptGoal(this, 1.1, this::isFood, false));
		goalSelector.addGoal(6, new FollowParentGoal(this, 1.1));
		goalSelector.addGoal(6, new FollowOwnerGoal(this, 1.2, 10, 3) {
			@Override
			public boolean canUse() {
				return !isWaiting() && super.canUse();
			}

			@Override
			public boolean canContinueToUse() {
				return !isWaiting() && super.canContinueToUse();
			}
		});
		goalSelector.addGoal(8, new MoveTowardsRestrictionGoal(this, 1));
		goalSelector.addGoal(8, new StayTogetherGoal(this, 9));
		goalSelector.addGoal(9, new WaterAvoidingRandomStrollGoal(this, 0.5));
		goalSelector.addGoal(10, new RandomLookAroundGoal(this));
	}

	@Override
	public Brood brood() {
		return brood;
	}

	// ---- Fright ----

	/** Shows that it will throw its rider before long. Server only. */
	public boolean isUneasy() {
		return nerves.isUneasy();
	}

	/** Whether something is so near that it ought to be running. */
	boolean isFrightened() {
		return !level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(FEARS_WITHIN, 3, FEARS_WITHIN), this::flees).isEmpty();
	}

	private boolean flees(LivingEntity other) {
		return !isVehicle() && !isOrderedToSit() && (isFrightening(other)
				|| other instanceof Player player && !isTame() && !player.isCrouching() && !player.isHolding(this::isFood)
						&& EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(player) && distanceTo(player) < 6);
	}

	/** Somebody's tame hunter frightens nobody, nor does one that lies asleep in the grass. */
	private static boolean isFrightening(LivingEntity other) {
		return other.isAlive() && (other instanceof Enemy || other.is(FEARED) && !(other instanceof TamableAnimal pet && pet.isTame())
				&& (other.walkAnimation.speed() > STIRS || other instanceof Mob hunter && hunter.getTarget() != null));
	}

	@Override
	protected void customServerAiStep(ServerLevel level) {
		if (tickCount % 5 == 0) {
			sensesDanger = isVehicle() && level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(FEARS_WITHIN, 3, FEARS_WITHIN),
					Ostrich::isFrightening).stream().anyMatch(this::hasLineOfSight);
		}
		boolean calmBefore = !nerves.isUneasy();
		boolean bucks = nerves.tick(sensesDanger && isVehicle());
		if (nerves.isUneasy() && calmBefore) {
			makeSound(AnimalSounds.OSTRICH_HISS);
		}
		hold(RUFFLED, nerves.isUneasy());
		if (bucks) {
			throwRider();
		}
		stayOrRoam();
		super.customServerAiStep(level);
	}

	@Override
	public void onRemoval(Entity.RemovalReason reason) {
		super.onRemoval(reason);
		if (reason == Entity.RemovalReason.UNLOADED_TO_CHUNK) {
			Journeys.leftBehind(PetsComeAlong.PETS, this);
		}
	}

	/** Off its back, on the ground, unhurt. */
	private void throwRider() {
		if (isVehicle()) {
			makeSound(AnimalSounds.OSTRICH_HURT);
			ejectPassengers();
			setDeltaMovement(getDeltaMovement().add(0, 0.35, 0));
			needsSync = true;
		}
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
		boolean hurt = super.hurtServer(level, source, damage);
		if (hurt && source.getEntity() instanceof LivingEntity attacker && !isOwnedBy(attacker)) {
			trust.betray(attacker.getUUID());
		}
		if (hurt && isVehicle() && nerves.pain()) {
			throwRider();
		}
		return hurt;
	}

	// ---- Postures ----

	/** Takes a posture, or goes back to standing if it was in it. Server only. */
	void hold(Pose posture, boolean on) {
		if (on) {
			setPose(posture);
		} else if (hasPose(posture)) {
			setPose(Pose.STANDING);
		}
	}

	@Override
	public void aiStep() {
		super.aiStep();
		if (level().isClientSide()) {
			ruffled.tick(hasPose(RUFFLED));
			headDown.tick(hasPose(HEAD_DOWN));
			sitting.tick(isInSittingPose());
		}
	}

	public float ruffled(float partialTick) {
		return ruffled.at(partialTick);
	}

	public float headDown(float partialTick) {
		return headDown.at(partialTick);
	}

	public float sitting(float partialTick) {
		return sitting.at(partialTick);
	}

	// ---- Winning it over ----

	@Override
	public boolean isFood(ItemStack stack) {
		return stack.is(FOOD);
	}

	@Override
	public InteractionResult mobInteract(Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (isBaby()) {
			return super.mobInteract(player, hand);
		}
		if (!isTame()) {
			return isFood(stack) ? offer(player, hand, stack) : super.mobInteract(player, hand);
		}
		if (isFood(stack)) {
			if (getHealth() >= getMaxHealth()) {
				return super.mobInteract(player, hand);
			}
			if (!level().isClientSide()) {
				feed(player, hand, stack, 2, 2);
			}
			return InteractionResult.SUCCESS;
		}
		if (isEquippableInSlot(stack, EquipmentSlot.SADDLE) && !isSaddled()) {
			return stack.interactLivingEntity(player, this, hand);
		}
		if (isSaddled() && !isVehicle() && !player.isSecondaryUseActive()) {
			if (!level().isClientSide()) {
				setOrderedToSit(false);
				player.startRiding(this);
			}
			return InteractionResult.SUCCESS;
		}
		if (isOwnedBy(player) && !isVehicle()) {
			if (!level().isClientSide()) {
				setOrderedToSit(!isOrderedToSit());
				getNavigation().stop();
				setTarget(null);
			}
			return InteractionResult.SUCCESS;
		}
		return super.mobInteract(player, hand);
	}

	/** Hearts when won, a smile when warmed, smoke when it has had enough for today. */
	private InteractionResult offer(Player player, InteractionHand hand, ItemStack stack) {
		if (!(level() instanceof ServerLevel level)) {
			return InteractionResult.CONSUME;
		}
		switch (trust.feed(player.getUUID(), level.getGameTime() / DAY)) {
			case NOT_TODAY -> {
				level.broadcastEntityEvent(this, (byte) 6);
				return InteractionResult.CONSUME;
			}
			case WARMED -> {
				usePlayerItem(player, hand, stack);
				level.sendParticles(ParticleTypes.HAPPY_VILLAGER, getX(), getY(1), getZ(), 5, 0.4, 0.3, 0.4, 0);
			}
			case WON -> {
				usePlayerItem(player, hand, stack);
				tame(player);
				level.broadcastEntityEvent(this, (byte) 7);
			}
		}
		playEatingSound();
		setPersistenceRequired();
		return InteractionResult.SUCCESS_SERVER;
	}

	/** What it thinks of a player: 0 for a stranger, 1 once won. */
	public double trustIn(Player player) {
		return trust.of(player.getUUID());
	}

	// ---- Waiting for its rider ----

	/** Tame and saddled, it waits where its rider got off and never follows. Known on both sides. */
	public boolean isWaiting() {
		return isTame() && isSaddled() && !isVehicle();
	}

	private void stayOrRoam() {
		if (isWaiting() && !isLeashed() && !isPassenger()) {
			if (waitsAt == null || !waitsAt.closerToCenterThan(position(), CARRIED_OFF)) {
				waitsAt = blockPosition();
			}
			setHomeTo(waitsAt, WAITS_WITHIN);
		} else if (isTame()) {
			waitsAt = null;
			clearHome();
		} else {
			Places.settle(this, HOME);
		}
	}

	// ---- Riding ----

	@Override
	public boolean canUseSlot(EquipmentSlot slot) {
		return slot == EquipmentSlot.SADDLE ? isAlive() && !isBaby() && isTame() : super.canUseSlot(slot);
	}

	@Override
	public Holder<SoundEvent> getSaddleEquipSound() {
		return SoundEvents.HORSE_SADDLE;
	}

	@Override
	public @Nullable LivingEntity getControllingPassenger() {
		return isSaddled() && getFirstPassenger() instanceof Player player ? player : null;
	}

	@Override
	protected Vec3 getRiddenInput(Player rider, Vec3 selfInput) {
		float forward = rider.zza;
		return new Vec3(rider.xxa * 0.5F, 0, forward > 0 ? forward : forward * 0.25F);
	}

	@Override
	protected float getRiddenSpeed(Player rider) {
		return (float) getAttributeValue(Attributes.MOVEMENT_SPEED);
	}

	@Override
	public boolean canJump() {
		return isSaddled();
	}

	@Override
	public void onPlayerJump(int amount) {
		if (isSaddled()) {
			leap = getPlayerJumpPendingScale(Math.max(0, amount));
		}
	}

	@Override
	public void handleStartJump(int amount) {
		playSound(SoundEvents.HORSE_JUMP, 0.4F, 1.1F);
	}

	@Override
	public void handleStopJump() {
	}

	@Override
	protected void tickRidden(Player rider, Vec3 input) {
		super.tickRidden(rider, input);
		setRot(rider.getYRot(), rider.getXRot() * 0.5F);
		yRotO = yBodyRot = yHeadRot = getYRot();
		if (!isLocalInstanceAuthoritative() || !onGround()) {
			return;
		}
		if (leap > 0) {
			Vec3 movement = getDeltaMovement();
			float ahead = input.z > 0 ? LEAP * leap : 0;
			float facing = getYRot() * Mth.DEG_TO_RAD;
			setDeltaMovement(movement.x - Mth.sin(facing) * ahead, getJumpPower(leap), movement.z + Mth.cos(facing) * ahead);
			needsSync = true;
		}
		leap = 0;
	}

	// ---- Young ----

	@Override
	public float getAgeScale() {
		return isBaby() ? YOUNG : 1;
	}

	@Override
	public @Nullable AgeableMob getBreedOffspring(ServerLevel level, AgeableMob partner) {
		return AnimalContent.OSTRICH.create(level, EntitySpawnReason.BREEDING);
	}

	@Override
	public void spawnChildFromBreeding(ServerLevel level, Animal partner) {
		finalizeSpawnChildFromBreeding(level, partner, null);
		brood.carry(true);
	}

	@Override
	public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason reason, @Nullable SpawnGroupData group) {
		SpawnGroupData result = super.finalizeSpawn(level, difficulty, reason, group);
		brood.arrive(reason, level.getRandom());
		return result;
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		super.addAdditionalSaveData(output);
		brood.save(output);
		output.store("Trust", TRUST_CODEC, trust.standings());
		output.storeNullable("WaitsAt", BlockPos.CODEC, waitsAt);
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);
		brood.load(input);
		trust = new Trust(WON_BY, input.read("Trust", TRUST_CODEC).orElse(Map.of()));
		waitsAt = input.read("WaitsAt", BlockPos.CODEC).orElse(null);
	}

	// ---- Its voice ----

	@Override
	protected @Nullable SoundEvent getAmbientSound() {
		return isBaby() ? null : AnimalSounds.OSTRICH_BOOM;
	}

	@Override
	public int getAmbientSoundInterval() {
		return 700;
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return AnimalSounds.OSTRICH_HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return AnimalSounds.OSTRICH_DEATH;
	}

	@Override
	protected void playStepSound(BlockPos pos, BlockState state) {
		playSound(SoundEvents.CAMEL_STEP, 0.3F, 0.6F);
	}
}
