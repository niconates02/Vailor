package com.vailor.encore.infrastructure.hunger;

import com.vailor.core.game.LandRights;
import com.vailor.encore.EncoreMod;
import com.vailor.encore.domain.hunger.HungerLife;
import com.vailor.encore.domain.hunger.HungerLife.Stage;
import com.vailor.encore.domain.hunger.Morsel;
import com.vailor.encore.infrastructure.EncoreSounds;
import com.vailor.encore.infrastructure.Honours;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * A mouth on legs that hides in the ground, with only its flat top to be seen. What it swallows by itself it only keeps: see {@link Stomach}.
 * What a player feeds it by hand it eats, and spits out the enchantments as a book.
 */
public final class GreatHunger extends PathfinderMob {
	public static final TagKey<EntityType<?>> MENU = TagKey.create(Registries.ENTITY_TYPE, EncoreMod.id("great_hunger_eats"));
	public static final TagKey<Block> HIDES_IN = TagKey.create(Registries.BLOCK, EncoreMod.id("great_hunger_hides_in"));
	private static final EntityDimensions HUMP = EntityDimensions.fixed(1.3F, 0.4F);
	private static final double AREA = 96;
	private static final int XP = 5;
	private static final int LOOKS_EVERY = 5;
	/** A thing just dropped is somebody's a while longer. */
	private static final int LIES_FOR = 100;
	private static final double MOUTH = 0.5;
	private static final float SUNK_PER_TICK = 0.08F;
	private static final float RISES_PER_TICK = 0.12F;
	private static final float JAW_PER_TICK = 0.12F;
	private static final float SNAP_PER_TICK = 0.5F;
	private static final float CHEW = 0.35F;

	private static final EntityDataAccessor<Integer> DATA_STAGE = SynchedEntityData.defineId(GreatHunger.class, EntityDataSerializers.INT);

	private final Stomach stomach = new Stomach();
	private final LandRights rights = new LandRights();
	private HungerLife life = new HungerLife(Stage.LURKS, 0);
	private ItemStack meal = ItemStack.EMPTY;
	private @Nullable UUID feeder;
	private float sunk = -1;
	private float sunkBefore;
	private float hidden = -1;
	private float hiddenBefore;
	private float jaw;
	private float jawBefore;

	public GreatHunger(EntityType<? extends GreatHunger> type, Level level) {
		super(type, level);
		xpReward = XP;
		// It begins in the ground, which was not known yet when its size was first asked for.
		refreshDimensions();
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 40).add(Attributes.MOVEMENT_SPEED, 0.2).add(Attributes.ATTACK_DAMAGE, 4)
				.add(Attributes.KNOCKBACK_RESISTANCE, 0.9);
	}

	public static boolean canSpawn(EntityType<GreatHunger> type, ServerLevelAccessor level, EntitySpawnReason reason, BlockPos pos, RandomSource random) {
		return level.getBlockState(pos.below()).is(HIDES_IN) && (reason != EntitySpawnReason.NATURAL && reason != EntitySpawnReason.CHUNK_GENERATION
				|| level.getEntitiesOfClass(GreatHunger.class, new AABB(pos).inflate(AREA)).isEmpty());
	}

	@Override
	protected void registerGoals() {
		goalSelector.addGoal(0, new FloatGoal(this));
		goalSelector.addGoal(1, new LieLowGoal(this));
		goalSelector.addGoal(2, new PanicGoal(this, 1.5));
		goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 1, 0.1F));
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder data) {
		super.defineSynchedData(data);
		data.define(DATA_STAGE, Stage.LURKS.ordinal());
	}

	public Stage stage() {
		return Stage.values()[Math.clamp(entityData.get(DATA_STAGE), 0, Stage.values().length - 1)];
	}

	/** Whether it keeps to its place, all of it hidden or with its back and its mouth showing. */
	public boolean isInTheGround() {
		return stage() != Stage.WALKS;
	}

	public Stomach stomach() {
		return stomach;
	}

	@Override
	public void onSyncedDataUpdated(EntityDataAccessor<?> accessor) {
		super.onSyncedDataUpdated(accessor);
		if (DATA_STAGE.equals(accessor)) {
			refreshDimensions();
		}
	}

	@Override
	protected EntityDimensions getDefaultDimensions(Pose pose) {
		return isInTheGround() ? HUMP : super.getDefaultDimensions(pose);
	}

	// ---- Hunting

	@Override
	protected void customServerAiStep(ServerLevel level) {
		super.customServerAiStep(level);
		stomach.remember(this);
		boolean looks = life.isAboutToOpen() || life.stage() == Stage.LURKS && tickCount % LOOKS_EVERY == 0;
		switch (life.tick(looks && smellsSomething(level))) {
			case GAPE -> playSound(EncoreSounds.GREAT_HUNGER_GAPE, 1, getVoicePitch());
			case SNAP -> snap(level);
			case SWALLOWED -> digest(level);
			case NOTHING -> { }
		}
		if (life.stage() == Stage.CHEWS && tickCount % 12 == 0) {
			playSound(EncoreSounds.GREAT_HUNGER_CHEW, 0.8F, getVoicePitch());
		}
		show();
	}

	private void show() {
		entityData.set(DATA_STAGE, life.stage().ordinal());
	}

	private AABB reach() {
		return getBoundingBox().inflate(MOUTH, 0, MOUTH).expandTowards(0, 0.6, 0);
	}

	private boolean smellsSomething(ServerLevel level) {
		return !level.getEntitiesOfClass(Player.class, reach(), this::bites).isEmpty()
				|| creatures(level).stream().anyMatch(prey -> mayTake(level, prey)) || loose(level).stream().anyMatch(thing -> mayTake(level, thing));
	}

	/** On its own account it takes nothing where creatures may not change the world, or from ground that somebody guards. */
	private boolean mayTake(ServerLevel level, Entity prey) {
		return level.getGameRules().get(GameRules.MOB_GRIEFING) && rights.allow(level, prey.blockPosition(), this);
	}

	private boolean bites(Player player) {
		return canAttack(player) && !player.isSpectator() && player.canBeSeenAsEnemy();
	}

	private List<Mob> creatures(ServerLevel level) {
		return stomach.hasRoomForACreature() ? level.getEntitiesOfClass(Mob.class, reach(), other -> other != this && isEdible(other)) : List.of();
	}

	static boolean isEdible(Mob other) {
		boolean owned = other instanceof OwnableEntity pet && pet.getOwnerReference() != null;
		return other.isAlive() && new Morsel(other.is(MENU), other.hasCustomName(), owned, other.isLeashed() || other.isPassenger() || other.isVehicle(),
				other.isPersistenceRequired()).isEdible();
	}

	private List<ItemEntity> loose(ServerLevel level) {
		return level.getEntitiesOfClass(ItemEntity.class, reach(), item -> item.isAlive() && item.getAge() >= LIES_FOR && !item.hasPickUpDelay()
				&& stomach.hasRoomFor(item.getItem()));
	}

	private void snap(ServerLevel level) {
		playSound(EncoreSounds.GREAT_HUNGER_SNAP, 1.2F, getVoicePitch());
		for (Player player : level.getEntitiesOfClass(Player.class, reach(), this::bites)) {
			doHurtTarget(level, player);
		}
		creatures(level).stream().filter(prey -> mayTake(level, prey)).findFirst().ifPresent(stomach::swallow);
		for (ItemEntity item : loose(level)) {
			if (stomach.hasRoomFor(item.getItem()) && mayTake(level, item)) {
				stomach.swallow(item.getItem().copy());
				item.discard();
			}
		}
	}

	// ---- Being fed

	/** Sneaking, because the item is gone afterwards: nobody should lose a sword to a stray click. */
	@Override
	protected InteractionResult mobInteract(Player player, InteractionHand hand) {
		ItemStack offered = player.getItemInHand(hand);
		if (offered.is(Items.ENCHANTED_BOOK) || EnchantmentHelper.getEnchantmentsForCrafting(offered).isEmpty()) {
			return super.mobInteract(player, hand);
		}
		if (level().isClientSide()) {
			return InteractionResult.SUCCESS;
		}
		if (!player.isSecondaryUseActive()) {
			player.sendOverlayMessage(Component.translatable("message.vailor_encore.great_hunger_how_to_feed", offered.getHoverName()));
			return InteractionResult.SUCCESS_SERVER;
		}
		if (!meal.isEmpty() || !life.feed()) {
			player.sendOverlayMessage(Component.translatable("message.vailor_encore.great_hunger_busy"));
			return InteractionResult.SUCCESS_SERVER;
		}
		meal = offered.consumeAndReturn(1, player);
		feeder = player.getUUID();
		playSound(EncoreSounds.GREAT_HUNGER_SNAP, 1, getVoicePitch());
		show();
		return InteractionResult.SUCCESS_SERVER;
	}

	/** Until now the meal was still whole, and would have come back. */
	private void digest(ServerLevel level) {
		if (meal.isEmpty()) {
			return;
		}
		ItemStack book = new ItemStack(Items.ENCHANTED_BOOK);
		EnchantmentHelper.setEnchantments(book, EnchantmentHelper.getEnchantmentsForCrafting(meal));
		Player to = feeder == null ? null : level.getPlayerByUUID(feeder);
		meal = ItemStack.EMPTY;
		feeder = null;
		ItemEntity spat = new ItemEntity(level, getX(), getY() + 0.6, getZ(), book);
		Vec3 way = to == null ? Vec3.ZERO : to.position().subtract(position()).multiply(1, 0, 1);
		spat.setDeltaMovement(way.normalize().scale(Math.min(0.3, way.length() * 0.08)).add(0, 0.3, 0));
		spat.setDefaultPickUpDelay();
		level.addFreshEntity(spat);
		playSound(EncoreSounds.GREAT_HUNGER_BURP, 1.2F, getVoicePitch());
		if (to instanceof ServerPlayer player) {
			Honours.grant(player, "feed_great_hunger");
		}
	}

	// ---- Giving back

	@Override
	public void die(DamageSource source) {
		super.die(source);
		giveBack();
	}

	/** However it goes: killed, removed by a command, or gone for good in another way. Merely unloaded it keeps everything. */
	@Override
	public void onRemoval(RemovalReason reason) {
		super.onRemoval(reason);
		if (reason.shouldDestroy()) {
			giveBack();
		}
	}

	private void giveBack() {
		if (level() instanceof ServerLevel level) {
			if (!meal.isEmpty()) {
				stomach.swallow(meal);
				meal = ItemStack.EMPTY;
			}
			stomach.empty(level, this);
		}
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
		boolean hurt = super.hurtServer(level, source, damage);
		if (hurt) {
			life.flee();
			show();
		}
		return hurt;
	}

	@Override
	public boolean removeWhenFarAway(double distanceSquared) {
		return false;
	}

	@Override
	public boolean isPushable() {
		return !isInTheGround() && super.isPushable();
	}

	// ---- For the eye

	@Override
	public void tick() {
		super.tick();
		if (!level().isClientSide()) {
			return;
		}
		boolean down = isInTheGround();
		if (sunk < 0) {
			sunk = down ? 1 : 0;
		}
		sunkBefore = sunk;
		sunk = Mth.approach(sunk, down ? 1 : 0, SUNK_PER_TICK);
		float hides = stage() == Stage.LURKS ? 1 : 0;
		if (hidden < 0) {
			hidden = hides;
		}
		hiddenBefore = hidden;
		hidden = Mth.approach(hidden, hides, RISES_PER_TICK);
		if (sunk != sunkBefore || hidden != hiddenBefore) {
			crumble();
		}
		jawBefore = jaw;
		float wanted = switch (stage()) {
			case GAPES -> 1;
			case CHEWS -> CHEW * (0.5F + 0.5F * Mth.sin(tickCount * 0.55F));
			default -> 0;
		};
		jaw = Mth.approach(jaw, wanted, wanted < jaw ? SNAP_PER_TICK : JAW_PER_TICK);
	}

	private void crumble() {
		BlockState ground = level().getBlockState(getOnPos());
		if (!ground.isAir()) {
			for (int i = 0; i < 3; i++) {
				level().addParticle(new BlockParticleOption(ParticleTypes.BLOCK, ground), getRandomX(0.7), getY() + 0.1, getRandomZ(0.7), 0, 0.1, 0);
			}
		}
	}

	/** 1 in the ground, 0 on its feet. */
	public float sunk(float partialTick) {
		return Mth.lerp(partialTick, sunkBefore, Math.max(0, sunk));
	}

	/** 1 with its back below the grass and its eyes shut, 0 with both above it. */
	public float hidden(float partialTick) {
		return Mth.lerp(partialTick, hiddenBefore, Math.max(0, hidden));
	}

	/** 0 shut, 1 wide open. */
	public float jaw(float partialTick) {
		return Mth.lerp(partialTick, jawBefore, jaw);
	}

	@Override
	public int getAmbientSoundInterval() {
		return 400;
	}

	@Override
	protected SoundEvent getAmbientSound() {
		return EncoreSounds.GREAT_HUNGER_AMBIENT;
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return EncoreSounds.GREAT_HUNGER_HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return EncoreSounds.GREAT_HUNGER_DEATH;
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.putString("hunger_stage", life.stage().name());
		output.putInt("hunger_ticks", life.ticks());
		output.store("meal", ItemStack.OPTIONAL_CODEC, meal);
		if (feeder != null) {
			output.store("feeder", UUIDUtil.CODEC, feeder);
		}
		stomach.save(output);
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);
		meal = input.read("meal", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY);
		feeder = input.read("feeder", UUIDUtil.CODEC).orElse(null);
		life = new HungerLife(stageNamed(input.getStringOr("hunger_stage", "")), input.getIntOr("hunger_ticks", 0));
		stomach.load(input);
		show();
	}

	private Stage stageNamed(String name) {
		// A meal always has to be chewed to its end.
		return !meal.isEmpty() ? Stage.CHEWS : Optional.of(name).filter(known -> List.of("CHEWS", "WALKS").contains(known)).map(Stage::valueOf).orElse(Stage.LURKS);
	}
}
