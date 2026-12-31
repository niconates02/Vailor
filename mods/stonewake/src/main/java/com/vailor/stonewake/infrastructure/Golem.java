package com.vailor.stonewake.infrastructure;

import com.vailor.core.game.Journeys;
import com.vailor.stonewake.domain.Mending;
import com.vailor.stonewake.domain.Order;
import com.vailor.stonewake.infrastructure.base.FollowOwnerGoal;
import com.vailor.stonewake.infrastructure.base.GolemsComeAlong;
import com.vailor.stonewake.infrastructure.base.Peace;
import com.vailor.stonewake.infrastructure.base.RestGoal;
import com.vailor.stonewake.infrastructure.base.StayAboutGoal;
import com.vailor.stonewake.infrastructure.base.Stores;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.ContainerUser;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityReference;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.animal.golem.AbstractGolem;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.ContainerOpenersCounter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * What the golems that people build have in common: an owner, the order they were last given, a home,
 * repair, and peace with everybody who is no enemy. What each of them does of its own it adds in {@link #addWork}.
 */
public abstract class Golem extends AbstractGolem implements OwnableEntity, ContainerUser {
	private static final EntityDataAccessor<Boolean> DATA_RESTING = SynchedEntityData.defineId(Golem.class, EntityDataSerializers.BOOLEAN);

	/** Work goes in between these two. */
	protected static final int FIRST_WORK = 2;
	protected static final int LAST_WORK = 5;

	private @Nullable EntityReference<LivingEntity> owner;
	private Order order = firstOrder();
	private @Nullable GlobalPos home;
	/** Whoever clicked was told what is wrong. The next click counts as an order again. */
	private boolean toldTrouble;
	private @Nullable BlockPos openChest;

	protected Golem(EntityType<? extends Golem> type, Level level) {
		super(type, level);
	}

	protected static AttributeSupplier.Builder createAttributes(double health, double speed) {
		return createMobAttributes()
				.add(Attributes.MAX_HEALTH, health)
				.add(Attributes.MOVEMENT_SPEED, speed)
				.add(Attributes.FOLLOW_RANGE, 32)
				.add(Attributes.STEP_HEIGHT, 1)
				.add(Attributes.KNOCKBACK_RESISTANCE, 0.5);
	}

	/** Called while the golem is still being made: none of its own fields are there yet. */
	@Override
	protected final void registerGoals() {
		if (swims()) {
			goalSelector.addGoal(0, new FloatGoal(this));
		}
		goalSelector.addGoal(1, new RestGoal(this));
		addWork();
		goalSelector.addGoal(LAST_WORK + 1, new FollowOwnerGoal(this));
		goalSelector.addGoal(LAST_WORK + 2, new StayAboutGoal(this));
		goalSelector.addGoal(LAST_WORK + 3, new LookAtPlayerGoal(this, Player.class, 6));
		goalSelector.addGoal(LAST_WORK + 4, new RandomLookAroundGoal(this));
	}

	/** Adds the goals only this kind has, from {@link #FIRST_WORK} to {@link #LAST_WORK}. A golem told to follow does so once none of them runs. */
	protected abstract void addWork();

	protected abstract StonewakeSounds.Voice voice();

	/** What a new one does before anybody tells it. Asked while it is still being made. */
	protected Order firstOrder() {
		return Order.HOME;
	}

	/** Whether it stays at the surface of water. Asked while it is still being made. */
	protected boolean swims() {
		return true;
	}

	/** How it follows its owner. */
	public FollowOwnerGoal.Pace pace() {
		return FollowOwnerGoal.Pace.HEAVY;
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder data) {
		super.defineSynchedData(data);
		data.define(DATA_RESTING, false);
	}

	@Override
	protected void customServerAiStep(ServerLevel level) {
		super.customServerAiStep(level);
		if (home == null || order == Order.HOME && home.dimension() != level.dimension()) {
			makeHome();
		}
		entityData.set(DATA_RESTING, restsNow());
		if (trouble() == null) {
			toldTrouble = false;
		}
	}

	// ---- Owner and orders

	@Override
	public final @Nullable EntityReference<LivingEntity> getOwnerReference() {
		return owner;
	}

	public final void setOwner(@Nullable LivingEntity owner) {
		this.owner = EntityReference.of(owner);
	}

	public final boolean isOwnedBy(Entity somebody) {
		return owner != null && owner.getUUID().equals(somebody.getUUID());
	}

	/** Its owner, if they are in the same world and can be followed. */
	public final @Nullable LivingEntity ownerHere() {
		LivingEntity somebody = getOwner();
		return somebody != null && somebody.level() == level() && somebody.isAlive() && !somebody.isSpectator() ? somebody : null;
	}

	public final Order order() {
		return order;
	}

	/** Told to stay about, its home is where it stands. */
	public final void setOrder(Order order) {
		this.order = order;
		if (order == Order.HOME) {
			makeHome();
		}
		getNavigation().stop();
		orderChanged();
	}

	/** Something was told, perhaps the same again somewhere else. */
	protected void orderChanged() {
	}

	private void makeHome() {
		home = GlobalPos.of(level().dimension(), blockPosition());
	}

	/** The middle of the ground it looks after. */
	public final BlockPos home() {
		return home == null || home.dimension() != level().dimension() ? blockPosition() : home.pos();
	}

	/** How far from home it may be with nothing to do. */
	public int staysWithin() {
		return 6;
	}

	/** How far it walks at once with nothing to do. */
	public int strollsAsFarAs() {
		return 4;
	}

	/** Ticks it stands between two strolls, more or less. */
	public int strollsEvery() {
		return 160;
	}

	/** A few steps for no reason. */
	public void stroll(Vec3 to) {
		getNavigation().moveTo(to.x, to.y, to.z, 0.7);
	}

	/** For whoever looks into what it is about: its goals, where it goes, and its home. */
	public String doing() {
		return goalSelector.getAvailableGoals().stream().filter(goal -> goal.isRunning()).map(goal -> goal.getGoal().getClass().getSimpleName()).toList() + " on the way to "
				+ (getNavigation().isDone() ? "nowhere" : getNavigation().getTargetPos()) + ", home " + home();
	}

	/** Whether it stands still this moment. A golem may have times of rest of its own. */
	protected boolean restsNow() {
		return order == Order.REST;
	}

	/** Stands still with its head down. */
	public final boolean isResting() {
		return entityData.get(DATA_RESTING);
	}

	/** Nobody holds it, on a lead or in a boat. */
	public final boolean isFree() {
		return !mayBeLeashed() && !isPassenger();
	}

	/** Whether it is about its own work, at home and free. */
	public final boolean isAtWork() {
		return order == Order.HOME && !restsNow() && isFree();
	}

	/** What keeps it from its work, for whoever clicks it, or null. */
	protected @Nullable Component trouble() {
		return null;
	}

	/** A message of this kind of golem: {@code message.vailor_stonewake.hay_golem.<what>}. */
	protected final Component says(String what) {
		return Component.translatable("message.vailor_stonewake." + BuiltInRegistries.ENTITY_TYPE.getKey(getType()).getPath() + "." + what, getDisplayName());
	}

	/** For a kind that takes other things than its own material, override this and ask {@code super} last. */
	@Override
	protected InteractionResult mobInteract(Player player, InteractionHand hand) {
		ItemStack held = player.getItemInHand(hand);
		if (held.is(StonewakeTags.repairs(getType()))) {
			return repair(player, held);
		}
		if (hand != InteractionHand.MAIN_HAND || !held.isEmpty()) {
			return InteractionResult.PASS;
		}
		if (player instanceof ServerPlayer asked) {
			clicked(asked);
		}
		return InteractionResult.SUCCESS;
	}

	/** So many pieces make it whole when it is all but gone. */
	protected int piecesToMend() {
		return 5;
	}

	private InteractionResult repair(Player player, ItemStack material) {
		float mended = Mending.after(getHealth(), getMaxHealth(), piecesToMend());
		if (mended <= getHealth()) {
			return InteractionResult.PASS;
		}
		if (!level().isClientSide()) {
			setHealth(mended);
			material.consume(1, player);
			playSound(voice().step(), 1, 1.2F);
		}
		return InteractionResult.SUCCESS;
	}

	private void clicked(ServerPlayer player) {
		Component trouble = trouble();
		if (owner == null) {
			setOwner(player);
			player.sendOverlayMessage(says("yours"));
		} else if (trouble != null && !toldTrouble) {
			toldTrouble = true;
			player.sendOverlayMessage(trouble);
		} else if (!isOwnedBy(player)) {
			player.sendOverlayMessage(Component.translatable("message.vailor_stonewake.not_yours", getDisplayName()));
		} else {
			setOrder(order.next());
			player.sendOverlayMessage(says(switch (order) {
				case FOLLOW -> "follow";
				case HOME -> "home";
				case REST -> "rest";
			}));
			playSound(voice().ambient(), 0.7F, getVoicePitch());
		}
	}

	// ---- Lids

	public final void openLid(BlockPos pos, Container container) {
		openChest = pos;
		container.startOpen(this);
	}

	/** The chest may be gone, and then nothing is left to close. */
	public final void closeLid() {
		if (openChest == null || !(level() instanceof ServerLevel level)) {
			return;
		}
		Container container = Stores.open(level, openChest);
		openChest = null;
		if (container != null) {
			container.stopOpen(this);
		}
	}

	@Override
	public final boolean hasContainerOpen(ContainerOpenersCounter container, BlockPos pos) {
		if (openChest == null || openChest.equals(pos)) {
			return openChest != null;
		}
		BlockState state = level().getBlockState(openChest);
		return state.getBlock() instanceof ChestBlock && state.getValue(ChestBlock.TYPE) != ChestType.SINGLE && ChestBlock.getConnectedBlockPos(openChest, state).equals(pos);
	}

	@Override
	public final double getContainerInteractionRange() {
		return 3;
	}

	// ---- On journeys

	/** Whoever this golem brings along. They are let go here and taken up again by {@link #takeUp}, whether it left or not. */
	public List<Entity> letGo() {
		return List.of();
	}

	/** @param from where they stood before, or null if the golem never left */
	public void takeUp(List<Entity> company, @Nullable ServerLevel from) {
	}

	@Override
	public void onRemoval(Entity.RemovalReason reason) {
		if (reason == Entity.RemovalReason.UNLOADED_TO_CHUNK) {
			Journeys.leftBehind(GolemsComeAlong.GOLEMS, this);
		}
		super.onRemoval(reason);
	}

	/** By itself it would leave its home for good. With its owner it goes by {@link GolemsComeAlong}. */
	@Override
	public final boolean canUsePortal(boolean ignorePassenger) {
		return false;
	}

	// ---- Peace

	/** Whether creatures that hunt iron golems hunt this one as well. */
	public boolean isPrey() {
		return false;
	}

	@Override
	public boolean canAttack(LivingEntity target) {
		return !Peace.isFriend(target) && super.canAttack(target);
	}

	/** Whatever made it raise its hand, a friend is not hit. */
	@Override
	public boolean doHurtTarget(ServerLevel level, Entity target) {
		return !(target instanceof LivingEntity one && Peace.isFriend(one)) && super.doHurtTarget(level, target);
	}

	@Override
	protected boolean considersEntityAsAlly(Entity other) {
		return isOwnedBy(other) || super.considersEntityAsAlly(other);
	}

	// ---- What it is made of

	@Override
	public void die(DamageSource source) {
		if (level() instanceof ServerLevel level && level.getGameRules().get(GameRules.SHOW_DEATH_MESSAGES) && getOwner() instanceof ServerPlayer player) {
			player.sendSystemMessage(getCombatTracker().getDeathMessage());
		}
		super.die(source);
	}

	@Override
	public int getAmbientSoundInterval() {
		return 400;
	}

	@Override
	protected @Nullable SoundEvent getAmbientSound() {
		return isResting() ? null : voice().ambient();
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return voice().hurt();
	}

	@Override
	protected SoundEvent getDeathSound() {
		return voice().death();
	}

	@Override
	protected void playStepSound(BlockPos pos, BlockState state) {
		playSound(voice().step(), 0.35F, getVoicePitch());
	}

	// ---- Saving

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		super.addAdditionalSaveData(output);
		EntityReference.store(owner, output, "Owner");
		output.putString("order", order.name());
		output.storeNullable("golem_home", GlobalPos.CODEC, home);
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);
		owner = EntityReference.read(input, "Owner");
		order = Order.byName(input.getStringOr("order", ""));
		home = input.read("golem_home", GlobalPos.CODEC).orElse(null);
		entityData.set(DATA_RESTING, order == Order.REST);
	}
}
