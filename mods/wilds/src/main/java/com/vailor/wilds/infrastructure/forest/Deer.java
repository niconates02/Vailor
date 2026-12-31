package com.vailor.wilds.infrastructure.forest;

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
import java.util.Comparator;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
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
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * The herd bounds away with white tails up, but its fawns drop flat and lie still until it is over. At
 * dusk the stags lock antlers. Nobody is hurt, and now and then a piece breaks off.
 */
public class Deer extends WildAnimal implements HerdAnimal, Gestures.Owner {
	public static final int STAG = 0;
	public static final int DOE = 1;
	/** Those of the autumn woods. Their stags carry the largest antlers. */
	public static final int AUTUMN_STAG = 2;
	public static final int AUTUMN_DOE = 3;
	private static final double BOLDNESS = 0.15;
	private static final Habits HABITS = Habits.active(DailyRhythm.DAWN_AND_DUSK);
	private static final TagKey<Item> FOOD = AnimalType.itemTag("deer_food");
	/** Ticks until a stag has a loose piece of antler again: three days. */
	private static final int ANTLER_GROWS = 72000;
	/** A fawn found by someone this close gives up hiding and runs. */
	private static final double FOUND_WITHIN = 2;
	private static final SoundEvent BLEAT = AnimalType.sound("entity.deer.bleat");
	private static final SoundEvent SNORT = AnimalType.sound("entity.deer.snort");
	private static final SoundEvent CLACK = AnimalType.sound("entity.deer.clack");
	private static final SoundEvent HURT = AnimalType.sound("entity.deer.hurt");
	private static final SoundEvent DEATH = AnimalType.sound("entity.deer.death");
	/** Goals are made before the fields of this class are set. */
	private @Nullable HerdBond bond;
	private final Gestures gestures = new Gestures(this);
	private @Nullable Deer rival;
	private long sparsAgainAt;
	private long antlerAt;

	public Deer(EntityType<? extends Deer> type, Level level) {
		super(type, level);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Animal.createAnimalAttributes().add(Attributes.MAX_HEALTH, 14).add(Attributes.MOVEMENT_SPEED, 0.25)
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
		return Society.DEER;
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

	public boolean isStag() {
		return variant() == STAG || variant() == AUTUMN_STAG;
	}

	/** Whom it is locking antlers with. Server only. */
	public @Nullable Deer rival() {
		return rival;
	}

	@Override
	protected int chooseVariant(ServerLevelAccessor level, RandomSource random) {
		boolean stag = random.nextInt(3) == 0;
		if (Autumn.isAt(level, blockPosition())) {
			return stag ? AUTUMN_STAG : AUTUMN_DOE;
		}
		return stag ? STAG : DOE;
	}

	@Override
	protected void registerGoals() {
		super.registerGoals();
		goalSelector.addGoal(1, new HideGoal());
		goalSelector.addGoal(2, new HerdLife.Flee(this, bond(), 1.5, SNORT));
		goalSelector.addGoal(6, new SparGoal());
		goalSelector.addGoal(7, new HerdLife.Watch(this, bond()));
		goalSelector.addGoal(7, new RestGoal(this, 0.7, 6, (level, ground) -> level.isEmptyBlock(ground.above())
				&& level.getBlockState(ground).is(BlockTags.SUBSTRATE_OVERWORLD)));
		goalSelector.addGoal(8, new HerdLife.KeepTogether(this, bond(), 9, () -> null));
		goalSelector.addGoal(9, new HeadDownGoal(this, 160, 80,
				() -> bond().mood() == HerdMood.GRAZING && getBlockStateOn().is(BlockTags.SUBSTRATE_OVERWORLD), () -> { }));
		goalSelector.addGoal(10, new WaterAvoidingRandomStrollGoal(this, 0.7));
		goalSelector.addGoal(11, new RandomLookAroundGoal(this));
	}

	@Override
	protected void customServerAiStep(ServerLevel level) {
		bond().tick(level);
		super.customServerAiStep(level);
		// It does not run, it bounds.
		if (!isBaby() && bond().mood() == HerdMood.FLEEING && onGround() && !getNavigation().isDone() && (tickCount + getId()) % 12 == 0) {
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

	/** A fawn lies flat where it is while the others run. */
	private final class HideGoal extends Goal {
		private HideGoal() {
			setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
		}

		@Override
		public boolean canUse() {
			return isBaby() && !isTame() && !isInWater() && getLastHurtByMob() == null
					&& (bond().mood() == HerdMood.FLEEING || bond().mood() == HerdMood.WATCHING && isResting())
					&& level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(FOUND_WITHIN),
							e -> bond().threat() != null && e.getUUID().equals(bond().threat().source())).isEmpty();
		}

		@Override
		public void start() {
			getNavigation().stop();
			setResting(true);
		}

		@Override
		public void tick() {
			setResting(true);
		}

		@Override
		public void stop() {
			setResting(false);
		}
	}

	// ---- Stags ----

	private boolean isUpForIt() {
		return isStag() && !isBaby() && isAlive() && isActiveNow() && bond().mood() == HerdMood.GRAZING && !isInLove()
				&& level().getGameTime() >= sparsAgainAt;
	}

	/** Two stags push each other about, head to head. */
	private final class SparGoal extends Goal {
		private static final int EVERY = 600;
		private static final int LASTS = 220;
		private static final double NOTICES_WITHIN = 12;
		private static final double HEAD_TO_HEAD = 2.3;
		private int left;

		private SparGoal() {
			setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
		}

		@Override
		public boolean canUse() {
			if (!isUpForIt()) {
				return false;
			}
			if (rival != null) {
				return rival.rival == Deer.this && rival.isUpForIt();
			}
			if (getRandom().nextInt(reducedTickDelay(EVERY)) != 0) {
				return false;
			}
			Deer other = level().getEntitiesOfClass(Deer.class, getBoundingBox().inflate(NOTICES_WITHIN, 3, NOTICES_WITHIN),
							stag -> stag != Deer.this && stag.rival == null && stag.isUpForIt() && hasLineOfSight(stag))
					.stream().min(Comparator.comparingDouble(Deer.this::distanceToSqr)).orElse(null);
			if (other == null) {
				return false;
			}
			rival = other;
			other.rival = Deer.this;
			return true;
		}

		@Override
		public boolean canContinueToUse() {
			return left > 0 && isUpForIt() && rival != null && rival.isUpForIt() && rival.rival == Deer.this;
		}

		@Override
		public boolean requiresUpdateEveryTick() {
			return true;
		}

		@Override
		public void start() {
			left = LASTS;
		}

		@Override
		public void tick() {
			if (rival == null) {
				return;
			}
			getLookControl().setLookAt(rival, 30, 30);
			double distance = distanceTo(rival);
			if (distance > HEAD_TO_HEAD) {
				if (left % 10 == 0) {
					getNavigation().moveTo(rival, 1);
				}
				left--;
				return;
			}
			getNavigation().stop();
			Gestures.set(Deer.this, Gestures.THREAT, true);
			Vec3 to = rival.position().subtract(position());
			setYRot(Mth.rotLerp(0.3F, getYRot(), (float) Math.toDegrees(Mth.atan2(to.z, to.x)) - 90));
			yBodyRot = getYRot();
			left--;
			// One of the two keeps time: a clash, a shove one way, a shove back.
			if (getId() < rival.getId() && left % 30 == 0) {
				playSound(CLACK, 1, 0.9F + getRandom().nextFloat() * 0.2F);
				Vec3 middle = position().add(to.scale(0.5));
				((ServerLevel) level()).sendParticles(ParticleTypes.CRIT, middle.x, getEyeY() - 0.2, middle.z, 6, 0.2, 0.2, 0.2, 0.1);
				Vec3 shove = to.multiply(1, 0, 1).normalize().scale(left % 60 == 0 ? 0.22 : -0.22);
				addDeltaMovement(shove);
				rival.addDeltaMovement(shove);
			}
			if (left <= 0) {
				shedAntler();
			}
		}

		@Override
		public void stop() {
			Gestures.set(Deer.this, Gestures.THREAT, false);
			getNavigation().stop();
			sparsAgainAt = level().getGameTime() + 6000;
			if (rival != null && rival.rival == Deer.this) {
				rival.rival = null;
			}
			rival = null;
		}
	}

	private void shedAntler() {
		long now = level().getGameTime();
		if (now >= antlerAt && level() instanceof ServerLevel level) {
			antlerAt = now + ANTLER_GROWS;
			spawnAtLocation(level, Items.BONE);
		}
	}

	// ---- Family ----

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
		if (fawn instanceof Deer young) {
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
		output.putLong("AntlerAt", antlerAt);
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);
		bond().load(input);
		antlerAt = input.getLongOr("AntlerAt", 0);
	}

	@Override
	protected @Nullable SoundEvent getAmbientSound() {
		return isResting() || bond().mood().isSilent() ? null : BLEAT;
	}

	@Override
	public int getAmbientSoundInterval() {
		return 600;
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
		playSound(SoundEvents.GOAT_STEP, 0.12F, 0.9F);
	}
}
