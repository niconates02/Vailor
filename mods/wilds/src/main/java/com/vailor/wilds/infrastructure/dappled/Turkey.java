package com.vailor.wilds.infrastructure.dappled;

import com.vailor.wilds.domain.animal.DailyRhythm;
import com.vailor.wilds.domain.animal.Habits;
import com.vailor.wilds.infrastructure.behaviour.Gestures;
import com.vailor.wilds.infrastructure.behaviour.HeadDownGoal;
import com.vailor.wilds.infrastructure.kit.AnimalGroup;
import com.vailor.wilds.infrastructure.kit.AnimalType;
import com.vailor.wilds.infrastructure.kit.RestGoal;
import com.vailor.wilds.infrastructure.kit.StayWithKin;
import com.vailor.wilds.infrastructure.kit.WildAnimal;
import java.util.Comparator;
import java.util.EnumSet;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import org.jspecify.annotations.Nullable;

/** Scratches about in the leaves in a small flock. The tom opens his tail for the hens and at anybody who comes near. At night they all fly up into the trees. */
public class Turkey extends WildAnimal implements Gestures.Owner {
	public static final int TOM = 0;
	public static final int HEN = 1;
	private static final Habits HABITS = Habits.active(DailyRhythm.BY_DAY).livingWithin(40);
	private static final TagKey<Item> FOOD = AnimalType.itemTag("turkey_food");
	private static final double SHOWS_HENS_WITHIN = 8;
	private static final double WARNS_WITHIN = 5;
	private static final SoundEvent CLUCK = AnimalType.sound("entity.turkey.cluck");
	private static final SoundEvent GOBBLE = AnimalType.sound("entity.turkey.gobble");
	private static final SoundEvent HURT = AnimalType.sound("entity.turkey.hurt");
	private static final SoundEvent DEATH = AnimalType.sound("entity.turkey.death");
	private final Gestures gestures = new Gestures(this);

	public Turkey(EntityType<? extends Turkey> type, Level level) {
		super(type, level);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Animal.createAnimalAttributes().add(Attributes.MAX_HEALTH, 8).add(Attributes.MOVEMENT_SPEED, 0.24);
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
	public Gestures gestures() {
		return gestures;
	}

	/** One tom to a flock, and now and then a second. */
	@Override
	protected int chooseVariant(ServerLevelAccessor level, RandomSource random, AnimalGroup group) {
		return group.place() == 0 || random.nextInt(5) == 0 ? TOM : HEN;
	}

	public boolean isTom() {
		return variant() == TOM;
	}

	@Override
	protected void registerGoals() {
		super.registerGoals();
		goalSelector.addGoal(3, new ShowOff());
		goalSelector.addGoal(7, new TreetopGoal(this));
		goalSelector.addGoal(8, new RestGoal(this, 0.9, 6, (level, ground) -> isBaby() && level.isEmptyBlock(ground.above())
				&& level.getBlockState(ground).is(BlockTags.SUBSTRATE_OVERWORLD)));
		goalSelector.addGoal(9, new StayWithKin(this, 5, 24));
		goalSelector.addGoal(9, new HeadDownGoal(this, 120, 60, () -> isActiveNow() && getBlockStateOn().is(BlockTags.SUBSTRATE_OVERWORLD), () -> { }));
		goalSelector.addGoal(10, new WaterAvoidingRandomStrollGoal(this, 0.8));
		goalSelector.addGoal(11, new RandomLookAroundGoal(this));
	}

	/** Stands before whoever it is with his tail open. */
	private final class ShowOff extends Goal {
		private static final int FOR_HENS_EVERY = 500;
		private static final int WARNS_EVERY = 20;
		private static final int LASTS = 110;
		private @Nullable LivingEntity audience;
		private int left;

		private ShowOff() {
			setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
		}

		@Override
		public boolean canUse() {
			if (!isTom() || isBaby() || !isActiveNow() || !onGround()) {
				return false;
			}
			audience = null;
			if (getRandom().nextInt(reducedTickDelay(WARNS_EVERY)) == 0) {
				audience = level().getNearestPlayer(getX(), getY(), getZ(), WARNS_WITHIN,
						player -> EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(player) && !((Player) player).isHolding(Turkey.this::isFood));
			}
			if (audience == null && getRandom().nextInt(reducedTickDelay(FOR_HENS_EVERY)) == 0) {
				audience = level().getEntitiesOfClass(Turkey.class, getBoundingBox().inflate(SHOWS_HENS_WITHIN, 3, SHOWS_HENS_WITHIN),
						hen -> !hen.isTom() && !hen.isBaby()).stream().min(Comparator.comparingDouble(Turkey.this::distanceToSqr)).orElse(null);
			}
			return audience != null;
		}

		@Override
		public boolean canContinueToUse() {
			return left > 0 && hurtTime == 0 && audience != null && audience.isAlive();
		}

		@Override
		public void start() {
			left = adjustedTickDelay(LASTS);
			getNavigation().stop();
			Gestures.set(Turkey.this, Gestures.THREAT, true);
			makeSound(GOBBLE);
		}

		@Override
		public void tick() {
			left--;
			if (audience != null) {
				getLookControl().setLookAt(audience, 20, 30);
			}
		}

		@Override
		public void stop() {
			Gestures.set(Turkey.this, Gestures.THREAT, false);
			audience = null;
		}
	}

	/** Its wings are good for coming down. */
	@Override
	public boolean causeFallDamage(double distance, float modifier, DamageSource source) {
		return false;
	}

	@Override
	public void aiStep() {
		super.aiStep();
		gestures.tick();
		if (!onGround() && getDeltaMovement().y < 0 && !isInWater()) {
			setDeltaMovement(getDeltaMovement().multiply(1, 0.6, 1));
		}
	}

	@Override
	protected @Nullable SoundEvent getAmbientSound() {
		return isResting() ? null : isTom() && !isBaby() && random.nextInt(4) == 0 ? GOBBLE : CLUCK;
	}

	@Override
	public int getAmbientSoundInterval() {
		return 260;
	}

	@Override
	public float getVoicePitch() {
		return isBaby() ? super.getVoicePitch() * 1.4F : super.getVoicePitch();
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
