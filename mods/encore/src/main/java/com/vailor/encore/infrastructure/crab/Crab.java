package com.vailor.encore.infrastructure.crab;

import com.vailor.encore.EncoreMod;
import com.vailor.encore.domain.crab.BigClaw;
import com.vailor.encore.infrastructure.AnimalContent;
import com.vailor.encore.infrastructure.AnimalSounds;
import com.vailor.encore.infrastructure.animal.Amphibian;
import com.vailor.encore.infrastructure.animal.Places;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.TagKey;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/** Scuttles sideways, tidies up the shore, digs itself in when someone runs up, and pinches bare toes. */
public final class Crab extends Amphibian {
	private static final TagKey<Item> FOOD = TagKey.create(Registries.ITEM, EncoreMod.id("crab_food"));
	private static final EntityDataAccessor<Byte> DATA_CLAW = SynchedEntityData.defineId(Crab.class, EntityDataSerializers.BYTE);
	private static final BigClaw.Size[] SIZES = BigClaw.Size.values();
	private static final int HOME = 20;
	private static final int PINCHES_EVERY = 100;
	private static final double SHY_OF = 6;
	/** It is no hunter: after this many ticks, or this many blocks, it lets the matter rest. */
	private static final int CHASES_FOR = 100;
	private static final double CHASES_WITHIN = 8;
	private static final float DROPS_CLAW_WHEN_HURT = 0.35F;
	private static final float LEAVES_CLAW_BEHIND = 0.15F;

	private BigClaw claw = BigClaw.WHOLE;
	private @Nullable WaveGoal wave;
	private long pinchedAt = -PINCHES_EVERY;
	private int chased;

	public Crab(EntityType<? extends Crab> type, Level level) {
		super(type, level, 0.02F, 0.16F);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return createAnimalAttributes().add(Attributes.MAX_HEALTH, 6).add(Attributes.ARMOR, 6)
				.add(Attributes.MOVEMENT_SPEED, 1).add(Attributes.STEP_HEIGHT, 1).add(Attributes.ATTACK_DAMAGE, 1);
	}

	@Override
	protected void registerGoals() {
		wave = new WaveGoal(this, 500);
		goalSelector.addGoal(1, new PanicGoal(this, 1.5) {
			@Override
			protected boolean shouldPanic() {
				return super.shouldPanic() && !pinchesBack(getLastDamageSource());
			}
		});
		goalSelector.addGoal(2, new DigInGoal(this));
		goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.6, true));
		goalSelector.addGoal(4, new BreedGoal(this, 1));
		goalSelector.addGoal(5, new TemptGoal(this, 1.1, this::isFood, false));
		goalSelector.addGoal(5, new TidyUpGoal(this));
		goalSelector.addGoal(6, new FollowParentGoal(this, 1.1));
		goalSelector.addGoal(8, new MoveTowardsRestrictionGoal(this, 1));
		goalSelector.addGoal(8, wave);
		goalSelector.addGoal(9, new RandomStrollGoal(this, 1, 60));
		goalSelector.addGoal(10, new RandomLookAroundGoal(this));
		targetSelector.addGoal(1, new HurtByTargetGoal(this));
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder data) {
		super.defineSynchedData(data);
		data.define(DATA_CLAW, (byte) BigClaw.Size.WHOLE.ordinal());
	}

	// ---- Its big claw ----

	/** Known on both sides. */
	public BigClaw.Size clawSize() {
		return SIZES[Math.clamp(entityData.get(DATA_CLAW), 0, SIZES.length - 1)];
	}

	public boolean hasBigClaw() {
		return clawSize() == BigClaw.Size.WHOLE;
	}

	/** Lets go of its big claw, which lies there for whoever wants it, and grows another over two days. */
	public void dropClaw(ServerLevel level) {
		if (hasBigClaw() && !isBaby()) {
			claw = BigClaw.droppedAt(level.getGameTime());
			showClaw(level);
			spawnAtLocation(level, CrabClaw.ITEM);
		}
	}

	private void showClaw(ServerLevel level) {
		entityData.set(DATA_CLAW, (byte) claw.size(level.getGameTime()).ordinal());
	}

	/** Waves at its next chance. */
	public void wave() {
		if (wave != null) {
			wave.ask();
		}
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
		boolean hurt = super.hurtServer(level, source, damage);
		if (hurt && isAlive() && source.getEntity() instanceof LivingEntity && random.nextFloat() < DROPS_CLAW_WHEN_HURT) {
			dropClaw(level);
		}
		return hurt;
	}

	@Override
	protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean killedByPlayer) {
		super.dropCustomDeathLoot(level, source, killedByPlayer);
		if (killedByPlayer && random.nextFloat() < LEAVES_CLAW_BEHIND) {
			dropClaw(level);
		}
	}

	// ---- Pinching ----

	/** Once, if it has something to pinch with. */
	private boolean pinchesBack(@Nullable DamageSource cause) {
		return !isBaby() && hasBigClaw() && cause != null && cause.getEntity() instanceof Player;
	}

	/** Somebody runs about close by. */
	boolean isRushedAt() {
		return level().getNearestPlayer(getX(), getY(), getZ(), SHY_OF,
				e -> e instanceof Player player && player.isSprinting() && !player.isSpectator()) != null;
	}

	@Override
	protected void customServerAiStep(ServerLevel level) {
		Places.settle(this, HOME);
		super.customServerAiStep(level);
		chased = getTarget() == null ? 0 : chased + 1;
		if (getTarget() != null && (chased > CHASES_FOR || distanceTo(getTarget()) > CHASES_WITHIN)) {
			letItRest();
		}
		if (!hasBigClaw()) {
			if (tickCount % 20 == 0) {
				showClaw(level);
			}
		} else if (tickCount % 5 == 0 && !isBaby() && level.getGameTime() >= pinchedAt + PINCHES_EVERY && level.getDifficulty() != Difficulty.PEACEFUL) {
			level.getEntitiesOfClass(Player.class, getBoundingBox().inflate(0.25, 0.1, 0.25), Crab::hasBareToes).stream().findFirst()
					.ifPresent(player -> doHurtTarget(level, player));
		}
	}

	/** Boots help, and so does watching where you put your feet. */
	private static boolean hasBareToes(Player player) {
		return !player.isCreative() && !player.isSpectator() && !player.isShiftKeyDown() && player.getItemBySlot(EquipmentSlot.FEET).isEmpty();
	}

	/** One pinch settles the matter. */
	@Override
	public boolean doHurtTarget(ServerLevel level, Entity target) {
		boolean hurt = super.doHurtTarget(level, target);
		if (hurt) {
			pinchedAt = level.getGameTime();
			swingForAttack(InteractionHand.MAIN_HAND);
			playSound(AnimalSounds.CRAB_PINCH, 0.8F, 1);
			letItRest();
		}
		return hurt;
	}

	private void letItRest() {
		setTarget(null);
		setLastHurtByMob(null);
		getNavigation().stop();
	}

	// ---- The rest ----

	@Override
	public boolean isFood(ItemStack stack) {
		return stack.is(FOOD);
	}

	@Override
	public @Nullable AgeableMob getBreedOffspring(ServerLevel level, AgeableMob partner) {
		return AnimalContent.CRAB.create(level, EntitySpawnReason.BREEDING);
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.putLong("ClawWholeAt", claw.wholeAt());
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);
		claw = new BigClaw(input.getLongOr("ClawWholeAt", 0));
		if (level() instanceof ServerLevel level) {
			showClaw(level);
		}
	}

	@Override
	protected SoundEvent getAmbientSound() {
		return AnimalSounds.CRAB_CLICK;
	}

	@Override
	public int getAmbientSoundInterval() {
		return 200;
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return AnimalSounds.CRAB_HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return AnimalSounds.CRAB_DEATH;
	}

	@Override
	protected float getSoundVolume() {
		return 0.5F;
	}
}
