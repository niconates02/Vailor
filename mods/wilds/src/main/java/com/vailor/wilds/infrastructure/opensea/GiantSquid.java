package com.vailor.wilds.infrastructure.opensea;

import com.vailor.wilds.domain.animal.DailyRhythm;
import com.vailor.wilds.domain.animal.Habits;
import com.vailor.wilds.infrastructure.kit.AnimalType;
import com.vailor.wilds.infrastructure.kit.Noticing;
import java.util.EnumSet;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Long, slender and shy. Whoever lays hands on it finds its arms round them for a moment before it is gone. */
public class GiantSquid extends DeepSquid {
	private static final Habits HABITS = Habits.active(DailyRhythm.ALWAYS);
	private static final SoundEvent SQUIRT = AnimalType.sound("entity.giant_squid.squirt");
	private static final SoundEvent WRAP = AnimalType.sound("entity.giant_squid.wrap");
	private static final SoundEvent HURT = AnimalType.sound("entity.giant_squid.hurt");
	private static final SoundEvent DEATH = AnimalType.sound("entity.giant_squid.death");
	private static final double DEEP_BY_DAY = 22;
	private static final double DEEP_BY_NIGHT = 13;
	private static final double SHY_OF = 8;
	private static final int SHY_EVERY = 100;
	private static final int WRAPS_EVERY = 300;
	private static final double ARMS_REACH = 3;
	/** Whales are much longer than the box the game gives them. */
	private static final double ARMS_REACH_WHALES = 5.5;

	private @Nullable LivingEntity foe;
	private long wrappedAt = -WRAPS_EVERY;
	private long shiedAt = -SHY_EVERY;

	public GiantSquid(EntityType<? extends GiantSquid> type, Level level) {
		super(type, level);
		xpReward = 5;
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Animal.createAnimalAttributes().add(Attributes.MAX_HEALTH, 40).add(Attributes.MOVEMENT_SPEED, 1)
				.add(Attributes.ATTACK_DAMAGE, 1).add(Attributes.FOLLOW_RANGE, 16).add(Attributes.KNOCKBACK_RESISTANCE, 0.6);
	}

	@Override
	protected Habits habits() {
		return HABITS;
	}

	@Override
	protected double speed() {
		return 0.09;
	}

	@Override
	protected int strokeLasts() {
		return 45;
	}

	@Override
	protected double jetForce() {
		return 0.85;
	}

	@Override
	protected double keepsBelow() {
		return DailyRhythm.BY_NIGHT.isActiveAt(level().getDefaultClockTime()) ? DEEP_BY_NIGHT : DEEP_BY_DAY;
	}

	@Override
	protected SoundEvent squirt() {
		return SQUIRT;
	}

	@Override
	protected void registerGoals() {
		super.registerGoals();
		goalSelector.addGoal(1, new WrapRound());
	}

	@Override
	protected void customServerAiStep(ServerLevel level) {
		super.customServerAiStep(level);
		if (tickCount % 5 == 0 && foe == null && !isFleeing() && level.getGameTime() >= shiedAt + SHY_EVERY) {
			for (Player somebody : level.players()) {
				if (somebody.isAlive() && !somebody.isSpectator() && distanceToSqr(somebody) < SHY_OF * SHY_OF
						&& Noticing.notices(this, somebody, SHY_OF)) {
					shiedAt = level.getGameTime();
					flee(somebody.position());
				}
			}
		}
	}

	private boolean isLarge(LivingEntity other) {
		return other.getBbWidth() > getBbWidth();
	}

	private boolean isInArmsReach(LivingEntity other) {
		return getBoundingBox().inflate(isLarge(other) ? ARMS_REACH_WHALES : ARMS_REACH).intersects(other.getBoundingBox());
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
		boolean hurt = super.hurtServer(level, source, damage);
		if (!hurt || !isAlive() || !isInWater() || source.is(DamageTypeTags.PANIC_ENVIRONMENTAL_CAUSES)) {
			return hurt;
		}
		if (foe != null) {
			if (source.getEntity() == foe && foe instanceof Player) {
				// One blow and it lets go.
				foe = null;
			}
		} else if (source.getEntity() instanceof LivingEntity attacker && level.getGameTime() >= wrappedAt + WRAPS_EVERY
				&& canAttack(attacker) && !attacker.isPassenger() && attacker.isInWater() && isInArmsReach(attacker)) {
			foe = attacker;
		} else {
			Vec3 from = source.getSourcePosition();
			flee(from == null ? position().subtract(getForward()) : from);
		}
		return hurt;
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return DEATH;
	}

	/** Clings to its attacker, slows it and struggles. Then it shoots off. It never brings a hunter near death. */
	private final class WrapRound extends Goal {
		private static final int HOLDS_PEOPLE = 40;
		private static final int HOLDS_HUNTERS = 90;
		private static final int SQUEEZES_EVERY = 25;
		private @Nullable LivingEntity held;
		private int ticks;

		private WrapRound() {
			setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
		}

		@Override
		public boolean canUse() {
			if (foe != null && (!isInWater() || !isFleeing() && !isInArmsReach(foe))) {
				foe = null;
			}
			return foe != null && !isFleeing();
		}

		@Override
		public boolean canContinueToUse() {
			return held != null && foe == held && held.isAlive() && canAttack(held) && isInWater() && held.isInWater() && !held.isPassenger()
					&& ticks < (held instanceof Player ? HOLDS_PEOPLE : HOLDS_HUNTERS) && isInArmsReach(held)
					&& !(held instanceof Mob hunter && ticks > 5 && hunter.getTarget() != GiantSquid.this);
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
			held = foe;
			ticks = 0;
			wrappedAt = level().getGameTime();
			getNavigation().stop();
			setAct(Act.WRAPPING);
			playSound(WRAP, 1, 1);
		}

		@Override
		public void tick() {
			if (held == null || !(level() instanceof ServerLevel level)) {
				return;
			}
			ticks++;
			boolean large = isLarge(held);
			Vec3 middle = held.getBoundingBox().getCenter();
			// Before the head of a whale, or as near to a person as its arms are long.
			Vec3 spot = large ? middle.add(Vec3.directionFromRotation(0, held.yBodyRot).scale(held.getBbWidth() * 0.5 + 3.9)).add(0, 0.5, 0)
					: middle.add(getBoundingBox().getCenter().subtract(middle).normalize().scale(2.4));
			Vec3 way = spot.subtract(getBoundingBox().getCenter());
			setDeltaMovement(way.scale(0.3).add(held.getDeltaMovement().scale(large ? 0.9 : 0)));
			face(middle, 20);
			if (!large) {
				slow(held);
			}
			if (ticks % SQUEEZES_EVERY == 0 && held.getHealth() > held.getMaxHealth() / 2) {
				doHurtTarget(level, held);
			}
		}

		/** The arms weigh on whoever is in them. A player moves by their own reckoning and has to be told. */
		private void slow(LivingEntity somebody) {
			if (ticks % 10 == 1) {
				somebody.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 20, 2, false, false, true), GiantSquid.this);
			}
			if (!(somebody instanceof Player)) {
				somebody.setDeltaMovement(somebody.getDeltaMovement().scale(0.5));
			} else if (ticks % 5 == 0) {
				somebody.setDeltaMovement(getBoundingBox().getCenter().subtract(somebody.getBoundingBox().getCenter()).normalize().scale(0.05));
				somebody.syncVelocity = true;
			}
		}

		@Override
		public void stop() {
			setAct(Act.NONE);
			foe = null;
			if (held != null && isAlive()) {
				flee(held.position());
			}
			held = null;
		}
	}
}
