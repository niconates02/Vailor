package com.vailor.wilds.infrastructure.savanna;

import com.mojang.serialization.Codec;
import com.vailor.wilds.domain.Herd;
import com.vailor.wilds.domain.HerdMood;
import com.vailor.wilds.domain.Threat;
import com.vailor.wilds.domain.animal.ChargePattern;
import com.vailor.wilds.domain.animal.Chase;
import com.vailor.wilds.domain.animal.DailyRhythm;
import com.vailor.wilds.domain.animal.Habits;
import com.vailor.wilds.domain.animal.Trust;
import com.vailor.wilds.domain.savanna.Grudges;
import com.vailor.wilds.infrastructure.behaviour.ChargeGoal;
import com.vailor.wilds.infrastructure.behaviour.Footing;
import com.vailor.wilds.infrastructure.behaviour.Gestures;
import com.vailor.wilds.infrastructure.kit.AnimalType;
import com.vailor.wilds.infrastructure.kit.HerdAnimal;
import com.vailor.wilds.infrastructure.kit.HerdBond;
import com.vailor.wilds.infrastructure.kit.HerdLife;
import com.vailor.wilds.infrastructure.kit.MixedHerds;
import com.vailor.wilds.infrastructure.kit.Noticing;
import com.vailor.wilds.infrastructure.kit.Refusals;
import com.vailor.wilds.infrastructure.kit.Spawning;
import com.vailor.wilds.infrastructure.mounts.LeafPusher;
import com.vailor.wilds.infrastructure.mounts.PackAnimal;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.MoveToBlockGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Lives in a family led by its matriarch. Stands between its young and whoever comes near, first with
 * a bluff, and never forgets who hurt one of them. Fills its trunk where there is water and sprays it
 * over friends who burn. Tame, it carries a rider and a chest and walks straight through treetops.
 */
public class Elephant extends PackAnimal implements HerdAnimal, Gestures.Owner {
	/** Look 1 is the matriarch: bigger, with torn ears and longer tusks. */
	private static final int MATRIARCH = 1;
	private static final double MATRIARCH_SCALE = 1.1;
	private static final double BOLDNESS = 0.75;
	private static final Habits HABITS = Habits.active(DailyRhythm.ALWAYS)
			.chasing(new Chase.Limits(500, 24, 60))
			.wonBy(new Trust.Rules(9, 3));
	private static final ChargePattern.Rules CHARGE = new ChargePattern.Rules(30, 50, 40);
	private static final double CHARGE_SPEED = 1.9;
	private static final TagKey<Item> FOOD = AnimalType.itemTag("elephant_food");

	private static final double SHARES_GRUDGES_WITHIN = 24;
	private static final double RECOGNISES_WITHIN = 14;
	private static final double GUARDS_YOUNG_WITHIN = 4;
	private static final double LETS_GO_BEYOND = 13;
	private static final double SPRAYS_WITHIN = 8;
	private static final Codec<Map<UUID, Long>> GRUDGE_CODEC = Codec.unboundedMap(UUIDUtil.STRING_CODEC, Codec.LONG);

	private static final SoundEvent RUMBLE = AnimalType.sound("entity.elephant.rumble");
	private static final SoundEvent TRUMPET = AnimalType.sound("entity.elephant.trumpet");
	private static final SoundEvent HURT = AnimalType.sound("entity.elephant.hurt");
	private static final SoundEvent DEATH = AnimalType.sound("entity.elephant.death");

	/** Goals are made before the fields of this class are set, so they are reached through methods. */
	private @Nullable HerdBond bond;
	private final Gestures gestures = new Gestures(this);
	private Grudges grudges = new Grudges(Map.of());
	private boolean trunkFull;
	private boolean bluffed;

	private final Refusals refusals = new Refusals();

	public Elephant(EntityType<? extends Elephant> type, Level level) {
		super(type, level);
		xpReward = 10;
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Animal.createAnimalAttributes().add(Attributes.MAX_HEALTH, 60).add(Attributes.ARMOR, 4)
				.add(Attributes.MOVEMENT_SPEED, 0.2).add(Attributes.STEP_HEIGHT, 1.1).add(Attributes.ATTACK_DAMAGE, 8)
				.add(Attributes.ATTACK_KNOCKBACK, 2).add(Attributes.KNOCKBACK_RESISTANCE, 1).add(Attributes.SAFE_FALL_DISTANCE, 4);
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
	public float babyScale() {
		return 0.45F;
	}

	@Override
	public Society society() {
		return Society.ELEPHANTS;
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
		// It stands its ground, so only fire and the like make it run.
		goalSelector.removeAllGoals(goal -> goal instanceof PanicGoal);
		goalSelector.addGoal(1, new PanicGoal(this, 1.5, DamageTypeTags.PANIC_ENVIRONMENTAL_CAUSES));
		goalSelector.addGoal(2, new SprayGoal());
		goalSelector.addGoal(3, new ChargeGoal(this, CHARGE, CHARGE_SPEED, new Temper(), () -> !isBaby()));
		goalSelector.addGoal(4, new HerdLife.Flee(this, bond(), 1.4, TRUMPET));
		goalSelector.addGoal(7, new HerdLife.Watch(this, bond()));
		goalSelector.addGoal(7, new HerdLife.KeepTogether(this, bond(), 8, this::matriarch));
		goalSelector.addGoal(8, new DrinkGoal());
		goalSelector.addGoal(9, new WaterAvoidingRandomStrollGoal(this, 0.8));
		goalSelector.addGoal(10, new RandomLookAroundGoal(this));
		targetSelector.addGoal(1, new HurtByTargetGoal(this));
	}

	private final class Temper implements ChargeGoal.Temper {
		@Override
		public SoundEvent warning() {
			return TRUMPET;
		}

		/** The first charge at someone who has done nothing yet is only a warning. */
		@Override
		public boolean isBluffing(LivingEntity target) {
			boolean bluff = target instanceof Player && !bluffed && !holdsAgainst(target) && getLastHurtByMob() != target;
			bluffed = true;
			return bluff;
		}

		@Override
		public void afterwards(LivingEntity target) {
			if (distanceTo(target) > LETS_GO_BEYOND || target instanceof Player && !holdsAgainst(target) && !threatensYoung(target)) {
				bluffed = false;
				giveUp();
			}
		}
	}

	// ---- The family ----

	@Override
	protected void customServerAiStep(ServerLevel level) {
		bond().tick(level);
		if (isTame()) {
			if (getControllingPassenger() instanceof Player rider) {
				LeafPusher.push(level, this, getForward().scale(rider.zza), refusals);
			}
		} else {
			if (tickCount % 10 == 0 && !isBaby() && getTarget() == null) {
				setTarget(chooseTarget(level));
			}
			if (tickCount % 200 == 0) {
				succeed(level);
			}
		}
		if (!isVehicle() && !isBaby() && horizontalCollision && !getNavigation().isDone()) {
			LeafPusher.push(level, this, getForward(), refusals);
		}
		super.customServerAiStep(level);
	}

	private @Nullable LivingEntity chooseTarget(ServerLevel level) {
		Threat threat = bond().threat();
		if (bond().mood() == HerdMood.DEFENDING && threat != null && level.getEntity(threat.source()) instanceof LivingEntity danger
				&& danger.isAlive() && !(danger instanceof Player)) {
			return danger;
		}
		for (Player player : level.getEntitiesOfClass(Player.class, getBoundingBox().inflate(RECOGNISES_WITHIN),
				EntitySelector.NO_CREATIVE_OR_SPECTATOR)) {
			if (Noticing.overlooks(this, player, RECOGNISES_WITHIN)) {
				continue;
			}
			if (holdsAgainst(player) && getSensing().hasLineOfSight(player)) {
				return player;
			}
			if (!isCalm() && !player.isHolding(this::isFood) && threatensYoung(player)) {
				return player;
			}
		}
		return null;
	}

	private boolean threatensYoung(LivingEntity someone) {
		return level().getEntitiesOfClass(Elephant.class, someone.getBoundingBox().inflate(GUARDS_YOUNG_WITHIN),
				e -> e.isBaby() && e.isAlive() && !e.isTame()).stream().anyMatch(calf -> distanceTo(calf) < RECOGNISES_WITHIN);
	}

	public boolean holdsAgainst(LivingEntity someone) {
		return grudges.holdsAgainst(someone.getUUID(), level().getGameTime());
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
		boolean hurt = super.hurtServer(level, source, damage);
		if (hurt && source.getEntity() instanceof LivingEntity attacker && !isTame() && attacker != this) {
			bond().startle(level, attacker);
			if (attacker instanceof Player) {
				for (Elephant kin : level.getEntitiesOfClass(Elephant.class, getBoundingBox().inflate(SHARES_GRUDGES_WITHIN))) {
					if (!kin.isTame()) {
						kin.grudges.remember(attacker.getUUID(), level.getGameTime());
						kin.trust().betray(attacker.getUUID());
					}
				}
			}
		}
		return hurt;
	}

	/** It takes nothing from the hand that hurt its family. */
	@Override
	public InteractionResult mobInteract(Player player, InteractionHand hand) {
		if (!isTame() && !level().isClientSide() && isFood(player.getItemInHand(hand)) && holdsAgainst(player)) {
			level().broadcastEntityEvent(this, (byte) 6);
			return InteractionResult.CONSUME;
		}
		return super.mobInteract(player, hand);
	}

	public boolean isMatriarch() {
		return variant() == MATRIARCH;
	}

	private @Nullable Elephant matriarch() {
		Herd herd = bond().herd();
		return herd == null || !(level() instanceof ServerLevel level) ? null : MixedHerds.of(level).members(herd).stream()
				.filter(e -> e instanceof Elephant elephant && elephant.isMatriarch()).map(Elephant.class::cast).findFirst().orElse(null);
	}

	/** Should the matriarch die, the next takes her place. All agree on who that is. */
	private void succeed(ServerLevel level) {
		Herd herd = bond().herd();
		if (herd == null || herd.size() < 2 || matriarch() != null) {
			return;
		}
		List<Elephant> adults = MixedHerds.of(level).members(herd).stream().filter(e -> !e.isBaby()).map(Elephant.class::cast).toList();
		if (!adults.isEmpty() && adults.stream().min(Comparator.comparing(Elephant::getUUID)).get() == this) {
			lead();
		}
	}

	private void lead() {
		setVariant(MATRIARCH);
		getAttribute(Attributes.SCALE).setBaseValue(MATRIARCH_SCALE);
	}

	@Override
	public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
			EntitySpawnReason reason, @Nullable SpawnGroupData group) {
		HerdBond.Company family = group instanceof HerdBond.Company known ? known : new HerdBond.Company(0.35F);
		boolean first = family.getGroupSize() == 0;
		super.finalizeSpawn(level, difficulty, reason, family);
		bond().joinWith(family.herdId);
		if (first && (reason == EntitySpawnReason.NATURAL || reason == EntitySpawnReason.CHUNK_GENERATION)) {
			lead();
		}
		return family;
	}

	@Override
	public @Nullable AgeableMob getBreedOffspring(ServerLevel level, AgeableMob partner) {
		AgeableMob calf = super.getBreedOffspring(level, partner);
		if (calf instanceof Elephant young) {
			young.setVariant(0);
			young.bond().bornTo(this);
		}
		return calf;
	}

	// ---- Water ----

	public boolean isTrunkFull() {
		return trunkFull;
	}

	public void setTrunkFull(boolean full) {
		trunkFull = full;
	}

	/** Walks to water, lowers its trunk and fills it. */
	private final class DrinkGoal extends MoveToBlockGoal {
		private static final int TAKES = 50;
		private int drinking;

		private DrinkGoal() {
			super(Elephant.this, 1, 14, 3);
		}

		@Override
		protected int nextStartTick(PathfinderMob mob) {
			return reducedTickDelay(200 + mob.getRandom().nextInt(400));
		}

		@Override
		public boolean canUse() {
			return !trunkFull && !isBaby() && getTarget() == null && !isVehicle() && !isOrderedToSit()
					&& bond().mood() == HerdMood.GRAZING && super.canUse();
		}

		@Override
		public boolean canContinueToUse() {
			return !trunkFull && bond().mood() == HerdMood.GRAZING && super.canContinueToUse();
		}

		@Override
		public double acceptedDistance() {
			return 1.5 + getBbWidth() / 2;
		}

		@Override
		public void start() {
			super.start();
			drinking = 0;
		}

		@Override
		public void tick() {
			super.tick();
			if (isReachedTarget()) {
				getNavigation().stop();
				Gestures.set(Elephant.this, Gestures.LOW, true);
				if (++drinking >= TAKES) {
					trunkFull = true;
					playSound(SoundEvents.GENERIC_DRINK.value(), 1, 0.6F);
				}
			}
		}

		@Override
		public void stop() {
			super.stop();
			Gestures.set(Elephant.this, Gestures.LOW, false);
		}

		@Override
		protected boolean isValidTarget(LevelReader level, BlockPos pos) {
			return Spawning.isBank(level, pos, 1) && level.getBlockState(pos).isFaceSturdy(level, pos, Direction.UP);
		}
	}

	/** Empties its trunk over a friend who burns, or over itself for the pleasure of it. */
	private final class SprayGoal extends Goal {
		private static final int LASTS = 40;
		private @Nullable LivingEntity friend;
		private int left;

		private SprayGoal() {
			setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
		}

		@Override
		public boolean canUse() {
			if (!trunkFull || isBaby() || tickCount % 5 != 0) {
				return false;
			}
			friend = burningFriend();
			if (friend == null && getTarget() == null && bond().mood() == HerdMood.GRAZING && getRandom().nextInt(200) == 0) {
				friend = Elephant.this;
			}
			return friend != null;
		}

		private @Nullable LivingEntity burningFriend() {
			return level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(SPRAYS_WITHIN),
					e -> e.isOnFire() && e.isAlive() && (e instanceof Elephant || isOwnedBy(e))).stream().findFirst().orElse(null);
		}

		@Override
		public boolean canContinueToUse() {
			return left > 0 && friend != null && friend.isAlive();
		}

		@Override
		public boolean requiresUpdateEveryTick() {
			return true;
		}

		@Override
		public void start() {
			left = LASTS;
			trunkFull = false;
			getNavigation().stop();
			Gestures.set(Elephant.this, Gestures.HIGH, true);
			playSound(SoundEvents.PLAYER_SPLASH, 1, 0.8F);
		}

		@Override
		public void tick() {
			left--;
			getLookControl().setLookAt(friend, 30, 30);
			if (left % 2 == 0) {
				rain((ServerLevel) level(), friend);
			}
		}

		@Override
		public void stop() {
			Gestures.set(Elephant.this, Gestures.HIGH, false);
			friend = null;
		}
	}

	private void rain(ServerLevel level, LivingEntity over) {
		Vec3 trunk = position().add(getForward().multiply(1, 0, 1).normalize().scale(getBbWidth() * 0.8)).add(0, getBbHeight() * 1.05, 0);
		Vec3 above = over.position().add(0, over.getBbHeight() + 0.6, 0);
		for (int i = 0; i <= 6; i++) {
			Vec3 at = trunk.lerp(above, i / 6.0).add(0, Math.sin(i / 6.0 * Math.PI) * 0.8, 0);
			level.sendParticles(ParticleTypes.FALLING_WATER, at.x, at.y, at.z, 3, 0.12, 0.1, 0.12, 0);
		}
		level.sendParticles(ParticleTypes.SPLASH, over.getX(), over.getY(0.8), over.getZ(), 10, 0.6, 0.4, 0.6, 0.1);
		AABB wet = over.getBoundingBox().inflate(2);
		level.getEntitiesOfClass(LivingEntity.class, wet).forEach(LivingEntity::clearFire);
		if (level.getGameRules().get(GameRules.MOB_GRIEFING)) {
			for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(wet.getMinPosition()), BlockPos.containing(wet.getMaxPosition()))) {
				if (level.getBlockState(pos).is(BlockTags.FIRE) && refusals.isOpenTo(this, pos.immutable())) {
					level.removeBlock(pos.immutable(), false);
				}
			}
		}
	}

	// ---- Body ----

	@Override
	public void aiStep() {
		super.aiStep();
		gestures.tick();
	}

	/** It puts its feet down gently: no farmland is trampled. */
	@Override
	protected void checkFallDamage(boolean onGround, BlockState onState, BlockPos pos) {
		Footing.land(this, onGround, () -> super.checkFallDamage(onGround, onState, pos));
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		super.addAdditionalSaveData(output);
		bond().save(output);
		output.store("Grudges", GRUDGE_CODEC, grudges.stillHeld(level().getGameTime()));
		output.putBoolean("TrunkFull", trunkFull);
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);
		bond().load(input);
		grudges = new Grudges(input.read("Grudges", GRUDGE_CODEC).orElse(Map.of()));
		trunkFull = input.getBooleanOr("TrunkFull", false);
	}

	@Override
	protected @Nullable SoundEvent getAmbientSound() {
		return bond().mood().isSilent() ? null : RUMBLE;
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
		playSound(SoundEvents.CAMEL_STEP, 0.6F, 0.5F);
	}
}
