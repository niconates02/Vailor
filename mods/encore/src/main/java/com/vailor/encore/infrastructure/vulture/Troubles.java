package com.vailor.encore.infrastructure.vulture;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.Map;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLevelEvents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** What a vulture sees from up there: where something is dying, or died a short while ago. */
public final class Troubles {
	/** Two minutes. */
	private static final int REMEMBERED_FOR = 2400;
	private static final int MOST_REMEMBERED = 32;
	private static final float DYING = 0.35F;
	/** Smaller creatures are not worth a look. */
	private static final double SMALLEST = 0.35;
	private static final Map<ServerLevel, Deque<Death>> DEATHS = new IdentityHashMap<>();
	private static final Map<ServerLevel, Deque<Belongings>> LOST = new IdentityHashMap<>();

	private record Death(Vec3 at, long time) {
	}

	private Troubles() {
	}

	public static void register() {
		ServerLivingEntityEvents.AFTER_DEATH.register((dead, source) -> {
			if (dead.level() instanceof ServerLevel level && isWorthALook(dead)) {
				Deque<Death> deaths = DEATHS.computeIfAbsent(level, l -> new ArrayDeque<>());
				deaths.addLast(new Death(dead.position(), level.getGameTime()));
				if (deaths.size() > MOST_REMEMBERED) {
					deaths.removeFirst();
				}
				if (dead instanceof Player) {
					Deque<Belongings> lost = LOST.computeIfAbsent(level, l -> new ArrayDeque<>());
					lost.addLast(new Belongings(level, dead.position()));
					if (lost.size() > MOST_REMEMBERED) {
						lost.removeFirst();
					}
				}
			}
		});
		ServerLevelEvents.UNLOAD.register((server, level) -> {
			DEATHS.remove(level);
			LOST.remove(level);
		});
	}

	private static boolean isWorthALook(LivingEntity creature) {
		return creature.getBbWidth() * creature.getBbHeight() > SMALLEST && !(creature instanceof Vulture);
	}

	/** The nearest place where a player's things still lie. */
	static @Nullable Vec3 nearestBelongings(ServerLevel level, Vec3 from, double within) {
		Deque<Belongings> lost = LOST.get(level);
		if (lost == null) {
			return null;
		}
		Vec3 best = null;
		for (Iterator<Belongings> each = lost.iterator(); each.hasNext();) {
			Vec3 at = each.next().where(level);
			if (at == null) {
				each.remove();
			} else if (at.closerThan(from, best == null ? within : best.distanceTo(from))) {
				best = at;
			}
		}
		return best;
	}

	/** Whether a player lost this by dying. */
	static boolean isSomebodys(ItemEntity item) {
		return item.level() instanceof ServerLevel level && LOST.containsKey(level)
				&& LOST.get(level).stream().anyMatch(belongings -> belongings.contains(item));
	}

	/** The dying before the dead, then the nearest. Searches the world, so ask rarely. */
	static @Nullable Vec3 nearest(ServerLevel level, Vec3 from, double within) {
		Vec3 best = null;
		double closest = within * within;
		for (LivingEntity creature : level.getEntitiesOfClass(LivingEntity.class, AABB.ofSize(from, 2 * within, 2 * within, 2 * within),
				e -> e.isAlive() && e.getHealth() <= e.getMaxHealth() * DYING && isWorthALook(e)
						&& EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(e))) {
			double distance = creature.position().distanceToSqr(from);
			if (distance < closest) {
				closest = distance;
				best = creature.position();
			}
		}
		if (best != null) {
			return best;
		}
		Deque<Death> deaths = DEATHS.getOrDefault(level, new ArrayDeque<>());
		deaths.removeIf(death -> level.getGameTime() - death.time > REMEMBERED_FOR);
		for (Death death : deaths) {
			double distance = death.at.distanceToSqr(from);
			if (distance < closest) {
				closest = distance;
				best = death.at;
			}
		}
		return best;
	}
}
