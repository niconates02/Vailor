package com.vailor.kingdom;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import com.vailor.kingdom.domain.person.Temper;
import com.vailor.kingdom.domain.person.Trait;
import com.vailor.kingdom.domain.realm.Realm;
import com.vailor.kingdom.infrastructure.data.KingdomData;
import com.vailor.kingdom.infrastructure.save.RealmCodecs;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.stream.Stream;

/** The mod's real data, read without the game. Any file that does not read fails the test. */
public final class TestData {
	public static final KingdomData DATA = KingdomData.load(new KingdomData.Source() {
		@Override
		public <T> Map<String, T> read(String folder, Function<String, Codec<T>> codec) {
			Map<String, T> read = new TreeMap<>();
			try (Stream<Path> files = Files.list(Path.of("src/main/resources/data/vailor_kingdom", folder))) {
				for (Path file : files.toList()) {
					String name = file.getFileName().toString().replace(".json", "");
					read.put(name, codec.apply(name).parse(JsonOps.INSTANCE, JsonParser.parseString(Files.readString(file)))
							.getOrThrow(error -> new AssertionError(file + ": " + error)));
				}
			} catch (IOException e) {
				throw new UncheckedIOException(e);
			}
			return read;
		}
	});

	private TestData() {
	}

	public static Trait trait(String id) {
		Trait trait = DATA.traits().get(id);
		if (trait == null) {
			throw new AssertionError("No trait " + id);
		}
		return trait;
	}

	public static Temper temper(String... traits) {
		return Temper.of(Stream.of(traits).map(TestData::trait).toList());
	}

	/** What a realm is written as. Here, because the rules of the realm know nothing of files. */
	public static JsonElement saved(Realm realm) {
		return RealmCodecs.REALM.encodeStart(JsonOps.INSTANCE, realm).getOrThrow();
	}

	public static Realm loaded(JsonElement saved) {
		return RealmCodecs.REALM.parse(JsonOps.INSTANCE, saved).getOrThrow();
	}
}
