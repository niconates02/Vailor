package com.vailor.encore.infrastructure.rascal;

import com.mojang.serialization.Codec;
import com.vailor.encore.EncoreMod;
import com.vailor.encore.domain.rascal.HideAndSeek;
import com.vailor.encore.domain.rascal.HideAndSeek.Stage;
import com.vailor.encore.infrastructure.EncoreSounds;
import com.vailor.encore.infrastructure.Honours;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** A little cave dweller that plays hide and seek and never harms anyone. Find it three times and it gives a present. */
public final class Rascal extends PathfinderMob {
	public static final ResourceKey<LootTable> PRESENT =
			ResourceKey.create(Registries.LOOT_TABLE, EncoreMod.id("gameplay/rascal_present"));
	private static final Codec<Map<UUID, Integer>> FINDS = Codec.unboundedMap(UUIDUtil.STRING_CODEC, Codec.INT);
	static final double PLAYS_WITHIN = 24;
	private static final double FOUND_WITHIN = 5;
	/** How directly one must look at it: about 25 degrees off at most. */
	private static final double LOOKS_AT = 0.9;
	private static final int TICKS_BETWEEN_LOOKS = 5;
	private static final double AREA = 64;
	private static final float POSE_PER_TICK = 0.15F;

	private static final EntityDataAccessor<Integer> DATA_STAGE = SynchedEntityData.defineId(Rascal.class, EntityDataSerializers.INT);

	private HideAndSeek game = new HideAndSeek();
	private float crouch = 1;
	private float crouchBefore = 1;

	public Rascal(EntityType<? extends Rascal> type, Level level) {
		super(type, level);
		// It must only go where a player can walk after it, there and back.
		setPathfindingMalus(PathType.WATER, -1);
		setPathfindingMalus(PathType.WATER_BORDER, 0);
		setPathfindingMalus(PathType.FIRE_IN_NEIGHBOR, -1);
		setPathfindingMalus(PathType.DAMAGING_IN_NEIGHBOR, -1);
		setPathfindingMalus(PathType.FIRE, -1);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return createMobAttributes().add(Attributes.MAX_HEALTH, 16).add(Attributes.MOVEMENT_SPEED, 0.3).add(Attributes.FOLLOW_RANGE, 32);
	}

	/** Deep down, where it is always dark. Not in the Deep Dark: giggling there would wake the Warden. */
	public static boolean canSpawn(EntityType<Rascal> type, ServerLevelAccessor level, EntitySpawnReason reason, BlockPos pos, RandomSource random) {
		return EntitySpawnReason.isSpawner(reason) || pos.getY() < 0 && !level.canSeeSky(pos) && !level.getBiome(pos).is(Biomes.DEEP_DARK)
				&& (reason != EntitySpawnReason.NATURAL || level.getEntitiesOfClass(Rascal.class, new AABB(pos).inflate(AREA)).isEmpty());
	}

	@Override
	protected void registerGoals() {
		goalSelector.addGoal(0, new FloatGoal(this));
		goalSelector.addGoal(1, new HideGoal(this));
		goalSelector.addGoal(2, new WaterAvoidingRandomStrollGoal(this, 0.7));
		goalSelector.addGoal(3, new LookAtPlayerGoal(this, Player.class, 8));
		goalSelector.addGoal(4, new RandomLookAroundGoal(this));
	}

	/** One block at a time, as it could never climb back up a cliff, and nor could who follows it. */
	@Override
	public int getMaxFallDistance() {
		return 1;
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder data) {
		super.defineSynchedData(data);
		data.define(DATA_STAGE, Stage.HIDES.ordinal());
	}

	public HideAndSeek game() {
		return game;
	}

	/** What the client knows of the game. */
	public Stage stage() {
		return Stage.values()[Math.clamp(entityData.get(DATA_STAGE), 0, Stage.values().length - 1)];
	}

	static boolean plays(Player player) {
		return player.isAlive() && EntitySelector.NO_SPECTATORS.test(player);
	}

	@Nullable Player seeker() {
		return level().getNearestPlayer(getX(), getY(), getZ(), PLAYS_WITHIN, other -> other instanceof Player player && plays(player));
	}

	@Override
	protected void customServerAiStep(ServerLevel level) {
		super.customServerAiStep(level);
		Player near = tickCount % 10 == 0 || game.hintIsDue() ? seeker() : null;
		if (tickCount % 10 == 0) {
			watched = near != null;
		}
		game.tick(watched);
		if (game.stage() == Stage.HIDES) {
			if (tickCount % TICKS_BETWEEN_LOOKS == 0 && watched) {
				lookForSeekers(level);
			}
			if (game.hintIsDue() && watched) {
				hint(level);
			}
		}
		entityData.set(DATA_STAGE, game.stage().ordinal());
	}

	private boolean watched;

	/** A giggle and a few sparks above its hood: enough to walk towards. */
	private void hint(ServerLevel level) {
		playSound(EncoreSounds.RASCAL_GIGGLE, 1.3F, getVoicePitch());
		level.sendParticles(ParticleTypes.GLOW, getX(), getY() + 1.5, getZ(), 5, 0.2, 0.3, 0.2, 0);
	}

	private void lookForSeekers(ServerLevel level) {
		for (ServerPlayer player : level.getEntitiesOfClass(ServerPlayer.class, getBoundingBox().inflate(FOUND_WITHIN), Rascal::plays)) {
			Vec3 way = getEyePosition().subtract(player.getEyePosition());
			if (way.length() <= FOUND_WITHIN && player.getViewVector(1).dot(way.normalize()) >= LOOKS_AT && player.hasLineOfSight(this)) {
				foundBy(level, player);
				return;
			}
		}
	}

	private void foundBy(ServerLevel level, ServerPlayer player) {
		switch (game.foundBy(player.getUUID())) {
			case NOTHING -> { }
			case COUNTS -> {
				playSound(EncoreSounds.RASCAL_FOUND, 1, getVoicePitch());
				int left = HideAndSeek.FINDS_FOR_PRESENT - game.findsOf(player.getUUID());
				player.sendOverlayMessage(Component.translatable(
						left == 1 ? "message.vailor_encore.rascal_found_twice" : "message.vailor_encore.rascal_found", left));
			}
			case EARNS_PRESENT -> {
				boolean given = PlayerPresents.mayHaveOne(player);
				if (given) {
					give(level, player);
				} else {
					playSound(EncoreSounds.RASCAL_FOUND, 1, getVoicePitch());
					player.sendOverlayMessage(Component.translatable("message.vailor_encore.rascal_not_again_today"));
				}
				game.settle(player.getUUID(), given);
			}
		}
	}

	/** Thrown to the one who found it, and only they can pick it up. */
	private void give(ServerLevel level, ServerPlayer player) {
		PlayerPresents.had(player);
		dropFromGiftLootTable(level, PRESENT, (where, present) -> toss(where, present, player));
		playSound(EncoreSounds.RASCAL_PRESENT, 1, 1);
		level.sendParticles(ParticleTypes.HAPPY_VILLAGER, getX(), getY() + 1, getZ(), 12, 0.4, 0.4, 0.4, 0);
		player.sendOverlayMessage(Component.translatable("message.vailor_encore.rascal_present"));
		Honours.grant(player, "find_rascal");
	}

	private void toss(ServerLevel level, ItemStack present, ServerPlayer player) {
		ItemEntity thrown = new ItemEntity(level, getX(), getEyeY(), getZ(), present);
		Vec3 way = player.position().subtract(position());
		thrown.setDeltaMovement(way.normalize().scale(0.05 + 0.05 * Math.min(3, way.length())).add(0, 0.2, 0));
		thrown.setThrower(this);
		thrown.setTarget(player.getUUID());
		thrown.setPickUpDelay(10);
		level.addFreshEntity(thrown);
	}

	/** Touching it counts as well as seeing it. */
	@Override
	protected InteractionResult mobInteract(Player player, InteractionHand hand) {
		if (hand != InteractionHand.MAIN_HAND || stage() != Stage.HIDES) {
			return super.mobInteract(player, hand);
		}
		if (player instanceof ServerPlayer seeker && level() instanceof ServerLevel level) {
			foundBy(level, seeker);
			return InteractionResult.SUCCESS_SERVER;
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
		boolean hurt = super.hurtServer(level, source, damage);
		if (hurt && source.getEntity() instanceof Player player) {
			game.hurtBy(player.getUUID());
		}
		return hurt;
	}

	@Override
	public boolean removeWhenFarAway(double distanceSquared) {
		return !game.isUnderWay();
	}

	@Override
	public void tick() {
		super.tick();
		if (level().isClientSide()) {
			crouchBefore = crouch;
			crouch = Mth.approach(crouch, stage() == Stage.HIDES ? 1 : 0, POSE_PER_TICK);
			if (tickCount <= 1) {
				crouchBefore = crouch = stage() == Stage.HIDES ? 1 : 0;
			}
		}
	}

	/** 0 upright, 1 huddled in its hiding place. */
	public float crouch(float partialTick) {
		return Mth.lerp(partialTick, crouchBefore, crouch);
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return EncoreSounds.RASCAL_HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return EncoreSounds.RASCAL_DEATH;
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.putBoolean("present_given", game.stage() == Stage.DONE);
		output.putBoolean("freshly_hidden", game.stage() == Stage.HIDES && game.isFreshlyHidden());
		output.store("finds", FINDS, game.finds());
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);
		game = HideAndSeek.resume(input.getBooleanOr("present_given", false), input.getBooleanOr("freshly_hidden", true),
				input.<Map<UUID, Integer>>read("finds", FINDS).orElse(Map.of()));
		entityData.set(DATA_STAGE, game.stage().ordinal());
	}
}
