package com.vailor.wilds.infrastructure.savanna;

import com.vailor.wilds.domain.HerdMood;
import com.vailor.wilds.domain.animal.ChargePattern;
import com.vailor.wilds.domain.animal.Chase;
import com.vailor.wilds.domain.animal.DailyRhythm;
import com.vailor.wilds.domain.animal.Habits;
import com.vailor.wilds.infrastructure.behaviour.ChargeGoal;
import com.vailor.wilds.infrastructure.behaviour.Gestures;
import com.vailor.wilds.infrastructure.behaviour.HeadDownGoal;
import com.vailor.wilds.infrastructure.kit.AnimalType;
import com.vailor.wilds.infrastructure.kit.HerdAnimal;
import com.vailor.wilds.infrastructure.kit.HerdBond;
import com.vailor.wilds.infrastructure.kit.HerdLife;
import com.vailor.wilds.infrastructure.kit.RestGoal;
import com.vailor.wilds.infrastructure.kit.WildAnimal;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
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

/**
 * Kneels to eat, and runs with its tail straight up so that the piglets can follow it. It would always
 * rather run, but strike one that has piglets beside it and it comes at you once, tusks first.
 */
public class Warthog extends WildAnimal implements HerdAnimal, Gestures.Owner {
	private static final double BOLDNESS = 0.25;
	private static final Habits HABITS = Habits.active(DailyRhythm.ALWAYS).chasing(new Chase.Limits(300, 24, 60));
	private static final ChargePattern.Rules CHARGE = new ChargePattern.Rules(24, 30, 40);
	private static final double CHARGE_SPEED = 2.1;
	/** How near its piglets have to be for it to stand up for them. */
	private static final double GUARDS_YOUNG_WITHIN = 8;
	private static final TagKey<Item> FOOD = AnimalType.itemTag("warthog_food");
	private static final SoundEvent GRUNT = AnimalType.sound("entity.warthog.grunt");
	private static final SoundEvent SNORT = AnimalType.sound("entity.warthog.snort");
	private static final SoundEvent HURT = AnimalType.sound("entity.warthog.hurt");
	private static final SoundEvent DEATH = AnimalType.sound("entity.warthog.death");

	/** Goals are made before the fields of this class are set. */
	private @Nullable HerdBond bond;
	private final Gestures gestures = new Gestures(this);

	public Warthog(EntityType<? extends Warthog> type, Level level) {
		super(type, level);
		xpReward = 3;
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Animal.createAnimalAttributes().add(Attributes.MAX_HEALTH, 14).add(Attributes.MOVEMENT_SPEED, 0.25)
				.add(Attributes.STEP_HEIGHT, 1).add(Attributes.ATTACK_DAMAGE, 4).add(Attributes.ATTACK_KNOCKBACK, 1);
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
		return Society.WARTHOGS;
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

	/** Server only. */
	public HerdMood herdMood() {
		return bond().mood();
	}

	@Override
	protected boolean panicsFrom(DamageSource cause) {
		return getTarget() == null || cause.is(DamageTypeTags.PANIC_ENVIRONMENTAL_CAUSES);
	}

	@Override
	protected void registerGoals() {
		super.registerGoals();
		goalSelector.addGoal(2, new ChargeGoal(this, CHARGE, CHARGE_SPEED, new Temper(), () -> !isBaby()));
		goalSelector.addGoal(3, new HerdLife.Flee(this, bond(), 1.6, SNORT));
		goalSelector.addGoal(7, new HerdLife.Watch(this, bond()));
		goalSelector.addGoal(7, new RestGoal(this, 0.7, 6, (level, ground) -> level.isEmptyBlock(ground.above())
				&& level.getBlockState(ground).is(BlockTags.SUBSTRATE_OVERWORLD)));
		goalSelector.addGoal(8, new HerdLife.KeepTogether(this, bond(), 6, () -> null));
		goalSelector.addGoal(9, new HeadDownGoal(this, 140, 130,
				() -> herdMood() == HerdMood.GRAZING && getBlockStateOn().is(BlockTags.SUBSTRATE_OVERWORLD), () -> { }));
		goalSelector.addGoal(10, new WaterAvoidingRandomStrollGoal(this, 0.7));
		goalSelector.addGoal(11, new RandomLookAroundGoal(this));
	}

	/** One run settles it, and then it takes its piglets elsewhere. */
	private final class Temper implements ChargeGoal.Temper {
		@Override
		public SoundEvent warning() {
			return SNORT;
		}

		@Override
		public void afterwards(LivingEntity target) {
			setLastHurtByMob(null);
			giveUp();
		}
	}

	@Override
	protected void customServerAiStep(ServerLevel level) {
		bond().tick(level);
		super.customServerAiStep(level);
	}

	private boolean hasPigletsNear() {
		return !level().getEntitiesOfClass(Warthog.class, getBoundingBox().inflate(GUARDS_YOUNG_WITHIN),
				young -> young.isBaby() && young.isAlive()).isEmpty();
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
		boolean hurt = super.hurtServer(level, source, damage);
		if (hurt && source.getEntity() instanceof LivingEntity attacker && attacker != this) {
			bond().startle(level, attacker);
			if (!isBaby() && isAlive() && getTarget() == null && canAttack(attacker) && hasPigletsNear()) {
				setTarget(attacker);
			}
		}
		return hurt;
	}

	@Override
	public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
			EntitySpawnReason reason, @Nullable SpawnGroupData group) {
		HerdBond.Company herd = group instanceof HerdBond.Company known ? known : new HerdBond.Company(0.4F);
		bond().joinWith(herd.herdId);
		return super.finalizeSpawn(level, difficulty, reason, herd);
	}

	@Override
	public @Nullable AgeableMob getBreedOffspring(ServerLevel level, AgeableMob partner) {
		AgeableMob piglet = super.getBreedOffspring(level, partner);
		if (piglet instanceof Warthog young) {
			young.bond().bornTo(this);
		}
		return piglet;
	}

	@Override
	public void aiStep() {
		super.aiStep();
		gestures.tick();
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
		return isResting() || herdMood().isSilent() ? null : GRUNT;
	}

	@Override
	public int getAmbientSoundInterval() {
		return 300;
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
		playSound(SoundEvents.PIG_STEP.value(), 0.15F, 0.9F);
	}
}
