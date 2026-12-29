package com.vailor.household.infrastructure.elf;

import com.vailor.household.domain.chore.Place;
import com.vailor.household.domain.talk.Request;
import com.vailor.household.infrastructure.goods.Goods;
import java.util.UUID;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/** Something from the larder, brought to its householder's hands. */
final class Fetching {
	/** After this long it gives up looking for them, and puts the thing back. */
	private static final int LOOKS_FOR = 600;
	private static final double AT_HAND = 2.2;

	private final Elf elf;
	private final ItemVariant what;
	private final Job job;
	private boolean hasIt;
	private int searched;

	private Fetching(Elf elf, Place from, ItemVariant what, int count) {
		this.elf = elf;
		this.what = what;
		job = new Job(elf, null, "fetching");
		job.then(from, Job.RUMMAGES, () -> job.gather(from, what, count, 0, from, null));
	}

	/** @return null if there is no such thing in any chest it knows */
	static @Nullable Fetching look(Elf elf, Request asked) {
		var level = (ServerLevel) elf.level();
		Fetching best = null;
		int fits = 0;
		for (Place place : elf.larder()) {
			if (Goods.trouble(level, elf.rights().orElseThrow(), place) != null) {
				continue;
			}
			for (var entry : Goods.takeable(level, place).entrySet()) {
				int fit = asked.fits(entry.getKey().toStack().getHoverName().getString());
				if (fit > fits) {
					fits = fit;
					best = new Fetching(elf, place, entry.getKey(), Math.min(asked.count(), entry.getKey().getItem().getDefaultMaxStackSize()));
				}
			}
		}
		return best;
	}

	ItemStack thing() {
		return what.toStack();
	}

	/** @return whether it is still at it. What it could not hand over is still in its bag then */
	boolean tick(UUID householder) {
		if (!hasIt) {
			Job.Status status = job.tick();
			if (status == Job.Status.RUNNING) {
				return true;
			}
			job.stop();
			hasIt = true;
			return status == Job.Status.DONE;
		}
		Player player = elf.level().getPlayerByUUID(householder);
		if (player == null || !player.isAlive() || ++searched > LOOKS_FOR) {
			return false;
		}
		if (elf.distanceTo(player) > AT_HAND) {
			if (elf.getNavigation().isDone() || searched % 10 == 0) {
				elf.getNavigation().moveTo(player, 1.3);
			}
			return true;
		}
		elf.getNavigation().stop();
		elf.getLookControl().setLookAt(player);
		for (Bag.Load load : elf.bag().loads()) {
			if (load.to() == null && what.matches(load.stack())) {
				// Takes out of the stack in the bag whatever goes into the pocket.
				player.getInventory().add(load.stack());
			}
		}
		elf.bag().setChanged();
		return false;
	}

	void stop() {
		job.stop();
		elf.getNavigation().stop();
	}
}
