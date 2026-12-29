package com.vailor.encore.infrastructure.firefly;

import com.vailor.encore.domain.firefly.Glow;
import com.vailor.encore.infrastructure.EncoreContent;
import com.vailor.encore.infrastructure.EncoreSounds;
import com.vailor.encore.infrastructure.Honours;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ambient.AmbientCreature;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** A whole swarm at once, for the sake of speed. The game sees one slow thing that drifts; only the picture is many. */
public final class Fireflies extends AmbientCreature {
	private static final double AREA = 32;
	private static final int MOST_IN_AREA = 3;
	private static final int TICKS_TO_DRIFT = 80;
	private static final int LOOKS_EVERY = 20;
	private static final int DRIFTS = 5;
	private static final int LOOKS_DOWN = 6;
	private static final double SPEED = 0.05;
	private static final double RISES = 0.03;
	private static final double TURNS = 0.1;
	/** By day the last ones fade away within half a minute or so. */
	private static final int FADES = 600;

	private static final EntityDataAccessor<Boolean> DATA_LIT = SynchedEntityData.defineId(Fireflies.class, EntityDataSerializers.BOOLEAN);

	private Vec3 goal = Vec3.ZERO;
	/** Kept here, because the game rounds movements as small as its first ones down to nothing. */
	private Vec3 drift = Vec3.ZERO;

	public Fireflies(EntityType<? extends Fireflies> type, Level level) {
		super(type, level);
		setNoGravity(true);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 4);
	}

	/** Under the open sky, at night. */
	public static boolean canSpawn(EntityType<Fireflies> type, ServerLevelAccessor level, EntitySpawnReason reason, BlockPos pos, RandomSource random) {
		return EntitySpawnReason.isSpawner(reason) || level.getBrightness(LightLayer.SKY, pos) > 10 && level.getLevel().isDarkOutside()
				&& (reason != EntitySpawnReason.NATURAL || level.getEntitiesOfClass(Fireflies.class, new AABB(pos).inflate(AREA)).size() < MOST_IN_AREA);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder data) {
		super.defineSynchedData(data);
		data.define(DATA_LIT, false);
	}

	/** Whether its lights are on. */
	public boolean isLit() {
		return entityData.get(DATA_LIT);
	}

	/** Only the server knows for sure how dark the night is. Without a mind of its own it still glows. */
	@Override
	public void tick() {
		super.tick();
		if (!level().isClientSide() && tickCount % LOOKS_EVERY == 1) {
			entityData.set(DATA_LIT, Glow.isLit(level().getMaxLocalRawBrightness(blockPosition())));
		}
	}

	@Override
	protected void customServerAiStep(ServerLevel level) {
		super.customServerAiStep(level);
		if ((tickCount + getId()) % TICKS_TO_DRIFT == 0 || goal == Vec3.ZERO) {
			goal = somewhere(level);
			if (level.isBrightOutside() && !isPersistenceRequired() && !hasCustomName() && random.nextInt(FADES / TICKS_TO_DRIFT) == 0) {
				discard();
				return;
			}
		}
		Vec3 way = goal.subtract(position());
		Vec3 wanted = way.lengthSqr() < 0.25 ? Vec3.ZERO : way.normalize().scale(SPEED);
		if (!level.isEmptyBlock(blockPosition().below())) {
			// The way there leads through a slope: over it.
			wanted = new Vec3(wanted.x, Math.max(wanted.y, RISES), wanted.z);
		}
		drift = drift.lerp(wanted, TURNS);
		setDeltaMovement(drift);
	}

	/** A little above the ground or the water, wherever that is. */
	private Vec3 somewhere(ServerLevel level) {
		BlockPos.MutableBlockPos floor = blockPosition().offset(random.nextInt(2 * DRIFTS + 1) - DRIFTS, 1, random.nextInt(2 * DRIFTS + 1) - DRIFTS).mutable();
		if (!level.isLoaded(floor)) {
			return position();
		}
		for (int i = 0; i < LOOKS_DOWN && level.isEmptyBlock(floor); i++) {
			floor.move(0, -1, 0);
		}
		double above = isLit() ? 1.8 + random.nextDouble() * 1.7 : 1.1;
		return Vec3.atBottomCenterOf(floor).add(0, above, 0);
	}

	/** Nothing drags it down or along: what the step above says is where it goes. */
	@Override
	public void travel(Vec3 input) {
		move(MoverType.SELF, getDeltaMovement());
	}

	@Override
	protected void checkFallDamage(boolean onGround, BlockState on, BlockPos pos) {
	}

	// ---- The bottle

	@Override
	protected InteractionResult mobInteract(Player player, InteractionHand hand) {
		ItemStack bottle = player.getItemInHand(hand);
		if (!bottle.is(Items.GLASS_BOTTLE)) {
			return super.mobInteract(player, hand);
		}
		if (!(level() instanceof ServerLevel)) {
			return InteractionResult.SUCCESS;
		}
		if (isRemoved() || !isAlive()) {
			return InteractionResult.PASS;
		}
		ItemStack filled = new ItemStack(EncoreContent.FIREFLY_BOTTLE_ITEM);
		if (hasCustomName()) {
			filled.set(DataComponents.CUSTOM_NAME, getCustomName());
		}
		playSound(EncoreSounds.FIREFLY_CATCH, 1, 1);
		discard();
		player.setItemInHand(hand, ItemUtils.createFilledResult(bottle, player, filled));
		if (player instanceof ServerPlayer catcher) {
			Honours.grant(catcher, "bottle_fireflies");
		}
		return InteractionResult.SUCCESS_SERVER;
	}

	/** Out of its bottle again. Someone wanted it here, so it stays. */
	static void release(ServerLevel level, Vec3 at, ItemStack bottle) {
		Fireflies swarm = EncoreContent.FIREFLY.create(level, EntitySpawnReason.BUCKET);
		if (swarm == null) {
			return;
		}
		swarm.snapTo(at.x, at.y, at.z, 0, 0);
		swarm.setPersistenceRequired();
		swarm.setCustomName(bottle.get(DataComponents.CUSTOM_NAME));
		level.addFreshEntity(swarm);
		swarm.playSound(EncoreSounds.FIREFLY_RELEASE, 1, 1);
	}

	// ---- Nothing bumps into a cloud of lights

	@Override
	public boolean isPushable() {
		return false;
	}

	@Override
	protected void doPush(Entity other) {
	}

	@Override
	protected void pushEntities() {
	}

	@Override
	public boolean isIgnoringBlockTriggers() {
		return true;
	}

	@Override
	protected Entity.MovementEmission getMovementEmission() {
		return Entity.MovementEmission.NONE;
	}

	@Override
	public int getAmbientSoundInterval() {
		return 200;
	}

	@Override
	protected float getSoundVolume() {
		return 0.3F;
	}

	@Override
	protected SoundEvent getAmbientSound() {
		return EncoreSounds.FIREFLY_AMBIENT;
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return EncoreSounds.FIREFLY_HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return EncoreSounds.FIREFLY_HURT;
	}
}
