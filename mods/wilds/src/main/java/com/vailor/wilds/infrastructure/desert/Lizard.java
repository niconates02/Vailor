package com.vailor.wilds.infrastructure.desert;

import com.vailor.wilds.domain.animal.DailyRhythm;
import com.vailor.wilds.domain.animal.Diet;
import com.vailor.wilds.domain.animal.Habits;
import com.vailor.wilds.domain.desert.LostTail;
import com.vailor.wilds.infrastructure.kit.AnimalType;
import com.vailor.wilds.infrastructure.kit.RestGoal;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Lies in the sun. Whoever grabs it is left holding a tail, once: the tail takes half a day to grow
 * back, and until then it has nothing to give away.
 */
public class Lizard extends SmallAnimal {
	/** Sand, olive, and a blue-green one with a dark collar. */
	public static final int SAND = 0;
	public static final int OLIVE = 1;
	public static final int COLLARED = 2;
	private static final Habits HABITS = Habits.active(DailyRhythm.BY_DAY).eating(Diet.hunter(12000, 1200, 0)).livingWithin(16);
	private static final TagKey<EntityType<?>> PREY = AnimalType.animalTag("lizard_prey");
	private static final EntityDataAccessor<Byte> DATA_TAIL = SynchedEntityData.defineId(Lizard.class, EntityDataSerializers.BYTE);
	private static final int GETS_AWAY_FOR = 20;
	private static final int FRIGHTENED_FOR = 200;
	private static final double FLEES_AT = 1.8;
	private static final SoundEvent SNAP = AnimalType.sound("entity.lizard.snap");
	private static final SoundEvent HURT = AnimalType.sound("entity.lizard.hurt");
	private static final SoundEvent DEATH = AnimalType.sound("entity.lizard.death");
	private static final long NEVER = -1;

	private long tailLostAt = NEVER;

	public Lizard(EntityType<? extends Lizard> type, Level level) {
		super(type, level);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Animal.createAnimalAttributes().add(Attributes.MAX_HEALTH, 4).add(Attributes.MOVEMENT_SPEED, 0.25)
				.add(Attributes.ATTACK_DAMAGE, 2).add(Attributes.FOLLOW_RANGE, 10);
	}

	@Override
	protected Habits habits() {
		return HABITS;
	}

	@Override
	protected TagKey<EntityType<?>> prey() {
		return PREY;
	}

	/** One of the colours of the place, mostly the usual one. */
	@Override
	protected int chooseVariant(ServerLevelAccessor level, RandomSource random) {
		var here = level.getBiome(blockPosition());
		int usual = here.is(BiomeTags.IS_BADLANDS) ? COLLARED : here.is(BiomeTags.IS_SAVANNA) ? OLIVE : SAND;
		return random.nextInt(4) == 0 ? random.nextInt(3) : usual;
	}

	@Override
	protected void registerGoals() {
		super.registerGoals();
		// Without its tail it wants to be well away, not just out of reach.
		goalSelector.addGoal(1, new AvoidEntityGoal<>(this, Player.class, 8, FLEES_AT, FLEES_AT, player -> isFrightened()
				&& EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(player)));
		goalSelector.addGoal(2, new AvoidEntityGoal<>(this, Player.class, 3.5F, 1.3, FLEES_AT, player -> !player.isCrouching()
				&& EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(player)));
		goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.5, false));
		goalSelector.addGoal(7, new RestGoal(this, 1, 8, (level, ground) -> level.isEmptyBlock(ground.above())
				&& level.getBlockState(ground).isFaceSturdy(level, ground, Direction.UP)));
		goalSelector.addGoal(8, new BaskGoal(this));
		goalSelector.addGoal(9, new WaterAvoidingRandomStrollGoal(this, 1));
	}

	// ---- The tail ----

	/** Lengths of tail it has, up to {@link LostTail#WHOLE}. */
	public int tail() {
		return entityData.get(DATA_TAIL);
	}

	/** Has only just lost its tail. */
	private boolean isFrightened() {
		return tailLostAt != NEVER && sinceLost() < FRIGHTENED_FOR;
	}

	private long sinceLost() {
		return tailLostAt == NEVER ? NEVER : level().getGameTime() - tailLostAt;
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
		if (source.getEntity() instanceof LivingEntity attacker && isAlive() && !isInvulnerableTo(level, source)) {
			long since = sinceLost();
			if (LostTail.canBeShed(since)) {
				shedTail(level, attacker);
				return false;
			}
			if (since < GETS_AWAY_FOR) {
				return false;
			}
		}
		return super.hurtServer(level, source, damage);
	}

	private void shedTail(ServerLevel level, LivingEntity attacker) {
		tailLostAt = level.getGameTime();
		entityData.set(DATA_TAIL, (byte) 0);
		spawnAtLocation(level, DesertFood.LIZARD_TAIL);
		playSound(SNAP);
		setTarget(null);
		setResting(false);
		if (attacker instanceof Mob hunter && hunter.getTarget() == this) {
			hunter.setTarget(null);
		}
		Vec3 away = DefaultRandomPos.getPosAway(this, 10, 3, attacker.position());
		if (away != null) {
			getNavigation().moveTo(away.x, away.y, away.z, FLEES_AT);
		}
	}

	@Override
	protected void customServerAiStep(ServerLevel level) {
		super.customServerAiStep(level);
		if (tailLostAt != NEVER && tickCount % 20 == 0) {
			growTail();
		}
	}

	private void growTail() {
		long since = sinceLost();
		entityData.set(DATA_TAIL, (byte) LostTail.length(since));
		if (LostTail.canBeShed(since)) {
			tailLostAt = NEVER;
		}
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder data) {
		super.defineSynchedData(data);
		data.define(DATA_TAIL, (byte) LostTail.WHOLE);
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.putLong("TailLostAt", tailLostAt);
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);
		tailLostAt = input.getLongOr("TailLostAt", NEVER);
		if (tailLostAt != NEVER) {
			growTail();
		}
	}

	// ---- Sounds ----

	@Override
	protected @Nullable SoundEvent getAmbientSound() {
		return null;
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
	}
}
