package com.vailor.kingdom.infrastructure.save;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.vailor.kingdom.KingdomMod;
import com.vailor.kingdom.domain.Spot;
import com.vailor.kingdom.domain.realm.Realm;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/** Every realm on the server. Kept in one place because a realm's people may be in any dimension. */
public final class RealmStore extends SavedData {
	/** Raise it when the saved form changes in a way a default cannot cover, and convert older ones here. */
	private static final int VERSION = 1;

	private static final Codec<RealmStore> CODEC = RecordCodecBuilder.create(i -> i.group(
			Codec.INT.optionalFieldOf("version", VERSION).forGetter(store -> VERSION),
			RealmCodecs.REALM.listOf().fieldOf("realms").forGetter(store -> List.copyOf(store.realms.values())))
			.apply(i, (version, realms) -> new RealmStore(realms)));

	/** No data fixer: Fabric API accepts null here, and vanilla's fixers do not know this format. */
	private static final SavedDataType<RealmStore> TYPE = new SavedDataType<>(KingdomMod.id("realms"), () -> new RealmStore(List.of()), CODEC, null);

	private final Map<UUID, Realm> realms = new LinkedHashMap<>();

	private RealmStore(Collection<Realm> saved) {
		saved.forEach(realm -> realms.put(realm.id(), realm));
	}

	public static RealmStore of(MinecraftServer server) {
		return server.getDataStorage().computeIfAbsent(TYPE);
	}

	/** For tests: what these realms would be after saving and loading. */
	public static Codec<RealmStore> codec() {
		return CODEC;
	}

	public void add(Realm realm) {
		realms.put(realm.id(), realm);
		setDirty();
	}

	/** Forgets a realm. Only possible for one nobody lives in. */
	public void disband(Realm realm) {
		realms.remove(realm.id());
		setDirty();
	}

	public Collection<Realm> all() {
		return List.copyOf(realms.values());
	}

	public Optional<Realm> realm(UUID id) {
		return Optional.ofNullable(realms.get(id));
	}

	public Optional<Realm> ruledBy(UUID player) {
		return realms.values().stream().filter(realm -> realm.ruler().equals(player)).findFirst();
	}

	public Optional<Realm> at(String dimension, Spot spot) {
		return realms.values().stream().filter(realm -> realm.contains(dimension, spot)).findFirst();
	}
}
