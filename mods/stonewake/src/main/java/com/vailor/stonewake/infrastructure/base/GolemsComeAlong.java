package com.vailor.stonewake.infrastructure.base;

import com.vailor.core.game.Companions;
import com.vailor.core.game.Journeys;
import com.vailor.core.game.Positions;
import com.vailor.stonewake.domain.Order;
import com.vailor.stonewake.infrastructure.Golem;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** A golem that was told to follow goes on journeys with its owner. */
public final class GolemsComeAlong implements Companions<Golem> {
	public static final GolemsComeAlong GOLEMS = new GolemsComeAlong();

	private GolemsComeAlong() {
	}

	public static void register() {
		Journeys.join(GOLEMS);
	}

	@Override
	public Class<Golem> kind() {
		return Golem.class;
	}

	@Override
	public @Nullable UUID owner(Golem golem) {
		return golem.getOwnerReference() == null ? null : golem.getOwnerReference().getUUID();
	}

	@Override
	public boolean follows(Golem golem) {
		return golem.order() == Order.FOLLOW;
	}

	@Override
	public boolean comesAlong(Golem golem) {
		return follows(golem) && golem.isFree() && !golem.isVehicle();
	}

	@Override
	public @Nullable Golem take(Golem golem, ServerLevel to, Vec3 feet) {
		ServerLevel from = (ServerLevel) golem.level();
		List<Entity> company = golem.letGo();
		Golem arrived = Companions.super.take(golem, to, feet);
		if (arrived == null) {
			golem.takeUp(company, null);
		} else {
			arrived.takeUp(company, from);
		}
		return arrived;
	}

	@Override
	public Component waits(Golem golem, boolean sameWorld) {
		BlockPos at = golem.blockPosition();
		return sameWorld ? Component.translatable("message.vailor_stonewake.waits_for_you", golem.getDisplayName(), at.getX(), at.getY(), at.getZ())
				: Component.translatable("message.vailor_stonewake.waits_far_off", golem.getDisplayName(), Positions.name(golem.level()), at.getX(), at.getY(), at.getZ());
	}
}
