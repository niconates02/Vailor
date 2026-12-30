package com.vailor.machina.infrastructure.metal;

import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Draws the edges of blocks in red for one player, for a few seconds, to show what is wrong with a building. */
final class Outline {
	private static final int TICKS_TO_POINT = 100;
	private static final int TICKS_BETWEEN = 8;
	private static final ParticleOptions FAULT = new DustParticleOptions(0xE02818, 1.5F);

	private List<BlockPos> places = List.of();
	private @Nullable UUID only;
	private int left;

	void point(List<BlockPos> places, Player player) {
		this.places = List.copyOf(places);
		only = player.getUUID();
		left = TICKS_TO_POINT;
	}

	void stop() {
		left = 0;
	}

	boolean points() {
		return left > 0;
	}

	void tick(ServerLevel level) {
		if (left <= 0 || left-- % TICKS_BETWEEN != 0) {
			return;
		}
		for (ServerPlayer player : level.players()) {
			if (player.getUUID().equals(only)) {
				places.forEach(place -> draw(level, player, place));
			}
		}
	}

	private static void draw(ServerLevel level, ServerPlayer player, BlockPos place) {
		for (Direction.Axis along : Direction.Axis.values()) {
			for (int edge = 0; edge < 4; edge++) {
				double one = edge & 1;
				double other = edge >> 1;
				for (double far = 0; far <= 1; far += 0.25) {
					Vec3 at = Vec3.atLowerCornerOf(place).add(switch (along) {
						case X -> new Vec3(far, one, other);
						case Y -> new Vec3(one, far, other);
						case Z -> new Vec3(one, other, far);
					});
					level.sendParticles(player, FAULT, true, false, at.x, at.y, at.z, 1, 0, 0, 0, 0);
				}
			}
		}
	}
}
