package com.vailor.encore.infrastructure.vulture;

import com.vailor.encore.domain.animal.Appetite;
import com.vailor.encore.domain.animal.Daytime;
import com.vailor.encore.infrastructure.AnimalSounds;
import com.vailor.encore.infrastructure.animal.Places;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Circles in the sky above whatever is dying or has just died, then comes down to clean up. Over a
 * dead player's things it stays up, day and night, for as long as they lie there, and takes none.
 */
public final class Vulture extends Animal {
	private static final int HOME = 64;
	private static final double SEES = 48;
	/** From this far away it comes to watch over a player's things. */
	private static final double SEES_BELONGINGS = 96;
	private static final int LOOKS_EVERY = 40;

	private Appetite appetite = new Appetite(0);
	private @Nullable Vec3 trouble;
	private @Nullable Vec3 belongings;
	private float spread;
	private float spreadBefore;

	public Vulture(EntityType<? extends Vulture> type, Level level) {
		super(type, level);
		moveControl = new FlyingMoveControl<>(this, 10, false);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return createAnimalAttributes().add(Attributes.MAX_HEALTH, 10).add(Attributes.MOVEMENT_SPEED, 0.2).add(Attributes.FLYING_SPEED, 0.5);
	}

	/** On sand, bare clay or grass under the open sky. */
	public static boolean canSpawn(EntityType<Vulture> type, ServerLevelAccessor level, EntitySpawnReason reason, BlockPos pos, RandomSource random) {
		BlockState ground = level.getBlockState(pos.below());
		return checkAnimalSpawnRules(type, level, reason, pos, random)
				|| (ground.is(BlockTags.SAND) || ground.is(BlockTags.TERRACOTTA)) && level.canSeeSky(pos);
	}

	@Override
	protected void registerGoals() {
		goalSelector.addGoal(0, new FloatGoal(this));
		goalSelector.addGoal(1, new PanicGoal(this, 1.6));
		goalSelector.addGoal(3, new AvoidEntityGoal<>(this, Player.class, 5, 1, 1.2,
				player -> onGround() && EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(player)));
		goalSelector.addGoal(4, new CleanUpGoal(this));
		goalSelector.addGoal(6, new CircleGoal(this));
		goalSelector.addGoal(8, new MoveTowardsRestrictionGoal(this, 1));
		goalSelector.addGoal(9, new WaterAvoidingRandomStrollGoal(this, 0.8));
		goalSelector.addGoal(10, new RandomLookAroundGoal(this));
	}

	// ---- What it sees ----

	/** What it circles over, if anything. Server only. */
	public @Nullable Vec3 trouble() {
		return trouble;
	}

	/** Where a player's things lie that it watches over. Server only. */
	public @Nullable Vec3 belongings() {
		return belongings;
	}

	/** It has no night's rest while it keeps watch. */
	boolean isAwake() {
		return belongings != null || Daytime.isAwake(level().getDefaultClockTime());
	}

	@Nullable Vec3 findTrouble() {
		trouble = belongings != null ? belongings : Troubles.nearest((ServerLevel) level(), position(), SEES);
		return trouble;
	}

	@Override
	protected void customServerAiStep(ServerLevel level) {
		if ((tickCount + getId()) % LOOKS_EVERY == 0) {
			belongings = isBaby() ? null : Troubles.nearestBelongings(level, position(), SEES_BELONGINGS);
		}
		Places.settle(this, HOME);
		super.customServerAiStep(level);
		// Sinks on spread wings rather than falls.
		if (!isNoGravity() && !onGround() && getDeltaMovement().y < 0) {
			setDeltaMovement(getDeltaMovement().multiply(1, 0.6, 1));
		}
	}

	// ---- Food ----

	/** Nobody feeds it by hand. It finds its own. */
	@Override
	public boolean isFood(ItemStack stack) {
		return false;
	}

	boolean isHungry() {
		return appetite.isHungry(level().getGameTime());
	}

	public void setAppetite(Appetite appetite) {
		this.appetite = appetite;
	}

	// ---- Flying ----

	@Override
	protected PathNavigation createNavigation(Level level) {
		FlyingPathNavigation navigation = new FlyingPathNavigation(this, level);
		navigation.setCanOpenDoors(false);
		navigation.setCanFloat(true);
		return navigation;
	}

	@Override
	protected boolean omnidirectionalAirMover() {
		return true;
	}

	@Override
	protected void checkFallDamage(boolean onGround, BlockState onState, BlockPos pos) {
		resetFallDistance();
	}

	@Override
	public void aiStep() {
		super.aiStep();
		boolean aloft = !onGround() && !isPassenger() && !isInWater();
		spreadBefore = spread;
		spread = Math.clamp(spread + (aloft ? 0.25F : -0.2F), 0F, 1F);
	}

	/** 0 with folded wings, 1 in full flight. */
	public float spread(float partialTick) {
		return Mth.lerp(partialTick, spreadBefore, spread);
	}

	// ---- The rest ----

	@Override
	public @Nullable AgeableMob getBreedOffspring(ServerLevel level, AgeableMob partner) {
		return null;
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.putLong("HungryAt", appetite.hungryAt());
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);
		appetite = new Appetite(input.getLongOr("HungryAt", 0));
	}

	@Override
	protected @Nullable SoundEvent getAmbientSound() {
		return onGround() ? AnimalSounds.VULTURE_HISS : null;
	}

	@Override
	public int getAmbientSoundInterval() {
		return 500;
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return AnimalSounds.VULTURE_HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return AnimalSounds.VULTURE_DEATH;
	}
}
