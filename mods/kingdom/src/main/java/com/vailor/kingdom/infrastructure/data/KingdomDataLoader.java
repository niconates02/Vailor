package com.vailor.kingdom.infrastructure.data;

import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import com.vailor.kingdom.KingdomMod;
import java.io.IOException;
import java.io.Reader;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Function;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.StrictJsonParser;
import net.minecraft.util.profiling.ProfilerFiller;

/** Reads {@link KingdomData} from data packs, and again on /reload. A bad file is reported and skipped. */
public final class KingdomDataLoader extends SimplePreparableReloadListener<KingdomData> {
	@Override
	protected KingdomData prepare(ResourceManager manager, ProfilerFiller profiler) {
		return KingdomData.load(new KingdomData.Source() {
			@Override
			public <T> Map<String, T> read(String folder, Function<String, Codec<T>> codec) {
				return readFolder(manager, folder, codec);
			}
		});
	}

	@Override
	protected void apply(KingdomData loaded, ResourceManager manager, ProfilerFiller profiler) {
		KingdomData.replace(loaded);
		KingdomMod.LOGGER.info("Loaded {} traits, {} kinds of building and {} lines of speech", loaded.traits().size(), loaded.kinds().size(),
				loaded.phrases().lines().size());
	}

	private static <T> Map<String, T> readFolder(ResourceManager manager, String folder, Function<String, Codec<T>> codec) {
		var lister = FileToIdConverter.json(folder);
		Map<String, T> read = new TreeMap<>();
		lister.listMatchingResources(manager).forEach((file, resource) -> {
			String name = nameOf(lister.fileToId(file));
			try (Reader reader = resource.openAsReader()) {
				JsonElement json = StrictJsonParser.parse(reader);
				codec.apply(name).parse(JsonOps.INSTANCE, json).ifSuccess(value -> read.put(name, value))
						.ifError(error -> KingdomMod.LOGGER.error("Skipping {}: {}", file, error.message()));
			} catch (IOException | JsonParseException | IllegalArgumentException e) {
				KingdomMod.LOGGER.error("Skipping {}: {}", file, e.getMessage());
			}
		});
		return read;
	}

	/** Our own files go by their short names. Those another pack adds keep its namespace in front. */
	private static String nameOf(Identifier id) {
		return id.getNamespace().equals(KingdomMod.MOD_ID) ? id.getPath() : id.toString();
	}
}
