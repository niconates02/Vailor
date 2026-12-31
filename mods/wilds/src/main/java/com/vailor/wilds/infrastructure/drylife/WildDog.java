package com.vailor.wilds.infrastructure.drylife;

import com.vailor.wilds.domain.animal.Appetite;
import com.vailor.wilds.domain.drylife.Chorus;
import com.vailor.wilds.domain.drylife.Leftovers;
import com.vailor.wilds.domain.drylife.Wariness;
import com.vailor.wilds.infrastructure.behaviour.Gestures;
import com.vailor.wilds.infrastructure.behaviour.ScavengeGoal;
import com.vailor.wilds.infrastructure.coast.Seagull;
import com.vailor.wilds.infrastructure.coast.StealFoodGoal;
import com.vailor.wilds.infrastructure.kit.AnimalType;
import com.vailor.wilds.infrastructure.kit.FairGame;
import com.vailor.wilds.infrastructure.kit.WildAnimal;
import com.vailor.wilds.infrastructure.savanna.StalkGoal;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** What the coyote and the jackal have in common: they hunt small things together, call to each other, live on leavings and mistrust people. */
abstract class WildDog extends WildAnimal implements Gestures.Owner {
	static final TagKey<Item> LEAVINGS = AnimalType.itemTag("wild_dogs_scavenge");
	static final TagKey<EntityType<?>> SNARLED_AT = AnimalType.animalTag("wild_dogs_snarl_at");
	static final double PUPS_WITHIN = 8;
	/** Those this close eat from one meal. */
	private static final double SHARES_WITHIN = 16;
	private static final double HUNTS_WITH_WITHIN = 20;
	/** Ticks a meal found on the ground lasts. */
	private static final int LEAVINGS_LAST = 6000;
	private static final double CORNERED_WITHIN = 4;
	private final Gestures gestures = new Gestures(this);
	private long quietUntil;
	/** 0 with no answer to give. */
	private long answersAt;
	/** The blow it has bitten for, by its own clock. */
	private int answeredBlow = -1;
	private @Nullable LivingEntity snarlsAt;

	protected WildDog(EntityType<? extends WildDog> type, Level level) {
		super(type, level);
		xpReward = 2;
	}

	/** Those it calls to, hunts with and shares with, without itself. */
	abstract List<? extends WildDog> company(double within);

	abstract Chorus chorus();

	/** Ticks between two calls it begins, on average, once it may. */
	abstract int callsEvery();

	/** Whether this is an hour for calling. */
	abstract boolean isCallingTime();

	abstract SoundEvent call();

	/** In blocks, over 16. */
	abstract float callVolume();

	abstract SoundEvent snarl();

	abstract Leftovers leftovers();

	/** Whether it snarls at rivals also with no pups to guard. */
	abstract boolean disputesGround();

	@Override
	public Gestures gestures() {
		return gestures;
	}

	@Override
	protected void registerGoals() {
		super.registerGoals();
		goalSelector.addGoal(0, new BiteBackGoal(this));
		goalSelector.addGoal(2, new PounceGoal(this));
		goalSelector.addGoal(3, new StalkGoal(this, 0.6, 1.5, 5, snarl()));
		goalSelector.addGoal(4, new SnarlGoal(this));
		goalSelector.addGoal(5, new CallGoal(this));
		goalSelector.addGoal(6, new AvoidEntityGoal<>(this, Player.class, (float) Wariness.TOO_CLOSE, 1, 1.4, this::leaves));
		goalSelector.addGoal(6, new TakeLeavingsGoal(this));
		goalSelector.addGoal(8, new WatchPeopleGoal(this));
		goalSelector.addGoal(10, new WaterAvoidingRandomStrollGoal(this, 0.8));
		goalSelector.addGoal(11, new RandomLookAroundGoal(this));
	}

	static boolean isPlaceToLie(LevelReader level, BlockPos ground) {
		return level.isEmptyBlock(ground.above()) && level.getBlockState(ground).isFaceSturdy(level, ground, Direction.UP);
	}

	// ---- People ----

	Wariness wariness(LivingEntity someone) {
		return !(someone instanceof Player player) || !EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(player) || player.isHolding(this::isFood)
				? Wariness.AT_EASE : Wariness.of(distanceTo(player), player.isCrouching());
	}

	private boolean leaves(LivingEntity someone) {
		return wariness(someone) == Wariness.LEAVES;
	}

	boolean hasPupsNear() {
		return !level().getEntitiesOfClass(getClass(), getBoundingBox().inflate(PUPS_WITHIN, 4, PUPS_WITHIN), WildDog::isBaby).isEmpty();
	}

	/** Whoever struck it stands close, and every way that leads off is shut. */
	private boolean isCorneredBy(LivingEntity someone) {
		if (distanceTo(someone) > CORNERED_WITHIN) {
			return false;
		}
		for (int side = 0; side < 8; side++) {
			Vec3 way = new Vec3(1.6, 0, 0).yRot((float) (side * Math.PI / 4));
			boolean leadsOff = position().add(way).distanceTo(someone.position()) > distanceTo(someone) + 0.3;
			if (leadsOff && (isFree(way.x, 0, way.z) || isFree(way.x, 1, way.z))) {
				return false;
			}
		}
		return true;
	}

	/** Whom it owes a bite. */
	@Nullable LivingEntity whomToBite() {
		LivingEntity culprit = getLastHurtByMob();
		int since = tickCount - getLastHurtByMobTimestamp();
		boolean answered = answeredBlow == getLastHurtByMobTimestamp();
		// The cheap questions first.
		if (culprit == null || isBaby() || !culprit.isAlive() || !Wariness.bitesBack(since, answered, true, true) || !canAttack(culprit)
				|| !Wariness.bitesBack(since, false, isCorneredBy(culprit), hasPupsNear())) {
			return null;
		}
		return culprit;
	}

	void hasBitten() {
		answeredBlow = getLastHurtByMobTimestamp();
	}

	/** It runs from whatever hurts it, unless it has to stand. */
	@Override
	protected boolean panicsFrom(DamageSource cause) {
		return true;
	}

	// ---- Rivals ----

	@Nullable LivingEntity snarlsAt() {
		return snarlsAt;
	}

	void setSnarlsAt(@Nullable LivingEntity someone) {
		snarlsAt = someone;
	}

	// ---- Voices ----

	private boolean isFreeToCall() {
		return !isBaby() && isActiveNow() && getTarget() == null && onGround() && !isInWater() && !isLeashed();
	}

	boolean isDueToAnswer() {
		long now = level().getGameTime();
		return answersAt > 0 && now >= answersAt && now < answersAt + 60 && isFreeToCall();
	}

	boolean mayBeginCall() {
		return level().getGameTime() >= quietUntil && isCallingTime() && isFreeToCall();
	}

	/** Its own voice first, then those of its company in the order they are near. */
	void beginChorus() {
		long now = level().getGameTime();
		quietUntil = chorus().quietUntil(now);
		List<? extends WildDog> others = company(16 * callVolume()).stream().filter(other -> !other.isBaby())
				.sorted(Comparator.comparingDouble(this::distanceToSqr)).toList();
		for (int i = 0; i < others.size(); i++) {
			WildDog other = others.get(i);
			other.quietUntil = quietUntil;
			other.answersAt = now + chorus().answersAfter(i, getRandom()::nextInt);
		}
	}

	void hasAnswered() {
		answersAt = 0;
	}

	void raiseVoice() {
		level().playSound(null, getX(), getEyeY(), getZ(), call(), SoundSource.NEUTRAL, callVolume(), 0.92F + getRandom().nextFloat() * 0.16F);
	}

	// ---- Food ----

	/** Meat that lies still by itself: the rule of the gulls, except that it waits until people have gone. */
	boolean isLeftForIt(ItemEntity item) {
		if (!item.isAlive() || !item.getItem().is(LEAVINGS) || !item.onGround() || item.hasPickUpDelay() || item.isInWater() || item.isPassenger()
				|| item.getDeltaMovement().horizontalDistanceSqr() > 1e-4 || !Seagull.wouldTake(item.getItem())
				|| !isActiveNow() || !isWithinHome(item.blockPosition())) {
			return false;
		}
		Player near = level().getNearestPlayer(item.getX(), item.getY(), item.getZ(), leftovers().alone(), EntitySelector.NO_SPECTATORS);
		return leftovers().isLeft(item.getAge(), near == null ? Double.MAX_VALUE : near.distanceTo(item)) && !StealFoodGoal.isCollected(level(), item);
	}

	void eatTogether(ItemStack piece) {
		ScavengeGoal.eat(this, piece);
		share(LEAVINGS_LAST);
	}

	private void share(int lasts) {
		Appetite fed = new Appetite(level().getGameTime() + lasts);
		setAppetite(fed);
		for (WildDog other : company(SHARES_WITHIN)) {
			other.setAppetite(fed);
			other.callOffHunt();
		}
	}

	/** One kill feeds them all. A second quarry, picked before the first fell, is let go. */
	private void callOffHunt() {
		if (getTarget() != null && prey() != null && getTarget().is(prey())) {
			setTarget(null);
		}
	}

	@Override
	public boolean killedEntity(ServerLevel level, LivingEntity entity, DamageSource source) {
		if (prey() != null && entity.is(prey())) {
			share(habits().diet().mealLasts());
		}
		return super.killedEntity(level, entity, source);
	}

	@Override
	protected void customServerAiStep(ServerLevel level) {
		super.customServerAiStep(level);
		if ((tickCount + getId()) % 10 == 0 && !isBaby() && getTarget() == null && isHungry() && isActiveNow()) {
			joinHunt();
		}
	}

	/** The one who found it asked whether it may be taken. */
	private void joinHunt() {
		for (WildDog other : company(HUNTS_WITH_WITHIN)) {
			LivingEntity quarry = other.getTarget();
			if (quarry != null && quarry.isAlive() && prey() != null && quarry.is(prey()) && !FairGame.isKept(quarry) && canAttack(quarry)) {
				setTarget(quarry);
				return;
			}
		}
	}

	// ---- The rest ----

	/** It lands on its feet. */
	@Override
	protected int calculateFallDamage(double distance, float modifier) {
		return super.calculateFallDamage(distance, modifier) - 3;
	}

	@Override
	public void aiStep() {
		super.aiStep();
		gestures.tick();
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.putLong("QuietUntil", quietUntil);
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);
		quietUntil = input.getLongOr("QuietUntil", 0);
	}
}
