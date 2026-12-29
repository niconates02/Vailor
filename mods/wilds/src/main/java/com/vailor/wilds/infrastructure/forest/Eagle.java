package com.vailor.wilds.infrastructure.forest;

import com.vailor.wilds.domain.animal.Chase;
import com.vailor.wilds.domain.animal.DailyRhythm;
import com.vailor.wilds.domain.animal.Diet;
import com.vailor.wilds.domain.animal.Habits;
import com.vailor.wilds.infrastructure.behaviour.SoaringAnimal;
import com.vailor.wilds.infrastructure.kit.AnimalType;
import com.vailor.wilds.infrastructure.kit.RestGoal;
import com.vailor.wilds.infrastructure.kit.SoarGoal;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Circles over the mountains, folds its wings, and comes down on a rabbit or a fish like a stone. */
public class Eagle extends SoaringAnimal {
	private static final Habits HABITS = Habits.active(DailyRhythm.BY_DAY).eating(Diet.hunter(12000, 1200, 2))
			.livingWithin(64).chasing(new Chase.Limits(300, 40, 300));
	private static final TagKey<Item> FOOD = AnimalType.itemTag("eagle_food");
	private static final TagKey<EntityType<?>> PREY = AnimalType.animalTag("eagle_prey");
	private static final SoundEvent CRY = AnimalType.sound("entity.eagle.cry");
	private static final SoundEvent HURT = AnimalType.sound("entity.eagle.hurt");
	private static final SoundEvent DEATH = AnimalType.sound("entity.eagle.death");

	public Eagle(EntityType<? extends Eagle> type, Level level) {
		super(type, level);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Animal.createAnimalAttributes().add(Attributes.MAX_HEALTH, 12).add(Attributes.MOVEMENT_SPEED, 0.2)
				.add(Attributes.FLYING_SPEED, 0.6).add(Attributes.ATTACK_DAMAGE, 6).add(Attributes.FOLLOW_RANGE, 24);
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

	/** On any firm ground under an open sky, rock and snow included. */
	static boolean onAMountain(EntityType<? extends Animal> type, ServerLevelAccessor level, EntitySpawnReason reason,
			BlockPos pos, RandomSource random) {
		return EntitySpawnReason.isSpawner(reason) || level.canSeeSky(pos) && level.getRawBrightness(pos, 0) > 8
				&& level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP);
	}

	@Override
	protected void registerGoals() {
		super.registerGoals();
		// A hunter, but not of anything its own size.
		goalSelector.addGoal(1, new PanicGoal(this, 1.6));
		goalSelector.addGoal(2, new AvoidEntityGoal<>(this, Player.class, 6, 1, 1.3,
				player -> onGround() && !player.isCrouching() && !player.isHolding(this::isFood)
						&& EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(player)));
		goalSelector.addGoal(3, new StoopGoal());
		goalSelector.addGoal(7, new RestGoal(this, 1, 12, (level, ground) -> level.isEmptyBlock(ground.above())
				&& level.getBlockState(ground).isFaceSturdy(level, ground, Direction.UP)));
		goalSelector.addGoal(8, new SoarGoal(this, 11, 14, 4, () -> null));
		goalSelector.addGoal(9, new WaterAvoidingRandomStrollGoal(this, 0.8));
		goalSelector.addGoal(10, new RandomLookAroundGoal(this));
	}

	/** Climbs above its quarry, then drops on it. */
	private final class StoopGoal extends Goal {
		private static final double FROM_ABOVE = 7;
		private static final double DIVES = 0.85;
		private static final double REACH = 1.6;
		private static final int CLIMBS_FOR = 80;
		private static final int DIVES_FOR = 40;
		private boolean diving;
		private int ticks;

		private StoopGoal() {
			setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
		}

		@Override
		public boolean canUse() {
			return !isBaby() && getTarget() != null && getTarget().isAlive();
		}

		@Override
		public boolean requiresUpdateEveryTick() {
			return true;
		}

		@Override
		public void start() {
			diving = false;
			ticks = 0;
			getNavigation().stop();
		}

		@Override
		public void tick() {
			LivingEntity quarry = getTarget();
			if (quarry == null) {
				return;
			}
			ticks++;
			getLookControl().setLookAt(quarry, 60, 90);
			if (!diving) {
				getMoveControl().setWantedPosition(quarry.getX(), quarry.getY() + FROM_ABOVE, quarry.getZ(), 1.3);
				boolean above = getY() > quarry.getY() + FROM_ABOVE - 2
						&& Mth.square(getX() - quarry.getX()) + Mth.square(getZ() - quarry.getZ()) < 16;
				if (above || ticks > CLIMBS_FOR) {
					diving = true;
					ticks = 0;
					playSound(CRY, 1.5F, 1.1F);
				}
				return;
			}
			Vec3 way = quarry.getBoundingBox().getCenter().subtract(position());
			setDeltaMovement(way.normalize().scale(DIVES));
			setYRot((float) Math.toDegrees(Mth.atan2(way.z, way.x)) - 90);
			if (way.length() < REACH + quarry.getBbWidth() / 2) {
				swingForAttack(InteractionHand.MAIN_HAND);
				doHurtTarget((ServerLevel) level(), quarry);
				pullUp();
			} else if (ticks > DIVES_FOR || isInWater()) {
				pullUp();
			}
		}

		private void pullUp() {
			setDeltaMovement(getDeltaMovement().multiply(0.6, 0, 0.6).add(0, 0.55, 0));
			diving = false;
			ticks = 0;
		}
	}

	@Override
	protected @Nullable SoundEvent getAmbientSound() {
		return isResting() ? null : CRY;
	}

	@Override
	public int getAmbientSoundInterval() {
		return 600;
	}

	@Override
	protected float getSoundVolume() {
		return onGround() ? 1 : 2.5F;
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
