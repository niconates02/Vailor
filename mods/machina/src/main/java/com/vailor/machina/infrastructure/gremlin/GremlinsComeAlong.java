package com.vailor.machina.infrastructure.gremlin;

import com.vailor.core.game.Companions;
import com.vailor.core.game.Positions;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

/** A gremlin that was told to come along goes on journeys with its owner. */
final class GremlinsComeAlong implements Companions<Gremlin> {
	static final GremlinsComeAlong GREMLINS = new GremlinsComeAlong();

	private GremlinsComeAlong() {
	}

	@Override
	public Class<Gremlin> kind() {
		return Gremlin.class;
	}

	@Override
	public @Nullable UUID owner(Gremlin gremlin) {
		return gremlin.getOwnerReference() == null ? null : gremlin.getOwnerReference().getUUID();
	}

	@Override
	public boolean follows(Gremlin gremlin) {
		return gremlin.isFollowing();
	}

	@Override
	public boolean comesAlong(Gremlin gremlin) {
		return follows(gremlin) && gremlin.isFree();
	}

	@Override
	public Component waits(Gremlin gremlin, boolean sameWorld) {
		BlockPos at = gremlin.blockPosition();
		return sameWorld ? Component.translatable("message.vailor_machina.gremlin.waits_for_you", gremlin.getDisplayName(), at.getX(), at.getY(), at.getZ())
				: Component.translatable("message.vailor_machina.gremlin.waits_far_off", gremlin.getDisplayName(), Positions.name(gremlin.level()), at.getX(), at.getY(), at.getZ());
	}
}
