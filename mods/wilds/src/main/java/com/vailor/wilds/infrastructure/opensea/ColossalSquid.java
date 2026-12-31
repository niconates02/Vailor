package com.vailor.wilds.infrastructure.opensea;

import com.vailor.wilds.domain.animal.DailyRhythm;
import com.vailor.wilds.domain.animal.Grab;
import com.vailor.wilds.domain.animal.Habits;
import com.vailor.wilds.infrastructure.kit.AnimalType;
import com.vailor.wilds.infrastructure.kit.Jaws;
import com.vailor.wilds.infrastructure.kit.Noticing;
import java.util.EnumSet;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Heavy and slow, close to the ground of the deepest seas. It minds nobody who keeps away. Whoever hits it or stays
 * right beside it is warned, and if they are still there after that, held for a moment.
 */
public class ColossalSquid extends DeepSquid {
	private static final Habits HABITS = Habits.active(DailyRhythm.ALWAYS);
	private static final Grab.Rules GRAB = new Grab.Rules(40, 80, 25, 0.35, 3, 2, 300);
	private static final SoundEvent SQUIRT = AnimalType.sound("entity.colossal_squid.squirt");
	private static final SoundEvent WARN = AnimalType.sound("entity.colossal_squid.warn");
	private static final SoundEvent GRABS = AnimalType.sound("entity.colossal_squid.grab");
	private static final SoundEvent HURT = AnimalType.sound("entity.colossal_squid.hurt");
	private static final SoundEvent DEATH = AnimalType.sound("entity.colossal_squid.death");
	private static final double TOO_CLOSE = 3;
	/** Ticks that somebody may stay so close. */
	private static final int PATIENCE = 80;
	private static final int LOOKS_EVERY = 5;
	private static final int LEAVES_ALONE = 500;
	private static final double ANSWERS_WITHIN = 8;
	/** Ticks of swimming against the arms that open them. */
	private static final int STRAIN = 30;
	private static final double HOLDS_AT = 2.9;

	private @Nullable Player provoker;
	private int crowded;
	private int strain;
	private long calmUntil;
	private boolean held;

	public ColossalSquid(EntityType<? extends ColossalSquid> type, Level level) {
		super(type, level);
		xpReward = 10;
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Animal.createAnimalAttributes().add(Attributes.MAX_HEALTH, 80).add(Attributes.MOVEMENT_SPEED, 1)
				.add(Attributes.ATTACK_DAMAGE, 6).add(Attributes.FOLLOW_RANGE, 16).add(Attributes.KNOCKBACK_RESISTANCE, 0.9);
	}

	@Override
	protected Habits habits() {
		return HABITS;
	}

	@Override
	protected Grab.Rules grabRules() {
		return GRAB;
	}

	@Override
	protected boolean rollsWithVictim() {
		return false;
	}

	@Override
	protected double speed() {
		return 0.06;
	}

	@Override
	protected int strokeLasts() {
		return 64;
	}

	@Override
	protected double jetForce() {
		return 0.6;
	}

	@Override
	protected double keepsBelow() {
		return 60;
	}

	@Override
	protected SoundEvent squirt() {
		return SQUIRT;
	}

	@Override
	protected void registerGoals() {
		super.registerGoals();
		goalSelector.addGoal(2, new StandOff());
	}

	private double gapTo(Entity other) {
		return Math.sqrt(getBoundingBox().distanceToSqr(other.getBoundingBox()));
	}

	/** Never one in a boat, in creative mode or on peaceful. */
	private boolean mayAnswer(Player somebody) {
		return somebody.isAlive() && canAttack(somebody) && !somebody.isPassenger() && somebody.isInWater();
	}

	@Override
	protected void customServerAiStep(ServerLevel level) {
		super.customServerAiStep(level);
		if (isHolding()) {
			held = true;
			setAct(Act.WRAPPING);
			feelStrain();
		} else if (held) {
			held = false;
			setAct(Act.NONE);
			loseInterest(level);
			flee(position().add(getForward().scale(3)));
		} else if (tickCount % LOOKS_EVERY == 0 && provoker == null) {
			mindCompany(level);
		}
	}

	private void loseInterest(ServerLevel level) {
		provoker = null;
		crowded = 0;
		calmUntil = level.getGameTime() + LEAVES_ALONE;
	}

	private void mindCompany(ServerLevel level) {
		Player tooClose = null;
		if (level.getGameTime() >= calmUntil && isInWater() && !isFleeing()) {
			for (Player somebody : level.players()) {
				if (mayAnswer(somebody) && gapTo(somebody) < TOO_CLOSE && Noticing.notices(this, somebody, TOO_CLOSE + getBbWidth())) {
					tooClose = somebody;
				}
			}
		}
		crowded = tooClose == null ? Math.max(0, crowded - 2 * LOOKS_EVERY) : crowded + LOOKS_EVERY;
		if (crowded >= PATIENCE) {
			crowded = 0;
			provoker = tooClose;
		}
	}

	/** Whoever swims against the arms for a while gets out of them. */
	private void feelStrain() {
		if (getFirstPassenger() instanceof ServerPlayer player) {
			Input keys = player.getLastClientInput();
			if (keys.forward() || keys.backward() || keys.left() || keys.right() || keys.jump()) {
				strain++;
			}
			Jaws arms = jaws();
			if (strain >= STRAIN && arms != null) {
				arms.letGo();
			}
		}
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
		boolean hurt = super.hurtServer(level, source, damage);
		if (hurt && isAlive() && isInWater() && !isHolding() && provoker == null && !source.is(DamageTypeTags.PANIC_ENVIRONMENTAL_CAUSES)) {
			if (source.getEntity() instanceof Player player && level.getGameTime() >= calmUntil && mayAnswer(player) && gapTo(player) < ANSWERS_WITHIN) {
				provoker = player;
			} else {
				Vec3 from = source.getSourcePosition();
				flee(from == null ? position().subtract(getForward()) : from);
			}
		}
		return hurt;
	}

	/** In its arms, not in its body, if there is room. */
	@Override
	protected void positionRider(Entity passenger, MoveFunction move) {
		if (isHolding()) {
			Vec3 middle = getBoundingBox().getCenter().add(Vec3.directionFromRotation(getXRot(), getYRot()).scale(HOLDS_AT));
			Vec3 feet = middle.subtract(0, passenger.getBbHeight() / 2, 0);
			AABB there = passenger.getBoundingBox().move(feet.subtract(passenger.position()));
			if (level().noBlockCollision(passenger, there)) {
				move.accept(passenger, feet.x, feet.y, feet.z);
				return;
			}
		}
		super.positionRider(passenger, move);
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return DEATH;
	}

	/** Two seconds of warning. Whoever is still near then is grabbed; whoever leaves is let go. */
	private final class StandOff extends Goal {
		private static final int WARNS_FOR = 40;
		private static final int REACHES_FOR = 30;
		private static final double GONE = 6;
		private static final double GRABS_WITHIN = 4.5;
		private static final double LUNGE = 0.45;
		private int ticks;

		private StandOff() {
			setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
		}

		@Override
		public boolean canUse() {
			if (provoker != null && (!isInWater() || !mayAnswer(provoker))) {
				provoker = null;
			}
			return provoker != null && !isFleeing();
		}

		@Override
		public boolean canContinueToUse() {
			return provoker != null && isInWater() && !isHolding() && mayAnswer(provoker) && ticks < WARNS_FOR + REACHES_FOR;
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
			strain = 0;
			getNavigation().stop();
			setAct(Act.WARNING);
			playSound(WARN, 2, 0.95F + getRandom().nextFloat() * 0.1F);
		}

		@Override
		public void tick() {
			if (provoker == null) {
				return;
			}
			Vec3 middle = provoker.getBoundingBox().getCenter();
			Vec3 way = middle.subtract(getBoundingBox().getCenter());
			face(middle, 8);
			if (ticks < WARNS_FOR) {
				setDeltaMovement(getDeltaMovement().scale(0.8));
			} else {
				if (ticks == WARNS_FOR) {
					if (gapTo(provoker) > GONE) {
						provoker = null;
						return;
					}
					setAct(Act.REACHING);
					playSound(GRABS, 1.5F, 1);
				}
				setDeltaMovement(getDeltaMovement().lerp(way.normalize().scale(LUNGE), 0.3));
				Jaws arms = jaws();
				if (ticks > WARNS_FOR + 5 && way.length() < GRABS_WITHIN && arms != null && arms.seize(provoker)) {
					setAct(Act.WRAPPING);
				}
			}
			ticks++;
		}

		@Override
		public void stop() {
			if (!isHolding()) {
				setAct(Act.NONE);
			}
			if (level() instanceof ServerLevel level) {
				loseInterest(level);
			}
		}
	}
}
