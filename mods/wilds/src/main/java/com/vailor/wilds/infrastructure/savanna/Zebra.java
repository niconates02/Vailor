package com.vailor.wilds.infrastructure.savanna;

import com.vailor.wilds.domain.HerdMood;
import com.vailor.wilds.domain.animal.DailyRhythm;
import com.vailor.wilds.domain.animal.Habits;
import com.vailor.wilds.infrastructure.kit.AnimalType;
import com.vailor.wilds.infrastructure.kit.HerdAnimal;
import com.vailor.wilds.infrastructure.kit.HerdBond;
import com.vailor.wilds.infrastructure.kit.HerdLife;
import com.vailor.wilds.infrastructure.kit.WildAnimal;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/** Grazes with giraffes and trusts their eyes. Wild for good: nobody tames it, and nobody rides it. */
public class Zebra extends WildAnimal implements HerdAnimal {
	private static final double BOLDNESS = 0.3;
	private static final Habits HABITS = Habits.active(DailyRhythm.ALWAYS);
	private static final TagKey<Item> FOOD = AnimalType.itemTag("zebra_food");
	private static final SoundEvent BARK = AnimalType.sound("entity.zebra.bark");
	private static final SoundEvent HURT = AnimalType.sound("entity.zebra.hurt");
	private static final SoundEvent DEATH = AnimalType.sound("entity.zebra.death");

	/** Goals are made before the fields of this class are set. */
	private @Nullable HerdBond bond;

	public Zebra(EntityType<? extends Zebra> type, Level level) {
		super(type, level);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Animal.createAnimalAttributes().add(Attributes.MAX_HEALTH, 22).add(Attributes.MOVEMENT_SPEED, 0.32)
				.add(Attributes.STEP_HEIGHT, 1).add(Attributes.SAFE_FALL_DISTANCE, 6);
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

	/** Server only. */
	public HerdMood herdMood() {
		return bond().mood();
	}

	@Override
	protected void registerGoals() {
		super.registerGoals();
		goalSelector.addGoal(2, new HerdLife.Flee(this, bond(), 1.2, BARK));
		goalSelector.addGoal(7, new HerdLife.Watch(this, bond()));
		goalSelector.addGoal(8, new HerdLife.KeepTogether(this, bond(), 10, () -> null));
		goalSelector.addGoal(9, new WaterAvoidingRandomStrollGoal(this, 0.6));
		goalSelector.addGoal(10, new RandomLookAroundGoal(this));
	}

	@Override
	protected void customServerAiStep(ServerLevel level) {
		if (isTame() || isSaddled()) {
			setFree(level);
		}
		bond().tick(level);
		super.customServerAiStep(level);
	}

	/** Zebras could once be tamed and ridden. One from such a world goes back to the herd and leaves its saddle behind. */
	private void setFree(ServerLevel level) {
		ejectPassengers();
		spawnAtLocation(level, getItemBySlot(EquipmentSlot.SADDLE).copy());
		setItemSlot(EquipmentSlot.SADDLE, ItemStack.EMPTY);
		setTame(false, false);
		setOwnerReference(null);
		setOrderedToSit(false);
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
		AgeableMob foal = super.getBreedOffspring(level, partner);
		if (foal instanceof Zebra young) {
			young.bond().bornTo(this);
		}
		return foal;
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
		return bond().mood().isSilent() ? null : BARK;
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
		playSound(SoundEvents.HORSE_STEP, 0.15F, 1.1F);
	}
}
