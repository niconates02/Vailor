package com.vailor.wilds.infrastructure.opensea;

import com.vailor.wilds.domain.animal.DailyRhythm;
import com.vailor.wilds.domain.animal.Diet;
import com.vailor.wilds.domain.animal.Habits;
import com.vailor.wilds.domain.opensea.Camouflage;
import com.vailor.wilds.infrastructure.kit.AnimalType;
import com.vailor.wilds.infrastructure.kit.Locomotion;
import com.vailor.wilds.infrastructure.kit.Noticing;
import com.vailor.wilds.infrastructure.kit.ReturnToWaterGoal;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Crawls over the reef. It lies flat in the colour of the ground when a player comes near, and shoots off behind a cloud of ink. */
public class Octopus extends OpenSeaAnimal {
	/** The looks, in the order of {@link Camouflage}. */
	public static final int RED = 0;
	public static final int SAND = 1;
	public static final int CORAL = 2;
	private static final int LOOKS = 3;
	private static final Habits HABITS = Habits.active(DailyRhythm.ALWAYS).eating(Diet.hunter(24000, 1800, 2));
	private static final TagKey<Item> FOOD = AnimalType.itemTag("octopus_food");
	private static final TagKey<EntityType<?>> PREY = AnimalType.animalTag("octopus_prey");
	private static final SoundEvent SQUIRT = AnimalType.sound("entity.octopus.squirt");
	private static final SoundEvent HURT = AnimalType.sound("entity.octopus.hurt");
	private static final SoundEvent DEATH = AnimalType.sound("entity.octopus.death");
	private static final int INK_EVERY = 100;

	private @Nullable Vec3 scaredBy;
	private long inkedAt = -INK_EVERY;

	public Octopus(EntityType<? extends Octopus> type, Level level) {
		super(type, level);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Animal.createAnimalAttributes().add(Attributes.MAX_HEALTH, 10).add(Attributes.MOVEMENT_SPEED, 0.6)
				.add(Attributes.STEP_HEIGHT, 1).add(Attributes.ATTACK_DAMAGE, 2).add(Attributes.FOLLOW_RANGE, 10);
	}

	@Override
	protected Habits habits() {
		return HABITS;
	}

	@Override
	protected Locomotion locomotion() {
		return Locomotion.AMPHIBIOUS;
	}

	@Override
	public boolean swimsWithWholeBody() {
		return false;
	}

	@Override
	protected TagKey<Item> food() {
		return FOOD;
	}

	@Override
	protected TagKey<EntityType<?>> prey() {
		return PREY;
	}

	@Override
	protected int chooseVariant(ServerLevelAccessor level, RandomSource random) {
		return random.nextInt(LOOKS);
	}

	/** It has a better way out, except from fire and the like. */
	@Override
	protected boolean panicsFrom(DamageSource cause) {
		return cause.is(DamageTypeTags.PANIC_ENVIRONMENTAL_CAUSES);
	}

	@Override
	protected void registerGoals() {
		super.registerGoals();
		goalSelector.addGoal(1, new JetAway());
		goalSelector.addGoal(2, new Hide());
		goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.6, true));
		goalSelector.addGoal(8, new ReturnToWaterGoal(this, 1));
		goalSelector.addGoal(9, new StrollOnTheBottom());
	}

	@Override
	protected void customServerAiStep(ServerLevel level) {
		super.customServerAiStep(level);
		if (isInWater() && getNavigation().isDone() && act() != Act.JETTING) {
			setDeltaMovement(getDeltaMovement().add(0, -0.015, 0));
		}
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
		boolean hurt = super.hurtServer(level, source, damage);
		if (hurt && isAlive() && isInWater() && !source.is(DamageTypeTags.PANIC_ENVIRONMENTAL_CAUSES)) {
			Vec3 from = source.getSourcePosition();
			scaredBy = from == null ? position().add(getForward()) : from;
		}
		return hurt;
	}

	/** It counts towards the small number of water animals, so it makes room once nobody is near. Not one that a player fed. */
	@Override
	public boolean removeWhenFarAway(double distanceSquared) {
		return !isTame();
	}

	@Override
	public void setInLove(@Nullable Player player) {
		super.setInLove(player);
		if (player != null) {
			setPersistenceRequired();
		}
	}

	@Override
	public @Nullable AgeableMob getBreedOffspring(ServerLevel level, AgeableMob partner) {
		AgeableMob young = super.getBreedOffspring(level, partner);
		if (young != null) {
			young.setPersistenceRequired();
		}
		return young;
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
	protected float getSoundVolume() {
		return 0.6F;
	}

	/** The colour of the ground under it and close around it. */
	private int groundColour() {
		int red = 0;
		int green = 0;
		int blue = 0;
		int seen = 0;
		BlockPos under = OpenWater.floor(level(), blockPosition());
		for (BlockPos pos : BlockPos.betweenClosed(under.offset(-1, 0, -1), under.offset(1, 0, 1))) {
			MapColor colour = level().getBlockState(pos).getMapColor(level(), pos);
			if (colour != MapColor.NONE && colour != MapColor.WATER) {
				// What it sits on counts most.
				int weight = pos.equals(under) ? 4 : 1;
				red += weight * (colour.col >> 16 & 255);
				green += weight * (colour.col >> 8 & 255);
				blue += weight * (colour.col & 255);
				seen += weight;
			}
		}
		return seen == 0 ? 0 : red / seen << 16 | green / seen << 8 | blue / seen;
	}

	private void ink(ServerLevel level) {
		long now = level.getGameTime();
		if (now < inkedAt + INK_EVERY) {
			return;
		}
		inkedAt = now;
		playSound(SQUIRT, 0.6F, isBaby() ? 1.5F : 1.1F);
		level.sendParticles(ParticleTypes.SQUID_INK, getX(), getY(0.5), getZ(), isBaby() ? 12 : 30, 0.35, 0.3, 0.35, 0.03);
	}

	/** Lies still and flat for as long as a player is about. Whoever comes too close startles it. */
	private final class Hide extends Goal {
		private static final double SEES = 7;
		private static final double SAFE = 10;
		private static final double STARTLES = 2;
		private @Nullable Player player;

		private Hide() {
			setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
		}

		/** One who holds out food is welcome. */
		private boolean minds(Player someone, double range) {
			return someone.isAlive() && !someone.isSpectator() && someone.distanceToSqr(Octopus.this) < range * range
					&& !isFood(someone.getMainHandItem()) && !isFood(someone.getOffhandItem()) && Noticing.notices(Octopus.this, someone, range);
		}

		@Override
		public boolean canUse() {
			if (!isInWater() || isInLove() || scaredBy != null) {
				return false;
			}
			player = null;
			for (Player someone : level().players()) {
				if (minds(someone, SEES)) {
					player = someone;
				}
			}
			return player != null;
		}

		@Override
		public boolean canContinueToUse() {
			return player != null && scaredBy == null && isInWater() && minds(player, SAFE);
		}

		@Override
		public void start() {
			getNavigation().stop();
			setTarget(null);
		}

		@Override
		public boolean requiresUpdateEveryTick() {
			return true;
		}

		@Override
		public void tick() {
			setDeltaMovement(getDeltaMovement().multiply(0.6, 1, 0.6).add(0, -0.02, 0));
			if (onGround() && act() != Act.HIDING) {
				setAct(Act.HIDING);
				setVariant(Camouflage.lookFor(groundColour()));
			}
			if (player != null && !player.isShiftKeyDown() && distanceToSqr(player) < STARTLES * STARTLES) {
				scaredBy = player.position();
			}
		}

		@Override
		public void stop() {
			player = null;
			setAct(Act.NONE);
		}
	}

	/** Walks to another place on the ground nearby. */
	private final class StrollOnTheBottom extends RandomStrollGoal {
		private static final int TRIES = 8;
		private static final int FARTHEST = 7;
		private static final int STEEPEST = 3;

		private StrollOnTheBottom() {
			super(Octopus.this, 0.9, 200);
		}

		@Override
		protected @Nullable Vec3 getPosition() {
			for (int i = 0; i < TRIES && isInWater(); i++) {
				BlockPos beside = blockPosition().offset(getRandom().nextInt(2 * FARTHEST + 1) - FARTHEST, 1, getRandom().nextInt(2 * FARTHEST + 1) - FARTHEST);
				BlockPos ground = OpenWater.floor(level(), beside);
				if (OpenWater.isWater(level(), ground.above()) && getBlockY() - ground.getY() <= STEEPEST && beside.distManhattan(blockPosition()) > 3) {
					return Vec3.atBottomCenterOf(ground.above());
				}
			}
			return null;
		}
	}

	/** One long squirt, away from whoever scared it. */
	private final class JetAway extends Goal {
		private static final int LASTS = 28;
		private static final double FORCE = 0.62;
		private static final double FEELS = 3;
		private Vec3 way = Vec3.ZERO;
		private int ticks;

		private JetAway() {
			setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
		}

		@Override
		public boolean canUse() {
			return scaredBy != null;
		}

		@Override
		public boolean canContinueToUse() {
			return ticks < LASTS && isInWater();
		}

		@Override
		public boolean isInterruptable() {
			return false;
		}

		@Override
		public boolean requiresUpdateEveryTick() {
			return true;
		}

		@Override
		public void start() {
			ticks = 0;
			getNavigation().stop();
			way = wayOut(scaredBy == null ? position() : scaredBy);
			scaredBy = null;
			if (level() instanceof ServerLevel level && isInWater()) {
				setAct(Act.JETTING);
				ink(level);
			}
		}

		/** Straight away from the danger if there is room, or else as nearly so as the reef allows. */
		private Vec3 wayOut(Vec3 danger) {
			Vec3 away = position().subtract(danger).multiply(1, 0, 1);
			away = away.lengthSqr() < 1e-4 ? getForward().multiply(-1, 0, -1).normalize() : away.normalize();
			for (int turn : new int[] {0, 40, -40, 80, -80, 120, -120}) {
				Vec3 way = away.yRot(turn * Mth.DEG_TO_RAD);
				AABB there = getBoundingBox().move(way.x * FEELS, 0.6, way.z * FEELS);
				if (level().noBlockCollision(Octopus.this, there) && OpenWater.isWater(level(), BlockPos.containing(there.getCenter()))) {
					return way;
				}
			}
			return away;
		}

		@Override
		public void tick() {
			double force = FORCE * Math.max(0, 1 - ticks / (double) LASTS);
			ticks++;
			boolean surfacing = !OpenWater.isWater(level(), blockPosition().above());
			setDeltaMovement(way.x * force, surfacing ? 0 : 0.16 * force, way.z * force);
			setYRot((float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90);
			yBodyRot = yHeadRot = getYRot();
		}

		@Override
		public void stop() {
			scaredBy = null;
			setAct(Act.NONE);
		}
	}
}
