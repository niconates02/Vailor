package com.vailor.machina.infrastructure.gremlin;

import com.mojang.serialization.Codec;
import com.vailor.core.game.Journeys;
import com.vailor.machina.MachinaMod;
import com.vailor.machina.domain.gremlin.GremlinKind;
import com.vailor.machina.domain.gremlin.Handiwork;
import com.vailor.machina.domain.gremlin.Temper;
import com.vailor.machina.infrastructure.MachinaContent;
import com.vailor.machina.infrastructure.MachineBlockEntity;
import java.util.List;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.Container;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.ContainerUser;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityReference;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.ContainerOpenersCounter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/**
 * A spirit of tools and machinery. People blame it for every breakdown and take all the credit for what works. A wild one
 * plays pranks on running machines. One that is given credit, with a small gear, looks after them for whoever gave it.
 */
public final class Gremlin extends PathfinderMob implements OwnableEntity, ContainerUser {
	private static final EntityDataAccessor<Integer> DATA_KIND = SynchedEntityData.defineId(Gremlin.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Integer> DATA_LOOK = SynchedEntityData.defineId(Gremlin.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Boolean> DATA_HIRED = SynchedEntityData.defineId(Gremlin.class, EntityDataSerializers.BOOLEAN);
	private static final EntityDataAccessor<Boolean> DATA_WORKING = SynchedEntityData.defineId(Gremlin.class, EntityDataSerializers.BOOLEAN);
	private static final EntityDataAccessor<Boolean> DATA_LAUGHING = SynchedEntityData.defineId(Gremlin.class, EntityDataSerializers.BOOLEAN);

	/** Ticks from one blow of its hammer to the next, as its model swings it. */
	private static final int BLOW = 16;
	private static final int STAYS_WITHIN = 8;
	private static final float A_GEAR_MENDS = 6;
	/** How much of a change of pose shows in a tick. */
	private static final float EASES = 0.15F;

	private final Temper temper = new Temper();
	private final Handiwork handiwork = new Handiwork();
	private final Workshop workshop = new Workshop(this);
	private @Nullable TendGoal tending;
	private @Nullable EntityReference<LivingEntity> owner;
	private @Nullable GlobalPos home;
	private boolean following;
	/** What it has in its pocket: its prey while it is wild, else goods on their way. */
	private ItemStack load = ItemStack.EMPTY;
	/** Whether a machine made that, so that it belongs in a chest. */
	private boolean loadMade;
	private boolean stuck;
	private int laughs;
	private @Nullable BlockPos openChest;

	private float work, workBefore, glee, gleeBefore;

	public Gremlin(EntityType<? extends Gremlin> type, Level level) {
		super(type, level);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return createMobAttributes().add(Attributes.MAX_HEALTH, 12).add(Attributes.MOVEMENT_SPEED, 0.28).add(Attributes.STEP_HEIGHT, 1).add(Attributes.TEMPT_RANGE, 10);
	}

	/** Called while it is still being made: none of its own fields are there yet. */
	@Override
	protected void registerGoals() {
		goalSelector.addGoal(0, new FloatGoal(this));
		goalSelector.addGoal(1, new PanicGoal(this, 1.5));
		goalSelector.addGoal(2, new TemptGoal(this, 1, Gremlin::isCredit, false) {
			@Override
			public boolean canUse() {
				return isWild() && super.canUse();
			}
		});
		goalSelector.addGoal(3, new AvoidEntityGoal<>(this, Player.class, 10, 1, 1.3) {
			@Override
			public boolean canUse() {
				return isWild() && temper.isSulking(level().getGameTime()) && super.canUse();
			}
		});
		goalSelector.addGoal(4, new PrankGoal(this));
		tending = new TendGoal(this);
		goalSelector.addGoal(4, tending);
		goalSelector.addGoal(5, new FollowOwnerGoal(this));
		goalSelector.addGoal(6, new MoveTowardsRestrictionGoal(this, 1));
		goalSelector.addGoal(7, new WaterAvoidingRandomStrollGoal(this, 0.8));
		goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 6));
		goalSelector.addGoal(9, new RandomLookAroundGoal(this));
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder data) {
		super.defineSynchedData(data);
		data.define(DATA_KIND, GremlinKind.SWAMP.ordinal());
		data.define(DATA_LOOK, 0);
		data.define(DATA_HIRED, false);
		data.define(DATA_WORKING, false);
		data.define(DATA_LAUGHING, false);
	}

	// ---- Kind

	public GremlinKind gremlinKind() {
		return GremlinKind.byNumber(entityData.get(DATA_KIND));
	}

	public void setGremlinKind(GremlinKind kind) {
		entityData.set(DATA_KIND, kind.ordinal());
	}

	/** Which of the looks of its family it has, from 0. */
	public int look() {
		return entityData.get(DATA_LOOK);
	}

	private void setLook(int look) {
		entityData.set(DATA_LOOK, Math.floorMod(look, GremlinKind.LOOKS));
	}

	/** Wild ones have empty hands. Whoever works for somebody has a hammer or a wrench. */
	public boolean hasTool() {
		return entityData.get(DATA_HIRED);
	}

	private void setOwner(@Nullable EntityReference<LivingEntity> owner) {
		this.owner = owner;
		entityData.set(DATA_HIRED, owner != null);
	}

	@Override
	public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason reason, @Nullable SpawnGroupData group) {
		setGremlinKind(GremlinLands.of(level, blockPosition()));
		setLook(level.getRandom().nextInt(GremlinKind.LOOKS));
		return super.finalizeSpawn(level, difficulty, reason, group);
	}

	@Override
	public boolean fireImmune() {
		return gremlinKind().isOfTheNether() || super.fireImmune();
	}

	// ---- Moods

	Temper temper() {
		return temper;
	}

	void setWorking(boolean now) {
		entityData.set(DATA_WORKING, now);
	}

	public boolean isWorking() {
		return entityData.get(DATA_WORKING);
	}

	public boolean isLaughing() {
		return entityData.get(DATA_LAUGHING);
	}

	void laugh(int ticks) {
		laughs = ticks;
		entityData.set(DATA_LAUGHING, true);
		playSound(GremlinSounds.LAUGH, 0.8F, getVoicePitch());
	}

	@Override
	protected void customServerAiStep(ServerLevel level) {
		super.customServerAiStep(level);
		if (laughs > 0 && --laughs == 0) {
			entityData.set(DATA_LAUGHING, false);
		}
		if (isWorking() && tickCount % BLOW == 0) {
			playSound(GremlinSounds.TINKER, 0.4F, 0.9F + 0.2F * getRandom().nextFloat());
		}
		if (!isWild()) {
			keepHome(level);
		}
	}

	@Override
	public void tick() {
		super.tick();
		if (level().isClientSide()) {
			workBefore = work;
			gleeBefore = glee;
			work = Mth.approach(work, isWorking() ? 1 : 0, EASES);
			glee = Mth.approach(glee, isLaughing() ? 1 : 0, EASES);
		}
	}

	/** From 0, idle, to 1, hammering. Only the client knows it. */
	public float work(float partialTicks) {
		return Mth.smoothstep(Mth.lerp(partialTicks, workBefore, work));
	}

	/** From 0 to 1: how hard it laughs. Only the client knows it. */
	public float glee(float partialTicks) {
		return Mth.smoothstep(Mth.lerp(partialTicks, gleeBefore, glee));
	}

	// ---- Owner and home

	public boolean isWild() {
		return owner == null;
	}

	@Override
	public @Nullable EntityReference<LivingEntity> getOwnerReference() {
		return owner;
	}

	private boolean isOwnedBy(Entity somebody) {
		return owner != null && owner.getUUID().equals(somebody.getUUID());
	}

	boolean isFollowing() {
		return !isWild() && following;
	}

	/** Nobody holds it, on a lead or in a boat. */
	boolean isFree() {
		return !mayBeLeashed() && !isPassenger();
	}

	/** Whether it looks after the machines around its home. */
	boolean isAtWork() {
		return !isWild() && !following && isFree();
	}

	/** The middle of the ground it looks after. */
	public BlockPos home() {
		return home == null || home.dimension() != level().dimension() ? blockPosition() : home.pos();
	}

	private void keepHome(ServerLevel level) {
		if (following) {
			if (hasHome() && !isLeashed()) {
				clearHome();
			}
			return;
		}
		if (home == null || home.dimension() != level.dimension()) {
			settle(level);
		}
		// The game forgets it whenever a lead comes off.
		if (!isLeashed() && !(hasHome() && getHomePosition().equals(home()))) {
			setHomeTo(home(), STAYS_WITHIN);
		}
	}

	/** Its home is the nearest machine, or where it stands if there is none. */
	private void settle(ServerLevel level) {
		List<BlockPos> machines = Workshop.around(level, blockPosition(), Workshop.REACH, entity -> entity instanceof MachineBlockEntity, 1);
		home = GlobalPos.of(level.dimension(), machines.isEmpty() ? blockPosition() : machines.getFirst().immutable());
	}

	private static boolean isCredit(ItemStack stack) {
		return stack.is(MachinaContent.SMALL_GEAR.asItem());
	}

	@Override
	protected InteractionResult mobInteract(Player player, InteractionHand hand) {
		ItemStack held = player.getItemInHand(hand);
		if (isCredit(held) && (level().isClientSide() || isWild() || isOwnedBy(player) && getHealth() < getMaxHealth())) {
			if (level() instanceof ServerLevel level && player instanceof ServerPlayer giver) {
				held.consume(1, player);
				if (isWild()) {
					winOver(level, giver);
				} else {
					heal(A_GEAR_MENDS);
					playSound(GremlinSounds.TINKER, 1, 1.2F);
				}
			}
			return InteractionResult.SUCCESS;
		}
		if (hand != InteractionHand.MAIN_HAND || !held.isEmpty()) {
			return super.mobInteract(player, hand);
		}
		if (player instanceof ServerPlayer asked) {
			clicked(asked);
		}
		return InteractionResult.SUCCESS;
	}

	private void winOver(ServerLevel level, ServerPlayer giver) {
		dropLoad(level);
		setOwner(EntityReference.of(giver));
		following = false;
		temper.soothe();
		setPersistenceRequired();
		getNavigation().stop();
		settle(level);
		level.sendParticles(ParticleTypes.HEART, getX(), getY() + 1, getZ(), 7, 0.4, 0.4, 0.4, 0.02);
		laugh(40);
		giver.sendOverlayMessage(says("yours"));
		AdvancementHolder credit = level.getServer().getAdvancements().get(MachinaMod.id("machina/gremlin"));
		if (credit != null) {
			giver.getAdvancements().award(credit, "done");
		}
	}

	private void clicked(ServerPlayer player) {
		if (isWild()) {
			player.sendOverlayMessage(says("wild"));
		} else if (!isOwnedBy(player)) {
			player.sendOverlayMessage(says("not_yours"));
		} else {
			following = !following;
			getNavigation().stop();
			if (!following) {
				settle((ServerLevel) level());
			}
			player.sendOverlayMessage(says(following ? "follow" : stuck && !load.isEmpty() ? "full" : "work"));
			playSound(GremlinSounds.AMBIENT, 0.7F, getVoicePitch());
		}
	}

	private Component says(String what) {
		return Component.translatable("message.vailor_machina.gremlin." + what, getDisplayName());
	}

	@Override
	public boolean requiresCustomPersistence() {
		// With what it snatched it must not vanish either, or that would be lost.
		return super.requiresCustomPersistence() || !isWild() || !load.isEmpty();
	}

	/** By itself it would leave its home for good. With its owner it goes by {@link GremlinsComeAlong}. */
	@Override
	public boolean canUsePortal(boolean ignorePassenger) {
		return false;
	}

	@Override
	public void onRemoval(Entity.RemovalReason reason) {
		if (reason == Entity.RemovalReason.UNLOADED_TO_CHUNK) {
			Journeys.leftBehind(GremlinsComeAlong.GREMLINS, this);
		}
		super.onRemoval(reason);
	}

	/** For whoever looks into what it is about: its goals and where it goes. */
	public String doing() {
		return goalSelector.getAvailableGoals().stream().filter(goal -> goal.isRunning()).map(goal -> goal.getGoal().getClass().getName()).toList() + " on the way to "
				+ (getNavigation().isDone() ? "nowhere" : getNavigation().getTargetPos());
	}

	// ---- At work

	Workshop workshop() {
		return workshop;
	}

	Handiwork handiwork() {
		return handiwork;
	}

	@Nullable BlockPos busyAt() {
		return tending == null ? null : tending.place();
	}

	public ItemStack load() {
		return load;
	}

	boolean isLoadMade() {
		return loadMade;
	}

	void carry(ItemStack goods, boolean made) {
		load = goods;
		loadMade = made;
		loadChanged();
	}

	void loadChanged() {
		if (load.isEmpty()) {
			load = ItemStack.EMPTY;
			loadMade = false;
		}
	}

	/** No chest takes what it has. */
	void setStuck(boolean stuck) {
		this.stuck = stuck;
	}

	private void dropLoad(ServerLevel level) {
		if (!load.isEmpty()) {
			spawnAtLocation(level, load);
			carry(ItemStack.EMPTY, false);
		}
	}

	void openLid(BlockPos pos, Container container) {
		openChest = pos;
		container.startOpen(this);
	}

	/** The chest may be gone, and then nothing is left to close. */
	void closeLid() {
		if (openChest == null || !(level() instanceof ServerLevel level)) {
			return;
		}
		Container container = Workshop.open(level, openChest);
		openChest = null;
		if (container != null) {
			container.stopOpen(this);
		}
	}

	@Override
	public boolean hasContainerOpen(ContainerOpenersCounter container, BlockPos pos) {
		if (openChest == null || openChest.equals(pos)) {
			return openChest != null;
		}
		BlockState state = level().getBlockState(openChest);
		return state.getBlock() instanceof ChestBlock && state.getValue(ChestBlock.TYPE) != ChestType.SINGLE && ChestBlock.getConnectedBlockPos(openChest, state).equals(pos);
	}

	@Override
	public double getContainerInteractionRange() {
		return 3;
	}

	// ---- When it is hurt

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
		boolean hurt = super.hurtServer(level, source, damage);
		if (hurt && isWild()) {
			dropLoad(level);
			temper.wrong(level.getGameTime());
		}
		return hurt;
	}

	@Override
	protected void dropEquipment(ServerLevel level) {
		super.dropEquipment(level);
		dropLoad(level);
	}

	@Override
	public void die(DamageSource source) {
		if (level() instanceof ServerLevel level && level.getGameRules().get(GameRules.SHOW_DEATH_MESSAGES) && getOwner() instanceof ServerPlayer player) {
			player.sendSystemMessage(getCombatTracker().getDeathMessage());
		}
		super.die(source);
	}

	@Override
	public int getAmbientSoundInterval() {
		return 240;
	}

	@Override
	protected @Nullable SoundEvent getAmbientSound() {
		return GremlinSounds.AMBIENT;
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return GremlinSounds.HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return GremlinSounds.DEATH;
	}

	// ---- Saving

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.putString("kind", gremlinKind().id());
		output.putInt("look", look());
		EntityReference.store(owner, output, "Owner");
		output.putBoolean("following", following);
		output.storeNullable("workplace", GlobalPos.CODEC, home);
		output.store("load", ItemStack.OPTIONAL_CODEC, load);
		output.putBoolean("load_made", loadMade);
		output.putLong("sulks_until", temper.sulksUntil());
		output.putLong("next_prank_at", temper.nextPrankAt());
		output.store("handiwork", Codec.STRING.listOf(), handiwork.entries());
		output.putBoolean("working", isWorking());
		output.putBoolean("laughing", isLaughing());
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);
		setGremlinKind(GremlinKind.byId(input.getStringOr("kind", "")));
		setLook(input.getIntOr("look", 0));
		setOwner(EntityReference.read(input, "Owner"));
		following = input.getBooleanOr("following", false);
		home = input.read("workplace", GlobalPos.CODEC).orElse(null);
		carry(input.read("load", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY), input.getBooleanOr("load_made", false));
		temper.restore(input.getLongOr("sulks_until", 0), input.getLongOr("next_prank_at", 0));
		handiwork.restore(input.read("handiwork", Codec.STRING.listOf()).orElse(List.of()));
		// Only one without a mind of its own keeps these poses, for a picture.
		setWorking(isNoAi() && input.getBooleanOr("working", false));
		entityData.set(DATA_LAUGHING, isNoAi() && input.getBooleanOr("laughing", false));
	}
}
