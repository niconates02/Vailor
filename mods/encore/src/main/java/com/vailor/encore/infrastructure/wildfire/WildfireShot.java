package com.vailor.encore.infrastructure.wildfire;

import com.vailor.core.game.LandRights;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.projectile.hurtingprojectile.SmallFireball;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** The fireball of a blaze, except that it sets nothing alight on ground that somebody guards. */
final class WildfireShot extends SmallFireball {
	WildfireShot(ServerLevel level, Wildfire shooter, Vec3 way) {
		super(level, shooter, way);
	}

	@Override
	protected void onHitBlock(BlockHitResult hit) {
		BlockPos fire = hit.getBlockPos().relative(hit.getDirection());
		if (level() instanceof ServerLevel level && !LandRights.isOpen(level, fire, getOwner())) {
			return;
		}
		super.onHitBlock(hit);
	}
}
