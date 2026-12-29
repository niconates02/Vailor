package com.vailor.wilds.infrastructure;

import com.vailor.wilds.application.HerdDirectory;
import com.vailor.wilds.domain.Herd;
import com.vailor.wilds.domain.HerdMember;
import com.vailor.wilds.domain.HerdMoodChanged;
import com.vailor.wilds.domain.Spot;
import com.vailor.wilds.domain.Threat;
import com.vailor.wilds.domain.ThreatKind;
import com.vailor.wilds.infrastructure.kit.Noticing;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BiConsumer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLevelEvents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.Nullable;

/** The herds of one server level, and how they sense the world around them. */
public final class LevelHerds implements HerdDirectory.Surroundings {
	private static final int MOST_THREATS = 6;
	private static final int LOOKOUTS = 3;
	private static final double SENSE_HEIGHT = 8;
	private static final Map<ServerLevel, LevelHerds> BY_LEVEL = new IdentityHashMap<>();
	private static final List<BiConsumer<ServerLevel, HerdMoodChanged>> LISTENERS = new CopyOnWriteArrayList<>();

	private final ServerLevel level;
	private final HerdDirectory directory;

	private LevelHerds(ServerLevel level) {
		this.level = level;
		this.directory = new HerdDirectory(change -> LISTENERS.forEach(l -> l.accept(level, change)));
	}

	public static void register() {
		ServerEntityEvents.ENTITY_UNLOAD.register((entity, level) -> {
			LevelHerds herds = BY_LEVEL.get(level);
			if (herds != null && entity instanceof Thrumhorn) {
				herds.directory.leave(entity.getUUID());
			}
		});
		ServerLevelEvents.UNLOAD.register((server, level) -> BY_LEVEL.remove(level));
	}

	/** Called on the server thread whenever a herd's mood changes. */
	public static void onMoodChanged(BiConsumer<ServerLevel, HerdMoodChanged> listener) {
		LISTENERS.add(listener);
	}

	static LevelHerds of(ServerLevel level) {
		return BY_LEVEL.computeIfAbsent(level, LevelHerds::new);
	}

	/** The animal's herd, brought up to date if it is due. */
	Herd attend(Thrumhorn animal) {
		herdOf(animal);
		directory.attend(animal.getUUID(), level.getGameTime(), this);
		return herdOf(animal);
	}

	private Herd herdOf(Thrumhorn animal) {
		UUID id = animal.getUUID();
		return directory.herdOf(id).orElseGet(() -> directory.enter(id, animal.herdId(), animal.alarm()));
	}

	void startle(Thrumhorn victim, LivingEntity attacker) {
		herdOf(victim);
		ThreatKind kind = EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(attacker)
				? ThreatKind.ATTACKER : ThreatKind.UNTOUCHABLE_ATTACKER;
		directory.startle(victim.getUUID(), new Threat(attacker.getUUID(), kind, spotOf(attacker)));
	}

	@Override
	public List<HerdMember> locate(Collection<UUID> members) {
		List<HerdMember> found = new ArrayList<>(members.size());
		for (UUID id : members) {
			if (level.getEntity(id) instanceof Thrumhorn animal && animal.isAlive()) {
				found.add(new HerdMember(id, spotOf(animal), animal.isBaby(), animal.temperament()));
			}
		}
		return found;
	}

	@Override
	public List<Threat> threatsNear(List<HerdMember> herd) {
		Spot centre = Spot.middleOf(herd);
		AABB area = new AABB(centre.x(), centre.y(), centre.z(), centre.x(), centre.y(), centre.z());
		for (HerdMember member : herd) {
			Spot at = member.at();
			area = area.minmax(new AABB(at.x(), at.y(), at.z(), at.x(), at.y(), at.z()));
		}
		return level.getEntitiesOfClass(LivingEntity.class,
						area.inflate(Threat.SENSE_RANGE, SENSE_HEIGHT, Threat.SENSE_RANGE), e -> classify(e) != null)
				.stream()
				.sorted(Comparator.comparingDouble(e -> centre.distanceSquaredTo(spotOf(e))))
				.limit(MOST_THREATS)
				.filter(e -> anyoneSees(herd, e))
				.map(e -> new Threat(e.getUUID(), classify(e), spotOf(e)))
				.toList();
	}

	/** Only the nearest few look, so a large herd costs no more sight checks than a small one. */
	private boolean anyoneSees(List<HerdMember> herd, LivingEntity threat) {
		Spot at = spotOf(threat);
		return herd.stream()
				.sorted(Comparator.comparingDouble(m -> m.at().distanceSquaredTo(at)))
				.limit(LOOKOUTS)
				.anyMatch(m -> level.getEntity(m.id()) instanceof Mob lookout && lookout.hasLineOfSight(threat) && notices(lookout, threat));
	}

	/** Only people hide, and nobody who holds food out is hiding. Distance as such is for the {@link Threat} to judge. */
	private static boolean notices(Mob lookout, LivingEntity threat) {
		return !(threat instanceof Player) || classify(threat) == ThreatKind.OFFERING_FOOD
				|| !Noticing.overlooks(lookout, threat, Threat.SENSE_RANGE);
	}

	private static @Nullable ThreatKind classify(LivingEntity entity) {
		if (!entity.isAlive() || !EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(entity)
				|| entity instanceof TamableAnimal pet && pet.isTame()) {
			return null;
		}
		if (entity instanceof Player player) {
			if (player.getMainHandItem().is(WildsTags.THRUMHORN_FOOD)
					|| player.getOffhandItem().is(WildsTags.THRUMHORN_FOOD)) {
				return ThreatKind.OFFERING_FOOD;
			}
			if (player.isSprinting()) {
				return ThreatKind.SPRINTING_PLAYER;
			}
			return player.isCrouching() ? ThreatKind.SNEAKING_PLAYER : ThreatKind.WALKING_PLAYER;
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
