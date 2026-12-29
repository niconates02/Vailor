package com.vailor.encore.infrastructure.golem;

import com.vailor.encore.domain.golem.StatueLife;
import com.vailor.encore.domain.golem.StatueStage;
import com.vailor.encore.domain.golem.StatueTimes;
import com.vailor.encore.infrastructure.Belongings;
import com.vailor.encore.infrastructure.EncoreSounds;
import java.util.random.RandomGenerator;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.golem.AbstractGolem;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * A statue that shows whatever it is given, and now and then takes it for a walk. While it stands still it
 * is as solid as a block, so things and other golems can stand on its head.
 */
public final class TuffGolem extends AbstractGolem {
	private static final double SEEN_WITHIN = 16;
	/** Moved further than this while asleep, by a piston or a fall, it takes the new place for its own. */
	private static final double OUT_OF_PLACE = 1.5;
	private static final double ON_THE_SPOT = 0.12;
	private static final int TICKS_BETWEEN_LOOKS = 20;
	private static final float PICKAXE_BITES = 3;
	private static final float TUFF_MENDS = 10;
	private static final float WAKES_PER_TICK = 0.06F;
	private static final float LIFTS_PER_TICK = 0.09F;

	private static final EntityDataAccessor<Integer> DATA_CLOAK = SynchedEntityData.defineId(TuffGolem.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Boolean> DATA_AWAKE = SynchedEntityData.defineId(TuffGolem.class, EntityDataSerializers.BOOLEAN);
	/** On its way with its treasure over its head. */
	private static final EntityDataAccessor<Boolean> DATA_ABOUT = SynchedEntityData.defineId(TuffGolem.class, EntityDataSerializers.BOOLEAN);

	private final StatueLife life;
	private @Nullable Vec3 home;
	private float homeYaw;
	private boolean toldToStay;
	private boolean company;
	private boolean burdened;

	private float awake;
	private float awakeBefore;
	private float lift;
	private float liftBefore;

	public TuffGolem(EntityType<? extends TuffGolem> type, Level level) {
		super(type, level);
		life = new StatueLife(StatueTimes.TUFF_GOLEM, RandomGenerator.of("L64X128MixRandom"));
	}

	public static AttributeSupplier.Builder createAttributes() {
		return createMobAttributes()
				.add(Attributes.MAX_HEALTH, 24)
				.add(Attributes.ARMOR, 6)
				.add(Attributes.MOVEMENT_SPEED, 0.17)
				.add(Attributes.STEP_HEIGHT, 1)
				.add(Attributes.KNOCKBACK_RESISTANCE, 1);
	}

	@Override
	protected void registerGoals() {
		goalSelector.addGoal(0, new WalkAboutGoal(this));
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder data) {
		super.defineSynchedData(data);
		data.define(DATA_CLOAK, DyeColor.WHITE.getId());
		data.define(DATA_AWAKE, false);
		data.define(DATA_ABOUT, false);
	}

	@Override
	public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason reason,
			@Nullable SpawnGroupData group) {
		if (reason != EntitySpawnReason.TRIGGERED) {
			setCloak(DyeColor.byId(random.nextInt(DyeColor.VALUES.size())));
		}
		return super.finalizeSpawn(level, difficulty, reason, group);
	}

	// ---- Its day

	@Override
	protected void customServerAiStep(ServerLevel level) {
		super.customServerAiStep(level);
		if ((tickCount + getId()) % TICKS_BETWEEN_LOOKS == 0 || tickCount <= 1) {
			company = level.getNearestPlayer(this, SEEN_WITHIN) != null;
			burdened = isBurdened(level);
		}
		mindHome();
		StatueStage before = life.stage();
		if (life.tick(company, isHome()) == StatueLife.Event.LOST) {
			stepHome(level);
		}
		StatueStage now = life.stage();
		if (now != before) {
			switch (now) {
				case WAKING -> playSound(EncoreSounds.TUFF_GOLEM_WAKE, 0.7F, getVoicePitch());
				case STILL -> {
					standExactly();
					playSound(EncoreSounds.TUFF_GOLEM_SETTLE, 0.7F, getVoicePitch());
				}
				case OUT, RETURNING, SETTLING -> {
				}
			}
		}
		entityData.set(DATA_AWAKE, now == StatueStage.WAKING || now == StatueStage.OUT || now == StatueStage.RETURNING);
		entityData.set(DATA_ABOUT, isAbout());
	}

	/** On a walk, or free to go on one. */
	boolean isAbout() {
		return mayWalk() && (life.stage() == StatueStage.OUT || life.stage() == StatueStage.RETURNING);
	}

	private boolean mayWalk() {
		return !toldToStay && !burdened && !isPassenger();
	}

	/** Part of a tower: something stands on it, or it stands on another. */
	private boolean isBurdened(ServerLevel level) {
		return !level.getEntities(this, getBoundingBox().inflate(-0.1, 0.1, -0.1),
				other -> other instanceof TuffGolem || other.getY() >= getBoundingBox().maxY - 0.05).isEmpty();
	}

	/** Where it is put down is where it belongs. A lead takes it somewhere new. */
	private void mindHome() {
		if (isLeashed()) {
			home = null;
		} else if (onGround() && (home == null || life.stage() == StatueStage.STILL && position().distanceTo(home) > OUT_OF_PLACE)) {
			home = position();
			homeYaw = getYRot();
		}
	}

	private boolean isHome() {
		return home == null || !mayWalk()
				|| position().subtract(home).horizontalDistance() < ON_THE_SPOT && Math.abs(getY() - home.y) < 0.6;
	}

	/** Its way is blocked, so it is simply back. If its place is taken, it makes do with where it is. */
	private void stepHome(ServerLevel level) {
		if (home == null) {
			return;
		}
		if (!level.isLoaded(BlockPos.containing(home)) || !level.noCollision(this, getBoundingBox().move(home.subtract(position())))) {
			home = position();
			homeYaw = getYRot();
			return;
		}
		level.sendParticles(ParticleTypes.POOF, getX(), getY(0.5), getZ(), 8, 0.3, 0.3, 0.3, 0.02);
		getNavigation().stop();
		snapTo(home.x, home.y, home.z, homeYaw, 0);
		level.sendParticles(ParticleTypes.POOF, getX(), getY(0.5), getZ(), 8, 0.3, 0.3, 0.3, 0.02);
	}

	private void standExactly() {
		getNavigation().stop();
		setDeltaMovement(Vec3.ZERO);
		if (home != null && isHome() && mayWalk()) {
			snapTo(home.x, getY(), home.z, homeYaw, 0);
		}
		yBodyRot = getYRot();
		yHeadRot = getYRot();
	}

	@Nullable Vec3 home() {
		return home;
	}

	float homeYaw() {
		return homeYaw;
	}

	public StatueLife life() {
		return life;
	}

	public boolean isToldToStay() {
		return toldToStay;
	}

	// ---- What people do with it

	/** Hold something out and it takes one. It always gives back what it had. */
	@Override
	public InteractionResult mobInteract(Player player, InteractionHand hand) {
		if (hand != InteractionHand.MAIN_HAND) {
			return InteractionResult.PASS;
		}
		if (level().isClientSide()) {
			return InteractionResult.SUCCESS;
		}
		ItemStack offered = player.getItemInHand(hand);
		DyeColor dye = offered.get(DataComponents.DYE);
		if (offered.isEmpty() && player.isSecondaryUseActive()) {
			toldToStay = !toldToStay;
			player.sendOverlayMessage(Component.translatable(toldToStay ? "message.vailor_encore.golem_stays" : "message.vailor_encore.golem_walks"));
			playSound(EncoreSounds.TUFF_GOLEM_NOD, 0.7F, getVoicePitch());
		} else if (offered.is(Items.TUFF) && getHealth() < getMaxHealth()) {
			offered.consume(1, player);
			heal(TUFF_MENDS);
			Blocks.TUFF.defaultBlockState().getSounds(level()).placeSound().ifPresent(sound -> playSound(sound.value(), 1, 1));
		} else if (dye != null && dye != cloak()) {
			offered.consume(1, player);
			setCloak(dye);
			playSound(SoundEvents.DYE_USE, 1, 1);
		} else if (offered.isEmpty() && getMainHandItem().isEmpty()) {
			life.wake();
		} else {
			trade(player, offered);
		}
		return InteractionResult.SUCCESS_SERVER;
	}

	private void trade(Player player, ItemStack offered) {
		boolean takes = !offered.isEmpty() && !ItemStack.isSameItemSameComponents(offered, getMainHandItem());
		ItemStack taken = takes ? offered.consumeAndReturn(1, player) : ItemStack.EMPTY;
		Belongings.giveBack(this, player);
		setItemInHand(InteractionHand.MAIN_HAND, taken);
		playSound(takes ? EncoreSounds.TUFF_GOLEM_TAKE : EncoreSounds.TUFF_GOLEM_GIVE, 0.7F, getVoicePitch());
	}

	public DyeColor cloak() {
		return DyeColor.byId(entityData.get(DATA_CLOAK));
	}

	public void setCloak(DyeColor colour) {
		entityData.set(DATA_CLOAK, colour.getId());
	}

	// ---- Made of stone

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
		ItemStack weapon = source.getWeaponItem();
		return super.hurtServer(level, source, weapon != null && weapon.is(ItemTags.PICKAXES) ? damage * PICKAXE_BITES : damage);
	}

	/** The game would drop what a mob holds only sometimes, and worn down. {@link #dropEquipment} does it properly. */
	@Override
	protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean killedByPlayer) {
	}

	@Override
	protected void dropEquipment(ServerLevel level) {
		super.dropEquipment(level);
		Belongings.drop(this, level);
	}

	/** Falling out of the world would take somebody's treasure with it. */
	@Override
	protected void onBelowWorld() {
		if (home != null && level() instanceof ServerLevel level && home.y > level.getMinY()) {
			setDeltaMovement(Vec3.ZERO);
			fallDistance = 0;
			snapTo(home.x, home.y, home.z, homeYaw, 0);
		} else {
			super.onBelowWorld();
		}
	}

	@Override
	public boolean causeFallDamage(double distance, float multiplier, DamageSource source) {
		return false;
	}

	@Override
	public boolean canUsePortal(boolean ignorePassenger) {
		return false;
	}

	@Override
	public boolean canBeCollidedWith(@Nullable Entity other) {
		return isAlive() && !entityData.get(DATA_ABOUT);
	}

	@Override
	public boolean isPushable() {
		return entityData.get(DATA_ABOUT) && super.isPushable();
	}

	@Override
	public boolean isPushedByFluid() {
		return false;
	}

	@Override
	protected void playStepSound(BlockPos pos, BlockState state) {
		playSound(EncoreSounds.TUFF_GOLEM_STEP, 0.35F, getVoicePitch());
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return EncoreSounds.TUFF_GOLEM_HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return EncoreSounds.TUFF_GOLEM_DEATH;
	}

	// ---- What it shows

	@Override
	public void tick() {
		super.tick();
		if (level().isClientSide()) {
			boolean first = tickCount <= 1;
			awakeBefore = awake;
			liftBefore = lift;
			awake = Mth.approach(awake, entityData.get(DATA_AWAKE) ? 1 : 0, first ? 1 : WAKES_PER_TICK);
			lift = Mth.approach(lift, entityData.get(DATA_ABOUT) ? 1 : 0, first ? 1 : LIFTS_PER_TICK);
			if (first) {
				awakeBefore = awake;
				liftBefore = lift;
			}
		}
	}

	/** 0 a statue, 1 wide awake. */
	public float awake(float partialTick) {
		return Mth.lerp(partialTick, awakeBefore, awake);
	}

	/** 0 its treasure held before its chest, 1 carried over its head. */
	public float lift(float partialTick) {
		return Mth.lerp(partialTick, liftBefore, lift);
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.store("cloak", DyeColor.CODEC, cloak());
		output.putString("statue_stage", life.stage().name());
		output.putInt("statue_ticks", life.ticksLeft());
		output.putBoolean("told_to_stay", toldToStay);
		output.storeNullable("home", Vec3.CODEC, home);
		output.putFloat("home_yaw", homeYaw);
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);
		setCloak(input.read("cloak", DyeColor.CODEC).orElse(DyeColor.WHITE));
		StatueStage stage = StatueStage.byName(input.getStringOr("statue_stage", ""));
		life.resume(stage, input.getIntOr("statue_ticks", life.ticksLeft()));
		toldToStay = input.getBooleanOr("told_to_stay", false);
		home = input.read("home", Vec3.CODEC).orElse(null);
		homeYaw = input.getFloatOr("home_yaw", getYRot());
		entityData.set(DATA_AWAKE, stage == StatueStage.WAKING || stage == StatueStage.OUT || stage == StatueStage.RETURNING);
		entityData.set(DATA_ABOUT, isAbout());
	}
}
