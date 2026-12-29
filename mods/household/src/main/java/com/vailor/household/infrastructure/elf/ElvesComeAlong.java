package com.vailor.household.infrastructure.elf;

import com.vailor.core.game.Companions;
import com.vailor.core.game.Journeys;
import com.vailor.household.domain.elf.Wish;
import com.vailor.household.infrastructure.goods.Rights;
import com.vailor.household.infrastructure.ui.Words;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** An elf that follows its householder goes on journeys with them, and also where its feet do not get it. */
public final class ElvesComeAlong implements Companions<Elf> {
	static final ElvesComeAlong ELVES = new ElvesComeAlong();

	private ElvesComeAlong() {
	}

	public static void register() {
		Journeys.join(ELVES);
	}

	@Override
	public Class<Elf> kind() {
		return Elf.class;
	}

	@Override
	public @Nullable UUID owner(Elf elf) {
		return elf.rights().map(Rights::player).orElse(null);
	}

	@Override
	public boolean follows(Elf elf) {
		return elf.wearsShackles() && elf.wish() == Wish.FOLLOW;
	}

	@Override
	public boolean comesAlong(Elf elf) {
		return elf.comesAlong();
	}

	/** An elf goes back to its work after a while, or says itself that it cannot. */
	@Override
	public boolean isMissed(Elf elf) {
		return false;
	}

	@Override
	public boolean isCutOff(Elf elf, BlockPos fromOwner) {
		return elf.hasNoWayTo(fromOwner);
	}

	@Override
	public @Nullable Elf take(Elf elf, ServerLevel to, Vec3 feet) {
		return elf.goAlong(to, feet);
	}

	@Override
	public Component waits(Elf elf, boolean sameWorld) {
		BlockPos at = elf.blockPosition();
		return sameWorld ? Words.text("elf.waits", elf.getName(), at.getX(), at.getY(), at.getZ())
				: Words.text("elf.waits_far_off", elf.getName(), Words.world(elf.level()), at.getX(), at.getY(), at.getZ());
	}
}
