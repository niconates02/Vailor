package com.vailor.dread.infrastructure;

import com.vailor.core.CoreMod;
import com.vailor.core.game.Positions;
import com.vailor.dread.domain.Doorstep;
import com.vailor.dread.domain.Presence;
import com.vailor.dread.domain.Visit;
import com.vailor.dread.domain.VisitIntent;
import com.vailor.dread.domain.VisitProfile;
import com.vailor.dread.domain.VisitStage;
import com.vailor.dread.infrastructure.sign.Sign;
import com.vailor.dread.infrastructure.sign.Signs;
import java.util.UUID;
import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.DynamicGameEventListener;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * The Latchwight: something tall and folded that wants to be let in. It feeds what it knows to a
 * {@link Visit} and {@link VisitGoal} carries out the answer. It picks one player who is up at night in
 * a house; whoever opens to it becomes the one it is after. Everybody near hears it knock.
 */
public final class Latchwight extends Monster implements DreadSource, Haunts.Haunter {
	private static final int TICKS_BETWEEN_LOOKS = 5;
	/** How often it reconsiders a way it cannot find. */
	private static final int LOOKS_BETWEEN_PLACES = 8;
	private static final double FELT_WITHIN = 24;
	/** Beyond this its player has got away. */
	private static final double LOSES_BEYOND = 32;
	private static final double SEEN_WITHIN = 48;
	/** Beside the door, wherever exactly it had to stand to be out of sight. */
	private static final double AT_DOOR = 8;
	private static final double MET_WITHIN = 5;
	/** Its weight is on the sill from here on. */
	private static final double DOORWAY = 0.5;

	static final EntityDimensions UPRIGHT = EntityDimensions.scalable(0.6F, 2.7F).withEyeHeight(2.2F);
	/** Low enough for a door, and narrow enough to clear its open leaf. */
	static final EntityDimensions STOOPED = EntityDimensions.scalable(0.6F, 1.95F).withEyeHeight(1.6F);

	private static final EntityDataAccessor<Integer> DATA_STAGE = SynchedEntityData.defineId(Latchwight.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Boolean> DATA_UPRIGHT = SynchedEntityData.defineId(Latchwight.class, EntityDataSerializers.BOOLEAN);
	private static final EntityDataAccessor<Integer> DATA_LOOK = SynchedEntityData.defineId(Latchwight.class, EntityDataSerializers.INT);

	private static final String STAGE_KEY = "visit_stage";
	private static final String TIME_KEY = "visit_time";
	private static final String KNOCKED_KEY = "visit_knocked";
	private static final String BLOWS_KEY = "visit_blows";
	private static final String DOOR_KEY = "visit_door";
	private static final String PREY_KEY = "visit_prey";
	private static final String LOOK_KEY = "look";

	private final DynamicGameEventListener<DoorWatch> doorWatch = new DynamicGameEventListener<>(new DoorWatch(this));
	private Visit visit = new Visit(VisitProfile.LATCHWIGHT);
	private VisitIntent intent = VisitIntent.STAND;
	private @Nullable BlockPos doorPos;
	private @Nullable Door door;
	private @Nullable DoorSearch search;
	/** Whoever it came for, and later whoever let it in. */
	private @Nullable UUID prey;
	private @Nullable ServerPlayer openedBy;
	private @Nullable Vec3 place;
	private @Nullable Path way;
	private int looks;
	/** Whether it has a look that must not change any more. */
	private boolean dressed;

	private final Eased bend = new Eased(0.12F);
	private final Eased agape = new Eased(0.08F);

	public Latchwight(EntityType<? extends Latchwight> type, Level level) {
		super(type, level);
		xpReward = 12;
		if (!level.isClientSide()) {
			entityData.set(DATA_LOOK, getUUID().hashCode());
		}
	}

	/** Gives it a look of its own, unless it has one, and never that of the wight before it. */
	@Override
	public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason reason, @Nullable SpawnGroupData group) {
		if (!dressed) {
			dressed = true;
			entityData.set(DATA_LOOK, Wights.nextLook(level.getLevel()));
		}
		return super.finalizeSpawn(level, difficulty, reason, group);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return createMonsterAttributes()
				.add(Attributes.MAX_HEALTH, 40)
				.add(Attributes.MOVEMENT_SPEED, 0.26)
				.add(Attributes.ATTACK_DAMAGE, 5)
				.add(Attributes.FOLLOW_RANGE, 48)
				.add(Attributes.STEP_HEIGHT, 1);
	}

	@Override
	protected void registerGoals() {
		goalSelector.addGoal(0, new FloatGoal(this));
		goalSelector.addGoal(1, new VisitGoal(this));
	}

	/** Sends it to a door. One that was never sent looks for a door of its own. */
	void visit(ServerPlayer player, Door front) {
		prey = player.getUUID();
		door = front;
		doorPos = front.pos();
	}

	@Override
	protected void customServerAiStep(ServerLevel level) {
		super.customServerAiStep(level);
		if (search != null) {
			search.step();
		}
		if ((tickCount + getId()) % TICKS_BETWEEN_LOOKS == 0) {
			look(level);
		}
	}

	private void look(ServerLevel level) {
		looks++;
		findDoor(level);
		VisitStage before = visit.stage();
		ServerPlayer met = before == VisitStage.COMING || before == VisitStage.WAITING ? whoeverIsOutside(level) : null;
		ServerPlayer opener = openedBy;
		openedBy = null;
		boolean seen = isSeen(level);
		intent = visit.advance(doorstep(level, opener != null, met != null, seen), TICKS_BETWEEN_LOOKS / 20.0);
		if (visit.stage() == VisitStage.LET_IN && before != VisitStage.LET_IN) {
			ServerPlayer host = opener != null ? opener : met;
			prey = host.getUUID();
			getLookControl().setLookAt(host);
		}
		if (visit.stage() != before) {
			announce(before);
			if (visit.stage() == VisitStage.WAITING) {
				Signs.leave(level, door.pos().relative(door.outward()), Sign.DOOR_SCRATCHES, door.outward());
			}
		}
		switch (intent) {
			case COME -> {
				if (place == null || looks % LOOKS_BETWEEN_PLACES == 0) {
					choosePlace();
				}
			}
			case STEP_ASIDE -> choosePlace();
			case KNOCK -> knock(level);
			case VANISH -> vanish(level);
			case STAND, LOOM, ENTER, GO -> {
			}
		}
		show(level);
	}

	/** One that came from an egg, or whose chunk was not there yet, has to find its bearings first. */
	private void findDoor(ServerLevel level) {
		if (door != null || visit.stage() == VisitStage.LEAVING) {
			return;
		}
		if (doorPos != null) {
			door = Door.at(level, doorPos);
			doorPos = door == null ? null : doorPos;
		} else if (search != null && search.isOver()) {
			door = search.nearest();
			doorPos = door == null ? null : door.pos();
			search = null;
		} else if (search == null && visit.stage() == VisitStage.COMING
				&& level.getNearestPlayer(getX(), getY(), getZ(), LOSES_BEYOND,
						entity -> entity instanceof ServerPlayer player && HouseCalls.isAtHome(player)) instanceof ServerPlayer player) {
			prey = player.getUUID();
			search = new DoorSearch(level, player.blockPosition());
		}
	}

	private Doorstep doorstep(ServerLevel level, boolean opened, boolean met, boolean seen) {
		boolean repelled = level.isBrightOutside() || CoreMod.sanctuaries().protects(Positions.of(this));
		ServerPlayer player = prey();
		boolean inside = visit.stage() == VisitStage.LET_IN;
		int light = inside ? level.getBrightness(LightLayer.BLOCK, BlockPos.containing(getEyePosition())) : 0;
		return new Doorstep(isWelcome(level, player), isArrived(), door != null && door.isShut(level), opened, met, seen, repelled, light,
				player != null && !isLost(player), inside && player != null && isCutOffFrom(player));
	}

	/** One that still looks for a door has not been turned away from any. */
	private boolean isWelcome(ServerLevel level, @Nullable ServerPlayer player) {
		if (door == null) {
			return doorPos == null && visit.stage() == VisitStage.COMING;
		}
		return door.isThere(level) && !door.isBarred(level) && player != null && HouseCalls.isAtHome(player)
				&& player.level() == level && closerThan(player, SEEN_WITHIN) && !Haunts.isTaken(player, this);
	}

	private boolean isArrived() {
		if (door == null || place == null) {
			return false;
		}
		return visit.stage() == VisitStage.WAITING ? position().closerThan(door.middle(), AT_DOOR)
				: position().closerThan(place, 1);
	}

	private @Nullable ServerPlayer whoeverIsOutside(ServerLevel level) {
		if (door == null) {
			return null;
		}
		return (ServerPlayer) level.getNearestPlayer(getX(), getY(), getZ(), MET_WITHIN, entity -> canBeLetInBy(entity)
				&& door.outside(entity.position()) > DOORWAY && hasLineOfSight(entity));
	}

	/** Behind the door, being out of everyone's sight is a matter of walls. Away from it, of who is looking. */
	private boolean isSeen(ServerLevel level) {
		if (visit.stage() == VisitStage.WAITING) {
			return Hideout.isInSight(level, position(), getBbHeight());
		}
		if (visit.stage() != VisitStage.LEAVING) {
			return false;
		}
		for (ServerPlayer player : level.players()) {
			if (!player.isSpectator() && player.isAlive() && closerThan(player, SEEN_WITHIN) && Gaze.sees(player, this)) {
				return true;
			}
		}
		return false;
	}

	/** It opens nothing itself, so a shut door between them is the end of it. */
	private boolean isCutOffFrom(ServerPlayer player) {
		if (isWithinMeleeAttackRange(player) && getSensing().hasLineOfSight(player)) {
			way = null;
			return false;
		}
		if (!onGround()) {
			// No way can be found from the air, where a blow puts it for a moment. That proves nothing.
			return false;
		}
		way = getNavigation().createPath(player, 1);
		return way == null || !way.canReach();
	}

	private boolean isLost(ServerPlayer player) {
		return !canBeLetInBy(player) || !closerThan(player, LOSES_BEYOND) || CoreMod.sanctuaries().protects(Positions.of(player));
	}

	/** Anyone it could harm. */
	boolean canBeLetInBy(Entity entity) {
		return entity instanceof ServerPlayer player && player.isAlive() && !player.isRemoved() && player.level() == level()
				&& EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(player) && !Haunts.isTaken(player, this);
	}

	/** Whether a door that opens there is the one it stands at. */
	boolean waitsAt(Vec3 where) {
		return isAlive() && visit.stage() == VisitStage.WAITING && door != null && door.isAt(where);
	}

	void openedBy(ServerPlayer player) {
		openedBy = player;
	}

	private void choosePlace() {
		if (door != null) {
			Vec3 found = Hideout.find(this, door);
			place = found == null ? place : found;
		}
	}

	private void knock(ServerLevel level) {
		swingForAttack(InteractionHand.MAIN_HAND);
		Vec3 at = door.middle();
		level.playSound(null, at.x, at.y, at.z, DreadSounds.LATCHWIGHT_KNOCK, SoundSource.HOSTILE, 1.2F, 0.95F + 0.1F * random.nextFloat());
	}

	private void announce(VisitStage before) {
		if (visit.stage() == VisitStage.LET_IN) {
			DreadSounds.playPair(this, DreadSounds.LATCHWIGHT_ENTER, DreadSounds.LATCHWIGHT_ENTER_UNDER, 1);
		} else if (visit.stage() == VisitStage.LEAVING && before != VisitStage.COMING) {
			playSound(DreadSounds.LATCHWIGHT_LEAVE, 1, getVoicePitch());
		}
	}

	private void vanish(ServerLevel level) {
		level.sendParticles(ParticleTypes.WHITE_ASH, getX(), getY(0.5), getZ(), 40, 0.3, 0.7, 0.3, 0);
		discard();
	}

	@Nullable ServerPlayer prey() {
		return prey != null && level().getPlayerByUUID(prey) instanceof ServerPlayer player ? player : null;
	}

	VisitIntent intent() {
		return intent;
	}

	public Visit visit() {
		return visit;
	}

	@Nullable Door door() {
		return door;
	}

	/** Where it means to stand. */
	@Nullable Vec3 place() {
		return place;
	}

	/** The way to its player, if it needs to walk one. */
	@Nullable Path way() {
		return way;
	}

	@Override
	public boolean haunts(ServerPlayer player) {
		return visit.stage() != VisitStage.LEAVING && player.getUUID().equals(prey);
	}

	@Override
	public Presence presenceTo(ServerPlayer player) {
		return visit.presence(distanceTo(player), FELT_WITHIN, Gaze.sees(player, this));
	}

	@Override
	public boolean doHurtTarget(ServerLevel level, Entity target) {
		if (!visit.canStrike()) {
			return false;
		}
		playSound(DreadSounds.LATCHWIGHT_STRIKE, 1, getVoicePitch());
		return super.doHurtTarget(level, target);
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
		boolean hurt = super.hurtServer(level, source, damage);
		if (hurt && isAlive()) {
			VisitStage before = visit.stage();
			visit.wounded();
			if (visit.stage() != before) {
				intent = VisitIntent.GO;
				announce(before);
			}
		}
		return hurt;
	}

	// ---- What it shows. Works on both sides, from synced data alone.

	private void show(ServerLevel level) {
		entityData.set(DATA_STAGE, visit.stage().ordinal());
		boolean upright = visit.stage() != VisitStage.LET_IN && !Door.isRoofed(level, blockPosition())
				&& level.noCollision(this, UPRIGHT.makeBoundingBox(position()).deflate(1.0E-5));
		entityData.set(DATA_UPRIGHT, upright);
	}

	private boolean isInside() {
		return entityData.get(DATA_STAGE) == VisitStage.LET_IN.ordinal();
	}

	/** 0 at its full height, 1 folded to get through a door. */
	public float bend(float partialTick) {
		return tickCount == 0 ? wantedBend() : bend.at(partialTick);
	}

	/** Any number. The client makes cloth, colours and hair of it. */
	public int look() {
		return entityData.get(DATA_LOOK);
	}

	/** How far its jaw has dropped. */
	public float agape(float partialTick) {
		return tickCount == 0 ? wantedGape() : agape.at(partialTick);
	}

	private float wantedBend() {
		return entityData.get(DATA_UPRIGHT) ? 0 : 1;
	}

	private float wantedGape() {
		return isInside() ? 1 : 0;
	}

	@Override
	public void tick() {
		super.tick();
		if (level() instanceof ServerLevel level) {
			// Before the first look, so that it is never seen to unfold on arrival.
			if (tickCount == 1) {
				show(level);
			}
		} else {
			// The first tick a client knows of it, it may be inside already.
			if (tickCount <= 1) {
				bend.set(wantedBend());
				agape.set(wantedGape());
			} else {
				bend.follow(wantedBend());
				agape.follow(wantedGape());
			}
		}
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder data) {
		super.defineSynchedData(data);
		data.define(DATA_STAGE, 0);
		data.define(DATA_UPRIGHT, false);
		data.define(DATA_LOOK, 0);
	}

	@Override
	public void onSyncedDataUpdated(EntityDataAccessor<?> changed) {
		super.onSyncedDataUpdated(changed);
		if (DATA_UPRIGHT.equals(changed)) {
			refreshDimensions();
		}
	}

	@Override
	protected EntityDimensions getDefaultDimensions(Pose pose) {
		return entityData.get(DATA_UPRIGHT) ? UPRIGHT : STOOPED;
	}

	// ---- Until it is let in it gives itself away by its knock alone, and to nobody by accident.

	@Override
	public void updateDynamicGameEventListener(BiConsumer<DynamicGameEventListener<?>, ServerLevel> action) {
		if (level() instanceof ServerLevel level) {
			action.accept(doorWatch, level);
		}
	}

	/** A plate before a door would open it for it. */
	@Override
	public boolean isIgnoringBlockTriggers() {
		return true;
	}

	/** A bed must not tell whether it is there. */
	@Override
	public boolean isPreventingPlayerRest(ServerLevel level, Player player) {
		return visit.stage() == VisitStage.LET_IN;
	}

	/** A lit porch does not put it off. */
	@Override
	public float getWalkTargetValue(BlockPos pos, LevelReader level) {
		return 0;
	}

	@Override
	public int getAmbientSoundInterval() {
		return 100;
	}

	@Override
	protected @Nullable SoundEvent getAmbientSound() {
		return visit.stage() == VisitStage.LET_IN ? DreadSounds.LATCHWIGHT_CREAK : null;
	}

	@Override
	protected void playStepSound(BlockPos pos, BlockState state) {
		if (visit.stage() == VisitStage.LET_IN) {
			playSound(DreadSounds.LATCHWIGHT_STEP, 0.4F, getVoicePitch());
		}
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return DreadSounds.LATCHWIGHT_HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return DreadSounds.LATCHWIGHT_DEATH;
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.putString(STAGE_KEY, visit.stage().name());
		output.putDouble(TIME_KEY, visit.timeLeft());
		output.putInt(KNOCKED_KEY, visit.knocked());
		output.putInt(BLOWS_KEY, visit.blows());
		output.storeNullable(DOOR_KEY, BlockPos.CODEC, doorPos);
		output.storeNullable(PREY_KEY, UUIDUtil.CODEC, prey);
		output.putInt(LOOK_KEY, look());
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);
		// One that was summoned without a word about it has only just set out.
		visit = Visit.resume(VisitProfile.LATCHWIGHT, input.getString(STAGE_KEY).map(VisitStage::byName).orElse(VisitStage.COMING),
				input.getDoubleOr(TIME_KEY, Double.NaN), input.getIntOr(KNOCKED_KEY, 0), input.getIntOr(BLOWS_KEY, 0));
		doorPos = input.read(DOOR_KEY, BlockPos.CODEC).orElse(null);
		door = null;
		prey = input.read(PREY_KEY, UUIDUtil.CODEC).orElse(null);
		place = visit.stage() == VisitStage.WAITING ? position() : null;
		entityData.set(DATA_STAGE, visit.stage().ordinal());
		// Those from before there was a look have one all the same, always the same.
		dressed = input.getInt(LOOK_KEY).isPresent();
		entityData.set(DATA_LOOK, input.getIntOr(LOOK_KEY, getUUID().hashCode()));
	}
}
