package com.vailor.arcana.infrastructure.ritual;

import com.vailor.arcana.ArcanaMod;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;

/** Every ritual the server knows, read from data packs and refreshed by /reload. */
public final class RitualLibrary extends SimpleJsonResourceReloadListener<RitualFile> {
	private static volatile Map<String, RitualDefinition> rituals = Map.of();

	public RitualLibrary() {
		super(RitualFile.CODEC, FileToIdConverter.json("vailor_ritual"));
	}

	public static Map<String, RitualDefinition> rituals() {
		return rituals;
	}

	@Override
	protected void apply(Map<Identifier, RitualFile> files, ResourceManager manager, ProfilerFiller profiler) {
		Map<String, RitualDefinition> loaded = new LinkedHashMap<>();
		new TreeMap<>(files).forEach((id, file) -> {
			try {
				loaded.put(id.toString(), file.toDefinition(id));
			} catch (IllegalArgumentException e) {
				ArcanaMod.LOGGER.error("Skipping ritual {}: {}", id, e.getMessage());
			}
		});
		rituals = Map.copyOf(loaded);
		ArcanaMod.LOGGER.info("Loaded {} ritual(s)", loaded.size());
	}
}
