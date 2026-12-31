package com.vailor.wilds.plants.infrastructure;

import com.vailor.wilds.plants.domain.Thorns;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Hurts whoever pushes through a thorny plant. */
public final class Prickles {
	private static final float DAMAGE = 1;

	private Prickles() {
	}

	public static void touch(Level level, Entity entity) {
		if (!(level instanceof ServerLevel server) || !(entity instanceof LivingEntity living)) {
			return;
		}
		Vec3 movement = entity.isClientAuthoritative()
				? entity.getKnownMovement() : entity.oldPosition().subtract(entity.position());
		if (Thorns.prick(movement.horizontalDistance(), !living.getItemBySlot(EquipmentSlot.LEGS).isEmpty(),
				entity instanceof Animal)) {
			// The cactus message is "was pricked to death", which fits any thorn.
			entity.hurtServer(server, level.damageSources().cactus(), DAMAGE);
		}
	}
}
