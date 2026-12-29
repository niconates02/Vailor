package com.vailor.wilds.infrastructure.savanna;

import com.vailor.wilds.domain.animal.Chase;
import com.vailor.wilds.domain.animal.DailyRhythm;
import com.vailor.wilds.domain.animal.Diet;
import com.vailor.wilds.domain.animal.Habits;
import com.vailor.wilds.infrastructure.behaviour.Gestures;
import com.vailor.wilds.infrastructure.behaviour.ScavengeGoal;
import com.vailor.wilds.infrastructure.kit.AnimalType;
import com.vailor.wilds.infrastructure.kit.Attacks;
import com.vailor.wilds.infrastructure.kit.StayWithKin;
import com.vailor.wilds.infrastructure.kit.WildAnimal;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Trails after lions, snatches a piece of what they killed, runs off with it and laughs. Yours is not safe either. */
public class Hyena extends WildAnimal implements Gestures.Owner {
	private static final DailyRhythm EVENING_AND_NIGHT = new DailyRhythm(List.of(new DailyRhythm.Hours(10500, 24000)));
	private static final Habits HABITS = Habits.active(EVENING_AND_NIGHT)
			.eating(Diet.hunter(30000, 2400, 3))
			.chasing(new Chase.Limits(300, 24, 60));
	private static final TagKey<EntityType<?>> PREY = AnimalType.animalTag("hyena_prey");
	private static final TagKey<Item> FOOD = AnimalType.itemTag("hyena_food");
	private static final TagKey<Item> STEALS = AnimalType.itemTag("scavenged_meat");
	/** Health at which a player looks like an easy meal. */
	private static final float WEAK = 8;
	private static final double FOLLOWS_WITHIN = 40;
	private static final double RESPECTFUL_DISTANCE = 11;

	private static final SoundEvent WHOOP = AnimalType.sound("entity.hyena.whoop");
	private static final SoundEvent LAUGH = AnimalType.sound("entity.hyena.laugh");
	private static final SoundEvent HURT = AnimalType.sound("entity.hyena.hurt");
	private static final SoundEvent DEATH = AnimalType.sound("entity.hyena.death");

	private final Gestures gestures = new Gestures(this);

	public Hyena(EntityType<? extends Hyena> type, Level level) {
		super(type, level);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Animal.createAnimalAttributes().add(Attributes.MAX_HEALTH, 18).add(Attributes.MOVEMENT_SPEED, 0.28)
				.add(Attributes.ATTACK_DAMAGE, 3).add(Attributes.FOLLOW_RANGE, 20).add(Attributes.STEP_HEIGHT, 1);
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
	protected TagKey<EntityType<?>> prey() {
		return PREY;
	}

	@Override
	public Gestures gestures() {
		return gestures;
	}

	@Override
	protected void registerGoals() {
		super.registerGoals();
		goalSelector.addGoal(2, new RunOffAndEatGoal());
		goalSelector.addGoal(3, new StalkGoal(this, 0.9, 1.5, 6, LAUGH));
		goalSelector.addGoal(4, new ScavengeGoal(this, STEALS, 1.4, this::snatch));
		goalSelector.addGoal(7, new FollowLionsGoal());
		goalSelector.addGoal(8, new StayWithKin(this, 7, 24));
		goalSelector.addGoal(9, new WaterAvoidingRandomStrollGoal(this, 0.8));
		goalSelector.addGoal(10, new RandomLookAroundGoal(this));
		targetSelector.addGoal(1, new HurtByTargetGoal(this, Lion.class));
		targetSelector.addGoal(2, Attacks.players(this, player -> isActiveNow() && player.getHealth() <= WEAK));
	}

	@Override
	public void setTarget(@Nullable LivingEntity target) {
		if (target == null || Pack.agrees(this, target)) {
			super.setTarget(target);
		}
	}

	private void snatch(ItemStack piece) {
		// Always falls if it dies: what it stole can be won back.
		setItemSlot(EquipmentSlot.MAINHAND, piece);
		setGuaranteedDrop(EquipmentSlot.MAINHAND);
		makeSound(LAUGH);
	}

	/** Carrying something it stole. */
	public boolean hasLoot() {
		return !getMainHandItem().isEmpty();
	}

	@Override
	public boolean killedEntity(ServerLevel level, LivingEntity entity, DamageSource source) {
		boolean result = super.killedEntity(level, entity, source);
		if (entity.is(PREY)) {
			Pack.shareMeal(this, level.getGameTime() + HABITS.diet().mealLasts());
		}
		return result;
	}

	/** With a stolen piece in its mouth it runs from lions and players, then eats. */
	private final class RunOffAndEatGoal extends Goal {
		private static final int RUNS_FOR = 100;
		private static final int CHEWS_FOR = 40;
		private int ticks;

		private RunOffAndEatGoal() {
			setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
		}

		@Override
		public boolean canUse() {
			return hasLoot();
		}

		@Override
		public boolean requiresUpdateEveryTick() {
			return true;
		}

		@Override
		public void start() {
			ticks = 0;
			setTarget(null);
		}

		@Override
		public void tick() {
			if (!hasLoot()) {
				return;
			}
			ticks++;
			if (ticks < RUNS_FOR) {
				if (getNavigation().isDone()) {
					LivingEntity owner = robbed();
					Vec3 away = owner == null ? DefaultRandomPos.getPos(Hyena.this, 14, 5)
							: DefaultRandomPos.getPosAway(Hyena.this, 16, 6, owner.position());
					if (away != null) {
						getNavigation().moveTo(away.x, away.y, away.z, 1.5);
					}
				}
				return;
			}
			getNavigation().stop();
			if (ticks % 10 == 0) {
				ScavengeGoal.eat(Hyena.this, getMainHandItem());
			}
			if (ticks >= RUNS_FOR + CHEWS_FOR) {
				setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
				heal(4);
				makeSound(LAUGH);
			}
		}

		private @Nullable LivingEntity robbed() {
			return level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(16, 6, 16),
					e -> e instanceof Lion || e instanceof Player).stream().min(Comparator.comparingDouble(Hyena.this::distanceToSqr)).orElse(null);
		}
	}

	/** Keeps the lions in sight, but not within a leap. */
	private final class FollowLionsGoal extends Goal {
		private @Nullable Lion lion;

		private FollowLionsGoal() {
			setFlags(EnumSet.of(Flag.MOVE));
		}

		@Override
		public boolean canUse() {
			if (!isActiveNow() || !isHungry() || isBaby() || getRandom().nextInt(reducedTickDelay(80)) != 0) {
				return false;
			}
			lion = level().getEntitiesOfClass(Lion.class, getBoundingBox().inflate(FOLLOWS_WITHIN, 12, FOLLOWS_WITHIN), LivingEntity::isAlive)
					.stream().min(Comparator.comparingDouble(Hyena.this::distanceToSqr)).orElse(null);
			return lion != null && Math.abs(distanceTo(lion) - RESPECTFUL_DISTANCE) > 3 && walk();
		}

		private boolean walk() {
			Vec3 aside = position().subtract(lion.position()).multiply(1, 0, 1);
			Vec3 to = lion.position().add((aside.lengthSqr() < 0.01 ? new Vec3(1, 0, 0) : aside.normalize()).scale(RESPECTFUL_DISTANCE));
			return getNavigation().moveTo(to.x, to.y, to.z, distanceTo(lion) < RESPECTFUL_DISTANCE ? 1.3 : 1);
		}

		@Override
		public boolean canContinueToUse() {
			return !getNavigation().isDone();
		}

		@Override
		public void stop() {
			lion = null;
			getNavigation().stop();
		}
	}

	@Override
	public void aiStep() {
		super.aiStep();
		gestures.tick();
	}

	@Override
	protected @Nullable SoundEvent getAmbientSound() {
		return isBaby() || !isActiveNow() ? null : random.nextInt(3) == 0 ? LAUGH : WHOOP;
	}

	@Override
	public int getAmbientSoundInterval() {
		return 500;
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
