package com.vailor.kingdom.infrastructure.person;

import com.vailor.kingdom.domain.person.Subject;
import com.vailor.kingdom.infrastructure.realm.Roofs;
import com.vailor.kingdom.infrastructure.realm.Town;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import org.jspecify.annotations.Nullable;

/** Gets down from a roof: the way they came if there is one, or else over the edge, let down gently. */
final class ComeDownErrand extends Errand {
	private static final int WALKS_FOR = 300;
	private static final int LETS_DOWN_FOR = 200;

	private final @Nullable BlockPos ground;
	private int busy;

	ComeDownErrand(Settler who, Town town, Subject subject) {
		super(who, town, subject);
		ground = Roofs.groundBelow(level(), town, who.blockPosition()).orElse(null);
	}

	@Override
	Status tick() {
		if (ground == null) {
			return Status.FAILED;
		}
		if (who.onGround() && !Roofs.isRoof(level(), town, who.blockPosition())) {
			return Status.DONE;
		}
		who.resetFallDistance();
		if (++busy <= WALKS_FOR) {
			PathNavigation feet = who.getNavigation();
			if (!feet.isDone() || busy % 20 == 1 && feet.moveTo(feet.createPath(ground, 0), WALK * who.pace()) && feet.getPath().canReach()) {
				return Status.RUNNING;
			}
			if (busy % 20 != 1) {
				return Status.RUNNING;
			}
			busy = WALKS_FOR;
		}
		if (busy > WALKS_FOR + LETS_DOWN_FOR) {
			return Status.FAILED;
		}
		who.getNavigation().stop();
		who.getMoveControl().setWantedPosition(ground.getX() + 0.5, ground.getY(), ground.getZ() + 0.5, WALK);
		if (who.horizontalCollision && who.onGround()) {
			who.getJumpControl().jump();
		}
		return Status.RUNNING;
	}

	@Override
	void stop() {
		who.resetFallDistance();
	}
}
