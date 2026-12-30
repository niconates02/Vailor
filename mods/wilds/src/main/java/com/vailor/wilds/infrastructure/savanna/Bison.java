package com.vailor.wilds.infrastructure.savanna;

import com.vailor.wilds.domain.HerdMood;
import com.vailor.wilds.domain.Threat;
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
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntitySelector;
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
 * Slow and heavy, and never alone. Let it graze and it takes no notice of you. Strike one and it runs you
 * down while the others stampede; come too near a calf and one of the grown ones steps forward, paws and charges.
 */
public class Bison extends WildAnimal implements HerdAnimal, Gestures.Owner {
	public static final int BROWN = 0;
	public static final int DARK = 1;
	public static final int WHITE = 2;
	/** Of so many, one is white. */
	static final int ONE_WHITE_IN = 100;
	/** Bold enough to stand by its calves. */
	private static final double BOLDNESS = 0.7;
	private static final Habits HABITS = Habits.active(DailyRhythm.ALWAYS).chasing(new Chase.Limits(300, 24, 60));
	private static final ChargePattern.Rules CHARGE = new ChargePattern.Rules(35, 40, 40);
	private static final double CHARGE_SPEED = 2;
	/** From farther off than this nobody steps forward. */
	private static final double FACES_WITHIN = 14;
	private static final TagKey<Item> FOOD = AnimalType.itemTag("bison_food");
	private static final SoundEvent GRUNT = AnimalType.sound("entity.bison.grunt");
	private static final SoundEvent SNORT = AnimalType.sound("entity.bison.snort");
	private static final SoundEvent HURT = AnimalType.sound("entity.bison.hurt");
	private static final SoundEvent DEATH = AnimalType.sound("entity.bison.death");

	/** Goals are made before the fields of this class are set. */
	private @Nullable HerdBond bond;
	private final Gestures gestures = new Gestures(this);

	public Bison(EntityType<? extends Bison> type, Level level) {
		super(type, level);
		xpReward = 4;
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Animal.createAnimalAttributes().add(Attributes.MAX_HEALTH, 36).add(Attributes.MOVEMENT_SPEED, 0.22)
				.add(Attributes.STEP_HEIGHT, 1).add(Attributes.ATTACK_DAMAGE, 7).add(Attributes.ATTACK_KNOCKBACK, 2)
				.add(Attributes.KNOCKBACK_RESISTANCE, 0.7);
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
		return Society.BISON;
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
		return random.nextInt(ONE_WHITE_IN) == 0 ? WHITE : random.nextInt(3) == 0 ? DARK : BROWN;
	}

	@Override
	protected boolean panicsFrom(DamageSource cause) {
		return isBaby() || cause.is(DamageTypeTags.PANIC_ENVIRONMENTAL_CAUSES);
	}

	@Override
	protected void registerGoals() {
		super.registerGoals();
		goalSelector.addGoal(2, new ChargeGoal(this, CHARGE, CHARGE_SPEED, new Temper(), () -> !isBaby()));
		goalSelector.addGoal(3, new HerdLife.Flee(this, bond(), 1.7, SNORT));
		goalSelector.addGoal(7, new HerdLife.Watch(this, bond()));
		goalSelector.addGoal(7, new RestGoal(this, 0.7, 6, (level, ground) -> level.isEmptyBlock(ground.above())
				&& level.getBlockState(ground).is(BlockTags.SUBSTRATE_OVERWORLD)));
		goalSelector.addGoal(8, new HerdLife.KeepTogether(this, bond(), 8, () -> null));
		goalSelector.addGoal(9, new HeadDownGoal(this, 120, 120,
				() -> herdMood() == HerdMood.GRAZING && getBlockStateOn().is(BlockTags.SUBSTRATE_OVERWORLD), () -> { }));
		goalSelector.addGoal(10, new WaterAvoidingRandomStrollGoal(this, 0.7));
		goalSelector.addGoal(11, new RandomLookAroundGoal(this));
	}

	/** One charge settles it. Whoever has been told once and still stands there is told again after a while. */
	private final class Temper implements ChargeGoal.Temper {
		@Override
		public SoundEvent warning() {
			return SNORT;
		}

		/** Backing off while it paws the ground is all it asked for, unless you struck it. */
		@Override
		public boolean stillMeansIt(LivingEntity target) {
			return getLastHurtByMob() == target || distanceTo(target) < FACES_WITHIN;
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
		if (tickCount % 10 == 0 && !isBaby() && getTarget() == null && !isCalm() && herdMood() == HerdMood.DEFENDING) {
			faceDanger(level);
		}
		super.customServerAiStep(level);
	}

	/** Whoever stands nearest to the danger steps forward, one at a time. */
	private void faceDanger(ServerLevel level) {
		Threat threat = bond().threat();
		if (threat == null || !(level.getEntity(threat.source()) instanceof LivingEntity danger) || !danger.isAlive()
				|| !EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(danger) || distanceTo(danger) > FACES_WITHIN) {
			return;
		}
		boolean first = level.getEntitiesOfClass(Bison.class, danger.getBoundingBox().inflate(FACES_WITHIN),
				kin -> kin != this && !kin.isBaby() && kin.isAlive()
						&& (kin.getTarget() == danger || !kin.isCalm() && kin.distanceToSqr(danger) < distanceToSqr(danger))).isEmpty();
		if (first) {
			setTarget(danger);
		}
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
		boolean hurt = super.hurtServer(level, source, damage);
		if (hurt && source.getEntity() instanceof LivingEntity attacker && attacker != this) {
			bond().startle(level, attacker);
			if (!isBaby() && isAlive() && getTarget() == null && canAttack(attacker)) {
				setTarget(attacker);
			}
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
		AgeableMob calf = super.getBreedOffspring(level, partner);
		if (calf instanceof Bison young) {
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
		playSound(SoundEvents.RAVAGER_STEP, 0.12F, 1.1F);
	}
}
