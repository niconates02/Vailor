package com.vailor.dread.infrastructure;

import com.mojang.serialization.Codec;
import com.vailor.core.CoreMod;
import com.vailor.core.game.LandRights;
import com.vailor.core.game.Positions;
import com.vailor.dread.DreadMod;
import com.vailor.dread.domain.Crossing;
import com.vailor.dread.domain.Dread;
import com.vailor.dread.domain.Passage;
import com.vailor.dread.domain.Presence;
import com.vailor.dread.domain.Procession;
import com.vailor.dread.domain.ProcessionProfile;
import com.vailor.dread.domain.ProcessionStage;
import com.vailor.dread.domain.Spot;
import com.vailor.dread.domain.Trail;
import com.vailor.dread.infrastructure.sign.Sign;
import com.vailor.dread.infrastructure.sign.Signs;
import com.vailor.dread.infrastructure.trophy.CortegeLantern;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * One bearer of the Cortege. The first in the line thinks for all of them: it feeds what it knows to a
 * {@link Procession} and finds the way, and the others walk exactly where it walked. When it is gone the next
 * takes its place. It turns to the one player who would not let it pass. The others see that and are left alone.
 */
public final class Cortege extends Monster implements DreadSource, Haunts.Haunter {
	private static final ResourceKey<LootTable> GIFT = ResourceKey.create(Registries.LOOT_TABLE, DreadMod.id("gameplay/cortege_gift"));

	private static final int FEWEST = 5;
	private static final int MOST = 9;
	private static final double APART = 1.8;
	/** Further apart than this there is no line between two of them to step through. */
	private static final double STILL_A_LINE = 5;
	private static final int TICKS_BETWEEN_LOOKS = 2;
	private static final int LOOKS_BETWEEN_WAYS = 5;
	private static final double PASSING_PACE = 0.6;
	private static final double FOLLOWING_PACE = 1;

	private static final double FELT_WITHIN = 20;
	private static final double WATCHES_WITHIN = 32;
	/** With nobody nearer than this, there is nobody to pass. */
	private static final double WITNESSED_WITHIN = 80;
	private static final double LINE_HEIGHT = 2.5;
	/** Nobody steps this far in a moment: they were moved. */
	private static final double LONGEST_STEP = 4;
	private static final double IN_THE_WAY = 2.4;
	private static final double TOO_BRIGHT = 8;
	private static final int BRIGHTER_BY = 3;
	private static final double LIT_BY_THROWN = 2.5;
	private static final double REACH = 0.5;
	private static final double CLOSE = 2.5;

	private static final int STRETCH = 14;
	private static final int STEEPEST = 5;
	private static final int TICKS_BETWEEN_FADES = 12;
	private static final int TICKS_BETWEEN_PRINTS = 100;
	/** How long one waits for a leader that is not there, before it goes out. */
	private static final int PATIENCE_ALONE = 200;

	private static final int CHILLED_FOR = 120;
	private static final int FROST = 100;
	private static final float HUNGER = 12;
	private static final double DREAD = 12;

	private static final EntityDataAccessor<Integer> DATA_STAGE = SynchedEntityData.defineId(Cortege.class, EntityDataSerializers.INT);

	private static final String STAGE_KEY = "procession_stage";
	private static final String TIME_KEY = "procession_time";
	private static final String TOLLS_KEY = "procession_tolls";
	private static final String DISTURBED_KEY = "procession_disturbed";
	private static final String OFFENDER_KEY = "procession_offender";
	private static final String HEADING_KEY = "procession_heading";
	private static final String LEADER_KEY = "procession_leader";
	private static final String LINE_KEY = "procession_line";
	private static final String BEARERS_KEY = "procession_bearers";
	private static final Codec<List<UUID>> LINE = UUIDUtil.CODEC.listOf();

	/** Null for the one that leads. */
	private @Nullable UUID leader;
	private int alone;

	// Only the leader uses what follows.
	private Procession procession = new Procession(ProcessionProfile.CORTEGE);
	/** The ones behind it, in order. */
	private List<UUID> line = List.of();
	/** How many there are to be. 0 once they are there. */
	private int toGather = -1;
	private @Nullable Float heading;
	/** Somewhere on its road, which it comes back to when it had to go round something. */
	private @Nullable Vec3 road;
	private @Nullable UUID offender;
	private @Nullable Trail trail;
	private boolean roadEnds;
	/** Somebody stands before it, and it stands too. */
	private boolean heldUp;
	private int looks;
	private int untilNextFades;
	private final Map<UUID, Spot> lastSeenAt = new HashMap<>();

	/** Where this one stood at the last look, and how light it was there. */
	private BlockPos stoodAt = BlockPos.ZERO;
	private int lightThere = Integer.MAX_VALUE;

	private final Eased turned = new Eased(0.05F);

	public Cortege(EntityType<? extends Cortege> type, Level level) {
		super(type, level);
		xpReward = 0;
	}

	public static AttributeSupplier.Builder createAttributes() {
		return createMonsterAttributes()
				.add(Attributes.MAX_HEALTH, 24)
				.add(Attributes.MOVEMENT_SPEED, 0.28)
				.add(Attributes.ATTACK_DAMAGE, 4)
				.add(Attributes.KNOCKBACK_RESISTANCE, 1)
				.add(Attributes.STEP_HEIGHT, 1.1)
				.add(Attributes.FOLLOW_RANGE, WATCHES_WITHIN);
	}

	/** Which way it goes, in degrees like a player's, and a place its road leads through. Without this it goes where it looks. */
	void setOut(float towards, Vec3 through) {
		heading = towards;
		road = through;
		setYRot(towards);
	}

	@Override
	protected void customServerAiStep(ServerLevel level) {
		super.customServerAiStep(level);
		if (leader != null) {
			waitForLeader(level);
			return;
		}
		if (toGather != 0) {
			gather(level);
		}
		List<Cortege> bearers = bearers(level);
		if ((tickCount + getId()) % TICKS_BETWEEN_LOOKS == 0) {
			look(level, bearers);
		}
		if (isAlive()) {
			lead(level, bearers);
		}
	}

	/** Cut off from the rest, by the edge of the loaded world or by a fall, one goes out by itself. */
	private void waitForLeader(ServerLevel level) {
		alone = level.getEntity(leader) instanceof Cortege first && first.isAlive() ? 0 : alone + 1;
		if (alone > PATIENCE_ALONE) {
			goOut(level);
		}
	}

	private void look(ServerLevel level, List<Cortege> bearers) {
		looks++;
		double seconds = TICKS_BETWEEN_LOOKS / 20.0;
		if (procession.stage() == ProcessionStage.PASSING) {
			watchForOffence(level, bearers, seconds);
		}
		ServerPlayer after = offender();
		ProcessionStage before = procession.stage();
		procession.advance(new Passage(roadEnds || level.getNearestPlayer(this, WITNESSED_WITHIN) == null, level.isBrightOutside(),
				after != null, after != null && isSafe(after)), seconds);
		if (before != procession.stage() && procession.stage() == ProcessionStage.FADING) {
			getNavigation().stop();
			untilNextFades = TICKS_BETWEEN_FADES;
		}
		show(bearers);
	}

	private void show(List<Cortege> bearers) {
		for (Cortege bearer : bearers) {
			bearer.entityData.set(DATA_STAGE, procession.stage().ordinal());
		}
	}

	private void lead(ServerLevel level, List<Cortege> bearers) {
		switch (procession.stage()) {
			case PASSING -> {
				// No way is ever found from the air.
				if (getNavigation().isDone() && !roadEnds && !heldUp && onGround()) {
					roadEnds = !walkOn(level);
				}
				if (tickCount % TICKS_BETWEEN_PRINTS == 0) {
					Cortege last = bearers.getLast();
					Signs.leave(level, last.blockPosition(), Sign.PALE_FOOTPRINTS, Direction.fromYRot(last.getYRot()));
				}
				followOn(bearers, PASSING_PACE);
			}
			case TURNING -> {
				getNavigation().stop();
				ServerPlayer after = offender();
				if (after != null) {
					bearers.forEach(bearer -> bearer.turnTo(after));
				}
			}
			case FOLLOWING -> {
				ServerPlayer after = offender();
				if (after != null) {
					follow(after);
					takeToll(level, bearers, after);
				}
				followOn(bearers, FOLLOWING_PACE);
			}
			case FADING -> {
				if (--untilNextFades <= 0) {
					leaveLine(level);
					goOut(level);
				}
			}
		}
	}

	// ---- The line

	/** Everybody there is of it, from the first to the last. */
	private List<Cortege> bearers(ServerLevel level) {
		List<Cortege> bearers = new ArrayList<>();
		bearers.add(this);
		for (UUID id : line) {
			if (level.getEntity(id) instanceof Cortege bearer && bearer.isAlive()) {
				bearers.add(bearer);
			}
		}
		return bearers;
	}

	/** The rest of them step up behind the first. */
	private void gather(ServerLevel level) {
		int count = toGather > 0 ? toGather : level.getRandom().nextIntBetweenInclusive(FEWEST, MOST);
		toGather = 0;
		Vec3 back = Vec3.directionFromRotation(0, heading()).scale(-APART);
		List<UUID> behind = new ArrayList<>();
		Vec3 place = position();
		for (int i = 1; i < count; i++) {
			Cortege bearer = DreadContent.CORTEGE.create(level, EntitySpawnReason.EVENT);
			if (bearer == null) {
				break;
			}
			Vec3 next = standing(level, bearer, place.add(back));
			place = next == null ? place : next;
			bearer.leader = getUUID();
			bearer.toGather = 0;
			bearer.snapTo(place.x, place.y, place.z, heading(), 0);
			level.addFreshEntity(bearer);
			behind.add(bearer.getUUID());
		}
		line = List.copyOf(behind);
	}

	/** Firm ground there, or a step above or below. */
	private static @Nullable Vec3 standing(ServerLevel level, Cortege bearer, Vec3 near) {
		for (int up : new int[] {0, 1, -1, 2, -2}) {
			BlockPos feet = BlockPos.containing(near.x, near.y + up + 0.01, near.z);
			Vec3 place = new Vec3(near.x, feet.getY(), near.z);
			if (level.isLoaded(feet) && level.getBlockState(feet.below()).isFaceSturdy(level, feet.below(), Direction.UP)
					&& level.getFluidState(feet).isEmpty() && level.noCollision(bearer, bearer.getDimensions(bearer.getPose()).makeBoundingBox(place).deflate(1.0E-5))) {
				return place;
			}
		}
		return null;
	}

	/** Everybody walks where the first one walked, and not a step beside it. */
	private void followOn(List<Cortege> bearers, double pace) {
		if (trail == null) {
			trail = new Trail(MOST * APART + 4);
			for (Cortege bearer : bearers.reversed()) {
				trail.add(spot(bearer.position()));
			}
		}
		Spot head = spot(position());
		trail.add(head);
		for (int i = 1; i < bearers.size(); i++) {
			Cortege bearer = bearers.get(i);
			Spot to = trail.behind(head, i * APART);
			double gap = to.levelDistanceTo(spot(bearer.position()));
			if (gap > 0.3) {
				bearer.getMoveControl().setWantedPosition(to.x(), to.y(), to.z(), pace * Math.min(1, 0.6 + 0.5 * gap));
			}
		}
	}

	/** The next in the line takes over everything the first one knew. */
	private void leaveLine(ServerLevel level) {
		List<Cortege> bearers = bearers(level);
		if (bearers.size() < 2) {
			if (procession.leavesThanks()) {
				leaveThanks(level);
			}
			return;
		}
		Cortege next = bearers.get(1);
		next.leader = null;
		next.toGather = 0;
		next.procession = procession;
		next.heading = heading();
		next.road = road;
		next.offender = offender;
		next.untilNextFades = TICKS_BETWEEN_FADES;
		next.trail = trail;
		next.line = bearers.stream().skip(2).map(Entity::getUUID).toList();
		bearers.stream().skip(2).forEach(bearer -> bearer.leader = next.getUUID());
	}

	/** A light where the last one was, for whoever stood by and let them go. */
	private void leaveThanks(ServerLevel level) {
		if (level.getNearestPlayer(this, WITNESSED_WITHIN) == null) {
			return;
		}
		var params = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, position())
				.withParameter(LootContextParams.THIS_ENTITY, this).create(LootContextParamSets.GIFT);
		for (ItemStack gift : level.getServer().reloadableRegistries().getLootTable(GIFT).getRandomItems(params)) {
			if (!setDown(level, gift)) {
				spawnAtLocation(level, gift);
			}
		}
	}

	private boolean setDown(ServerLevel level, ItemStack gift) {
		BlockPos pos = blockPosition();
		if (!(gift.getItem() instanceof BlockItem item) || !level.getBlockState(pos).canBeReplaced() || !level.getFluidState(pos).isEmpty()
				|| !LandRights.isOpen(level, pos, this)) {
			return false;
		}
		BlockState state = item.getBlock().defaultBlockState();
		if (!state.canSurvive(level, pos)) {
			return false;
		}
		return level.setBlockAndUpdate(pos, state);
	}

	private void goOut(ServerLevel level) {
		playSound(DreadSounds.CORTEGE_FADE, 0.8F, getVoicePitch());
		level.sendParticles(ParticleTypes.SMOKE, getX(), getY(0.6), getZ(), 14, 0.15, 0.5, 0.15, 0.01);
		discard();
	}

	// ---- The road

	private float heading() {
		if (heading == null) {
			heading = getYRot();
		}
		return heading;
	}

	/** The next stretch of its road: straight on, or round what lies there. @return whether there is any way */
	private boolean walkOn(ServerLevel level) {
		if (road == null) {
			road = position();
		}
		Vec3 way = Vec3.directionFromRotation(0, heading());
		Vec3 onRoad = road.add(way.scale(position().subtract(road).dot(way)));
		for (int turn : new int[] {0, 25, -25, 50, -50, 75, -75}) {
			Vec3 to = (turn == 0 ? onRoad : position()).add(Vec3.directionFromRotation(0, heading() + turn).scale(STRETCH));
			BlockPos feet = ground(level, to, getY());
			if (feet == null || CoreMod.sanctuaries().protects(Positions.of(level, feet))) {
				continue;
			}
			Path path = getNavigation().createPath(feet, 1);
			if (path != null && path.canReach() && getNavigation().moveTo(path, PASSING_PACE)) {
				return true;
			}
		}
		return false;
	}

	/** Open, dry ground about as high as {@code height}. */
	static @Nullable BlockPos ground(ServerLevel level, Vec3 at, double height) {
		BlockPos column = BlockPos.containing(at);
		if (!level.isLoaded(column)) {
			return null;
		}
		BlockPos feet = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column);
		return Math.abs(feet.getY() - height) <= STEEPEST && level.getFluidState(feet.below()).isEmpty()
				&& level.getBlockState(feet.below()).isFaceSturdy(level, feet.below(), Direction.UP) ? feet : null;
	}

	private void follow(ServerPlayer after) {
		if (distanceTo(after) < CLOSE && hasLineOfSight(after)) {
			// A path ends a step short of whoever it leads to.
			getNavigation().stop();
			getMoveControl().setWantedPosition(after.getX(), after.getY(), after.getZ(), FOLLOWING_PACE);
			return;
		}
		if (tickCount % (TICKS_BETWEEN_LOOKS * LOOKS_BETWEEN_WAYS) != 0) {
			return;
		}
		if (distanceTo(after) < WATCHES_WITHIN - 8) {
			getNavigation().moveTo(after, FOLLOWING_PACE);
		} else if (getNavigation().isDone()) {
			Vec3 to = position().add(after.position().subtract(position()).normalize().scale(STRETCH));
			getNavigation().moveTo(to.x, level().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(to.x), Mth.floor(to.z)), to.z, FOLLOWING_PACE);
		}
	}

	// ---- Who would not let it pass

	private static boolean canOffend(ServerPlayer player) {
		return player.isAlive() && !player.isRemoved() && EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(player)
				&& !CoreMod.sanctuaries().protects(Positions.of(player));
	}

	private void watchForOffence(ServerLevel level, List<Cortege> bearers, double seconds) {
		List<Spot> places = new ArrayList<>();
		for (Cortege bearer : bearers) {
			Spot place = spot(bearer.position());
			if (!places.isEmpty() && places.getLast().distanceTo(place) > STILL_A_LINE) {
				break;
			}
			places.add(place);
		}
		ServerPlayer inTheWay = null;
		for (ServerPlayer player : level.players()) {
			if (!player.closerThan(this, WATCHES_WITHIN) || !canOffend(player) || CortegeLantern.isCarriedBy(player)) {
				lastSeenAt.remove(player.getUUID());
				continue;
			}
			Spot now = spot(player.position());
			Spot before = lastSeenAt.put(player.getUUID(), now);
			if (before != null && before.distanceTo(now) < LONGEST_STEP && Crossing.crosses(before, now, places, LINE_HEIGHT)) {
				offend(player);
				return;
			}
			if (isInTheWay(player)) {
				inTheWay = player;
			}
		}
		heldUp = inTheWay != null;
		if (heldUp) {
			getNavigation().stop();
		}
		if (procession.blocked(inTheWay != null && !Haunts.isTaken(inTheWay, this), seconds)) {
			turnOn(inTheWay);
			return;
		}
		for (Cortege bearer : bearers) {
			if (bearer.wasLitUp()) {
				ServerPlayer nearest = level.getNearestPlayer(bearer.getX(), bearer.getY(), bearer.getZ(), WATCHES_WITHIN,
						entity -> entity instanceof ServerPlayer player && canOffend(player)) instanceof ServerPlayer player ? player : null;
				if (nearest != null) {
					offend(nearest);
					return;
				}
			}
		}
		if (looks % LOOKS_BETWEEN_WAYS == 0) {
			watchForThrownLight(level, bearers);
		}
	}

	private boolean isInTheWay(ServerPlayer player) {
		Vec3 to = player.position().subtract(position());
		return to.length() < IN_THE_WAY && to.horizontal().normalize().dot(Vec3.directionFromRotation(0, getYRot())) > 0.85;
	}

	/** Light that it walks into is nobody's doing. Light that comes to where it stood is. */
	private boolean wasLitUp() {
		int now = level().getBrightness(LightLayer.BLOCK, stoodAt);
		boolean litUp = now >= TOO_BRIGHT && now - BRIGHTER_BY >= lightThere;
		stoodAt = blockPosition();
		lightThere = level().getBrightness(LightLayer.BLOCK, stoodAt);
		return litUp;
	}

	private void watchForThrownLight(ServerLevel level, List<Cortege> bearers) {
		AABB all = bearers.stream().map(Entity::getBoundingBox).reduce(AABB::minmax).orElseThrow();
		for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, all.inflate(LIT_BY_THROWN))) {
			if (Snuffwick.lightOf(item.getItem()) >= TOO_BRIGHT && item.getOwner() instanceof ServerPlayer player && canOffend(player)
					&& bearers.stream().anyMatch(bearer -> bearer.distanceTo(item) < LIT_BY_THROWN)) {
				offend(player);
				return;
			}
		}
	}

	/** Not somebody whom another horror is at already. */
	private void offend(ServerPlayer player) {
		if (canOffend(player) && !Haunts.isTaken(player, this) && procession.offended()) {
			turnOn(player);
		}
	}

	private void turnOn(ServerPlayer player) {
		offender = player.getUUID();
		getNavigation().stop();
		List<Cortege> bearers = bearers((ServerLevel) level());
		show(bearers);
		bearers.forEach(bearer -> bearer.playSound(DreadSounds.CORTEGE_TURN, 0.9F, bearer.getVoicePitch()));
	}

	private @Nullable ServerPlayer offender() {
		return offender != null && level().getPlayerByUUID(offender) instanceof ServerPlayer player && player.isAlive()
				&& EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(player) ? player : null;
	}

	private boolean isSafe(ServerPlayer player) {
		return player.isInWater() || player.getRootVehicle().isInWater() || CoreMod.sanctuaries().protects(Positions.of(player))
				|| CoreMod.sanctuaries().protects(Positions.of(this));
	}

	private void turnTo(ServerPlayer player) {
		Vec3 to = player.position().subtract(position());
		float wanted = (float) (Mth.atan2(to.z, to.x) * Mth.RAD_TO_DEG) - 90;
		setYRot(Mth.approachDegrees(getYRot(), wanted, 6));
		setYBodyRot(getYRot());
		setYHeadRot(getYRot());
	}

	/** Any of them will do. What it takes is warmth, and only from somebody who lets it come again and again is it more. */
	private void takeToll(ServerLevel level, List<Cortege> bearers, ServerPlayer after) {
		for (Cortege bearer : bearers) {
			if (!bearer.getBoundingBox().inflate(REACH).intersects(after.getBoundingBox()) || !bearer.hasLineOfSight(after)) {
				continue;
			}
			Procession.Toll toll = procession.reached();
			if (toll != Procession.Toll.NONE) {
				bearer.swingForAttack(InteractionHand.MAIN_HAND);
				bearer.playSound(DreadSounds.CORTEGE_TOUCH, 1, bearer.getVoicePitch());
				after.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, CHILLED_FOR, 1), bearer);
				after.causeFoodExhaustion(HUNGER);
				after.setTicksFrozen(Math.max(after.getTicksFrozen(), FROST));
				PlayerDread.set(after, new Dread(PlayerDread.of(after).value() + DREAD));
				if (toll == Procession.Toll.HARM) {
					bearer.doHurtTarget(level, after);
				}
			}
			return;
		}
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
		if (source.getEntity() instanceof ServerPlayer player) {
			Cortege first = leader == null ? this : level.getEntity(leader) instanceof Cortege other ? other : null;
			if (first != null) {
				first.offend(player);
			}
		}
		return super.hurtServer(level, source, damage);
	}

	@Override
	public void die(DamageSource source) {
		if (level() instanceof ServerLevel level && leader == null && !isRemoved() && !dead) {
			leaveLine(level);
		}
		super.die(source);
	}

	// ---- What the others need to know

	/** Only the one that leads knows. */
	public Procession procession() {
		return procession;
	}

	public boolean isLeading() {
		return leader == null;
	}

	/** The one it has turned to. */
	public @Nullable UUID offenderId() {
		return offender;
	}

	@Override
	public boolean haunts(ServerPlayer player) {
		return leader == null && procession.isAfterSomebody() && player.getUUID().equals(offender);
	}

	/** One chill for all of them, as near as the nearest. */
	@Override
	public Presence presenceTo(ServerPlayer player) {
		if (leader != null || !(level() instanceof ServerLevel level)) {
			return Presence.NONE;
		}
		Cortege nearest = bearers(level).stream().min(Comparator.comparingDouble(player::distanceToSqr)).orElse(this);
		return procession.presence(nearest.distanceTo(player), FELT_WITHIN, Gaze.sees(player, nearest), player.getUUID().equals(offender));
	}

	private static Spot spot(Vec3 at) {
		return new Spot(at.x, at.y, at.z);
	}

	/** They come and go together, and the first one sees to it. */
	@Override
	public boolean removeWhenFarAway(double distSqr) {
		return false;
	}

	@Override
	public boolean isPushable() {
		return false;
	}

	@Override
	public float getWalkTargetValue(BlockPos pos, LevelReader level) {
		return 0;
	}

	// ---- What it shows

	/** How far it has turned its lantern on somebody, from 0 to 1. */
	public float turned(float partialTick) {
		return tickCount == 0 ? isTurned() ? 1 : 0 : turned.at(partialTick);
	}

	private boolean isTurned() {
		int stage = entityData.get(DATA_STAGE);
		return stage == ProcessionStage.TURNING.ordinal() || stage == ProcessionStage.FOLLOWING.ordinal();
	}

	@Override
	public void tick() {
		super.tick();
		if (level().isClientSide()) {
			if (tickCount <= 1) {
				turned.set(isTurned() ? 1 : 0);
			} else {
				turned.follow(isTurned() ? 1 : 0);
			}
		}
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder data) {
		super.defineSynchedData(data);
		data.define(DATA_STAGE, 0);
	}

	/** Not a footfall. */
	@Override
	protected void playStepSound(BlockPos pos, BlockState state) {
	}

	@Override
	public int getAmbientSoundInterval() {
		return 200;
	}

	/** Silent for as long as it is let alone. */
	@Override
	protected @Nullable SoundEvent getAmbientSound() {
		return isTurned() ? DreadSounds.CORTEGE_FOLLOW : null;
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return DreadSounds.CORTEGE_HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return DreadSounds.CORTEGE_FADE;
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.putString(STAGE_KEY, ProcessionStage.values()[entityData.get(DATA_STAGE)].name());
		output.storeNullable(LEADER_KEY, UUIDUtil.CODEC, leader);
		if (leader == null) {
			output.putDouble(TIME_KEY, procession.timeLeft());
			output.putInt(TOLLS_KEY, procession.tolls());
			output.putBoolean(DISTURBED_KEY, procession.isDisturbed());
			output.storeNullable(OFFENDER_KEY, UUIDUtil.CODEC, offender);
			output.storeNullable(HEADING_KEY, Codec.FLOAT, heading);
			output.store(LINE_KEY, LINE, line);
			output.putInt(BEARERS_KEY, toGather);
		}
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);
		ProcessionStage stage = input.getString(STAGE_KEY).map(ProcessionStage::byName).orElse(ProcessionStage.PASSING);
		leader = input.read(LEADER_KEY, UUIDUtil.CODEC).orElse(null);
		procession = Procession.resume(ProcessionProfile.CORTEGE, stage, input.getDoubleOr(TIME_KEY, ProcessionProfile.CORTEGE.roadTime()),
				input.getIntOr(TOLLS_KEY, 0), input.getBooleanOr(DISTURBED_KEY, false));
		offender = input.read(OFFENDER_KEY, UUIDUtil.CODEC).orElse(null);
		heading = input.read(HEADING_KEY, Codec.FLOAT).orElse(null);
		line = input.read(LINE_KEY, LINE).orElse(List.of());
		toGather = leader == null ? Math.min(MOST, input.getIntOr(BEARERS_KEY, -1)) : 0;
		trail = null;
		entityData.set(DATA_STAGE, stage.ordinal());
	}
}
