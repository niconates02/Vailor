package com.vailor.wilds.infrastructure.opensea;

import com.vailor.wilds.domain.ocean.SwimDepth;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.LevelReader;

/** Reading the water around an animal. */
final class OpenWater {
	private static final int FAR = 40;

	private OpenWater() {
	}

	static boolean isWater(LevelReader level, BlockPos pos) {
		return level.getFluidState(pos).is(FluidTags.WATER);
	}

	/** Height of the first block above that is not water. */
	static int surface(LevelReader level, BlockPos pos) {
		BlockPos.MutableBlockPos at = pos.mutable();
		for (int i = 0; i < FAR && isWater(level, at); i++) {
			at.move(0, 1, 0);
		}
		return at.getY();
	}

	/** The first block below that is not water. */
	static BlockPos floor(LevelReader level, BlockPos pos) {
		BlockPos.MutableBlockPos at = pos.mutable();
		for (int i = 0; i < FAR && isWater(level, at); i++) {
			at.move(0, -1, 0);
		}
		return at.immutable();
	}

	static SwimDepth depth(Entity animal) {
		BlockPos pos = animal.blockPosition();
		return new SwimDepth(surface(animal.level(), pos), floor(animal.level(), pos).getY() + 1, animal.getBbHeight());
	}

	/** Only to be seen and heard: it moves nobody. */
	static void splash(ServerLevel level, Entity animal) {
		double width = animal.getBbWidth();
		double top = surface(level, animal.blockPosition());
		level.sendParticles(ParticleTypes.SPLASH, animal.getX(), top + 0.2, animal.getZ(), (int) (50 * width), width * 0.6, 0.2, width * 0.6, 0.3);
	}
}
