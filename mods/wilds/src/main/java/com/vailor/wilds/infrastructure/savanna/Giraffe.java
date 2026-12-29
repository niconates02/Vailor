package com.vailor.wilds.infrastructure.savanna;

import com.vailor.wilds.domain.HerdMood;
import com.vailor.wilds.domain.animal.DailyRhythm;
import com.vailor.wilds.domain.animal.Habits;
import com.vailor.wilds.infrastructure.behaviour.Footing;
import com.vailor.wilds.infrastructure.behaviour.Gestures;
import com.vailor.wilds.infrastructure.kit.AnimalType;
import com.vailor.wilds.infrastructure.kit.HerdAnimal;
import com.vailor.wilds.infrastructure.kit.HerdBond;
import com.vailor.wilds.infrastructure.kit.HerdLife;
import com.vailor.wilds.infrastructure.kit.WildAnimal;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/** The lookout of the plains. It sees hunters twice as far as any zebra, and when it runs, everyone runs. */
public class Giraffe extends WildAnimal implements HerdAnimal, Gestures.Owner {
	private static final double SEES = 38;
	private static final double BOLDNESS = 0.3;
	private static final Habits HABITS = Habits.active(DailyRhythm.ALWAYS);
	private static final TagKey<Item> FOOD = AnimalType.itemTag("giraffe_food");
	private static final SoundEvent SNORT = AnimalType.sound("entity.giraffe.snort");
	private static final SoundEvent HUM = AnimalType.sound("entity.giraffe.hum");
	private static final SoundEvent HURT = AnimalType.sound("entity.giraffe.hurt");
	private static final SoundEvent DEATH = AnimalType.sound("entity.giraffe.death");

	/** Goals are made before the fields of this class are set. */
	private @Nullable HerdBond bond;
	private final Gestures gestures = new Gestures(this);

	public Giraffe(EntityType<? extends Giraffe> type, Level level) {
		super(type, level);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Animal.createAnimalAttributes().add(Attributes.MAX_HEALTH, 34).add(Attributes.MOVEMENT_SPEED, 0.28)
				.add(Attributes.STEP_HEIGHT, 1.1).add(Attributes.SAFE_FALL_DISTANCE, 5).add(Attributes.KNOCKBACK_RESISTANCE, 0.4);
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
	public Society society() {
		return Society.GRAZERS;
	}

	@Override
	public double lookout() {
		return SEES;
	}

	@Override
	public HerdBond bond() {
		if (bond == null) {
			bond = new HerdBond(this, BOLDNESS);
		}
		return bond;
	}

	@Override
	public Gestures gestures() {
		return gestures;
	}

	@Override
	protected void registerGoals() {
		super.registerGoals();
		goalSelector.addGoal(2, new HerdLife.Flee(this, bond(), 1.35, SNORT));
		goalSelector.addGoal(7, new HerdLife.Watch(this, bond()));
		goalSelector.addGoal(8, new HerdLife.KeepTogether(this, bond(), 12, () -> null));
		goalSelector.addGoal(8, new BrowseGoal());
		goalSelector.addGoal(9, new WaterAvoidingRandomStrollGoal(this, 0.7));
		goalSelector.addGoal(10, new RandomLookAroundGoal(this));
	}

	/** Stretches up to a treetop and nibbles, which leaves the leaves where they are. */
	private final class BrowseGoal extends Goal {
		private static final int REACH = 4;
		private @Nullable BlockPos leaves;
		private int left;

		private BrowseGoal() {
			setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
		}

		@Override
		public boolean canUse() {
			if (bond().mood() != HerdMood.GRAZING || isBaby() || getRandom().nextInt(reducedTickDelay(100)) != 0) {
				return false;
			}
			BlockPos head = blockPosition().above(4);
			// Nearest first.
			for (BlockPos pos : BlockPos.withinClippedManhattan(head, 9, 2, 9)) {
				if (level().getBlockState(pos).is(BlockTags.LEAVES)) {
					leaves = pos.immutable();
					return true;
				}
			}
			return false;
		}

		@Override
		public void start() {
			left = 260;
			getNavigation().moveTo(leaves.getX() + 0.5, getY(), leaves.getZ() + 0.5, 0.8);
		}

		@Override
		public boolean canContinueToUse() {
			return left > 0 && bond().mood() == HerdMood.GRAZING && level().getBlockState(leaves).is(BlockTags.LEAVES)
					&& (isInReach() || !getNavigation().isDone());
		}

		private boolean isInReach() {
			double x = leaves.getX() + 0.5 - getX();
			double z = leaves.getZ() + 0.5 - getZ();
			return x * x + z * z < REACH * REACH;
		}

		@Override
		public boolean requiresUpdateEveryTick() {
			return true;
		}

		@Override
		public void tick() {
			left--;
			boolean eating = isInReach() && getNavigation().isDone();
			Gestures.set(Giraffe.this, Gestures.HIGH, eating);
			if (eating) {
				getLookControl().setLookAt(leaves.getX() + 0.5, leaves.getY() + 0.5, leaves.getZ() + 0.5);
				if (left % 30 == 0) {
					playSound(SoundEvents.HORSE_EAT, 0.6F, 0.8F);
					((ServerLevel) level()).sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, level().getBlockState(leaves)),
							leaves.getX() + 0.5, leaves.getY(), leaves.getZ() + 0.5, 6, 0.2, 0.1, 0.2, 0.02);
				}
			}
		}

		@Override
		public void stop() {
			Gestures.set(Giraffe.this, Gestures.HIGH, false);
			getNavigation().stop();
		}
	}

	@Override
	protected void customServerAiStep(ServerLevel level) {
		bond().tick(level);
		super.customServerAiStep(level);
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
		boolean hurt = super.hurtServer(level, source, damage);
		if (hurt && source.getEntity() instanceof LivingEntity attacker && attacker != this) {
			bond().startle(level, attacker);
		}
		return hurt;
	}

	@Override
	public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
			EntitySpawnReason reason, @Nullable SpawnGroupData group) {
		HerdBond.Company herd = group instanceof HerdBond.Company known ? known : new HerdBond.Company(0.2F);
		bond().joinWith(herd.herdId);
		return super.finalizeSpawn(level, difficulty, reason, herd);
	}

	@Override
	public @Nullable AgeableMob getBreedOffspring(ServerLevel level, AgeableMob partner) {
		AgeableMob calf = super.getBreedOffspring(level, partner);
		if (calf instanceof Giraffe young) {
			young.bond().bornTo(this);
		}
		return calf;
	}

	@Override
	public void aiStep() {
		super.aiStep();
		gestures.tick();
	}

	@Override
	protected void checkFallDamage(boolean onGround, BlockState onState, BlockPos pos) {
		Footing.land(this, onGround, () -> super.checkFallDamage(onGround, onState, pos));
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		super.addAdditionalSaveData(output);
		bond().save(output);
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);
		bond().load(input);
	}

	@Override
	protected @Nullable SoundEvent getAmbientSound() {
		return bond().mood().isSilent() ? null : HUM;
	}

	@Override
	public int getAmbientSoundInterval() {
		return 900;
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
		playSound(SoundEvents.HORSE_STEP, 0.2F, 0.7F);
	}
}
