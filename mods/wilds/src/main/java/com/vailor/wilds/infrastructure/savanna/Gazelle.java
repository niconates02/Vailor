package com.vailor.wilds.infrastructure.savanna;

import com.vailor.wilds.domain.HerdMood;
import com.vailor.wilds.domain.animal.DailyRhythm;
import com.vailor.wilds.domain.animal.Habits;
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
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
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
 * Small, quick and never at ease. It grazes among zebras and giraffes for their eyes, and when the
 * alarm comes it leaves in high, stiff leaps.
 */
public class Gazelle extends WildAnimal implements HerdAnimal, Gestures.Owner {
	public static final int BUCK = 0;
	public static final int DOE = 1;
	private static final double BOLDNESS = 0.1;
	private static final Habits HABITS = Habits.active(DailyRhythm.ALWAYS);
	/** Ticks between two leaps of its flight. */
	private static final int LEAPS_EVERY = 10;
	private static final TagKey<Item> FOOD = AnimalType.itemTag("gazelle_food");
	private static final SoundEvent GRUNT = AnimalType.sound("entity.gazelle.grunt");
	private static final SoundEvent SNORT = AnimalType.sound("entity.gazelle.snort");
	private static final SoundEvent HURT = AnimalType.sound("entity.gazelle.hurt");
	private static final SoundEvent DEATH = AnimalType.sound("entity.gazelle.death");

	/** Goals are made before the fields of this class are set. */
	private @Nullable HerdBond bond;
	private final Gestures gestures = new Gestures(this);

	public Gazelle(EntityType<? extends Gazelle> type, Level level) {
		super(type, level);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Animal.createAnimalAttributes().add(Attributes.MAX_HEALTH, 10).add(Attributes.MOVEMENT_SPEED, 0.28)
				.add(Attributes.STEP_HEIGHT, 1).add(Attributes.SAFE_FALL_DISTANCE, 7);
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
	protected int chooseVariant(ServerLevelAccessor level, RandomSource random) {
		return random.nextInt(3) == 0 ? BUCK : DOE;
	}

	@Override
	protected void registerGoals() {
		super.registerGoals();
		goalSelector.addGoal(2, new HerdLife.Flee(this, bond(), 1.6, SNORT));
		goalSelector.addGoal(7, new HerdLife.Watch(this, bond()));
		goalSelector.addGoal(7, new RestGoal(this, 0.7, 6, (level, ground) -> level.isEmptyBlock(ground.above())
				&& level.getBlockState(ground).is(BlockTags.SUBSTRATE_OVERWORLD)));
		goalSelector.addGoal(8, new HerdLife.KeepTogether(this, bond(), 9, () -> null));
		goalSelector.addGoal(9, new HeadDownGoal(this, 120, 120,
				() -> herdMood() == HerdMood.GRAZING && getBlockStateOn().is(BlockTags.SUBSTRATE_OVERWORLD), () -> { }));
		goalSelector.addGoal(10, new WaterAvoidingRandomStrollGoal(this, 0.7));
		goalSelector.addGoal(11, new RandomLookAroundGoal(this));
	}

	@Override
	protected void customServerAiStep(ServerLevel level) {
		bond().tick(level);
		super.customServerAiStep(level);
		if (herdMood() == HerdMood.FLEEING && onGround() && !getNavigation().isDone() && (tickCount + getId()) % LEAPS_EVERY == 0) {
			getJumpControl().jump();
		}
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
		HerdBond.Company herd = group instanceof HerdBond.Company known ? known : new HerdBond.Company(0.25F);
		bond().joinWith(herd.herdId);
		return super.finalizeSpawn(level, difficulty, reason, herd);
	}

	@Override
	public @Nullable AgeableMob getBreedOffspring(ServerLevel level, AgeableMob partner) {
		AgeableMob fawn = super.getBreedOffspring(level, partner);
		if (fawn instanceof Gazelle young) {
			young.bond().bornTo(this);
		}
		return fawn;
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

	@Override
	protected void playStepSound(BlockPos pos, BlockState state) {
		playSound(SoundEvents.GOAT_STEP, 0.1F, 1.2F);
	}
}
