package com.vailor.dread.infrastructure;

import com.vailor.core.CoreMod;
import com.vailor.core.game.Positions;
import com.vailor.dread.domain.Dread;
import com.vailor.dread.domain.Presence;
import com.vailor.dread.domain.Prowl;
import com.vailor.dread.domain.ProwlIntent;
import com.vailor.dread.domain.ProwlStage;
import com.vailor.dread.domain.Prowling;
import com.vailor.dread.infrastructure.trophy.BorrowedCloak;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundStopSoundPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/**
 * A wight of the forests, of any of the three kinds. It feeds what it knows to a {@link Prowl} and {@link WightGoal} carries out the
 * answer. It goes for one player; whoever walks up to it or strikes it takes that player's place. When it imitates somebody, that is a
 * picture in its synced data and nothing else: to the game it stays what it is.
 */
public final class Wight extends Monster implements DreadSource, Haunts.Haunter {
	private static final int TICKS_BETWEEN_LOOKS = 5;
	private static final double SEEN_WITHIN = 64;
	private static final int FIRST_SHAPE_AFTER = 60;
	private static final int LATER_SHAPE_AFTER = 120;
	private static final int SHAPE_AFTER_AT_MOST = 90;
	private static final int NOBODY_TO_IMITATE = 60;
	private static final int SHOWS_FOR = 15;
	private static final int SHOWS_LONGER = 10;
	private static final int CALLS_AFTER = 500;
	private static final int CALLS_AFTER_AT_MOST = 900;
	/** A pet that is lost calls more often. */
	private static final int PET_CALLS_AFTER = 80;
	private static final int PET_CALLS_AFTER_AT_MOST = 80;

	private static final EntityDataAccessor<Guise> DATA_GUISE = SynchedEntityData.defineId(Wight.class, Guise.SERIALIZER);
	private static final EntityDataAccessor<Boolean> DATA_HUNTING = SynchedEntityData.defineId(Wight.class, EntityDataSerializers.BOOLEAN);
	private static final EntityDataAccessor<Integer> DATA_LOOK = SynchedEntityData.defineId(Wight.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Byte> DATA_LEAN = SynchedEntityData.defineId(Wight.class, EntityDataSerializers.BYTE);

	private static final String STAGE_KEY = "prowl_stage";
	private static final String KEEPS_KEY = "prowl_keeps";
	private static final String BLOWS_KEY = "prowl_blows";
	private static final String KNOWN_KEY = "prowl_known";
	private static final String SHAPE_KEY = "prowl_until_shape";
	private static final String QUARRY_KEY = "prowl_quarry";
	private static final String LOOK_KEY = "look";

	private final WightKind kind;
	private final Eased lean = new Eased(0.12F);
	private final Eased hunt = new Eased(0.1F);
	private boolean dressed;
	private Prowl prowl = new Prowl(FIRST_SHAPE_AFTER + random.nextInt(SHAPE_AFTER_AT_MOST));
	private ProwlIntent intent = ProwlIntent.HOLD;
	private @Nullable UUID quarryId;
	private @Nullable ServerPlayer quarry;
	private @Nullable Likeness likeness;
	private @Nullable Mob voice;
	private boolean cutOff;
	private int callsIn = CALLS_AFTER;
	private int cutIn;
	private Voices.@Nullable Call lastCall;

	public Wight(WightKind kind, EntityType<? extends Wight> type, Level level) {
		super(type, level);
		this.kind = kind;
		xpReward = 10;
		getNavigation().getNodeEvaluator().setCanPassDoors(false);
		if (!level.isClientSide()) {
			entityData.set(DATA_LOOK, getUUID().hashCode());
		}
	}

	@Override
	protected PathNavigation createNavigation(Level level) {
		return new WightNavigation(this, level);
	}

	/** Gives it a look of its own, unless it has one, and never that of the one before it. */
	@Override
	public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason reason, @Nullable SpawnGroupData group) {
		if (!dressed) {
			dressed = true;
			entityData.set(DATA_LOOK, Wights.nextLook(level.getLevel()));
		}
		return super.finalizeSpawn(level, difficulty, reason, group);
	}

	public static AttributeSupplier.Builder createAttributes(WightKind kind) {
		return createMonsterAttributes()
				.add(Attributes.MAX_HEALTH, kind.health())
				.add(Attributes.MOVEMENT_SPEED, kind.speed())
				.add(Attributes.ATTACK_DAMAGE, 5)
				.add(Attributes.FOLLOW_RANGE, Prowl.LOSES_BEYOND)
				.add(Attributes.STEP_HEIGHT, 1);
	}

	@Override
	protected void registerGoals() {
		goalSelector.addGoal(0, new FloatGoal(this));
		goalSelector.addGoal(1, new WightGoal(this));
	}

	/** Sends it after somebody. One that was never sent takes the nearest it can find. */
	void stalk(ServerPlayer player) {
		quarryId = player.getUUID();
		quarry = player;
	}

	@Override
	protected void customServerAiStep(ServerLevel level) {
		super.customServerAiStep(level);
		if ((tickCount + getId()) % TICKS_BETWEEN_LOOKS == 0) {
			look(level);
		}
		if (cutIn > 0 && --cutIn == 0) {
			breakOff(level);
		}
	}

	private void look(ServerLevel level) {
		findQuarry(level);
		if (quarryId == null) {
			intent = ProwlIntent.HOLD;
			return;
		}
		if (quarry != null && Haunts.isTaken(quarry, this)) {
			prowl.letGo();
		}
		boolean seen = isSeen(level);
		ServerPlayer visitor = prowl.stage() == ProwlStage.HUNTING ? null : whoeverCameToIt(level);
		ProwlStage before = prowl.stage();
		intent = prowl.advance(prowling(level, seen, visitor != null), TICKS_BETWEEN_LOOKS / 20.0);
		if (before != ProwlStage.HUNTING && prowl.stage() == ProwlStage.HUNTING) {
			turnTo(visitor);
		}
		if (intent == ProwlIntent.TAKE_SHAPE) {
			takeShape();
		}
		if (before == ProwlStage.IMITATING && !prowl.isImitating()) {
			dropShape();
		}
		if (intent == ProwlIntent.VANISH) {
			level.sendParticles(ParticleTypes.WHITE_ASH, getX(), getY(0.5), getZ(), 30, 0.3, 0.6, 0.3, 0);
			discard();
			return;
		}
		entityData.set(DATA_HUNTING, prowl.stage() == ProwlStage.HUNTING);
		callNowAndThen(level, seen);
	}

	private void findQuarry(ServerLevel level) {
		if (quarryId == null && level.getNearestPlayer(getX(), getY(), getZ(), Prowl.LOSES_BEYOND, entity -> entity instanceof ServerPlayer player
				&& isHuntable(player) && !BorrowedCloak.hidesFrom(this, player, Prowl.LOSES_BEYOND)) instanceof ServerPlayer player) {
			stalk(player);
		}
		quarry = quarryId != null && level.getPlayerByUUID(quarryId) instanceof ServerPlayer player && isPresent(player) ? player : null;
	}

	private Prowling prowling(ServerLevel level, boolean seen, boolean met) {
		boolean exposed = Trees.isTooBright(level, blockPosition());
		boolean hallowed = CoreMod.sanctuaries().protects(Positions.of(this));
		if (quarry == null) {
			return new Prowling(Double.POSITIVE_INFINITY, seen, met, Dread.CALM, false, exposed, hallowed, false, false);
		}
		return new Prowling(distanceTo(quarry), seen, met, PlayerDread.of(quarry), isSheltered(level, quarry), exposed,
				hallowed || CoreMod.sanctuaries().protects(Positions.of(quarry)), cutOff, likeness == null || likeness.isBelievable(quarry));
	}

	/** Where it does not follow: in good light, in a house or a cave, and wherever there is no forest. */
	static boolean isSheltered(ServerLevel level, ServerPlayer player) {
		BlockPos pos = player.blockPosition();
		return level.getMaxLocalRawBrightness(pos) >= Trees.GOOD_LIGHT || !Trees.isForest(level, pos) || Trees.isIndoors(level, pos);
	}

	private boolean isSeen(ServerLevel level) {
		for (ServerPlayer player : level.players()) {
			if (!player.isSpectator() && player.isAlive() && closerThan(player, SEEN_WITHIN) && Gaze.sees(player, this)) {
				return true;
			}
		}
		return false;
	}

	private @Nullable ServerPlayer whoeverCameToIt(ServerLevel level) {
		return (ServerPlayer) level.getNearestPlayer(getX(), getY(), getZ(), Prowl.MET_WITHIN,
				entity -> entity instanceof ServerPlayer player && isHuntable(player) && player.hasLineOfSight(this));
	}

	private boolean isPresent(ServerPlayer player) {
		return player.isAlive() && !player.isRemoved() && player.level() == level() && EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(player);
	}

	private boolean isHuntable(ServerPlayer player) {
		return isPresent(player) && !Haunts.isTaken(player, this);
	}

	/** The hunt begins, and with it the night's peace of whoever came. */
	private void turnTo(@Nullable ServerPlayer player) {
		if (player != null && player != quarry) {
			stalk(player);
		}
		if (quarry != null) {
			Wights.metOn(quarry, HouseCalls.tonight(quarry.level()));
			Haunts.soughtOut(quarry);
		}
		getNavigation().stop();
		cutOff = false;
		playSound(DreadSounds.WIGHT_TURN, 1, getVoicePitch());
	}

	// ---- Shapes and voices

	private void takeShape() {
		Likeness found = quarry == null ? null : Likeness.choose(quarry, this::hasRoomFor);
		if (found == null) {
			prowl.restFromShapes(NOBODY_TO_IMITATE);
			intent = ProwlIntent.LURK;
			return;
		}
		wear(found);
		intent = ProwlIntent.SHOW;
	}

	private void wear(Likeness found) {
		prowl.imitate(SHOWS_FOR + random.nextInt(SHOWS_LONGER));
		likeness = found;
		voice = found.guise().pet().map(pet -> Guise.petModel(pet, level())).orElse(null);
		callsIn = PET_CALLS_AFTER / 2;
		entityData.set(DATA_GUISE, found.guise());
	}

	private void dropShape() {
		likeness = null;
		voice = null;
		callsIn = CALLS_AFTER + random.nextInt(CALLS_AFTER_AT_MOST);
		prowl.restFromShapes(LATER_SHAPE_AFTER + random.nextInt(SHAPE_AFTER_AT_MOST));
		entityData.set(DATA_GUISE, Guise.NONE);
	}

	/** Takes on the shape of somebody in particular at once, if it is stalking somebody. For commands and tests. */
	public boolean imitate(ServerPlayer player) {
		return imitate(new Likeness(player.getUUID(), Guise.of(player)));
	}

	/** The same for a pet. */
	public boolean imitate(PetsSeen.Pet pet) {
		return imitate(new Likeness(pet.id(), Guise.of(pet.look())));
	}

	private boolean imitate(Likeness somebody) {
		if (prowl.stage() != ProwlStage.STALKING) {
			return false;
		}
		prowl.restFromShapes(0);
		wear(somebody);
		return true;
	}

	private boolean hasRoomFor(EntityDimensions size) {
		return level().noCollision(this, size.makeBoundingBox(position()).deflate(1.0E-5));
	}

	/** Never while anybody looks at it, except as a pet: that is what the pet is there for. */
	private void callNowAndThen(ServerLevel level, boolean seen) {
		callsIn -= TICKS_BETWEEN_LOOKS;
		if (callsIn > 0 || quarry == null) {
			return;
		}
		if (voice != null) {
			callsIn = PET_CALLS_AFTER + random.nextInt(PET_CALLS_AFTER_AT_MOST);
			call(level, voice);
		} else if (prowl.stage() == ProwlStage.STALKING && !seen) {
			callsIn = CALLS_AFTER + random.nextInt(CALLS_AFTER_AT_MOST);
			Mob animal = Voices.ofThatPlace(level, blockPosition());
			if (animal != null) {
				call(level, animal);
			}
		}
	}

	private void call(ServerLevel level, Mob like) {
		Voices.Call made = Voices.call(level, getEyePosition(), like, getSoundSource());
		if (made != null) {
			lastCall = made;
			cutIn = made.cutAfter();
		}
	}

	private void breakOff(ServerLevel level) {
		if (lastCall != null) {
			var stop = new ClientboundStopSoundPacket(lastCall.sound(), getSoundSource());
			for (ServerPlayer player : level.players()) {
				if (closerThan(player, SEEN_WITHIN)) {
					player.connection.send(stop);
				}
			}
		}
	}

	/** Calls like some animal of the place at once. For commands and tests. */
	public void callNow() {
		callsIn = 0;
	}

	public Voices.@Nullable Call lastCall() {
		return lastCall;
	}

	// ---- The hunt

	void cutOff(boolean isCutOff) {
		cutOff = isCutOff;
	}

	@Override
	public boolean doHurtTarget(ServerLevel level, Entity target) {
		if (!prowl.canStrike()) {
			return false;
		}
		playSound(DreadSounds.WIGHT_STRIKE, 1, getVoicePitch());
		boolean hurt = super.doHurtTarget(level, target);
		prowl.struck();
		intent = prowl.stage() == ProwlStage.LEAVING ? ProwlIntent.GO : ProwlIntent.HOLD;
		return hurt;
	}

	/** Called for every hit that gets through, before it can kill, so that nobody's likeness dies. */
	@Override
	protected void actuallyHurt(ServerLevel level, DamageSource source, float damage) {
		ProwlStage before = prowl.stage();
		if (source.getEntity() instanceof ServerPlayer player && isHuntable(player)) {
			prowl.struckBySomebody();
			if (before != prowl.stage()) {
				turnTo(player);
				intent = ProwlIntent.HOLD;
			}
		} else {
			prowl.hurt();
		}
		if (before == ProwlStage.IMITATING && !prowl.isImitating()) {
			dropShape();
		}
		super.actuallyHurt(level, source, damage);
	}

	@Nullable ServerPlayer quarry() {
		return quarry;
	}


	public ProwlIntent intent() {
		return intent;
	}

	public Prowl prowl() {
		return prowl;
	}

	public WightKind kind() {
		return kind;
	}

	@Override
	public boolean haunts(ServerPlayer player) {
		return prowl.stage() != ProwlStage.LEAVING && player.getUUID().equals(quarryId);
	}

	@Override
	public Presence presenceTo(ServerPlayer player) {
		double distance = distanceTo(player);
		return distance >= MAX_REACH ? Presence.NONE : prowl.presence(distance, MAX_REACH, Gaze.sees(player, this));
	}

	@Override
	public boolean isInDisguise() {
		return prowl.isImitating();
	}

	// ---- What it shows. Works on both sides, from synced data alone.

	/** Whom to draw instead of it. */
	public Guise guise() {
		return entityData.get(DATA_GUISE);
	}

	public boolean isHunting() {
		return entityData.get(DATA_HUNTING);
	}

	/** To which side it peers round a trunk: 1 to its own right, -1 to its left, 0 when it does not. */
	public int lean() {
		return entityData.get(DATA_LEAN);
	}

	/** The same, moving gently. For clients. */
	public float lean(float partialTick) {
		return tickCount == 0 ? lean() : lean.at(partialTick);
	}

	/** 0 when it stalks, 1 when it hunts, and in between for a moment. For clients. */
	public float hunt(float partialTick) {
		return tickCount == 0 ? wantedHunt() : hunt.at(partialTick);
	}

	private float wantedHunt() {
		return isHunting() ? 1 : 0;
	}

	@Override
	public void tick() {
		super.tick();
		if (level().isClientSide()) {
			if (tickCount <= 1) {
				lean.set(lean());
				hunt.set(wantedHunt());
			} else {
				lean.follow(lean());
				hunt.follow(wantedHunt());
			}
		}
	}

	/** Any number at all. Clients make its rags of it; to the game it means nothing. */
	public int look() {
		return entityData.get(DATA_LOOK);
	}

	void lean(int side) {
		entityData.set(DATA_LEAN, (byte) side);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder data) {
		super.defineSynchedData(data);
		data.define(DATA_GUISE, Guise.NONE);
		data.define(DATA_HUNTING, false);
		data.define(DATA_LOOK, 0);
		data.define(DATA_LEAN, (byte) 0);
	}

	@Override
	public void onSyncedDataUpdated(EntityDataAccessor<?> changed) {
		super.onSyncedDataUpdated(changed);
		if (DATA_GUISE.equals(changed)) {
			refreshDimensions();
		}
	}

	@Override
	protected EntityDimensions getDefaultDimensions(Pose pose) {
		return guise().isNone() ? super.getDefaultDimensions(pose) : guise().size();
	}

	/** Not even a name that somebody gave it. */
	@Override
	public boolean isCustomNameVisible() {
		return guise().isNone() && super.isCustomNameVisible();
	}

	// ---- What it is to others

	/** Golems and dogs do not go for it before a blow has fallen. Elves and herds see what it is, and keep away. */
	@Override
	public boolean canBeSeenAsEnemy() {
		return prowl.isKnown() && super.canBeSeenAsEnemy();
	}

	/** A bed must not tell that it is there. */
	@Override
	public boolean isPreventingPlayerRest(ServerLevel level, Player player) {
		return prowl.stage() == ProwlStage.HUNTING;
	}

	/** It comes and goes by its own rules, and would not blink out behind its tree. */
	@Override
	public boolean removeWhenFarAway(double distanceSquared) {
		return quarry == null && super.removeWhenFarAway(distanceSquared);
	}

	/** Its own rules say how much light it bears. */
	@Override
	public float getWalkTargetValue(BlockPos pos, LevelReader level) {
		return 0;
	}

	@Override
	public boolean isIgnoringBlockTriggers() {
		return true;
	}

	@Override
	protected void playStepSound(BlockPos pos, BlockState state) {
		if (prowl.stage() == ProwlStage.HUNTING) {
			playSound(DreadSounds.WIGHT_STEP, 0.4F, getVoicePitch());
		}
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return DreadSounds.WIGHT_HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return DreadSounds.WIGHT_DEATH;
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.putString(STAGE_KEY, prowl.stage().name());
		output.putDouble(KEEPS_KEY, prowl.keeps());
		output.putInt(BLOWS_KEY, prowl.blows());
		output.putBoolean(KNOWN_KEY, prowl.isKnown());
		output.putDouble(SHAPE_KEY, prowl.untilShape());
		output.storeNullable(QUARRY_KEY, UUIDUtil.CODEC, quarryId);
		output.putInt(LOOK_KEY, look());
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);
		prowl = Prowl.resume(ProwlStage.byName(input.getStringOr(STAGE_KEY, "")), input.getDoubleOr(KEEPS_KEY, Prowl.FARTHEST),
				input.getIntOr(BLOWS_KEY, 0), input.getBooleanOr(KNOWN_KEY, false), input.getDoubleOr(SHAPE_KEY, FIRST_SHAPE_AFTER));
		quarryId = input.read(QUARRY_KEY, UUIDUtil.CODEC).orElse(null);
		dressed = input.getInt(LOOK_KEY).isPresent();
		entityData.set(DATA_LOOK, input.getIntOr(LOOK_KEY, getUUID().hashCode()));
		likeness = null;
		voice = null;
		entityData.set(DATA_GUISE, Guise.NONE);
		entityData.set(DATA_HUNTING, prowl.stage() == ProwlStage.HUNTING);
	}
}
