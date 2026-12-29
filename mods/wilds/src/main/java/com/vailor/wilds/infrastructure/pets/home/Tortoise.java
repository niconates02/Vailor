package com.vailor.wilds.infrastructure.pets.home;

import com.vailor.wilds.domain.animal.DailyRhythm;
import com.vailor.wilds.domain.animal.Habits;
import com.vailor.wilds.domain.animal.Trust;
import com.vailor.wilds.domain.pets.Curl;
import com.vailor.wilds.domain.pets.Dugout;
import com.vailor.wilds.infrastructure.kit.AnimalType;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/**
 * In no hurry. It draws into its shell when something frightens it, and sleeps the cold away dug into
 * the ground, unless a fire or a meal keeps it up. Its owner can sit on it and see where it goes.
 */
public final class Tortoise extends HomePet {
	public static final int COATS = 3;
	private static final EntityDataAccessor<Boolean> DUG_IN =
			SynchedEntityData.defineId(Tortoise.class, EntityDataSerializers.BOOLEAN);
	private static final Habits HABITS = Habits.active(DailyRhythm.BY_DAY).livingWithin(24).wonBy(new Trust.Rules(6, 2));
	private static final TagKey<Item> FOOD = AnimalType.itemTag("tortoise_food");
	private static final Voice VOICE = Voice.of("tortoise", "hiss", 900);
	private static final SoundEvent DIG = AnimalType.sound("entity.tortoise.dig");
	private static final int LOOKS_EVERY = 20;
	private static final double FEARS_WITHIN = 5;
	/** Share of a blow that gets through the shell. */
	private static final float THROUGH = 0.2F;
	/** Its young take this many times longer than others to grow up. */
	private static final int GROWS_SLOWER = 5;

	private Curl hiding = Curl.OPEN;
	private long fedAt;

	public Tortoise(EntityType<? extends Tortoise> type, Level level) {
		super(type, level);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Animal.createAnimalAttributes().add(Attributes.MAX_HEALTH, 30).add(Attributes.MOVEMENT_SPEED, 0.09)
				.add(Attributes.ARMOR, 4).add(Attributes.KNOCKBACK_RESISTANCE, 0.8).add(Attributes.STEP_HEIGHT, 1);
	}

	@Override
	Voice voice() {
		return VOICE;
	}

	@Override
	protected Habits habits() {
		return HABITS;
	}

	@Override
	protected TagKey<Item> food() {
		return FOOD;
	}

	/** It would not get far. */
	@Override
	protected float shyWithin() {
		return 0;
	}

	@Override
	protected boolean panicsFrom(DamageSource cause) {
		return cause.is(DamageTypeTags.PANIC_ENVIRONMENTAL_CAUSES);
	}

	@Override
	protected int chooseVariant(ServerLevelAccessor level, RandomSource random) {
		return random.nextInt(COATS);
	}

	@Override
	protected void registerGoals() {
		super.registerGoals();
		goalSelector.addGoal(1, new Goal() {
			{
				setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
			}

			@Override
			public boolean canUse() {
				return isPosing() || isDugIn();
			}

			@Override
			public void start() {
				getNavigation().stop();
			}
		});
	}

	// ---- Shell and burrow ----

	public boolean isDugIn() {
		return entityData.get(DUG_IN);
	}

	private boolean isTooCold(ServerLevel level) {
		BlockPos pos = blockPosition();
		return Dugout.isTooCold(level.getBiome(pos).value().coldEnoughToSnow(pos, level.getSeaLevel()), level.getBrightness(LightLayer.BLOCK, pos));
	}

	@Override
	protected void customServerAiStep(ServerLevel level) {
		super.customServerAiStep(level);
		long now = level.getGameTime();
		if (isBaby() && tickCount % GROWS_SLOWER != 0) {
			setAge(getAge() - 1);
		}
		if (tickCount % LOOKS_EVERY == 0) {
			if (!level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(FEARS_WITHIN), other -> other instanceof Enemy
					&& other.isAlive() && getSensing().hasLineOfSight(other)).isEmpty()) {
				hiding = hiding.frightened(now);
			}
			boolean soft = onGround() && (getBlockStateOn().is(BlockTags.SUBSTRATE_OVERWORLD) || getBlockStateOn().is(BlockTags.SAND)
					|| getBlockStateOn().is(BlockTags.SNOW));
			boolean sleeps = !isPassenger() && Dugout.sleeps(isTooCold(level), soft, fedAt, now);
			if (sleeps && !isDugIn()) {
				ejectPassengers();
				playSound(DIG, 0.6F, 1);
			}
			entityData.set(DUG_IN, sleeps);
		}
		boolean hides = hiding.isCurled(now);
		if (hides && !isPosing()) {
			call();
		}
		pose(hides);
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
		boolean shelled = (isPosing() || isDugIn()) && !source.is(DamageTypeTags.BYPASSES_ARMOR);
		boolean hurt = super.hurtServer(level, source, shelled ? damage * THROUGH : damage);
		if (hurt && source.getEntity() != null) {
			hiding = hiding.frightened(level.getGameTime());
		}
		return hurt;
	}

	@Override
	public boolean isPushable() {
		return !isDugIn() && super.isPushable();
	}

	// ---- Meals and rides ----

	@Override
	public InteractionResult mobInteract(Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (isFood(stack) && !level().isClientSide()) {
			fedAt = level().getGameTime();
			if (isDugIn()) {
				stack.consume(1, player);
				entityData.set(DUG_IN, false);
				playEatingSound();
				return InteractionResult.SUCCESS_SERVER;
			}
		}
		// An empty hand climbs on, a crouching one gives orders. It cannot be the other way round: who crouches gets off.
		if (isTame() && !isBaby() && isOwnedBy(player) && stack.isEmpty() && !player.isSecondaryUseActive() && !isVehicle()
				&& !isDugIn() && !isPosing()) {
			if (!level().isClientSide()) {
				player.startRiding(this);
			}
			return InteractionResult.SUCCESS;
		}
		return super.mobInteract(player, hand);
	}

	@Override
	protected void patted(ServerPlayer owner) {
		keeping().nextOrder(owner);
	}

	// ---- Body ----

	@Override
	protected @Nullable SoundEvent getAmbientSound() {
		return isDugIn() || isPosing() ? null : super.getAmbientSound();
	}

	@Override
	protected void playStepSound(BlockPos pos, BlockState state) {
		playSound(SoundEvents.TURTLE_SHAMBLE, 0.1F, 0.8F);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder data) {
		super.defineSynchedData(data);
		data.define(DUG_IN, false);
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.putLong("FedAt", fedAt);
		output.putBoolean("DugIn", isDugIn());
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);
		fedAt = input.getLongOr("FedAt", 0);
		entityData.set(DUG_IN, input.getBooleanOr("DugIn", false));
	}
}
