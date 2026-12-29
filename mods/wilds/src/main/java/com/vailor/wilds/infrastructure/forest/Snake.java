package com.vailor.wilds.infrastructure.forest;

import com.vailor.wilds.domain.animal.DailyRhythm;
import com.vailor.wilds.domain.animal.Habits;
import com.vailor.wilds.infrastructure.behaviour.Gestures;
import com.vailor.wilds.infrastructure.kit.AnimalType;
import com.vailor.wilds.infrastructure.kit.Noticing;
import com.vailor.wilds.infrastructure.kit.RestGoal;
import com.vailor.wilds.infrastructure.kit.WildAnimal;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/**
 * Two kinds that are easily confused at a glance. The green grass snake rolls over and plays dead. The
 * adder, with the zigzag down its back, coils up and hisses, and bites whoever takes no notice.
 */
public class Snake extends WildAnimal implements Gestures.Owner {
	public static final int GRASS_SNAKE = 0;
	public static final int ADDER = 1;
	private static final Habits HABITS = Habits.active(DailyRhythm.BY_DAY);
	private static final TagKey<Item> FOOD = AnimalType.itemTag("snake_food");
	private static final double MINDS_WITHIN = 2.5;
	private static final double BITES_WITHIN = 2;
	/** Ticks of hissing before it bites. */
	private static final int HISSES_FOR = 45;
	/** Vanilla poison stops at half a heart, so the venom itself never kills. */
	private static final int VENOM_FOR = 100;
	private static final int PLAYS_DEAD_FOR = 120;
	private static final int CALM_FOR = 300;
	private static final SoundEvent HISS = AnimalType.sound("entity.snake.hiss");
	private static final SoundEvent HURT = AnimalType.sound("entity.snake.hurt");
	private static final SoundEvent DEATH = AnimalType.sound("entity.snake.death");
	private final Gestures gestures = new Gestures(this);
	private int calmUntil;

	public Snake(EntityType<? extends Snake> type, Level level) {
		super(type, level);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Animal.createAnimalAttributes().add(Attributes.MAX_HEALTH, 6).add(Attributes.MOVEMENT_SPEED, 0.22)
				.add(Attributes.ATTACK_DAMAGE, 2).add(Attributes.STEP_HEIGHT, 1);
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

	public boolean isAdder() {
		return variant() == ADDER;
	}

	@Override
	protected int chooseVariant(ServerLevelAccessor level, RandomSource random) {
		return random.nextInt(3) == 0 ? ADDER : GRASS_SNAKE;
	}

	@Override
	protected void registerGoals() {
		super.registerGoals();
		goalSelector.addGoal(0, new PlayDead());
		goalSelector.addGoal(1, new HissAndBite());
		goalSelector.addGoal(2, new AvoidEntityGoal<>(this, Player.class, 5, 1.2, 1.6,
				player -> !player.isCrouching() && !player.isHolding(this::isFood) && EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(player)));
		goalSelector.addGoal(7, new RestGoal(this, 0.8, 8, (level, ground) -> level.isEmptyBlock(ground.above())
				&& level.getBlockState(ground).isFaceSturdy(level, ground, Direction.UP)));
		goalSelector.addGoal(9, new WaterAvoidingRandomStrollGoal(this, 0.8));
		goalSelector.addGoal(10, new RandomLookAroundGoal(this));
	}

	private @Nullable Player someoneTooClose(double within) {
		return level().getNearestPlayer(getX(), getY(), getZ(), within, e -> EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(e)
				&& e instanceof Player player && !player.isCrouching() && !player.isHolding(this::isFood) && hasLineOfSight(player)
				&& Noticing.notices(this, player, within));
	}

	/** Belly up, tongue out. Works on most things that eat snakes. */
	private final class PlayDead extends Goal {
		private int left;

		private PlayDead() {
			setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
		}

		@Override
		public boolean canUse() {
			return !isAdder() && tickCount >= calmUntil && !isInWater() && someoneTooClose(MINDS_WITHIN) != null;
		}

		@Override
		public boolean canContinueToUse() {
			return left > 0 && !isInWater() && !isOnFire();
		}

		@Override
		public void start() {
			left = adjustedTickDelay(PLAYS_DEAD_FOR);
			getNavigation().stop();
			setResting(false);
			Gestures.set(Snake.this, Gestures.HIGH, true);
		}

		@Override
		public void tick() {
			left--;
		}

		@Override
		public void stop() {
			calmUntil = tickCount + CALM_FOR;
			Gestures.set(Snake.this, Gestures.HIGH, false);
		}
	}

	private final class HissAndBite extends Goal {
		private @Nullable Player player;
		private int hissed;
		private boolean done;

		private HissAndBite() {
			setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
		}

		@Override
		public boolean canUse() {
			if (!isAdder() || isBaby() || tickCount < calmUntil || level().getDifficulty() == Difficulty.PEACEFUL) {
				return false;
			}
			player = someoneTooClose(MINDS_WITHIN);
			return player != null;
		}

		@Override
		public boolean canContinueToUse() {
			return !done && player != null && player.isAlive() && distanceTo(player) < MINDS_WITHIN + 1;
		}

		@Override
		public boolean requiresUpdateEveryTick() {
			return true;
		}

		@Override
		public void start() {
			hissed = 0;
			done = false;
			getNavigation().stop();
			setResting(false);
			playSound(HISS, 1, 1);
			Gestures.set(Snake.this, Gestures.THREAT, true);
		}

		@Override
		public void tick() {
			if (player == null || done) {
				return;
			}
			getNavigation().stop();
			getLookControl().setLookAt(player, 30, 60);
			hissed++;
			if (hissed >= HISSES_FOR && distanceTo(player) < BITES_WITHIN) {
				swingForAttack(InteractionHand.MAIN_HAND);
				if (doHurtTarget((ServerLevel) level(), player)) {
					player.addEffect(new MobEffectInstance(MobEffects.POISON, VENOM_FOR), Snake.this);
				}
				done = true;
				calmUntil = tickCount + CALM_FOR;
			}
		}

		@Override
		public void stop() {
			Gestures.set(Snake.this, Gestures.THREAT, false);
			player = null;
		}
	}

	@Override
	public void aiStep() {
		super.aiStep();
		gestures.tick();
	}

	@Override
	protected @Nullable SoundEvent getAmbientSound() {
		return null;
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return DEATH;
	}

	@Override
	protected void playStepSound(BlockPos pos, BlockState state) {
	}
}
