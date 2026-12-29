package com.vailor.wilds.infrastructure.pets.home;

import com.vailor.wilds.infrastructure.kit.AnimalType;
import com.vailor.wilds.infrastructure.kit.RestGoal;
import com.vailor.wilds.infrastructure.kit.WildAnimal;
import com.vailor.wilds.infrastructure.pets.Posing;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/** What the smaller pets of house and garden have in common: a voice, a posture of their own, and shy ways. */
public abstract class HomePet extends WildAnimal implements Posing {
	private static final EntityDataAccessor<Boolean> POSING =
			SynchedEntityData.defineId(HomePet.class, EntityDataSerializers.BOOLEAN);

	record Voice(SoundEvent call, SoundEvent hurt, SoundEvent death, int every) {
		static Voice of(String animal, String call, int every) {
			return new Voice(AnimalType.sound("entity." + animal + "." + call), AnimalType.sound("entity." + animal + ".hurt"),
					AnimalType.sound("entity." + animal + ".death"), every);
		}
	}

	protected HomePet(EntityType<? extends HomePet> type, Level level) {
		super(type, level);
	}

	/** Answer with a constant. */
	abstract Voice voice();

	/** Blocks from which a wild one runs from people who do not creep or offer food. 0 for never. */
	protected float shyWithin() {
		return 6;
	}

	@Override
	protected void registerGoals() {
		super.registerGoals();
		if (shyWithin() > 0) {
			goalSelector.addGoal(3, new AvoidEntityGoal<>(this, Player.class, shyWithin(), 1.1, 1.5, player -> !isTame()
					&& !player.isCrouching() && !player.isHolding(this::isFood) && EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(player)));
		}
		goalSelector.addGoal(7, new RestGoal(this, 1, 10, (level, ground) -> level.isEmptyBlock(ground.above())
				&& level.getBlockState(ground).isFaceSturdy(level, ground, Direction.UP)));
		goalSelector.addGoal(9, new WaterAvoidingRandomStrollGoal(this, 1));
		goalSelector.addGoal(10, new LookAtPlayerGoal(this, Player.class, 6));
		goalSelector.addGoal(11, new RandomLookAroundGoal(this));
	}

	@Override
	public boolean isPosing() {
		return entityData.get(POSING);
	}

	void pose(boolean on) {
		entityData.set(POSING, on);
	}

	void call() {
		makeSound(voice().call());
	}

	@Override
	protected @Nullable SoundEvent getAmbientSound() {
		return isResting() ? null : voice().call();
	}

	@Override
	public int getAmbientSoundInterval() {
		return voice().every();
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return voice().hurt();
	}

	@Override
	protected SoundEvent getDeathSound() {
		return voice().death();
	}

	@Override
	protected void playStepSound(BlockPos pos, BlockState state) {
		playSound(SoundEvents.WOLF_STEP, 0.05F, 1.6F);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder data) {
		super.defineSynchedData(data);
		data.define(POSING, false);
	}
}
