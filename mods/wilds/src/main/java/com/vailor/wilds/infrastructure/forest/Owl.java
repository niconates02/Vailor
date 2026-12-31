package com.vailor.wilds.infrastructure.forest;

import com.vailor.wilds.domain.animal.DailyRhythm;
import com.vailor.wilds.domain.animal.Diet;
import com.vailor.wilds.domain.animal.Habits;
import com.vailor.wilds.domain.animal.Trust;
import com.vailor.wilds.infrastructure.kit.AnimalType;
import com.vailor.wilds.infrastructure.kit.FlyAbout;
import com.vailor.wilds.infrastructure.kit.RestGoal;
import com.vailor.wilds.infrastructure.pets.FlyingPet;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Phantom;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import org.jspecify.annotations.Nullable;

/**
 * Hunts vermin by night and sleeps in a tree by day. A tame one keeps its owner's place free of
 * silverfish and the like, and no phantom dares to dive on somebody with an owl.
 */
public class Owl extends FlyingPet {
	public static final int AUTUMN = 2;
	private static final Habits HABITS = Habits.active(DailyRhythm.BY_NIGHT).eating(Diet.hunter(6000, 600, 0))
			.livingWithin(40).wonBy(new Trust.Rules(4, 2));
	private static final TagKey<Item> FOOD = AnimalType.itemTag("owl_food");
	private static final TagKey<EntityType<?>> PESTS = AnimalType.animalTag("owl_prey");
	private static final double SCARES_PHANTOMS_WITHIN = 24;
	private static final double GUARDS_WITHIN = 14;
	private static final SoundEvent HOOT = AnimalType.sound("entity.owl.hoot");
	private static final SoundEvent HURT = AnimalType.sound("entity.owl.hurt");
	private static final SoundEvent DEATH = AnimalType.sound("entity.owl.death");

	public Owl(EntityType<? extends Owl> type, Level level) {
		super(type, level);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Animal.createAnimalAttributes().add(Attributes.MAX_HEALTH, 10).add(Attributes.FLYING_SPEED, 0.6)
				.add(Attributes.MOVEMENT_SPEED, 0.2).add(Attributes.ATTACK_DAMAGE, 4);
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
		return PESTS;
	}

	/** Brown, snowy, or rusty in the autumn woods. */
	@Override
	protected int chooseVariant(ServerLevelAccessor level, RandomSource random) {
		if (Autumn.isAt(level, blockPosition())) {
			return AUTUMN;
		}
		return level.getBiome(blockPosition()).value().coldEnoughToSnow(blockPosition(), level.getSeaLevel()) ? 1 : 0;
	}

	@Override
	protected void registerGoals() {
		super.registerGoals();
		goalSelector.addGoal(1, new PanicGoal(this, 1.5) {
			@Override
			protected boolean shouldPanic() {
				return getTarget() == null && super.shouldPanic();
			}
		});
		goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.4, true) {
			@Override
			public boolean canUse() {
				return !isOrderedToSit() && super.canUse();
			}
		});
		goalSelector.addGoal(7, new RestGoal(this, 1, 16, (level, ground) -> level.isEmptyBlock(ground.above())
				&& (level.getBlockState(ground).is(BlockTags.LEAVES) || level.getBlockState(ground).is(BlockTags.LOGS)
						|| level.getBlockState(ground).isFaceSturdy(level, ground, Direction.UP))));
		goalSelector.addGoal(9, new FlyAbout(this, 1, 200, 12));
		goalSelector.addGoal(11, new LookAtPlayerGoal(this, Player.class, 8));
		goalSelector.addGoal(11, new RandomLookAroundGoal(this));
		targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Mob.class, 20, true, false,
				(target, level) -> isTame() && !isOrderedToSit() && !isBaby() && target.is(PESTS)
						&& getOwner() != null && getOwner().distanceTo(target) < GUARDS_WITHIN));
	}

	/** Told to stay home, it leaves alone what is out of its range, and gives up what flees from there. */
	@Override
	public boolean canAttack(LivingEntity target) {
		return super.canAttack(target) && (!isTame() || isWithinHome(target.blockPosition()));
	}

	@Override
	protected void customServerAiStep(ServerLevel level) {
		super.customServerAiStep(level);
		if (tickCount % 10 == 0 && isTame() && getOwner() != null && distanceTo(getOwner()) < GUARDS_WITHIN) {
			keepPhantomsOff(level, getOwner());
		}
	}

	/** Phantoms that have picked this person out think better of it. */
	static void keepPhantomsOff(ServerLevel level, LivingEntity owner) {
		level.getEntitiesOfClass(Phantom.class, owner.getBoundingBox().inflate(SCARES_PHANTOMS_WITHIN, 64, SCARES_PHANTOMS_WITHIN),
				phantom -> phantom.getTarget() == owner).forEach(phantom -> phantom.setTarget(null));
	}

	@Override
	protected @Nullable SoundEvent getAmbientSound() {
		return isActiveNow() ? HOOT : null;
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
