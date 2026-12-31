package com.vailor.wilds.infrastructure.coast;

import com.vailor.wilds.infrastructure.behaviour.SoaringAnimal;
import com.vailor.wilds.infrastructure.kit.AnimalGroup;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** A bird that walks on the beach and flies over the sea. */
public abstract class CoastBird extends SoaringAnimal {
	private final float shareOfYoung;
	/** What it is about to fly from. Server only. */
	private @Nullable Vec3 frightenedBy;
	private boolean hurries;

	protected CoastBird(EntityType<? extends CoastBird> type, Level level, float shareOfYoung) {
		super(type, level);
		this.shareOfYoung = shareOfYoung;
		setPathfindingMalus(PathType.WATER, 0);
		setPathfindingMalus(PathType.WATER_BORDER, 0);
	}

	/** Takes off as soon as it can, away from there. */
	void frighten(Vec3 from) {
		frightenedBy = from;
	}

	@Nullable Vec3 takeFright() {
		Vec3 from = frightenedBy;
		frightenedBy = null;
		return from;
	}

	/** Flies as fast as a boat goes. */
	void hurry(boolean on) {
		hurries = on;
	}

	@Override
	protected float getFlyingSpeed() {
		return hurries ? super.getFlyingSpeed() * 2 : super.getFlyingSpeed();
	}

	boolean stands() {
		return onGround() && !isInWater() && !isPassenger();
	}

	/** Struck, it flies off instead. */
	@Override
	protected boolean panicsFrom(DamageSource cause) {
		return cause.is(DamageTypeTags.PANIC_ENVIRONMENTAL_CAUSES);
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
		boolean hurt = super.hurtServer(level, source, damage);
		if (hurt && source.getEntity() != null && isAlive()) {
			frighten(source.getEntity().position());
		}
		return hurt;
	}

	/** A current would carry off something so light. */
	@Override
	public boolean isPushedByFluid() {
		return false;
	}

	@Override
	public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
			EntitySpawnReason reason, @Nullable SpawnGroupData group) {
		return super.finalizeSpawn(level, difficulty, reason, group == null ? new AnimalGroup(shareOfYoung) : group);
	}

	@Override
	public float getVoicePitch() {
		return isBaby() ? super.getVoicePitch() * 1.4F : super.getVoicePitch();
	}
}
