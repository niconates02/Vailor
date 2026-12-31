package com.vailor.wilds.infrastructure.ocean;

import com.vailor.wilds.domain.animal.DailyRhythm;
import com.vailor.wilds.domain.animal.Habits;
import com.vailor.wilds.infrastructure.kit.AnimalGroup;
import com.vailor.wilds.infrastructure.kit.AnimalType;
import com.vailor.wilds.infrastructure.kit.Locomotion;
import java.util.EnumSet;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.RandomSwimmingGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import org.jspecify.annotations.Nullable;

/** Glides over the shallows and lies in the sand with only its eyes showing. It stings whoever treads on it. */
public class Stingray extends SeaAnimal {
	private static final Habits HABITS = Habits.active(DailyRhythm.ALWAYS);
	private static final TagKey<Item> FOOD = AnimalType.itemTag("stingray_food");
	public static final int BLUE_SPOTTED = 0;
	public static final int GREY = 1;
	public static final int EAGLE = 2;
	private static final int POISONED_FOR = 100;
	private static final int STINGS_EVERY = 200;
	private static final SoundEvent STING = AnimalType.sound("entity.stingray.sting");

	private @Nullable DigInGoal lieLow;
	private long stungAt = -STINGS_EVERY;

	public Stingray(EntityType<? extends Stingray> type, Level level) {
		super(type, level);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Animal.createAnimalAttributes().add(Attributes.MAX_HEALTH, 10).add(Attributes.MOVEMENT_SPEED, 0.9)
				.add(Attributes.ATTACK_DAMAGE, 2);
	}

	/** Grey in cooler seas. In warm ones mostly blue-spotted, and now and then an eagle ray. */
	@Override
	protected int chooseVariant(ServerLevelAccessor level, RandomSource random, AnimalGroup group) {
		if (group.place() > 0) {
			return group.firstVariant();
		}
		return !level.getBiome(blockPosition()).is(Waters.WARM) ? GREY : random.nextInt(3) == 0 ? EAGLE : BLUE_SPOTTED;
	}

	@Override
	protected Habits habits() {
		return HABITS;
	}

	@Override
	protected Locomotion locomotion() {
		return Locomotion.SWIMMER;
	}

	@Override
	protected TagKey<Item> food() {
		return FOOD;
	}

	@Override
	protected void registerGoals() {
		super.registerGoals();
		lieLow = new DigInGoal(this, 600, 2400, 400);
		goalSelector.addGoal(7, lieLow);
		goalSelector.addGoal(8, new SettleOnSandGoal());
		goalSelector.addGoal(9, new RandomSwimmingGoal(this, 1, 10));
	}

	@Override
	protected void customServerAiStep(ServerLevel level) {
		super.customServerAiStep(level);
		if (stance() != Stance.BURIED || isBaby() || level.getGameTime() < stungAt + STINGS_EVERY
				|| level.getDifficulty() == Difficulty.PEACEFUL) {
			return;
		}
		// Shuffling the feet warns it, as anyone who wades in warm water knows. Here that is sneaking.
		for (Player player : level.getEntitiesOfClass(Player.class, getBoundingBox().inflate(0, 0.1, 0),
				p -> !p.isCreative() && !p.isSpectator() && !p.isShiftKeyDown())) {
			if (doHurtTarget(level, player)) {
				stungAt = level.getGameTime();
				player.addEffect(new MobEffectInstance(MobEffects.POISON, POISONED_FOR), this);
				swingForAttack(InteractionHand.MAIN_HAND);
				playSound(STING, 0.8F, 1);
				if (lieLow != null) {
					lieLow.comeOut();
				}
				return;
			}
		}
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return SoundEvents.COD_HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return SoundEvents.COD_DEATH;
	}

	/** Glides down to sand, now and then. */
	private final class SettleOnSandGoal extends Goal {
		private static final int ONE_IN = 200;
		private static final int DEEPEST = 10;
		private static final int LONGEST = 200;
		private int ticks;

		SettleOnSandGoal() {
			setFlags(EnumSet.of(Flag.MOVE));
		}

		@Override
		public boolean canUse() {
			if (random.nextInt(reducedTickDelay(ONE_IN)) != 0 || !isInWater()) {
				return false;
			}
			var at = blockPosition().mutable();
			for (int i = 0; i < DEEPEST && Waters.isWater(level(), at); i++) {
				at.move(0, -1, 0);
			}
			return level().getBlockState(at).is(BlockTags.SAND);
		}

		@Override
		public boolean canContinueToUse() {
			return ticks < LONGEST && isInWater() && !onGround();
		}

		@Override
		public boolean requiresUpdateEveryTick() {
			return true;
		}

		@Override
		public void start() {
			ticks = 0;
			getNavigation().stop();
		}

		@Override
		public void tick() {
			ticks++;
			setDeltaMovement(getDeltaMovement().multiply(0.95, 0, 0.95).add(0, -0.08, 0));
		}
	}
}
