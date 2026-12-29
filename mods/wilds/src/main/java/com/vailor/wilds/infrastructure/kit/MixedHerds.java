package com.vailor.wilds.infrastructure.kit;

import com.vailor.wilds.application.HerdDirectory;
import com.vailor.wilds.domain.Herd;
import com.vailor.wilds.domain.HerdMember;
import com.vailor.wilds.domain.Spot;
import com.vailor.wilds.domain.Threat;
import com.vailor.wilds.domain.ThreatKind;
import com.vailor.wilds.infrastructure.WildsTags;
import com.vailor.wilds.infrastructure.kit.HerdAnimal.Society;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLevelEvents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * The herds of one level whose members are {@link WildAnimal}s. The same rules move them as move
 * thrumhorns, but here one herd may hold several species, and the tallest sees furthest for all.
 */
public final class MixedHerds {
	private static final double SENSE_HEIGHT = 8;
	private static final int MOST_THREATS = 6;
	private static final int LOOKOUTS = 3;
	private static final double MINGLE_WITHIN = 24;
	/** Ticks between two looks for other species to graze with. */
	private static final int MINGLE_EVERY = 100;
	private static final int MOST_MINGLED = 14;
	private static final Map<ServerLevel, MixedHerds> BY_LEVEL = new IdentityHashMap<>();

	private static boolean registered;
	private final ServerLevel level;
	private final Map<Society, HerdDirectory> directories = new EnumMap<>(Society.class);
	private final HerdDirectory.Surroundings surroundings = new HerdDirectory.Surroundings() {
		@Override
		public List<HerdMember> locate(Collection<UUID> members) {
			return located(members);
		}

		@Override
		public List<Threat> threatsNear(List<HerdMember> herd) {
			return threats(herd);
		}
	};

	private MixedHerds(ServerLevel level) {
		this.level = level;
		for (Society society : Society.values()) {
			directories.put(society, new HerdDirectory(change -> { }));
		}
	}

	/** Safe to call from every group that has herds. */
	public static void register() {
		if (registered) {
			return;
		}
		registered = true;
		ServerEntityEvents.ENTITY_UNLOAD.register((entity, level) -> {
			MixedHerds herds = BY_LEVEL.get(level);
			if (herds != null && entity instanceof HerdAnimal) {
				herds.leave((WildAnimal) entity);
			}
		});
		ServerLevelEvents.UNLOAD.register((server, level) -> BY_LEVEL.remove(level));
	}

	public static MixedHerds of(ServerLevel level) {
		return BY_LEVEL.computeIfAbsent(level, MixedHerds::new);
	}

	private HerdDirectory directory(WildAnimal animal) {
		return directories.get(((HerdAnimal) animal).society());
	}

	private Herd herdOf(WildAnimal animal) {
		HerdBond bond = ((HerdAnimal) animal).bond();
		HerdDirectory directory = directory(animal);
		return directory.herdOf(animal.getUUID())
				.orElseGet(() -> directory.enter(animal.getUUID(), bond.herdId(), bond.alarm()));
	}

	/** The animal's herd, brought up to date if it is due. */
	public Herd attend(WildAnimal animal) {
		Herd herd = herdOf(animal);
		directory(animal).attend(animal.getUUID(), level.getGameTime(), surroundings);
		if ((animal.tickCount + animal.getId()) % MINGLE_EVERY == 0) {
			mingle(animal, herd);
		}
		return herdOf(animal);
	}

	public void leave(WildAnimal animal) {
		directory(animal).leave(animal.getUUID());
	}

	public void startle(WildAnimal victim, LivingEntity culprit) {
		herdOf(victim);
		ThreatKind kind = EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(culprit)
				? ThreatKind.ATTACKER : ThreatKind.UNTOUCHABLE_ATTACKER;
		directory(victim).startle(victim.getUUID(), new Threat(culprit.getUUID(), kind, spotOf(culprit)));
	}

	/** A herd of one species joins a neighbouring herd of another, so that both have more eyes. */
	private void mingle(WildAnimal animal, Herd herd) {
		if (members(herd).stream().anyMatch(other -> other.getType() != animal.getType())) {
			return;
		}
		for (WildAnimal other : level.getEntitiesOfClass(WildAnimal.class, animal.getBoundingBox().inflate(MINGLE_WITHIN),
				e -> e.isAlive() && !e.isTame() && e.getType() != animal.getType() && e instanceof HerdAnimal neighbour
						&& neighbour.society() == ((HerdAnimal) animal).society())) {
			Herd theirs = herdOf(other);
			if (theirs != herd && theirs.size() + herd.size() <= MOST_MINGLED) {
				for (UUID id : herd.memberIds()) {
					directory(animal).enter(id, theirs.id(), herd.alarmOf(id));
				}
				return;
			}
		}
	}

	/** Those of a herd that are loaded. */
	public List<WildAnimal> members(Herd herd) {
		return find(herd.memberIds());
	}

	private List<WildAnimal> find(Collection<UUID> ids) {
		List<WildAnimal> found = new ArrayList<>(ids.size());
		for (UUID id : ids) {
			if (level.getEntity(id) instanceof WildAnimal animal && animal.isAlive() && animal instanceof HerdAnimal) {
				found.add(animal);
			}
		}
		return found;
	}

	private List<HerdMember> located(Collection<UUID> ids) {
		return find(ids).stream().map(animal -> new HerdMember(animal.getUUID(), spotOf(animal), animal.isBaby(),
				((HerdAnimal) animal).bond().temperament())).toList();
	}

	private List<Threat> threats(List<HerdMember> herd) {
		List<WildAnimal> animals = find(herd.stream().map(HerdMember::id).toList());
		double furthest = Threat.SENSE_RANGE;
		AABB area = animals.getFirst().getBoundingBox();
		for (WildAnimal animal : animals) {
			area = area.minmax(animal.getBoundingBox());
			furthest = Math.max(furthest, sightOf(animal));
		}
		Vec3 centre = area.getCenter();
		List<Threat> threats = new ArrayList<>();
		level.getEntitiesOfClass(LivingEntity.class, area.inflate(furthest, SENSE_HEIGHT, furthest),
						e -> classify(e, animals) != null)
				.stream().sorted(Comparator.comparingDouble(e -> e.distanceToSqr(centre))).limit(MOST_THREATS)
				.forEach(e -> {
					ThreatKind kind = classify(e, animals);
					Spot seenAt = whereItSeems(animals, e, kind);
					if (seenAt != null) {
						threats.add(new Threat(e.getUUID(), kind, seenAt));
					}
				});
		return threats;
	}

	private static double sightOf(WildAnimal animal) {
		return animal.isBaby() ? Threat.SENSE_RANGE : ((HerdAnimal) animal).lookout();
	}

	/**
	 * Null if nobody sees it. Alarm falls with distance, so for an animal that sees twice as far as
	 * the rest, danger seems half as far away, in the same direction. Players are taken as they come,
	 * but they can hide, unless they hold food out.
	 */
	private static @Nullable Spot whereItSeems(List<WildAnimal> herd, LivingEntity danger, ThreatKind kind) {
		boolean mayHide = danger instanceof Player && kind != ThreatKind.OFFERING_FOOD;
		WildAnimal best = null;
		double closest = Double.MAX_VALUE;
		for (WildAnimal animal : herd.stream().sorted(Comparator.comparingDouble(a -> seemingDistance(a, danger)))
				.limit(LOOKOUTS).toList()) {
			double distance = seemingDistance(animal, danger);
			if (distance < closest && distance < Threat.SENSE_RANGE && animal.hasLineOfSight(danger)
					&& (!mayHide || Noticing.notices(animal, danger, Threat.SENSE_RANGE))) {
				best = animal;
				closest = distance;
			}
		}
		if (best == null || danger instanceof Player) {
			return best == null ? null : spotOf(danger);
		}
		Vec3 seen = best.position().lerp(danger.position(), Threat.SENSE_RANGE / sightOf(best));
		return new Spot(seen.x, seen.y, seen.z);
	}

	private static double seemingDistance(WildAnimal animal, LivingEntity danger) {
		double scale = danger instanceof Player ? 1 : Threat.SENSE_RANGE / sightOf(animal);
		return animal.distanceTo(danger) * scale;
	}

	private static @Nullable ThreatKind classify(LivingEntity entity, List<WildAnimal> herd) {
		if (!entity.isAlive() || !EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(entity)
				|| entity instanceof TamableAnimal pet && pet.isTame()) {
			return null;
		}
		if (entity instanceof Player player) {
			if (herd.stream().anyMatch(animal -> player.isHolding(animal::isFood))) {
				return ThreatKind.OFFERING_FOOD;
			}
			if (player.isSprinting()) {
				return ThreatKind.SPRINTING_PLAYER;
			}
			return player.isCrouching() ? ThreatKind.SNEAKING_PLAYER : ThreatKind.WALKING_PLAYER;
		}
		if (entity instanceof WildAnimal hunter && (hunter.isResting() || hunter.getTarget() == null && !hunter.isHungry())) {
			// They can tell a hunter with a full stomach, and graze within sight of it.
			return null;
		}
		if (entity.is(WildsTags.ALARMS_HERDS)) {
			return ThreatKind.PREDATOR;
		}
		return entity instanceof Enemy ? ThreatKind.MONSTER : null;
	}

	private static Spot spotOf(Entity entity) {
		return new Spot(entity.getX(), entity.getY(), entity.getZ());
	}
}
