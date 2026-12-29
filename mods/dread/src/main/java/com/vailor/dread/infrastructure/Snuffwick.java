package com.vailor.dread.infrastructure;

import com.vailor.core.CoreMod;
import com.vailor.core.game.LandRights;
import com.vailor.core.game.Positions;
import com.vailor.dread.domain.Cell;
import com.vailor.dread.domain.Douse;
import com.vailor.dread.domain.DouseIntent;
import com.vailor.dread.domain.DouseProfile;
import com.vailor.dread.domain.DouseStage;
import com.vailor.dread.domain.Gloom;
import com.vailor.dread.domain.HowOften;
import com.vailor.dread.domain.Presence;
import com.vailor.dread.infrastructure.sign.Sign;
import com.vailor.dread.infrastructure.sign.Signs;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.StandardLookControl;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.jspecify.annotations.Nullable;

/**
 * The Snuffwick: a small thing of burnt wick and old wax that lives in caves. It feeds what it knows to a
 * {@link Douse}, and {@link Creep} takes it over walls and ceilings. It picks the nearest player no other horror
 * is at, puts out the lights behind them and touches them in the dark. Everybody sees the lights go.
 */
public final class Snuffwick extends Monster implements DreadSource, Haunts.Haunter {
	/** Lit from here on, for a player as for itself. */
	private static final int GOOD_LIGHT = DouseProfile.SNUFFWICK.bearable() + 1;
	private static final int TICKS_BETWEEN_LOOKS = 5;
	private static final int LOOKS_BETWEEN_SEARCHES = 8;
	private static final int LOOKS_BETWEEN_WAYS = 4;
	private static final int LOOKS_BETWEEN_WANDERINGS = 50;
	private static final double FINDS_WITHIN = 28;
	private static final double FELT_WITHIN = 20;
	/** Further than the light of a torch keeps it off, or it could never get at one. */
	private static final double DRAWS_FROM = 12;
	/** The light somebody stands by is theirs to keep. */
	private static final double SPARES_WITHIN = 5;
	private static final double TOUCHES_WITHIN = 0.6;
	private static final int DIMMED_FOR = 100;
	/** How long it lets a light be that it found no way to. */
	private static final int TICKS_TO_FORGET = 600;
	/** Whose lights are guarded, it goes round. It asks about so few in one look, and about the same one only after so long. */
	private static final int ASKS_PER_LOOK = 2;
	private static final int TICKS_TO_ASK_AGAIN = 1200;
	private static final int CELLS_LOOKED_AT = 1200;
	private static final int CELLS_NEARBY = 300;
	private static final int TICKS_TO_LEAVE = 200;

	static final int HIGHEST_HOME = 40;
	private static final double SPACING = 64;

	private static final EntityDataAccessor<Integer> DATA_STAGE = SynchedEntityData.defineId(Snuffwick.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Direction> DATA_HOLD = SynchedEntityData.defineId(Snuffwick.class, EntityDataSerializers.DIRECTION);

	private static final String STAGE_KEY = "douse_stage";
	private static final String TIME_KEY = "douse_time";
	private static final String SNUFFED_KEY = "douse_snuffed";
	private static final String RETREATS_KEY = "douse_retreats";
	private static final String PREY_KEY = "douse_prey";
	private static final String HOLD_KEY = "clings_to";

	private final Creep creep = new Creep(this, DouseProfile.SNUFFWICK.bearable(), this::lightAt);
	private Douse douse = new Douse(DouseProfile.SNUFFWICK);
	private DouseIntent intent = DouseIntent.LURK;
	private @Nullable UUID prey;
	private @Nullable BlockPos flame;
	private @Nullable FlameSearch search;
	private List<BlockPos> flames = List.of();
	private final Map<BlockPos, Integer> givenUp = new HashMap<>();
	private int looks;
	private int leavingFor;
	private boolean clinging = true;

	private final Eased draw = new Eased(0.1F);
	private final Eased recoil = new Eased(0.15F);
	private final Quaternionf turned = new Quaternionf();
	private final Quaternionf turnedBefore = new Quaternionf();

	public Snuffwick(EntityType<? extends Snuffwick> type, Level level) {
		super(type, level);
		xpReward = 8;
		// It has no head to turn: all of it turns, and to whatever it wants.
		lookControl = new StandardLookControl(this) {
			@Override
			public void tick() {
			}
		};
	}

	public static AttributeSupplier.Builder createAttributes() {
		return createMonsterAttributes()
				.add(Attributes.MAX_HEALTH, 18)
				.add(Attributes.MOVEMENT_SPEED, 0.2)
				.add(Attributes.ATTACK_DAMAGE, 4)
				.add(Attributes.FOLLOW_RANGE, FINDS_WITHIN);
	}

	public static boolean canSpawn(EntityType<Snuffwick> type, ServerLevelAccessor level, EntitySpawnReason reason, BlockPos pos, RandomSource random) {
		if (reason != EntitySpawnReason.NATURAL) {
			return true;
		}
		return random.nextInt(HowOften.SNUFFWICK_RARITY) == 0 && isHome(level, pos) && checkMonsterSpawnRules(type, level, reason, pos, random)
				&& !CoreMod.sanctuaries().protects(Positions.of(level.getLevel(), pos))
				&& level.getEntitiesOfClass(Snuffwick.class, new AABB(pos).inflate(SPACING)).isEmpty();
	}

	/** Deep, and without a spark of light. Public for tests, which are not built that deep. */
	public static boolean isHome(LevelReader level, BlockPos pos) {
		return pos.getY() < HIGHEST_HOME && level.getBrightness(LightLayer.BLOCK, pos) == 0 && level.getBrightness(LightLayer.SKY, pos) == 0;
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
		if (intent == DouseIntent.CLOSE_IN) {
			touch(level);
		}
	}

	private void look(ServerLevel level) {
		looks++;
		ServerPlayer player = choosePlayer(level);
		chooseFlame(level, player);
		DouseStage before = douse.stage();
		intent = douse.advance(new Gloom(player != null, player != null && isLit(player), lightAt(blockPosition()), flame != null,
				flame != null && canDrawOn(creep.here(), flame), isRepelled(level)), TICKS_BETWEEN_LOOKS / 20.0);
		if (douse.stage() == DouseStage.RECOILING && before != DouseStage.RECOILING) {
			flinch();
		}
		switch (intent) {
			case LURK -> lurk();
			case GROPE -> grope();
			case DRAW -> draw(level);
			case SNUFF -> snuff(level);
			case CLOSE_IN -> closeIn(player);
			case RECOIL -> getAway();
			case LEAVE -> leave(level);
		}
		turnTo(player);
		entityData.set(DATA_STAGE, douse.stage().ordinal());
	}

	// ---- What it knows

	/** Keeps the one it has for as long as it can. */
	private @Nullable ServerPlayer choosePlayer(ServerLevel level) {
		ServerPlayer now = prey();
		if (now != null && canHaunt(now)) {
			return now;
		}
		ServerPlayer found = level.getNearestPlayer(getX(), getY(), getZ(), FINDS_WITHIN,
				entity -> entity instanceof ServerPlayer player && canHaunt(player)) instanceof ServerPlayer player ? player : null;
		prey = found == null ? null : found.getUUID();
		return found;
	}

	private boolean canHaunt(ServerPlayer player) {
		return player.isAlive() && !player.isRemoved() && player.level() == level() && closerThan(player, FINDS_WITHIN)
				&& EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(player) && !CoreMod.sanctuaries().protects(Positions.of(player))
				&& !Haunts.isTaken(player, this);
	}

	/** The one farthest from its player that it can have. */
	private void chooseFlame(ServerLevel level, @Nullable ServerPlayer player) {
		if (search != null && search.isOver()) {
			flames = search.found();
			search = null;
		} else if (search == null && player != null && looks % LOOKS_BETWEEN_SEARCHES == 1) {
			search = new FlameSearch(level, player.blockPosition());
		}
		if (player == null) {
			flame = null;
			return;
		}
		givenUp.values().removeIf(until -> until < tickCount);
		if (douse.stage() == DouseStage.DRAWING && flame != null && canPutOut(level, flame)) {
			return;
		}
		BlockPos before = flame;
		flame = flames.stream().filter(pos -> !givenUp.containsKey(pos) && canPutOut(level, pos))
				.sorted(Comparator.comparingDouble((BlockPos pos) -> pos.distToCenterSqr(player.position())).reversed()).limit(ASKS_PER_LOOK)
				.filter(pos -> pos.equals(before) || isFree(level, pos)).findFirst().orElse(null);
	}

	/** Asks the land's owner, and lets a guarded light be. */
	private boolean isFree(ServerLevel level, BlockPos pos) {
		if (LandRights.isOpen(level, pos, this)) {
			return true;
		}
		givenUp.put(pos, tickCount + TICKS_TO_ASK_AGAIN);
		return false;
	}

	/** Public for tests: the rule against changing the world is one for all of it, which no test may hold for long. */
	public static boolean mayPutOut(ServerLevel level, BlockPos pos) {
		return canPutOut(level, pos) && LandRights.isOpen(level, pos, null);
	}

	/** Everything but whose land it is on, which costs more to ask. */
	private static boolean canPutOut(ServerLevel level, BlockPos pos) {
		return level.isLoaded(pos) && UnlitLights.putOut(level.getBlockState(pos)) != null
				&& level.getGameRules().get(GameRules.MOB_GRIEFING)
				&& level.players().stream().noneMatch(player -> !player.isSpectator() && player.isAlive()
						&& pos.closerToCenterThan(player.position().add(0, 1, 0), SPARES_WITHIN));
	}

	private boolean canDrawOn(Cell from, BlockPos light) {
		Vec3 eye = Vec3.atCenterOf(Creep.pos(from));
		Vec3 wick = Vec3.atCenterOf(light);
		if (!eye.closerThan(wick, DRAWS_FROM)) {
			return false;
		}
		BlockHitResult hit = level().clip(new ClipContext(eye, wick, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
		return hit.getType() == HitResult.Type.MISS || hit.getBlockPos().equals(light);
	}

	/** Light that burns in the world, and light that somebody holds: both are the same to it. */
	private int lightAt(BlockPos pos) {
		int light = level().getBrightness(LightLayer.BLOCK, pos);
		for (var player : level().players()) {
			if (!player.isSpectator() && player.isAlive()) {
				light = Math.max(light, heldLight(player) - Mth.floor(Math.sqrt(pos.distToCenterSqr(player.position().add(0, 1, 0)))));
			}
		}
		return light;
	}

	static int heldLight(LivingEntity holder) {
		return Math.max(lightOf(holder.getMainHandItem()), lightOf(holder.getOffhandItem()));
	}

	static int lightOf(ItemStack stack) {
		return stack.getItem() instanceof BlockItem item ? item.getBlock().defaultBlockState().getLightEmission() : 0;
	}

	private boolean isLit(ServerPlayer player) {
		return heldLight(player) >= GOOD_LIGHT || level().getMaxLocalRawBrightness(player.blockPosition()) >= GOOD_LIGHT
				|| level().getMaxLocalRawBrightness(BlockPos.containing(player.getEyePosition())) >= GOOD_LIGHT;
	}

	private boolean isRepelled(ServerLevel level) {
		return level.isBrightOutside() && level.canSeeSky(blockPosition()) || CoreMod.sanctuaries().protects(Positions.of(this));
	}

	// ---- What it does

	private void lurk() {
		if (prey == null && !creep.isOnItsWay() && looks % LOOKS_BETWEEN_WANDERINGS == 0) {
			creep.goToBest(cell -> random.nextDouble(), CELLS_NEARBY);
		} else if (prey != null) {
			creep.stop();
		}
	}

	private void grope() {
		if (flame == null || creep.isOnItsWay() && looks % (LOOKS_BETWEEN_WAYS * 4) != 0 || looks % LOOKS_BETWEEN_WAYS != 0) {
			return;
		}
		BlockPos light = flame;
		Cell goal = Creep.cell(light);
		if (!creep.goTo(cell -> lightAt(Creep.pos(cell)) <= DouseProfile.SNUFFWICK.bearable() && canDrawOn(cell, light),
				cell -> Math.max(0, cell.distanceTo(goal) - DRAWS_FROM), CELLS_LOOKED_AT)) {
			givenUp.put(light, tickCount + TICKS_TO_FORGET);
		}
	}

	/** The flame leans towards it and smokes, for as long as there is time to do something about it. */
	private void draw(ServerLevel level) {
		creep.stop();
		if (flame == null) {
			return;
		}
		Vec3 wick = Vec3.atCenterOf(flame).add(0, 0.1, 0);
		Vec3 thread = getBoundingBox().getCenter().subtract(wick);
		for (int i = 1; i <= 6; i++) {
			Vec3 at = wick.add(thread.scale(i / 7.0 * Math.min(1, douse.drawn() + 0.3)));
			level.sendParticles(ParticleTypes.SMOKE, at.x, at.y, at.z, 1, 0.03, 0.03, 0.03, 0);
		}
		if (douse.drawn() == 0) {
			playSound(DreadSounds.SNUFFWICK_DRAW, 0.9F, getVoicePitch());
		}
		level.playSound(null, wick.x, wick.y, wick.z, DreadSounds.SNUFFWICK_GUTTER, SoundSource.HOSTILE, 0.7F, 0.9F + 0.2F * random.nextFloat());
	}

	private void snuff(ServerLevel level) {
		if (flame == null || !canPutOut(level, flame) || !isFree(level, flame)) {
			return;
		}
		BlockState out = UnlitLights.putOut(level.getBlockState(flame));
		level.setBlock(flame, out, Block.UPDATE_ALL);
		level.gameEvent(this, GameEvent.BLOCK_CHANGE, flame);
		Vec3 wick = Vec3.atCenterOf(flame);
		level.sendParticles(ParticleTypes.LARGE_SMOKE, wick.x, wick.y + 0.2, wick.z, 8, 0.08, 0.1, 0.08, 0.01);
		level.playSound(null, wick.x, wick.y, wick.z, DreadSounds.SNUFFWICK_SNUFF, SoundSource.HOSTILE, 1, getVoicePitch());
		if (douse.snuffed() == 1) {
			Signs.leave(level, blockPosition(), Sign.DRIPPED_WAX);
		}
		flame = null;
	}

	private void closeIn(@Nullable ServerPlayer player) {
		if (player != null && looks % LOOKS_BETWEEN_WAYS == 0) {
			Cell goal = Creep.cell(BlockPos.containing(player.getX(), player.getY(0.5), player.getZ()));
			if (!creep.goTo(cell -> cell.distanceTo(goal) <= 1, cell -> Math.max(0, cell.distanceTo(goal) - 1), CELLS_LOOKED_AT)) {
				creep.stop();
			}
		}
	}

	private void getAway() {
		if (looks % LOOKS_BETWEEN_WAYS == 0 || !creep.isOnItsWay()) {
			Vec3 from = prey() instanceof ServerPlayer player ? player.position() : position();
			creep.goToBest(cell -> Math.min(16, Vec3.atCenterOf(Creep.pos(cell)).distanceTo(from)) - 3 * Math.max(0, lightAt(Creep.pos(cell)) - 3),
					CELLS_NEARBY);
		}
	}

	private void leave(ServerLevel level) {
		getAway();
		leavingFor += TICKS_BETWEEN_LOOKS;
		boolean seen = level.players().stream().anyMatch(player -> !player.isSpectator() && Gaze.sees(player, this));
		if (!seen || leavingFor >= TICKS_TO_LEAVE) {
			level.sendParticles(ParticleTypes.LARGE_SMOKE, getX(), getY(0.5), getZ(), 12, 0.2, 0.2, 0.2, 0.01);
			discard();
		}
	}

	private void touch(ServerLevel level) {
		ServerPlayer player = prey();
		if (player != null && douse.canTouch(isLit(player)) && getBoundingBox().inflate(TOUCHES_WITHIN).intersects(player.getBoundingBox())
				&& hasLineOfSight(player)) {
			swingForAttack(InteractionHand.MAIN_HAND);
			doHurtTarget(level, player);
			douse.touched();
			intent = DouseIntent.RECOIL;
		}
	}

	private void flinch() {
		creep.stop();
		playSound(DreadSounds.SNUFFWICK_RECOIL, 1, getVoicePitch());
	}

	@Override
	public boolean doHurtTarget(ServerLevel level, Entity target) {
		playSound(DreadSounds.SNUFFWICK_TOUCH, 1, getVoicePitch());
		boolean hurt = super.doHurtTarget(level, target);
		if (hurt && target instanceof LivingEntity living) {
			living.addEffect(new MobEffectInstance(MobEffects.DARKNESS, DIMMED_FOR), this);
		}
		return hurt;
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
		boolean hurt = super.hurtServer(level, source, damage);
		if (hurt && isAlive()) {
			douse.wounded();
			creep.stop();
			intent = DouseIntent.RECOIL;
		}
		return hurt;
	}

	private void turnTo(@Nullable ServerPlayer player) {
		Vec3 at = flame != null && (intent == DouseIntent.DRAW || intent == DouseIntent.GROPE) ? Vec3.atCenterOf(flame)
				: player != null ? player.getEyePosition() : null;
		if (at != null) {
			Vec3 to = at.subtract(getEyePosition());
			setYRot((float) (Mth.atan2(to.z, to.x) * Mth.RAD_TO_DEG) - 90);
			setXRot((float) -(Mth.atan2(to.y, to.horizontalDistance()) * Mth.RAD_TO_DEG));
			setYHeadRot(getYRot());
			setYBodyRot(getYRot());
		}
	}

	// ---- How it gets about

	/** Holding on, only its own limbs move it, and blows for a moment. With nothing to hold it falls like anything else. */
	@Override
	public void travel(Vec3 input) {
		clinging = creep.holds() && !isInWater() && !isInLava();
		if (!clinging) {
			super.travel(input);
			return;
		}
		resetFallDistance();
		Vec3 pushed = getDeltaMovement();
		if (pushed.y < 0) {
			pushed = pushed.multiply(1, 0, 1);
		}
		Vec3 own = creep.move(speed());
		entityData.set(DATA_HOLD, creep.hold());
		move(MoverType.SELF, pushed.add(own));
		setDeltaMovement(pushed.lengthSqr() < 1.0E-4 ? Vec3.ZERO : pushed.scale(0.5));
	}

	private double speed() {
		double base = getAttributeValue(Attributes.MOVEMENT_SPEED);
		return switch (intent) {
			case RECOIL, LEAVE -> base * 1.5;
			case CLOSE_IN -> base * 0.85;
			default -> base * 0.6;
		};
	}

	@Override
	public boolean causeFallDamage(double distance, float modifier, DamageSource source) {
		return false;
	}

	@Override
	public void calculateEntityAnimation(boolean useY) {
		super.calculateEntityAnimation(true);
	}

	@Override
	public boolean isPushable() {
		return false;
	}

	@Override
	public float getWalkTargetValue(BlockPos pos, LevelReader level) {
		return 0;
	}

	// ---- What the others need to know

	private @Nullable ServerPlayer prey() {
		return prey != null && level().getPlayerByUUID(prey) instanceof ServerPlayer player ? player : null;
	}

	public Douse douse() {
		return douse;
	}

	public Direction hold() {
		return entityData.get(DATA_HOLD);
	}

	@Override
	public boolean haunts(ServerPlayer player) {
		return douse.stage() != DouseStage.LURKING && douse.stage() != DouseStage.LEAVING && player.getUUID().equals(prey);
	}

	@Override
	public Presence presenceTo(ServerPlayer player) {
		return douse.presence(distanceTo(player), FELT_WITHIN, Gaze.sees(player, this));
	}

	// ---- What it shows. Works on both sides, from synced data alone.

	private boolean isAt(DouseStage stage) {
		return entityData.get(DATA_STAGE) == stage.ordinal();
	}

	public float draw(float partialTick) {
		return tickCount == 0 ? isAt(DouseStage.DRAWING) ? 1 : 0 : draw.at(partialTick);
	}

	public float recoil(float partialTick) {
		return tickCount == 0 ? isAt(DouseStage.RECOILING) ? 1 : 0 : recoil.at(partialTick);
	}

	/** How it is turned in the room, its feet to what it holds and its front to what it looks at. */
	public Quaternionf turned(float partialTick) {
		return tickCount == 0 ? wantedTurn() : turnedBefore.slerp(turned, partialTick, new Quaternionf());
	}

	private Quaternionf wantedTurn() {
		return turn(hold(), getViewVector(1));
	}

	/** Takes up to {@code away from the hold}, and forward, which is -z here, to {@code look} as nearly as the hold allows. */
	static Quaternionf turn(Direction hold, Vec3 look) {
		Vec3 up = Vec3.atLowerCornerOf(hold.getOpposite().getUnitVec3i());
		Vec3 ahead = look.subtract(up.scale(look.dot(up)));
		if (ahead.lengthSqr() < 1.0E-3) {
			ahead = hold.getAxis() == Direction.Axis.Y ? new Vec3(0, 0, 1) : new Vec3(0, 1, 0);
		}
		Vec3 back = ahead.normalize().scale(-1);
		Vec3 right = up.cross(back);
		return new Quaternionf().setFromNormalized(new Matrix3f(right.toVector3f(), up.toVector3f(), back.toVector3f()));
	}

	@Override
	public void tick() {
		super.tick();
		if (level().isClientSide()) {
			float drawing = isAt(DouseStage.DRAWING) ? 1 : 0;
			float recoiling = isAt(DouseStage.RECOILING) ? 1 : 0;
			if (tickCount <= 1) {
				draw.set(drawing);
				recoil.set(recoiling);
				turned.set(wantedTurn());
				turnedBefore.set(turned);
			} else {
				draw.follow(drawing);
				recoil.follow(recoiling);
				turnedBefore.set(turned);
				turned.slerp(wantedTurn(), 0.25F);
			}
		}
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder data) {
		super.defineSynchedData(data);
		data.define(DATA_STAGE, 0);
		data.define(DATA_HOLD, Direction.DOWN);
	}

	@Override
	public int getAmbientSoundInterval() {
		return 160;
	}

	/** Only once it has begun does it make itself heard. */
	@Override
	protected @Nullable SoundEvent getAmbientSound() {
		return douse.stage() == DouseStage.LURKING ? null : DreadSounds.SNUFFWICK_DRIP;
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return DreadSounds.SNUFFWICK_HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return DreadSounds.SNUFFWICK_DEATH;
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.putString(STAGE_KEY, douse.stage().name());
		output.putDouble(TIME_KEY, douse.timeLeft());
		output.putInt(SNUFFED_KEY, douse.snuffed());
		output.putInt(RETREATS_KEY, douse.retreats());
		output.storeNullable(PREY_KEY, UUIDUtil.CODEC, prey);
		output.store(HOLD_KEY, Direction.CODEC, creep.hold());
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);
		DouseStage stage = input.getString(STAGE_KEY).map(DouseStage::byName).orElse(DouseStage.LURKING);
		douse = Douse.resume(DouseProfile.SNUFFWICK, stage, input.getDoubleOr(TIME_KEY, 0), input.getIntOr(SNUFFED_KEY, 0),
				input.getIntOr(RETREATS_KEY, 0));
		prey = input.read(PREY_KEY, UUIDUtil.CODEC).orElse(null);
		creep.holdTo(input.read(HOLD_KEY, Direction.CODEC).orElse(Direction.DOWN));
		entityData.set(DATA_HOLD, creep.hold());
		// What was saved, not what it goes on as: a flame let go of is taken up again within a second.
		entityData.set(DATA_STAGE, stage.ordinal());
	}
}
