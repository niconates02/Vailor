package com.vailor.encore.infrastructure.wildfire;

import com.vailor.encore.EncoreMod;
import com.vailor.encore.domain.wildfire.RingWave;
import com.vailor.encore.infrastructure.EncoreContent;
import com.vailor.encore.infrastructure.EncoreSounds;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** The ring of fire of a wildfire, or of the heart someone took from one. It has no body: both sides only draw its sparks. */
public final class EmberWave extends Entity {
	private static final ResourceKey<DamageType> SCORCHED = ResourceKey.create(Registries.DAMAGE_TYPE, EncoreMod.id("ember_wave"));
	private static final double SPARKS_PER_BLOCK = 1.3;
	private static final float BURNS_FOR = 3;
	private static final double PUSH = 0.4;

	private final RingWave wave = new RingWave();
	private final Set<Integer> touched = new HashSet<>();
	private @Nullable LivingEntity maker;
	private float damage;

	public EmberWave(EntityType<? extends EmberWave> type, Level level) {
		super(type, level);
		setNoGravity(true);
		noPhysics = true;
	}

	/** From the ground below its maker, who may be hovering. */
	static void start(ServerLevel level, LivingEntity maker, float damage) {
		EmberWave ring = new EmberWave(EncoreContent.EMBER_WAVE, level);
		ring.maker = maker;
		ring.damage = damage;
		Vec3 feet = maker.position();
		HitResult ground = level.clip(new ClipContext(feet.add(0, 0.5, 0), feet.add(0, -3, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, maker));
		ring.setPos(ground.getType() == HitResult.Type.MISS ? feet : ground.getLocation());
		level.addFreshEntity(ring);
		ring.playSound(EncoreSounds.WILDFIRE_WAVE, 1.5F, 1);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder data) {
	}

	@Override
	public void tick() {
		super.tick();
		wave.tick();
		if (!(level() instanceof ServerLevel level)) {
			if (!wave.isSpent()) {
				glow();
			}
			return;
		}
		if (wave.isSpent() || maker == null) {
			discard();
			return;
		}
		AABB reach = new AABB(position(), position()).inflate(RingWave.REACH + 1, 2, RingWave.REACH + 1);
		for (LivingEntity other : level.getEntitiesOfClass(LivingEntity.class, reach, this::reaches)) {
			scorch(level, other);
		}
	}

	private void glow() {
		int sparks = (int) (Math.TAU * wave.radius() * SPARKS_PER_BLOCK);
		double turn = random.nextDouble() * Math.TAU;
		for (int i = 0; i < sparks; i++) {
			double angle = turn + Math.TAU * i / sparks;
			double x = getX() + Math.cos(angle) * wave.radius();
			double z = getZ() + Math.sin(angle) * wave.radius();
			if (level().getBlockState(BlockPos.containing(x, getY() + 0.3, z)).getCollisionShape(level(), BlockPos.containing(x, getY() + 0.3, z)).isEmpty()) {
				level().addParticle(i % 4 == 0 ? ParticleTypes.LAVA : ParticleTypes.FLAME, x, getY() + 0.15, z, Math.cos(angle) * 0.06, 0.05, Math.sin(angle) * 0.06);
			}
		}
	}

	private boolean reaches(LivingEntity other) {
		return other.isAlive() && !other.isSpectator() && !touched.contains(other.getId()) && !isSpared(other)
				&& wave.touches(Math.hypot(other.getX() - getX(), other.getZ() - getZ()), other.getY() - getY()) && !isBehindAWall(other);
	}

	/** A wildfire spares its own kind, and pets that only stand by. A player spares whatever is or might be somebody's, and whom they may not fight. */
	private boolean isSpared(LivingEntity other) {
		if (other == maker || other instanceof ArmorStand || maker == null || maker.isAlliedTo(other)) {
			return true;
		}
		boolean somebodys = other.hasCustomName() || other instanceof OwnableEntity pet && pet.getOwnerReference() != null;
		if (!(maker instanceof Player player)) {
			return other instanceof Enemy || somebodys && !(other instanceof Player) && (!(maker instanceof Mob mob) || mob.getTarget() != other);
		}
		return other instanceof AbstractVillager || somebodys && !(other instanceof Player) || other instanceof Player foe && !player.canHarmPlayer(foe);
	}

	private boolean isBehindAWall(LivingEntity other) {
		Vec3 from = position().add(0, 0.3, 0);
		return level().clip(new ClipContext(from, other.position().add(0, 0.3, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getType()
				!= HitResult.Type.MISS;
	}

	private void scorch(ServerLevel level, LivingEntity other) {
		touched.add(other.getId());
		DamageSource source = new DamageSource(level.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(SCORCHED), this, maker);
		if (other.hurtServer(level, source, damage)) {
			other.igniteForSeconds(BURNS_FOR);
			Vec3 away = other.position().subtract(position()).multiply(1, 0, 1).normalize().scale(PUSH);
			other.push(away.x, 0.2, away.z);
		}
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
		return false;
	}

	/** Never written to disk: it is over in a second. */
	@Override
	protected void readAdditionalSaveData(ValueInput input) {
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
	}
}
