package com.vailor.wilds.infrastructure.savanna;

import com.vailor.wilds.domain.animal.ChargePattern;
import com.vailor.wilds.domain.animal.Chase;
import com.vailor.wilds.domain.animal.DailyRhythm;
import com.vailor.wilds.domain.animal.Habits;
import com.vailor.wilds.domain.savanna.Hearing.Reaction;
import com.vailor.wilds.domain.savanna.Hearing;
import com.vailor.wilds.infrastructure.behaviour.ChargeGoal;
import com.vailor.wilds.infrastructure.behaviour.Footing;
import com.vailor.wilds.infrastructure.behaviour.Gestures;
import com.vailor.wilds.infrastructure.kit.AnimalType;
import com.vailor.wilds.infrastructure.kit.WildAnimal;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Hardly sees, but hears every step. Stand still or sneak and it forgets you; walk on and it charges. */
public class Rhino extends WildAnimal implements Gestures.Owner {
	private static final Habits HABITS = Habits.active(DailyRhythm.ALWAYS).livingWithin(32)
			.chasing(new Chase.Limits(400, 26, 60));
	private static final ChargePattern.Rules CHARGE = new ChargePattern.Rules(35, 45, 50);
	private static final double CHARGE_SPEED = 2.3;
	private static final TagKey<Item> FOOD = AnimalType.itemTag("rhino_food");
	private static final TagKey<EntityType<?>> PROVOKES = AnimalType.animalTag("provokes_rhinos");
	/** Ticks between two moments of listening. */
	private static final int LISTENS_EVERY = 5;

	private static final SoundEvent GRUNT = AnimalType.sound("entity.rhino.grunt");
	private static final SoundEvent SNORT = AnimalType.sound("entity.rhino.snort");
	private static final SoundEvent HURT = AnimalType.sound("entity.rhino.hurt");
	private static final SoundEvent DEATH = AnimalType.sound("entity.rhino.death");

	private final Gestures gestures = new Gestures(this);
	private final Hearing hearing = new Hearing();
	private Map<UUID, Vec3> heardAt = Map.of();
	/** The loudest thing nearby, or null while all is quiet. */
	private @Nullable LivingEntity loudest;

	public Rhino(EntityType<? extends Rhino> type, Level level) {
		super(type, level);
		xpReward = 8;
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Animal.createAnimalAttributes().add(Attributes.MAX_HEALTH, 50).add(Attributes.ARMOR, 8)
				.add(Attributes.MOVEMENT_SPEED, 0.22).add(Attributes.STEP_HEIGHT, 1.1).add(Attributes.ATTACK_DAMAGE, 9)
				.add(Attributes.ATTACK_KNOCKBACK, 2.5).add(Attributes.KNOCKBACK_RESISTANCE, 0.9);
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
	public Gestures gestures() {
		return gestures;
	}

	@Override
	protected void registerGoals() {
		super.registerGoals();
		goalSelector.removeAllGoals(goal -> goal instanceof PanicGoal);
		goalSelector.addGoal(1, new PanicGoal(this, 1.5, DamageTypeTags.PANIC_ENVIRONMENTAL_CAUSES));
		goalSelector.addGoal(3, new ChargeGoal(this, CHARGE, CHARGE_SPEED, new Temper(), () -> !isBaby()));
		goalSelector.addGoal(9, new WaterAvoidingRandomStrollGoal(this, 0.7));
		goalSelector.addGoal(10, new RandomLookAroundGoal(this));
	}

	private final class Temper implements ChargeGoal.Temper {
		/** When it had last been struck as this run began. */
		private int struckAt;

		@Override
		public SoundEvent warning() {
			return SNORT;
		}

		/** Whoever freezes while it paws the ground has vanished, as far as it can tell. */
		@Override
		public boolean stillMeansIt(LivingEntity target) {
			struckAt = getLastHurtByMobTimestamp();
			return loudest == target || getLastHurtByMob() == target;
		}

		/** One run at a time. Then it has to find you again, unless you struck it meanwhile. */
		@Override
		public void afterwards(LivingEntity target) {
			if (getLastHurtByMob() == target && getLastHurtByMobTimestamp() > struckAt) {
				return;
			}
			hearing.forget();
			setLastHurtByMob(null);
			setTarget(null);
		}
	}

	/** Pain tells it where you are. The vanilla goal for this never forgets, and a rhino does. */
	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
		boolean hurt = super.hurtServer(level, source, damage);
		if (hurt && !isBaby() && getTarget() == null && source.getEntity() instanceof LivingEntity attacker && attacker != this) {
			setTarget(attacker);
		}
		return hurt;
	}

	@Override
	protected void customServerAiStep(ServerLevel level) {
		if (!isBaby() && tickCount % LISTENS_EVERY == 0) {
			listen(level);
		}
		super.customServerAiStep(level);
	}

	private void listen(ServerLevel level) {
		Map<UUID, Vec3> now = new HashMap<>();
		LivingEntity mover = null;
		double loudness = 0;
		double speed = 0;
		for (LivingEntity near : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(Hearing.RANGE, 4, Hearing.RANGE),
				e -> e.isAlive() && EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(e) && (e instanceof Player || e.is(PROVOKES)))) {
			now.put(near.getUUID(), near.position());
			Vec3 before = heardAt.get(near.getUUID());
			if (before == null || near instanceof Player player && player.isHolding(this::isFood)) {
				continue;
			}
			double moved = near.position().subtract(before).horizontalDistance() / LISTENS_EVERY;
			double loud = moved / (1 + distanceTo(near));
			if (loud > loudness) {
				mover = near;
				loudness = loud;
				speed = moved;
			}
		}
		heardAt = now;
		Reaction before = hearing.reaction();
		Reaction reaction = hearing.hear(speed, mover == null ? Hearing.RANGE : distanceTo(mover));
		loudest = Hearing.isAudible(speed) ? mover : null;
		if (getTarget() != null || isCalm()) {
			return;
		}
		if (reaction == Reaction.CHARGES && loudest != null) {
			hearing.forget();
			setTarget(loudest);
		} else if (reaction == Reaction.LISTENS && loudest != null) {
			getLookControl().setLookAt(loudest);
			if (before == Reaction.IGNORES) {
				getNavigation().stop();
				makeSound(GRUNT);
			}
		}
	}

	@Override
	public void aiStep() {
		super.aiStep();
		gestures.tick();
	}

	@Override
	protected void checkFallDamage(boolean onGround, BlockState onState, BlockPos pos) {
		Footing.land(this, onGround, () -> super.checkFallDamage(onGround, onState, pos));
	}

	@Override
	protected @Nullable SoundEvent getAmbientSound() {
		return getTarget() == null ? GRUNT : null;
	}

	@Override
	public int getAmbientSoundInterval() {
		return 400;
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
		playSound(SoundEvents.RAVAGER_STEP, 0.3F, 0.8F);
	}
}
