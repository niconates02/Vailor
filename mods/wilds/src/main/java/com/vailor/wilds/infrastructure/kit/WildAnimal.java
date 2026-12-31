package com.vailor.wilds.infrastructure.kit;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.vailor.core.game.Journeys;
import com.vailor.wilds.domain.Spot;
import com.vailor.wilds.domain.animal.Appetite;
import com.vailor.wilds.domain.animal.Chase;
import com.vailor.wilds.domain.animal.Grab;
import com.vailor.wilds.domain.animal.Habits;
import com.vailor.wilds.domain.animal.Trust;
import com.vailor.wilds.domain.pets.Order;
import com.vailor.wilds.dryland.infrastructure.Sandstorms;
import java.util.EnumSet;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.Saddleable;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.SmoothSwimmingLookControl;
import net.minecraft.world.entity.ai.control.SmoothSwimmingMoveControl;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.SitWhenOrderedToGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.TryFindLiquidGoal;
import net.minecraft.world.entity.ai.navigation.AmphibiousPathNavigation;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.ai.navigation.WaterBoundPathNavigation;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * The base of every real animal. A new animal says who it is by overriding the questions below;
 * the behaviour behind each answer lives here or in one goal of this package. Everything is off
 * unless asked for. See {@code ADDING-ANIMALS.md}.
 *
 * <p>The questions are asked while the animal is still being constructed, so answer them with
 * constants, never with fields.
 */
public abstract class WildAnimal extends TamableAnimal implements Saddleable {
	private static final EntityDataAccessor<Byte> DATA_STATE =
			SynchedEntityData.defineId(WildAnimal.class, EntityDataSerializers.BYTE);
	private static final EntityDataAccessor<Integer> DATA_VARIANT =
			SynchedEntityData.defineId(WildAnimal.class, EntityDataSerializers.INT);
	private static final int RESTING = 1;
	private static final int HOLDING = 2;
	private static final int ROLLING = 4;
	private static final int CHEERFUL = 8;
	/** 0 without a collar, else one more than the number of its colour. */
	private static final EntityDataAccessor<Byte> DATA_COLLAR =
			SynchedEntityData.defineId(WildAnimal.class, EntityDataSerializers.BYTE);
	private static final Codec<Map<UUID, Trust.Standing>> TRUST_CODEC = Codec.unboundedMap(UUIDUtil.STRING_CODEC,
			RecordCodecBuilder.create(i -> i.group(
					Codec.INT.fieldOf("meals").forGetter(Trust.Standing::meals),
					Codec.LONG.fieldOf("day").forGetter(Trust.Standing::day),
					Codec.INT.fieldOf("today").forGetter(Trust.Standing::today)).apply(i, Trust.Standing::new)));
	/** Ticks in which an animal that gave up or let go starts nothing new with players. */
	private static final int CALM = 200;
	private static final float CHANCE_TO_ARRIVE_WITH_EGGS = 0.2F;
	/** Radians turned per tick in a death roll: a turn takes a little over half a second. */
	private static final float ROLL_SPEED = 0.5F;

	private final @Nullable Jaws jaws = grabRules() == null ? null : new Jaws(this, grabRules());
	private final Keeping keeping = new Keeping(this);
	private Trust trust = newTrust(Map.of());
	private Appetite appetite = new Appetite(0);
	private boolean carriesEggs;
	private @Nullable BlockPos nest;
	private @Nullable Chase chase;
	private @Nullable LivingEntity chased;
	private long calmUntil;

	private float rest;
	private float restBefore;
	private float cheer;
	private float cheerBefore;
	private int rollTicks;

	protected WildAnimal(EntityType<? extends WildAnimal> type, Level level) {
		super(type, level);
		if (locomotion() != Locomotion.LAND) {
			setPathfindingMalus(PathType.WATER, 0);
			moveControl = new SmoothSwimmingMoveControl<>(this, 85, 10, swimSpeed(), walkSpeed(), false);
			lookControl = new SmoothSwimmingLookControl(this, 20);
		}
	}

	// ---- The questions. Override what is true of your animal. ----

	/** Its numbers: hours, diet, home, chases, trust. */
	protected abstract Habits habits();

	protected Locomotion locomotion() {
		return Locomotion.LAND;
	}

	/** Swimmers only: share of the movement speed attribute used in water. */
	protected float swimSpeed() {
		return 0.02F;
	}

	/** Amphibious animals only: share of the movement speed attribute used on land. */
	protected float walkSpeed() {
		return 0.15F;
	}

	/** What a player can feed it, for breeding and, if it can be won over, for trust. */
	protected @Nullable TagKey<Item> food() {
		return null;
	}

	/** What it hunts when its diet makes it hungry. */
	protected @Nullable TagKey<EntityType<?>> prey() {
		return null;
	}

	/** Lets it hold a victim in its jaws. You decide when, by calling {@link Jaws#seize}. */
	protected Grab.@Nullable Rules grabRules() {
		return null;
	}

	/** The egg block it lays. Without one, its young are born alive. */
	protected @Nullable AnimalEggBlock eggs() {
		return null;
	}

	/** Whether a tamed adult can be saddled and ridden. Also add it to the can_equip_saddle tag. */
	protected boolean rideable() {
		return false;
	}

	/** Size of the young compared with an adult. Use the same number for its model layer. */
	public float babyScale() {
		return 0.5F;
	}

	/** Which look it is born with, an index into the textures its renderer was given. */
	protected int chooseVariant(ServerLevelAccessor level, RandomSource random) {
		return 0;
	}

	/**
	 * The same question for animals whose look depends on their company, such as one male among
	 * females, or a litter of one colour. Override this one or the simpler one, not both.
	 */
	protected int chooseVariant(ServerLevelAccessor level, RandomSource random, AnimalGroup group) {
		return chooseVariant(level, random);
	}

	/**
	 * Whether it loses its head and runs about when this hurts it. By default the young and all that
	 * do not hunt do. For an animal that stands its ground against everything but fire and the like,
	 * return {@code cause.is(DamageTypeTags.PANIC_ENVIRONMENTAL_CAUSES)}. Asked while it lives, so
	 * unlike the other questions this one may look at fields.
	 */
	protected boolean panicsFrom(DamageSource cause) {
		return isBaby() || !habits().diet().hunts();
	}

	/** Whether it comes after its owner right now, once tame. Asked while it lives, so it may look at fields. */
	protected boolean followsOwner() {
		return true;
	}

	/** Whether a tame one wears a collar, which its owner can dye. Not for a body it would not suit. */
	protected boolean wearsCollar() {
		return isPet();
	}

	/** The blocks a pet sleeps in. */
	protected TagKey<Block> beds() {
		return Keeping.BEDS;
	}

	/** Whether a few of them sleep in one bed. */
	protected boolean sharesBed() {
		return false;
	}

	/** Its owner crouched and stroked it with an empty hand. Not asked of pets that climb a shoulder then. */
	protected void patted(ServerPlayer owner) {
		keeping.patted();
		((ServerLevel) level()).sendParticles(ParticleTypes.HEART, getX(), getY(1) + 0.2, getZ(), 1, 0.2, 0.1, 0.2, 0);
		playAmbientSound();
	}

	/** Whether it holds on where it caught its victim, also on dry land, instead of pulling it into water. */
	protected boolean squeezesOnLand() {
		return false;
	}

	/** Whether it turns over and over with its victim. A constrictor holds still and tightens. */
	protected boolean rollsWithVictim() {
		return true;
	}

	// ---- Goals ----

	/**
	 * Adds the goals that follow from the answers. Call it first, then add your own.
	 * Priorities: 0-1 staying alive, 2 eggs, 3 fighting, 4-6 family, 7 rest, 8-10 wandering.
	 */
	@Override
	protected void registerGoals() {
		Habits habits = habits();
		if (locomotion() == Locomotion.LAND) {
			goalSelector.addGoal(0, new FloatGoal(this));
		} else if (locomotion() == Locomotion.SWIMMER) {
			goalSelector.addGoal(0, new TryFindLiquidGoal(this, FluidTags.WATER));
		}
		if (grabRules() != null) {
			goalSelector.addGoal(0, new DragAndRollGoal(this));
		}
		goalSelector.addGoal(1, new PanicGoal(this, 1.5) {
			@Override
			protected boolean shouldPanic() {
				return super.shouldPanic() && panicsFrom(getLastDamageSource());
			}
		});
		if (habits.trust().isPresent()) {
			goalSelector.addGoal(1, new SitWhenOrderedToGoal(this));
			goalSelector.addGoal(6, new FollowOwner(this, 1.2));
			if (isPet()) {
				goalSelector.addGoal(4, new SleepInBed(this));
				goalSelector.addGoal(5, new JoinInBoat(this));
			}
		}
		if (eggs() != null) {
			goalSelector.addGoal(2, new LayEggsGoal(this));
		}
		if (food() != null) {
			goalSelector.addGoal(4, new BreedGoal(this, 1));
			goalSelector.addGoal(5, new TemptGoal(this, 1.1, this::isFood, false));
		}
		Goal followParent = new FollowParentGoal(this, 1.1);
		// The game's own goal says nothing of its legs, so young at rest would slide after their mother lying down.
		followParent.setFlags(EnumSet.of(Goal.Flag.MOVE));
		goalSelector.addGoal(6, followParent);
		if (habits.homeRange() > 0 || isPet()) {
			goalSelector.addGoal(8, new MoveTowardsRestrictionGoal(this, 1));
		}
		if (habits.diet().hunts() && prey() != null) {
			targetSelector.addGoal(3, new HuntForFood(this));
		}
	}

	@Override
	protected PathNavigation createNavigation(Level level) {
		return switch (locomotion()) {
			case LAND -> new GroundPathNavigation(this, level);
			case AMPHIBIOUS -> new AmphibiousPathNavigation(this, level);
			case SWIMMER -> new WaterBoundPathNavigation(this, level);
		};
	}

	// ---- Every tick ----

	@Override
	protected void customServerAiStep(ServerLevel level) {
		if (!isPet() || !isTame()) {
			settle();
		} else {
			keeping.tick(level);
			if (!keeping.keepHome()) {
				settle();
			}
		}
		followChase(level.getGameTime());
		super.customServerAiStep(level);
	}

	/** Home is where it first stood. A leash or a boat can move it for good. */
	private void settle() {
		int range = habits().homeRange();
		if (range <= 0) {
			return;
		}
		if (isTame() || isLeashed()) {
			clearHome();
		} else if (!hasHome() || !getHomePosition().closerToCenterThan(position(), 2.0 * range)) {
			setHomeTo(blockPosition(), range);
		}
	}

	private void followChase(long now) {
		LivingEntity target = getTarget();
		if (target == null || isHolding()) {
			chase = null;
			return;
		}
		if (chase == null || chased != target) {
			chase = new Chase(habits().chase(), now, spot());
			chased = target;
		}
		if (chase.isHopeless(now, spot(), locomotion() == Locomotion.LAND ? !isInWater() : isInWater())) {
			giveUp();
		}
	}

	/** Drops its target and rests before trying anything again. */
	public void giveUp() {
		setTarget(null);
		getNavigation().stop();
		chase = null;
		long now = level().getGameTime();
		appetite = appetite.gaveUp(now, habits().diet());
		calmUntil = now + CALM;
	}

	@Override
	public void aiStep() {
		super.aiStep();
		if (level() instanceof ServerLevel level) {
			if (jaws != null) {
				jaws.tick(level);
			}
		} else {
			restBefore = rest;
			rest = Math.clamp(rest + (isResting() || isInSittingPose() ? 0.08F : -0.12F), 0F, 1F);
			cheerBefore = cheer;
			cheer = Math.clamp(cheer + (state(CHEERFUL) ? 0.05F : -0.05F), 0F, 1F);
			rollTicks = isRolling() ? rollTicks + 1 : 0;
		}
	}

	// ---- What it is doing. Known on both sides unless noted. ----

	private boolean state(int flag) {
		return (entityData.get(DATA_STATE) & flag) != 0;
	}

	private void setState(int flag, boolean on) {
		byte before = entityData.get(DATA_STATE);
		entityData.set(DATA_STATE, (byte) (on ? before | flag : before & ~flag));
	}

	public boolean isResting() {
		return state(RESTING);
	}

	public void setResting(boolean resting) {
		setState(RESTING, resting);
	}

	/** Has someone in its jaws. */
	public boolean isHolding() {
		return state(HOLDING);
	}

	public boolean isRolling() {
		return state(ROLLING);
	}

	void setGrip(boolean holding, boolean rolling) {
		setState(HOLDING, holding);
		setState(ROLLING, rolling);
	}

	/** Won over for company, not for riding: takes orders, sleeps in a bed, wears a collar, has moods. */
	public final boolean isPet() {
		return habits().trust().isPresent() && !rideable();
	}

	/** What its owner told it, its bed and its mood. Only means something for a tame {@link #isPet pet}. Server only. */
	public final Keeping keeping() {
		return keeping;
	}

	/** Whether it is with its owner now, not told to sit or to stay home. Server only. */
	public final boolean comesAlong() {
		return followsOwner() && keeping.order() == Order.FOLLOW;
	}

	void setCheerful(boolean cheerful) {
		setState(CHEERFUL, cheerful);
	}

	public @Nullable DyeColor collar() {
		byte collar = entityData.get(DATA_COLLAR);
		return collar == 0 ? null : DyeColor.byId(collar - 1);
	}

	public void setCollar(@Nullable DyeColor colour) {
		entityData.set(DATA_COLLAR, (byte) (colour == null ? 0 : colour.getId() + 1));
	}

	public int variant() {
		return entityData.get(DATA_VARIANT);
	}

	public void setVariant(int variant) {
		entityData.set(DATA_VARIANT, variant);
	}

	/** Null unless it has {@link #grabRules}. */
	public @Nullable Jaws jaws() {
		return jaws;
	}

	/** Server only. In a sandstorm no animal of the dry lands goes about its day. */
	public boolean isActiveNow() {
		return habits().rhythm().isActiveAt(level().getDefaultClockTime()) && !Sandstorms.drivesToShelter(level(), blockPosition());
	}

	/** Server only. */
	public boolean isHungry() {
		return habits().diet().hunts() && appetite.isHungry(level().getGameTime());
	}

	public void setAppetite(Appetite appetite) {
		this.appetite = appetite;
	}

	/** It recently gave up or let go. Leave players alone for a moment. */
	public boolean isCalm() {
		return level().getGameTime() < calmUntil;
	}

	public Trust trust() {
		return trust;
	}

	public boolean carriesEggs() {
		return carriesEggs;
	}

	public void setCarriesEggs(boolean carriesEggs) {
		this.carriesEggs = carriesEggs;
	}

	/** Where it laid its eggs, while they are still there. Server only. */
	public @Nullable BlockPos nest() {
		if (nest != null && level().isLoaded(nest) && !level().getBlockState(nest).is(eggs())) {
			nest = null;
		}
		return nest;
	}

	void setNest(BlockPos nest) {
		this.nest = nest;
	}

	/** Walks to the exact spot, round the trunk if need be. Paths usually end a block short. Call it every tick. */
	public void walkRightTo(Vec3 spot, double speed) {
		if (Math.hypot(spot.x - getX(), spot.z - getZ()) < 0.8 && Math.abs(spot.y - getY()) < 1.1) {
			getNavigation().stop();
			if (locomotion() == Locomotion.AMPHIBIOUS) {
				shuffleTo(spot, speed);
			} else {
				getMoveControl().setWantedPosition(spot.x, spot.y, spot.z, speed);
			}
		} else if (getNavigation().isDone() || tickCount % 15 == 0) {
			getNavigation().moveTo(spot.x, spot.y, spot.z, 0, speed);
		}
	}

	/** The last step, without a path. The move control of those that swim and walk stands still unless there is one. Call it every tick. */
	public void shuffleTo(Vec3 spot, double speed) {
		Vec3 gap = new Vec3(spot.x - getX(), 0, spot.z - getZ());
		double far = gap.length();
		if (far > 0.05) {
			addDeltaMovement(gap.scale(Math.min(far, 0.04 * speed) / far));
			setYRot(Mth.approachDegrees(getYRot(), (float) Math.toDegrees(Math.atan2(gap.z, gap.x)) - 90, 15));
		}
	}

	/** Searches blocks, so ask when something happens, not every tick. */
	public boolean isWaterWithin(int range) {
		return DragAndRollGoal.waterNear(this, range).isPresent();
	}

	Spot spot() {
		return new Spot(getX(), getY(), getZ());
	}

	/** 0 while active, 1 once settled down. Client only. */
	public float rest(float partialTick) {
		return Mth.lerp(partialTick, restBefore, rest);
	}

	/** 0 in an ordinary mood, 1 in a good one. Client only. */
	public float cheer(float partialTick) {
		return Mth.lerp(partialTick, cheerBefore, cheer);
	}

	/** How far it has turned in a death roll, in radians. Client only. */
	public float roll(float partialTick) {
		return rollTicks == 0 || !rollsWithVictim() ? 0 : (rollTicks + partialTick) * ROLL_SPEED;
	}

	// ---- Eating and fighting ----

	@Override
	public boolean canAttack(LivingEntity target) {
		return !isBaby() && super.canAttack(target);
	}

	@Override
	public boolean killedEntity(ServerLevel level, LivingEntity entity, DamageSource source) {
		TagKey<EntityType<?>> prey = prey();
		if (prey != null && entity.is(prey)) {
			appetite = appetite.fed(level.getGameTime(), habits().diet());
			heal(4);
		}
		return super.killedEntity(level, entity, source);
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
		boolean hurt = super.hurtServer(level, source, damage);
		if (hurt && source.getEntity() instanceof LivingEntity attacker && attacker != this) {
			setResting(false);
			if (jaws != null) {
				jaws.struck();
			}
			if (!isOwnedBy(attacker)) {
				trust.betray(attacker.getUUID());
			}
		}
		return hurt;
	}

	@Override
	public void die(DamageSource source) {
		if (jaws != null) {
			jaws.letGo();
		}
		super.die(source);
	}

	// ---- Trust, following, riding ----

	private Trust newTrust(Map<UUID, Trust.Standing> remembered) {
		return new Trust(habits().trust().orElse(new Trust.Rules(1, 1)), remembered);
	}

	@Override
	public boolean isFood(ItemStack stack) {
		TagKey<Item> food = food();
		return food != null && stack.is(food);
	}

	@Override
	public InteractionResult mobInteract(Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		boolean mine = isPet() && isTame() && isOwnedBy(player);
		if (mine && wearsCollar() && dye(player, stack)) {
			return InteractionResult.SUCCESS;
		}
		if (habits().trust().isEmpty() || isBaby() && !mine) {
			return super.mobInteract(player, hand);
		}
		if (!isTame()) {
			return isFood(stack) ? offer(player, hand, stack) : super.mobInteract(player, hand);
		}
		if (isFood(stack)) {
			if (getHealth() < getMaxHealth()) {
				if (!level().isClientSide()) {
					feed(player, hand, stack, 2, 2);
					keeping.treated();
				}
				return InteractionResult.SUCCESS;
			}
			InteractionResult result = super.mobInteract(player, hand);
			if (result.consumesAction()) {
				keeping.treated();
			}
			return result;
		}
		if (isEquippableInSlot(stack, EquipmentSlot.SADDLE) && !isSaddled()) {
			return stack.interactLivingEntity(player, this, hand);
		}
		if (rideable() && isSaddled() && !isVehicle() && !player.isSecondaryUseActive()) {
			if (!level().isClientSide()) {
				setOrderedToSit(false);
				player.startRiding(this);
			}
			return InteractionResult.SUCCESS;
		}
		if (mine && !isVehicle()) {
			if (player instanceof ServerPlayer owner) {
				if (player.isSecondaryUseActive() && stack.isEmpty()) {
					patted(owner);
				} else {
					keeping.nextOrder(owner);
				}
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

	/** A dye colours the collar, or puts a new one on. */
	private boolean dye(Player player, ItemStack stack) {
		DyeColor colour = stack.is(ItemTags.WOLF_COLLAR_DYES) ? stack.get(DataComponents.DYE) : null;
		if (colour == null || colour == collar()) {
			return false;
		}
		if (!level().isClientSide()) {
			setCollar(colour);
			stack.consume(1, player);
			playSound(SoundEvents.DYE_USE, 1, 1);
		}
		return true;
	}

	/** Its owner's shears take the collar off. */
	@Override
	protected boolean attemptToShearEquipment(Player player, InteractionHand hand, ItemStack shears) {
		if (!isPet() || collar() == null || !isOwnedBy(player)) {
			return super.attemptToShearEquipment(player, hand, shears);
		}
		if (!level().isClientSide()) {
			setCollar(null);
			shears.hurtAndBreak(1, player, hand);
			playSound(SoundEvents.SHEARS_SNIP.value(), 1, 1);
		}
		return true;
	}

	@Override
	public void tame(Player player) {
		super.tame(player);
		if (isPet()) {
			keeping.won();
			if (wearsCollar()) {
				setCollar(DyeColor.RED);
			}
		}
	}

	/** Hearts when won, a smile when warmed, smoke when it has had enough for today. */
	private InteractionResult offer(Player player, InteractionHand hand, ItemStack stack) {
		if (!(level() instanceof ServerLevel level)) {
			return InteractionResult.CONSUME;
		}
		switch (trust.feed(player.getUUID(), level.getGameTime() / 24000)) {
			case NOT_TODAY -> {
				level.broadcastEntityEvent(this, (byte) 6);
				return InteractionResult.CONSUME;
			}
			case WARMED -> {
				usePlayerItem(player, hand, stack);
				level.sendParticles(ParticleTypes.HAPPY_VILLAGER,
						getX(), getY(1), getZ(), 5, 0.4, 0.3, 0.4, 0);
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

	@Override
	public boolean canUseSlot(EquipmentSlot slot) {
		return slot == EquipmentSlot.SADDLE ? rideable() && isAlive() && !isBaby() && isTame() : super.canUseSlot(slot);
	}

	@Override
	public Holder<SoundEvent> getSaddleEquipSound() {
		return SoundEvents.HORSE_SADDLE;
	}

	/** Prey in its jaws must not steer it, and only a saddle lets a player do so. */
	@Override
	public @Nullable LivingEntity getControllingPassenger() {
		return !isHolding() && rideable() && isSaddled() && getFirstPassenger() instanceof Player player ? player : null;
	}

	@Override
	protected void tickRidden(Player controller, Vec3 riddenInput) {
		super.tickRidden(controller, riddenInput);
		setRot(controller.getYRot(), controller.getXRot() * 0.5F);
		yRotO = yBodyRot = yHeadRot = getYRot();
	}

	@Override
	protected Vec3 getRiddenInput(Player controller, Vec3 selfInput) {
		float forward = controller.zza;
		return new Vec3(controller.xxa * 0.5F, 0, forward > 0 ? forward : forward * 0.25F);
	}

	@Override
	protected float getRiddenSpeed(Player controller) {
		float speed = (float) getAttributeValue(Attributes.MOVEMENT_SPEED);
		return locomotion() == Locomotion.LAND ? speed : speed * (isInWater() ? swimSpeed() : walkSpeed());
	}

	@Override
	protected void positionRider(Entity passenger, MoveFunction move) {
		if (isHolding()) {
			Vec3 at = Jaws.grip(this, passenger);
			move.accept(passenger, at.x, at.y, at.z);
		} else {
			super.positionRider(passenger, move);
		}
	}

	@Override
	public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
		return jaws == null || rideable() ? super.getDismountLocationForPassenger(passenger) : Jaws.wayOut(this, passenger);
	}

	// ---- Young and eggs ----

	@Override
	public float getAgeScale() {
		return isBaby() ? babyScale() : 1;
	}

	@Override
	@SuppressWarnings("unchecked")
	public @Nullable AgeableMob getBreedOffspring(ServerLevel level, AgeableMob partner) {
		WildAnimal young = ((EntityType<? extends WildAnimal>) getType()).create(level, EntitySpawnReason.BREEDING);
		if (young != null) {
			young.setVariant(partner instanceof WildAnimal other && random.nextBoolean() ? other.variant() : variant());
			if (isPet() && isTame()) {
				young.setOwnerReference(getOwnerReference());
				young.setTame(true, true);
				young.setCollar(wearsCollar() ? DyeColor.RED : null);
			}
		}
		return young;
	}

	@Override
	public void spawnChildFromBreeding(ServerLevel level, Animal partner) {
		if (eggs() == null) {
			super.spawnChildFromBreeding(level, partner);
		} else {
			finalizeSpawnChildFromBreeding(level, partner, null);
			carriesEggs = true;
		}
	}

	@Override
	public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
			EntitySpawnReason reason, @Nullable SpawnGroupData group) {
		SpawnGroupData company = group == null ? new AnimalGroup() : group;
		if (company instanceof AnimalGroup friends) {
			setVariant(chooseVariant(level, level.getRandom(), friends));
			friends.chose(variant());
		} else {
			setVariant(chooseVariant(level, level.getRandom()));
		}
		SpawnGroupData result = super.finalizeSpawn(level, difficulty, reason, company);
		boolean natural = reason == EntitySpawnReason.NATURAL || reason == EntitySpawnReason.CHUNK_GENERATION;
		carriesEggs = natural && eggs() != null && !isBaby() && level.getRandom().nextFloat() < CHANCE_TO_ARRIVE_WITH_EGGS;
		return result;
	}

	/** Fish point where they swim. A land animal that is merely in the water does not. */
	public boolean swimsWithWholeBody() {
		return locomotion() != Locomotion.LAND;
	}

	/** Swimmers count towards a small spawn cap, so wild ones make room once nobody is near. */
	@Override
	public void onRemoval(Entity.RemovalReason reason) {
		super.onRemoval(reason);
		if (reason == Entity.RemovalReason.UNLOADED_TO_CHUNK) {
			Journeys.leftBehind(ComeAlong.PETS, this);
		}
	}

	@Override
	public boolean removeWhenFarAway(double distanceSquared) {
		return locomotion() == Locomotion.SWIMMER && !isTame();
	}

	// ---- Water ----

	@Override
	public boolean canBreatheUnderwater() {
		return locomotion() != Locomotion.LAND || super.canBreatheUnderwater();
	}

	@Override
	public void baseTick() {
		int air = getAirSupply();
		super.baseTick();
		if (locomotion() == Locomotion.SWIMMER && isAlive() && level() instanceof ServerLevel level) {
			if (isInWater()) {
				setAirSupply(getMaxAirSupply());
			} else {
				setAirSupply(air - 1);
				if (getAirSupply() <= -20) {
					setAirSupply(0);
					hurtServer(level, damageSources().dryOut(), 2);
				}
			}
		}
	}

	@Override
	public boolean isPushedByFluid() {
		return locomotion() == Locomotion.LAND && super.isPushedByFluid();
	}

	@Override
	protected void travelInWater(Vec3 input, double gravity, boolean falling, double oldY) {
		if (locomotion() == Locomotion.LAND) {
			super.travelInWater(input, gravity, falling, oldY);
			return;
		}
		moveRelative(getSpeed(), input);
		move(MoverType.SELF, getDeltaMovement());
		setDeltaMovement(getDeltaMovement().scale(0.9));
		Vec3 drift = getDeltaMovement();
		// A big one floats lower than a small one, and must begin farther below the edge.
		double reach = isBoundUpwards() ? 1 : 0.6;
		if (locomotion() == Locomotion.AMPHIBIOUS && horizontalCollision
				&& isFree(drift.x, drift.y + reach - getY() + oldY, drift.z)) {
			// Climbs the bank.
			setDeltaMovement(drift.x, 0.3, drift.z);
		}
	}

	private boolean isBoundUpwards() {
		Path path = getNavigation().getPath();
		return path != null && !path.isDone() && path.getNextNodePos().getY() > getY();
	}

	@Override
	public float getWalkTargetValue(BlockPos pos, LevelReader level) {
		return locomotion() == Locomotion.LAND ? super.getWalkTargetValue(pos, level) : 0;
	}

	@Override
	public boolean checkSpawnObstruction(LevelReader level) {
		return locomotion() == Locomotion.LAND ? super.checkSpawnObstruction(level) : level.isUnobstructed(this);
	}

	// ---- Saving ----

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder data) {
		super.defineSynchedData(data);
		data.define(DATA_STATE, (byte) 0);
		data.define(DATA_VARIANT, 0);
		data.define(DATA_COLLAR, (byte) 0);
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.putLong("HungryAt", appetite.hungryAt());
		output.putInt("Variant", variant());
		output.putBoolean("CarriesEggs", carriesEggs);
		output.storeNullable("Nest", BlockPos.CODEC, nest);
		output.store("Trust", TRUST_CODEC, trust.standings());
		if (isPet() && isTame()) {
			output.storeNullable("Collar", DyeColor.CODEC, collar());
			keeping.save(output);
		}
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);
		appetite = new Appetite(input.getLongOr("HungryAt", 0));
		setVariant(input.getIntOr("Variant", 0));
		carriesEggs = input.getBooleanOr("CarriesEggs", false);
		nest = input.read("Nest", BlockPos.CODEC).orElse(null);
		trust = newTrust(input.read("Trust", TRUST_CODEC).orElse(Map.of()));
		if (isPet() && isTame()) {
			setCollar(input.read("Collar", DyeColor.CODEC).orElse(null));
			keeping.load(input);
		}
	}
}
