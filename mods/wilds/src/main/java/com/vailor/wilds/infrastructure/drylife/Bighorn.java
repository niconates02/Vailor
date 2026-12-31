package com.vailor.wilds.infrastructure.drylife;

import com.vailor.wilds.domain.HerdMood;
import com.vailor.wilds.domain.animal.ChargePattern;
import com.vailor.wilds.domain.animal.DailyRhythm;
import com.vailor.wilds.domain.animal.Habits;
import com.vailor.wilds.domain.drylife.Upland;
import com.vailor.wilds.infrastructure.behaviour.ChargeGoal;
import com.vailor.wilds.infrastructure.behaviour.Gestures;
import com.vailor.wilds.infrastructure.behaviour.HeadDownGoal;
import com.vailor.wilds.infrastructure.kit.AnimalGroup;
import com.vailor.wilds.infrastructure.kit.AnimalType;
import com.vailor.wilds.infrastructure.kit.HerdAnimal;
import com.vailor.wilds.infrastructure.kit.HerdBond;
import com.vailor.wilds.infrastructure.kit.HerdLife;
import com.vailor.wilds.infrastructure.kit.RestGoal;
import com.vailor.wilds.infrastructure.kit.WildAnimal;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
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
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/** Lives where others cannot follow: leaps from ledge to ledge, sleeps at the brink, and flees upwards. By day the rams knock heads. */
public class Bighorn extends WildAnimal implements HerdAnimal, Gestures.Owner {
	public static final int RAM = 0;
	public static final int EWE = 1;
	private static final double BOLDNESS = 0.3;
	private static final Habits HABITS = Habits.active(DailyRhythm.BY_DAY);
	private static final TagKey<Item> FOOD = AnimalType.itemTag("bighorn_food");
	/** Ticks it looks for a brink to sleep at before any ground will do. */
	private static final int CHOOSY_FOR = 600;
	private static final int DROPS = 6;
	private static final double STRUCK_FROM_WITHIN = 12;
	private static final SoundEvent BLEAT = AnimalType.sound("entity.bighorn.bleat");
	private static final SoundEvent SNORT = AnimalType.sound("entity.bighorn.snort");
	static final SoundEvent CLASH = AnimalType.sound("entity.bighorn.clash");
	private static final SoundEvent HURT = AnimalType.sound("entity.bighorn.hurt");
	private static final SoundEvent DEATH = AnimalType.sound("entity.bighorn.death");
	private final Gestures gestures = new Gestures(this);
	/** Goals are made before the fields of this class are set. */
	private @Nullable HerdBond bond;
	@Nullable Bighorn rival;
	long clashesAgainAt;
	private @Nullable ClashGoal clash;
	private boolean owesButt;
	private long tiredSince = -1;

	public Bighorn(EntityType<? extends Bighorn> type, Level level) {
		super(type, level);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Animal.createAnimalAttributes().add(Attributes.MAX_HEALTH, 16).add(Attributes.MOVEMENT_SPEED, 0.24)
				.add(Attributes.ATTACK_DAMAGE, 3).add(Attributes.ATTACK_KNOCKBACK, 1.2)
				.add(Attributes.STEP_HEIGHT, 1).add(Attributes.SAFE_FALL_DISTANCE, 10);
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
		return Society.BIGHORNS;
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

	public boolean isRam() {
		return variant() == RAM;
	}

	/** Whom it is clashing with. Server only. */
	public @Nullable Bighorn rival() {
		return rival;
	}

	@Override
	protected int chooseVariant(ServerLevelAccessor level, RandomSource random, AnimalGroup group) {
		return Upland.isRam(group.place()) ? RAM : EWE;
	}

	@Override
	protected void registerGoals() {
		super.registerGoals();
		goalSelector.addGoal(1, new ChargeGoal(this, new ChargePattern.Rules(16, 30, 20), 1.9, new ChargeGoal.Temper() {
			@Override
			public SoundEvent warning() {
				return SNORT;
			}

			@Override
			public void afterwards(LivingEntity target) {
				owesButt = false;
				setTarget(null);
			}
		}, () -> owesButt));
		goalSelector.addGoal(2, new LeapUpGoal(this));
		goalSelector.addGoal(3, new FleeUphillGoal(this, 1.6, SNORT));
		goalSelector.addGoal(6, clash());
		goalSelector.addGoal(7, new HerdLife.Watch(this, bond()));
		goalSelector.addGoal(7, new RestGoal(this, 0.8, 12, this::isPlaceToSleep));
		goalSelector.addGoal(8, new SeekHeightsGoal(this));
		goalSelector.addGoal(8, new HerdLife.KeepTogether(this, bond(), 9, () -> null));
		goalSelector.addGoal(9, new HeadDownGoal(this, 200, 80, () -> bond().mood() == HerdMood.GRAZING && onGround(), () -> { }));
		goalSelector.addGoal(10, new WaterAvoidingRandomStrollGoal(this, 0.8));
		goalSelector.addGoal(11, new RandomLookAroundGoal(this));
	}

	@Override
	protected void customServerAiStep(ServerLevel level) {
		bond().tick(level);
		super.customServerAiStep(level);
		if (isActiveNow()) {
			tiredSince = -1;
		} else if (tiredSince < 0) {
			tiredSince = level.getGameTime();
		}
	}

	// ---- High ground ----

	/** Wants to sleep and has not lain down yet. */
	boolean isLookingForBed() {
		return tiredSince >= 0 && !isResting() && level().getGameTime() - tiredSince < CHOOSY_FOR;
	}

	private boolean isPlaceToSleep(LevelReader level, BlockPos ground) {
		return isGoodGround(level, ground) && (isBrink(level, ground) || tiredSince >= 0 && level().getGameTime() - tiredSince >= CHOOSY_FOR);
	}

	/** Down a ledge it goes without a second look. */
	@Override
	public int getMaxFallDistance() {
		return DROPS;
	}

	static boolean isGoodGround(LevelReader level, BlockPos ground) {
		return level.isEmptyBlock(ground.above()) && level.isEmptyBlock(ground.above(2)) && level.getBlockState(ground).isFaceSturdy(level, ground, Direction.UP);
	}

	/** Solid ground that falls away two blocks or more close by, on at least one side. */
	static boolean isBrink(LevelReader level, BlockPos ground) {
		for (Direction side : Direction.Plane.HORIZONTAL) {
			BlockPos out = ground.relative(side, 2);
			if (level.isEmptyBlock(out) && level.isEmptyBlock(out.below()) && level.isEmptyBlock(out.above())) {
				return true;
			}
		}
		return false;
	}

	// ---- Blows ----

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
		boolean hurt = super.hurtServer(level, source, damage);
		if (hurt && isAlive() && source.getEntity() instanceof LivingEntity attacker && attacker != this) {
			bond().startle(level, attacker);
			if (isRam() && !isBaby() && !owesButt && distanceTo(attacker) < STRUCK_FROM_WITHIN && canAttack(attacker)) {
				owesButt = true;
				setTarget(attacker);
			}
		}
		return hurt;
	}

	/** One for one. */
	@Override
	public boolean doHurtTarget(ServerLevel level, Entity target) {
		owesButt = false;
		playSound(CLASH, 0.7F, 1.2F);
		return super.doHurtTarget(level, target);
	}

	@Override
	public void giveUp() {
		super.giveUp();
		owesButt = false;
	}

	/** Its herd takes it uphill from those that hurt it. Only fire and the like make it lose its head. */
	@Override
	protected boolean panicsFrom(DamageSource cause) {
		return cause.is(DamageTypeTags.PANIC_ENVIRONMENTAL_CAUSES);
	}

	/** The two of a clash keep one time. */
	ClashGoal clash() {
		if (clash == null) {
			clash = new ClashGoal(this);
		}
		return clash;
	}

	boolean isUpForClash() {
		return isRam() && !isBaby() && isAlive() && isActiveNow() && bond().mood() == HerdMood.GRAZING && !isInLove() && !isLeashed()
				&& !isInWater() && getTarget() == null && level().getGameTime() >= clashesAgainAt;
	}

	// ---- Family ----

	@Override
	public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
			EntitySpawnReason reason, @Nullable SpawnGroupData group) {
		AnimalGroup herd = group instanceof AnimalGroup known ? known : new AnimalGroup(0.25F);
		bond().joinWith(herd.id());
		SpawnGroupData result = super.finalizeSpawn(level, difficulty, reason, herd);
		if (group == null && !comesInHerds(reason)) {
			// One alone out of an egg is not always the first of a herd.
			setVariant(level.getRandom().nextInt(3) == 0 ? RAM : EWE);
		}
		return result;
	}

	private static boolean comesInHerds(EntitySpawnReason reason) {
		return reason == EntitySpawnReason.NATURAL || reason == EntitySpawnReason.CHUNK_GENERATION;
	}

	@Override
	public @Nullable AgeableMob getBreedOffspring(ServerLevel level, AgeableMob partner) {
		AgeableMob lamb = super.getBreedOffspring(level, partner);
		if (lamb instanceof Bighorn young) {
			young.setVariant(getRandom().nextInt(3) == 0 ? RAM : EWE);
			young.bond().bornTo(this);
		}
		return lamb;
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
		return isResting() || bond().mood().isSilent() ? null : BLEAT;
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
		playSound(SoundEvents.GOAT_STEP, 0.13F, 0.85F);
	}
}
