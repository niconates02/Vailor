package com.vailor.kingdom.infrastructure.data;

import com.mojang.serialization.Codec;
import com.vailor.kingdom.domain.building.BuildingKind;
import com.vailor.kingdom.domain.person.Personality;
import com.vailor.kingdom.domain.person.Temper;
import com.vailor.kingdom.domain.person.Trait;
import com.vailor.kingdom.domain.realm.Settlers;
import com.vailor.kingdom.domain.speech.Phrasebook;
import com.vailor.kingdom.domain.work.Price;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;

/** Everything the kingdom reads from data, put together. Replaced as a whole when the data is reloaded. */
public record KingdomData(Map<String, Trait> traits, Map<String, BuildingKind> kinds, Optional<Settlers> settlers, Phrasebook phrases, List<Price> prices) {
	/** Kinds of food people can be fond of. Each is an item tag in {@code taste/}. */
	public static final List<String> TASTES = List.of("bread", "meat", "fish", "fruit", "vegetables", "sweets", "soup");
	public static final KingdomData EMPTY = new KingdomData(Map.of(), Map.of(), Optional.empty(), new Phrasebook(List.of()), List.of());

	private static volatile KingdomData current = EMPTY;

	public static KingdomData current() {
		return current;
	}

	static void replace(KingdomData loaded) {
		current = loaded;
	}

	/** Reads one file's JSON. */
	@FunctionalInterface
	public interface Source {
		/** Every readable file in a folder, by the name each has without its folder and ending. */
		<T> Map<String, T> read(String folder, Function<String, Codec<T>> codec);
	}

	public static KingdomData load(Source source) {
		Map<String, Trait> traits = new LinkedHashMap<>(source.read("vailor_trait", DomainCodecs::trait));
		Map<String, BuildingKind> kinds = new LinkedHashMap<>(source.read("vailor_building", DomainCodecs::buildingKind));
		Collection<Settlers.Names> names = source.read("vailor_names", id -> DomainCodecs.NAMES).values();
		List<String> voices = source.read("vailor_voices", id -> DomainCodecs.VOICES).values().stream().flatMap(List::stream).distinct().toList();
		var allNames = new Settlers.Names(names.stream().flatMap(n -> n.feminine().stream()).distinct().toList(),
				names.stream().flatMap(n -> n.masculine().stream()).distinct().toList(),
				names.stream().flatMap(n -> n.bynames().stream()).distinct().toList());
		var lines = new ArrayList<>(source.read("vailor_speech", DomainCodecs::speech).values().stream().flatMap(List::stream).toList());
		List<Price> prices = source.read("vailor_price", id -> DomainCodecs.PRICES).values().stream().flatMap(List::stream).toList();
		boolean enough = !allNames.feminine().isEmpty() && !allNames.masculine().isEmpty() && !traits.isEmpty() && !voices.isEmpty();
		return new KingdomData(traits, kinds, enough ? Optional.of(new Settlers(allNames, traits.values(), voices, TASTES)) : Optional.empty(),
				new Phrasebook(lines), prices);
	}

	/** Traits that data no longer has are passed over, and come back if it does. */
	public Temper temperOf(Personality personality) {
		return Temper.of(personality.traits().stream().map(traits::get).filter(Objects::nonNull).toList());
	}
}
