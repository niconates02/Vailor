package com.vailor.dread.infrastructure;

import com.vailor.core.CoreMod;
import com.vailor.core.game.Positions;
import com.vailor.core.published.NoiseMade;
import com.vailor.dread.domain.Noise;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Tells whatever listens about noises near it. Protected ground keeps its noise to itself. */
final class Hearing {
	private Hearing() {
	}

	static void register() {
		CoreMod.bus().subscribe(NoiseMade.class, noise -> CoreMod.server().ifPresent(server -> {
			ServerLevel level = Positions.level(server, noise.where());
			if (level == null || CoreMod.sanctuaries().protects(noise.where())) {
				return;
			}
			Vec3 where = Positions.point(noise.where());
			for (Tarrier tarrier : level.getEntitiesOfClass(Tarrier.class, new AABB(where, where).inflate(noise.reach()))) {
				if (tarrier.position().closerThan(where, noise.reach())) {
					tarrier.hear(where);
				}
			}
			for (Undermire undermire : level.getEntitiesOfClass(Undermire.class, new AABB(where, where).inflate(noise.reach()))) {
				undermire.hear(new Noise(Undermire.spot(where), noise.reach()));
			}
		}));
	}
}
