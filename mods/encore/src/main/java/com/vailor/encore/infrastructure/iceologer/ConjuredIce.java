package com.vailor.encore.infrastructure.iceologer;

import com.vailor.encore.EncoreMod;
import com.vailor.encore.domain.iceologer.IceFall;
import com.vailor.encore.domain.iceologer.IceFall.Stage;
import com.vailor.encore.infrastructure.EncoreContent;
import com.vailor.encore.infrastructure.EncoreSounds;
import com.vailor.encore.infrastructure.Honours;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Ice an iceologer holds over someone. It is no block and never becomes one: where it lands it breaks and leaves nothing. */
public final class ConjuredIce extends Entity {
	public static final float SIZE = 1.5F;
	private static final ResourceKey<DamageType> CRUSHED = ResourceKey.create(Registries.DAMAGE_TYPE, EncoreMod.id("conjured_ice"));
	private static final float DAMAGE = 8;
	private static final int CHILLS_FOR = 40;
	private static final double SHADOW_REACHES = 16;
	private static final double DODGED_WITHIN = 4;
	private static final float SHADOW_PER_TICK = 0.05F;

	private static final EntityDataAccessor<Integer> DATA_STAGE = SynchedEntityData.defineId(ConjuredIce.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Float> DATA_GROUND = SynchedEntityData.defineId(ConjuredIce.class, EntityDataSerializers.FLOAT);

	private final IceFall fall = new IceFall();
	private final Set<Integer> hit = new HashSet<>();
	private @Nullable Iceologer maker;
	private @Nullable LivingEntity victim;
	private Vec3 from = Vec3.ZERO;
	private double height;
	private float shadow;
	private float shadowBefore;

	public ConjuredIce(EntityType<? extends ConjuredIce> type, Level level) {
		super(type, level);
		setNoGravity(true);
	}

	static ConjuredIce raise(ServerLevel level, Iceologer maker, LivingEntity victim, int height) {
		ConjuredIce ice = new ConjuredIce(EncoreContent.CONJURED_ICE, level);
		Vec3 ahead = Vec3.directionFromRotation(0, maker.getYHeadRot()).scale(1.5);
		ice.maker = maker;
		ice.victim = victim;
		ice.height = height - SIZE;
		ice.from = maker.position().add(ahead.x, -SIZE, ahead.z);
		ice.setPos(ice.from);
		ice.entityData.set(DATA_GROUND, (float) maker.getY());
		level.addFreshEntity(ice);
		ice.playSound(EncoreSounds.ICEOLOGER_ICE_RISE, 1.5F, 1);
		return ice;
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder data) {
		data.define(DATA_STAGE, Stage.RISES.ordinal());
		data.define(DATA_GROUND, 0F);
	}

	public Stage stage() {
		return Stage.values()[Math.clamp(entityData.get(DATA_STAGE), 0, Stage.values().length - 1)];
	}

	/** How far below it the ground is, where its shadow lies. */
	public double shadowBelow() {
		return getY() - entityData.get(DATA_GROUND);
	}

	/** 0 no shadow yet, 1 as dark as it gets: it is about to fall right here. */
	public float shadow(float partialTick) {
		return Mth.lerp(partialTick, shadowBefore, shadow);
	}

	@Nullable LivingEntity victim() {
		return victim;
	}

	@Override
	public void tick() {
		super.tick();
		if (!(level() instanceof ServerLevel level)) {
			shadowBefore = shadow;
			shadow = Mth.approach(shadow, switch (stage()) {
				case RISES -> 0.3F;
				case HANGS -> 0.55F;
				default -> 1;
			}, SHADOW_PER_TICK);
			return;
		}
		if (fall.needsItsMaker() && (maker == null || !maker.isAlive() || maker.level() != level || victim == null || !victim.isAlive() || victim.level() != level)) {
			shatter(level);
			return;
		}
		Stage before = fall.stage();
		fall.tick();
		switch (fall.stage()) {
			case RISES -> rise();
			case HANGS -> follow();
			case LOCKS -> {
				if (before != Stage.LOCKS) {
					playSound(EncoreSounds.ICEOLOGER_ICE_CRACK, 2, 1);
				}
			}
			case FALLS -> {
				if (before != Stage.FALLS) {
					playSound(EncoreSounds.ICEOLOGER_ICE_FALL, 1.5F, 1);
				}
				sink(level);
			}
			case BROKEN -> shatter(level);
		}
		entityData.set(DATA_STAGE, fall.stage().ordinal());
		entityData.set(DATA_GROUND, (float) groundBelow());
		if (fall.stage() != Stage.FALLS && tickCount % 2 == 0) {
			ringOnTheGround(level);
		}
	}

	private void rise() {
		if (victim == null) {
			return;
		}
		double part = fall.risen();
		Vec3 to = victim.position().add(0, height, 0);
		// Up first, then across, so that it does not sweep through whoever stands between.
		double across = part * part;
		double up = 1 - (1 - part) * (1 - part);
		setPos(Mth.lerp(across, from.x, to.x), Mth.lerp(up, from.y, to.y), Mth.lerp(across, from.z, to.z));
	}

	private void follow() {
		if (victim == null) {
			return;
		}
		Vec3 way = victim.position().subtract(position()).multiply(1, 0, 1);
		if (way.length() > IceFall.FOLLOWS_AT) {
			way = way.normalize().scale(IceFall.FOLLOWS_AT);
		}
		setPos(position().add(way));
	}

	private double groundBelow() {
		Vec3 top = position().add(0, SIZE / 2, 0);
		BlockHitResult ground = level().clip(new ClipContext(top, top.add(0, -SHADOW_REACHES, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, this));
		return ground.getType() == HitResult.Type.MISS ? getY() - SHADOW_REACHES : Math.min(getY(), ground.getLocation().y);
	}

	/** Flakes around the edge of where it will land, for those who do not look at shadows. */
	private void ringOnTheGround(ServerLevel level) {
		double angle = random.nextDouble() * Math.TAU;
		double radius = SIZE * 0.75;
		level.sendParticles(ParticleTypes.SNOWFLAKE, getX() + Math.cos(angle) * radius, entityData.get(DATA_GROUND) + 0.1, getZ() + Math.sin(angle) * radius,
				1, 0, 0, 0, 0);
	}

	private void sink(ServerLevel level) {
		if (!level.noCollision(this, getBoundingBox().deflate(0.05))) {
			// It hung inside a roof or a tree: that keeps those below it safe.
			shatter(level);
			return;
		}
		AABB path = getBoundingBox().expandTowards(0, -fall.speed(), 0);
		double before = getY();
		move(MoverType.SELF, new Vec3(0, -fall.speed(), 0));
		double sunk = before - getY();
		boolean landed = sunk < fall.speed() - 1.0E-4 || isInWater();
		for (LivingEntity below : level.getEntitiesOfClass(LivingEntity.class, landed ? getBoundingBox().expandTowards(0, sunk, 0).expandTowards(0, -0.1, 0) : path, this::crushes)) {
			crush(level, below);
		}
		if (landed) {
			praiseTheQuick(level);
			shatter(level);
		}
	}

	private boolean crushes(LivingEntity other) {
		return other.isAlive() && other != maker && !(other instanceof ArmorStand) && !other.is(EntityTypeTags.ILLAGER_FRIENDS) && !other.isSpectator()
				&& !hit.contains(other.getId());
	}

	private void crush(ServerLevel level, LivingEntity below) {
		hit.add(below.getId());
		DamageSource crushed = new DamageSource(level.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(CRUSHED), this, maker);
		if (below.hurtServer(level, crushed, DAMAGE)) {
			below.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, CHILLS_FOR), maker);
		}
	}

	private void praiseTheQuick(ServerLevel level) {
		if (victim instanceof ServerPlayer player && player.isAlive() && !hit.contains(player.getId()) && player.distanceToSqr(this) < DODGED_WITHIN * DODGED_WITHIN) {
			Honours.grant(player, "dodge_iceologer");
		}
	}

	private void shatter(ServerLevel level) {
		fall.shatter();
		level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.PACKED_ICE.defaultBlockState()), getX(), getY() + 0.5, getZ(), 60, 0.6, 0.4, 0.6, 0.1);
		level.sendParticles(ParticleTypes.SNOWFLAKE, getX(), getY() + 0.3, getZ(), 20, 0.8, 0.3, 0.8, 0.05);
		playSound(EncoreSounds.ICEOLOGER_ICE_BREAK, 1.5F, 1);
		discard();
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
		return false;
	}

	/** Never written to disk, so none can hang in the air for ever. */
	@Override
	protected void readAdditionalSaveData(ValueInput input) {
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
	}
}
