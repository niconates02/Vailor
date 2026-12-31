package com.vailor.wilds.infrastructure.ocean;

import com.vailor.wilds.domain.ocean.SwimDepth;
import com.vailor.wilds.infrastructure.kit.AnimalType;
import com.vailor.wilds.infrastructure.kit.Spawning;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.phys.Vec3;

/** Reading the water around an animal, and disturbing it. */
final class Waters {
	/** Warm and lukewarm oceans. */
	static final TagKey<Biome> WARM = TagKey.create(Registries.BIOME, AnimalType.id("warm_seas"));

	private static final int FAR = 40;

	private Waters() {
	}

	static boolean isWater(LevelReader level, BlockPos pos) {
		return level.getFluidState(pos).is(FluidTags.WATER);
	}

	/** Something to stand on with room above it, out of the water. */
	static boolean isDryGround(LevelReader level, BlockPos ground) {
		return level.getBlockState(ground).isFaceSturdy(level, ground, Direction.UP)
				&& isOpen(level, ground.above()) && isOpen(level, ground.above(2));
	}

	private static boolean isOpen(LevelReader level, BlockPos pos) {
		return level.getFluidState(pos).isEmpty() && level.getBlockState(pos).getCollisionShape(level, pos).isEmpty();
	}

	/** Dry ground close to the water: beach, rock or the edge of the ice. */
	static boolean isShore(LevelReader level, BlockPos ground) {
		return Spawning.isBank(level, ground, 4) && isDryGround(level, ground);
	}

	/** Height of the first block above that is not water, or a little above {@code pos} if it is not in water. */
	static int surface(LevelReader level, BlockPos pos) {
		BlockPos.MutableBlockPos at = pos.mutable();
		for (int i = 0; i < FAR && isWater(level, at); i++) {
			at.move(0, 1, 0);
		}
		return at.getY();
	}

	static SwimDepth depth(Entity animal) {
		LevelReader level = animal.level();
		BlockPos pos = animal.blockPosition();
		BlockPos.MutableBlockPos at = pos.mutable();
		for (int i = 0; i < FAR && isWater(level, at); i++) {
			at.move(0, -1, 0);
		}
		return new SwimDepth(surface(level, pos), at.getY() + 1, animal.getBbHeight());
	}

	/** A great splash that shoves swimmers and boats aside. It hurts nobody. */
	static void splash(ServerLevel level, Entity animal, double reach, double force) {
		double width = animal.getBbWidth();
		Vec3 at = animal.position();
		double top = surface(level, animal.blockPosition());
		level.sendParticles(ParticleTypes.SPLASH, at.x, top + 0.2, at.z, (int) (60 * width), width * 0.7, 0.3, width * 0.7, 0.4);
		level.sendParticles(ParticleTypes.CLOUD, at.x, top + 0.3, at.z, (int) (6 * width), width * 0.6, 0.2, width * 0.6, 0.05);
		animal.playSound(SoundEvents.PLAYER_SPLASH_HIGH_SPEED, (float) Math.min(4, width), 0.5F);
		for (Entity other : level.getEntities(animal, animal.getBoundingBox().inflate(reach),
				e -> (e instanceof LivingEntity || e instanceof AbstractBoat) && !e.isPassenger() && e.getType() != animal.getType())) {
			shove(animal, other, reach, force);
		}
	}

	/** Pushes one creature or boat away, less the further off it is. */
	static void shove(Entity from, Entity other, double reach, double force) {
		if (other instanceof ServerPlayer player && (player.isSpectator() || player.isCreative() && player.getAbilities().flying)) {
			return;
		}
		Vec3 away = other.position().subtract(from.position()).multiply(1, 0, 1);
		double distance = Math.max(0, away.length() - from.getBbWidth() / 2);
		if (distance > reach) {
			return;
		}
		double push = force * (1 - 0.6 * distance / reach);
		Vec3 shove = away.lengthSqr() < 1e-4 ? new Vec3(push, 0, 0) : away.normalize().scale(push);
		other.push(shove.x, push * 0.35, shove.z);
		if (other instanceof ServerPlayer player) {
			// Players move themselves, so they have to be told.
			player.connection.send(new ClientboundSetEntityMotionPacket(player));
		}
	}
}
