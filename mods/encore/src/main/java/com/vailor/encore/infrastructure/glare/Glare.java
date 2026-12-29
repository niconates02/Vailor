package com.vailor.encore.infrastructure.glare;

import com.vailor.core.game.Journeys;
import com.vailor.core.game.LandRights;
import com.vailor.encore.EncoreMod;
import com.vailor.encore.domain.glare.Gloom;
import com.vailor.encore.domain.glare.TorchLeave;
import com.vailor.encore.infrastructure.Belongings;
import com.vailor.encore.infrastructure.EncoreContent;
import com.vailor.encore.infrastructure.EncoreSounds;
import com.vailor.encore.infrastructure.animal.PetsComeAlong;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FollowOwnerGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomFlyingGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** A sulky bush that cannot bear the dark. Where monsters could appear, it goes and grumbles. */
public final class Glare extends TamableAnimal {
	static final TagKey<Item> FOOD = TagKey.create(Registries.ITEM, EncoreMod.id("glare_food"));
	static final TagKey<Item> TORCHES = TagKey.create(Registries.ITEM, EncoreMod.id("glare_torches"));
	static final double OWNER_WITHIN = 16;
	private static final double AREA = 48;
	private static final int MOST_IN_AREA = 2;
	private static final int CHANCE_TO_BEFRIEND = 3;
	private static final float BERRY_MENDS = 4;
	private static final byte HEARTS = 7;
	private static final byte SMOKE = 6;
	private static final float SULKS_PER_TICK = 0.12F;

	private static final EntityDataAccessor<Boolean> DATA_GRUMPY = SynchedEntityData.defineId(Glare.class, EntityDataSerializers.BOOLEAN);

	private boolean lightsTheWay;
	private float sulk;
	private float sulkBefore;

	public Glare(EntityType<? extends Glare> type, Level level) {
		super(type, level);
		moveControl = new FlyingMoveControl<>(this, 20, true);
		setNoGravity(true);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return createAnimalAttributes()
				.add(Attributes.MAX_HEALTH, 14)
				.add(Attributes.FLYING_SPEED, 0.1)
				.add(Attributes.MOVEMENT_SPEED, 0.1);
	}

	/** Lush caves are underground and may be pitch dark, so light is not asked about. */
	public static boolean canSpawn(EntityType<Glare> type, ServerLevelAccessor level, EntitySpawnReason reason, BlockPos pos, RandomSource random) {
		return EntitySpawnReason.isSpawner(reason) || pos.getY() < level.getSeaLevel() && !level.canSeeSky(pos)
				&& (reason != EntitySpawnReason.NATURAL
				|| level.getEntitiesOfClass(Glare.class, new AABB(pos).inflate(AREA)).size() < MOST_IN_AREA);
	}

	@Override
	protected void registerGoals() {
		goalSelector.addGoal(1, new TamableAnimalPanicGoal(1.6));
		goalSelector.addGoal(2, new StayGoal(this));
		goalSelector.addGoal(3, new BreedGoal(this, 1));
		goalSelector.addGoal(4, new TemptGoal(this, 1.2, stack -> stack.is(FOOD), false));
		goalSelector.addGoal(5, new GrumbleAtDarkGoal(this));
		goalSelector.addGoal(6, new FollowOwnerGoal(this, 1.3, 6, 2.5F));
		goalSelector.addGoal(7, new WaterAvoidingRandomFlyingGoal(this, 1));
		goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 8));
	}

	@Override
	protected PathNavigation createNavigation(Level level) {
		FlyingPathNavigation navigation = new FlyingPathNavigation(this, level);
		navigation.setCanOpenDoors(false);
		navigation.setCanFloat(true);
		return navigation;
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder data) {
		super.defineSynchedData(data);
		data.define(DATA_GRUMPY, false);
	}

	// ---- The dark

	static Gloom gloomAt(Level level, BlockPos pos) {
		return new Gloom(level.getBrightness(LightLayer.BLOCK, pos), level.getBrightness(LightLayer.SKY, pos),
				SpawnPlacementTypes.ON_GROUND.isSpawnPositionOk(level, pos, EntityTypes.ZOMBIE));
	}

	public boolean isGrumpy() {
		return entityData.get(DATA_GRUMPY);
	}

	void setGrumpy(boolean grumpy) {
		if (grumpy && !isGrumpy()) {
			playSound(EncoreSounds.GLARE_GRUMBLE, 1, getVoicePitch());
		}
		entityData.set(DATA_GRUMPY, grumpy);
	}

	public boolean lightsTheWay() {
		return lightsTheWay;
	}

	/** Puts one torch down here if it is allowed to. */
	boolean light(ServerLevel level, BlockPos pos) {
		ItemStack torches = getMainHandItem();
		if (!(getOwner() instanceof ServerPlayer owner) || !(torches.getItem() instanceof BlockItem torch) || !torches.is(TORCHES)) {
			return false;
		}
		TorchLeave leave = new TorchLeave(lightsTheWay, true, owner.level() == level && closerThan(owner, OWNER_WITHIN),
				owner.mayBuild(), level.getGameRules().get(GameRules.MOB_GRIEFING));
		BlockState state = torch.getBlock().defaultBlockState();
		if (!leave.isGiven() || !level.getBlockState(pos).isAir() || !state.canSurvive(level, pos)
				|| !LandRights.isOpen(level, pos, this) || !level.setBlockAndUpdate(pos, state)) {
			return false;
		}
		torches.shrink(1);
		level.gameEvent(GameEvent.BLOCK_PLACE, pos, GameEvent.Context.of(this, state));
		state.getSounds(level).placeSound().ifPresent(sound -> playSound(sound.value(), 1, 1));
		if (torches.isEmpty()) {
			owner.sendOverlayMessage(Component.translatable("message.vailor_encore.glare_out_of_torches", getDisplayName()));
		}
		return true;
	}

	// ---- Friends

	@Override
	public InteractionResult mobInteract(Player player, InteractionHand hand) {
		ItemStack held = player.getItemInHand(hand);
		if (held.is(FOOD) && (!isTame() || getHealth() < getMaxHealth())) {
			if (level().isClientSide()) {
				return InteractionResult.SUCCESS;
			}
			eatBerry(player, hand, held);
			return InteractionResult.SUCCESS_SERVER;
		}
		if (!isTame() || !isOwnedBy(player) || hand != InteractionHand.MAIN_HAND || !(held.isEmpty() || held.is(TORCHES))) {
			return super.mobInteract(player, hand);
		}
		if (level().isClientSide()) {
			return InteractionResult.SUCCESS;
		}
		if (held.is(TORCHES)) {
			if (player.isSecondaryUseActive()) {
				Belongings.giveBack(this, player);
			} else {
				takeTorches(player, held);
			}
		} else if (player.isSecondaryUseActive()) {
			lightsTheWay = !lightsTheWay;
			player.sendOverlayMessage(Component.translatable(
					lightsTheWay ? "message.vailor_encore.glare_lights" : "message.vailor_encore.glare_only_warns", getDisplayName()));
			playSound(EncoreSounds.GLARE_AMBIENT, 1, getVoicePitch());
		} else {
			setOrderedToSit(!isOrderedToSit());
			player.sendOverlayMessage(Component.translatable(
					isOrderedToSit() ? "message.vailor_encore.glare_stays" : "message.vailor_encore.glare_follows", getDisplayName()));
		}
		return InteractionResult.SUCCESS_SERVER;
	}

	private void eatBerry(Player player, InteractionHand hand, ItemStack berry) {
		usePlayerItem(player, hand, berry);
		playSound(EncoreSounds.GLARE_EAT, 1, getVoicePitch());
		if (isTame()) {
			heal(BERRY_MENDS);
		} else if (random.nextInt(CHANCE_TO_BEFRIEND) == 0) {
			tame(player);
			setPersistenceRequired();
			level().broadcastEntityEvent(this, HEARTS);
		} else {
			level().broadcastEntityEvent(this, SMOKE);
		}
	}

	/** Tops up what it carries, or swaps it for another kind. */
	private void takeTorches(Player player, ItemStack offered) {
		ItemStack carried = getMainHandItem();
		if (ItemStack.isSameItemSameComponents(carried, offered)) {
			int more = Math.min(offered.getCount(), carried.getMaxStackSize() - carried.getCount());
			carried.grow(more);
			offered.consume(more, player);
		} else {
			ItemStack taken = offered.consumeAndReturn(offered.getCount(), player);
			Belongings.giveBack(this, player);
			setItemInHand(InteractionHand.MAIN_HAND, taken);
		}
		playSound(SoundEvents.ITEM_PICKUP, 0.4F, 1.4F);
		if (!lightsTheWay) {
			player.sendOverlayMessage(Component.translatable("message.vailor_encore.glare_how_to_light", getDisplayName()));
		}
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

	@Override
	public boolean isFood(ItemStack stack) {
		return stack.is(FOOD);
	}

	@Override
	public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob partner) {
		Glare young = EncoreContent.GLARE.create(level, EntitySpawnReason.BREEDING);
		if (young != null && isTame()) {
			young.setOwnerReference(getOwnerReference());
			young.setTame(true, true);
		}
		return young;
	}

	@Override
	public void onRemoval(Entity.RemovalReason reason) {
		super.onRemoval(reason);
		if (reason == Entity.RemovalReason.UNLOADED_TO_CHUNK) {
			Journeys.leftBehind(PetsComeAlong.PETS, this);
		}
	}

	@Override
	public boolean removeWhenFarAway(double distanceSquared) {
		return !isTame();
	}

	// ---- Flight

	@Override
	public void travel(Vec3 input) {
		travelFlying(input, getSpeed());
	}

	@Override
	protected void checkFallDamage(boolean onGround, BlockState on, BlockPos pos) {
	}

	@Override
	protected boolean canFlyToOwner() {
		return true;
	}

	@Override
	public void tick() {
		super.tick();
		if (level().isClientSide()) {
			sulkBefore = sulk;
			sulk = Mth.approach(sulk, isGrumpy() ? 1 : 0, tickCount <= 1 ? 1 : SULKS_PER_TICK);
			if (tickCount <= 1) {
				sulkBefore = sulk;
			}
		}
	}

	/** 0 content, 1 as grumpy as it gets. */
	public float sulk(float partialTick) {
		return Mth.lerp(partialTick, sulkBefore, sulk);
	}

	@Override
	protected SoundEvent getAmbientSound() {
		return isGrumpy() ? EncoreSounds.GLARE_GRUMBLE : EncoreSounds.GLARE_AMBIENT;
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return EncoreSounds.GLARE_HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return EncoreSounds.GLARE_DEATH;
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.putBoolean("lights_the_way", lightsTheWay);
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);
		lightsTheWay = input.getBooleanOr("lights_the_way", false);
	}
}
