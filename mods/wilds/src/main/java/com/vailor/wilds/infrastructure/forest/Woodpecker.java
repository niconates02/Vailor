package com.vailor.wilds.infrastructure.forest;

import com.vailor.wilds.domain.animal.DailyRhythm;
import com.vailor.wilds.domain.animal.Habits;
import com.vailor.wilds.infrastructure.behaviour.Gestures;
import com.vailor.wilds.infrastructure.behaviour.SoaringAnimal;
import com.vailor.wilds.infrastructure.kit.AnimalType;
import com.vailor.wilds.infrastructure.kit.FlyAbout;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import org.jspecify.annotations.Nullable;

/** Clings to a trunk and drums on it. You hear it long before you see it. */
public class Woodpecker extends SoaringAnimal {
	public static final int SPOTTED = 0;
	public static final int GREEN = 1;
	private static final Habits HABITS = Habits.active(DailyRhythm.BY_DAY).livingWithin(40);
	private static final TagKey<Item> FOOD = AnimalType.itemTag("woodpecker_food");
	private static final SoundEvent DRUM = AnimalType.sound("entity.woodpecker.drum");
	private static final SoundEvent CALL = AnimalType.sound("entity.woodpecker.call");
	private static final SoundEvent HURT = AnimalType.sound("entity.woodpecker.hurt");
	private static final SoundEvent DEATH = AnimalType.sound("entity.woodpecker.death");

	public Woodpecker(EntityType<? extends Woodpecker> type, Level level) {
		super(type, level);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Animal.createAnimalAttributes().add(Attributes.MAX_HEALTH, 6).add(Attributes.FLYING_SPEED, 0.5)
				.add(Attributes.MOVEMENT_SPEED, 0.2);
	}

	@Override
	protected Habits habits() {
		return HABITS;
	}

	@Override
	protected TagKey<Item> food() {
		return FOOD;
	}

	@Override
	protected int chooseVariant(ServerLevelAccessor level, RandomSource random) {
		return random.nextInt(3) == 0 ? GREEN : SPOTTED;
	}

	@Override
	protected void registerGoals() {
		super.registerGoals();
		goalSelector.addGoal(3, new AvoidEntityGoal<>(this, Player.class, 5, 1, 1.3,
				player -> !player.isCrouching() && !player.isHolding(this::isFood) && EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(player)));
		goalSelector.addGoal(7, new DrumOnTrunk(this));
		goalSelector.addGoal(9, new FlyAbout(this, 1, 200, 12));
		goalSelector.addGoal(11, new RandomLookAroundGoal(this));
	}

	/** Holding on to a trunk. Known on both sides. */
	public boolean isClinging() {
		return hasPose(Gestures.HIGH) || isDrumming();
	}

	public boolean isDrumming() {
		return hasPose(Gestures.THREAT);
	}

	void drum() {
		Gestures.set(this, Gestures.THREAT, true);
		playSound(DRUM, 1.6F, 0.9F + random.nextFloat() * 0.2F);
	}

	void faceTrunk(Direction trunk) {
		setYRot(trunk.toYRot());
		yBodyRot = yHeadRot = getYRot();
	}

	/** Not the no-gravity flag: that one would be saved. */
	@Override
	protected double getDefaultGravity() {
		return isClinging() ? 0 : super.getDefaultGravity();
	}

	@Override
	protected @Nullable SoundEvent getAmbientSound() {
		return isActiveNow() ? CALL : null;
	}

	@Override
	public int getAmbientSoundInterval() {
		return 600;
	}

	@Override
	protected float getSoundVolume() {
		return 0.6F;
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return DEATH;
	}
}
