package com.vailor.arcana.infrastructure.ritual;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.vailor.arcana.domain.ritual.Offset;
import com.vailor.arcana.domain.ritual.Requirement;
import com.vailor.arcana.domain.ritual.Ritual;
import com.vailor.arcana.domain.ritual.RitualLayout;
import com.vailor.arcana.domain.ritual.Tier;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;

/** The JSON form of a ritual, in {@code data/<namespace>/vailor_ritual/<name>.json}. */
public record RitualFile(Tier tier, List<Offset> pedestals, List<PlacedBlock> blocks, List<Requirement> offerings,
		RitualEffect effect) {
	public record PlacedBlock(Offset at, Requirement block) {
		static final Codec<PlacedBlock> CODEC = RecordCodecBuilder.create(i -> i.group(
				OFFSET.fieldOf("at").forGetter(PlacedBlock::at),
				REQUIREMENT.fieldOf("block").forGetter(PlacedBlock::block)).apply(i, PlacedBlock::new));
	}

	private static final Codec<Offset> OFFSET = Codec.INT.listOf(3, 3).xmap(
			xyz -> new Offset(xyz.get(0), xyz.get(1), xyz.get(2)), at -> List.of(at.x(), at.y(), at.z()));
	private static final Codec<Requirement> REQUIREMENT = Codec.STRING.comapFlatMap(key -> {
		try {
			return DataResult.success(new Requirement(key));
		} catch (IllegalArgumentException e) {
			return DataResult.error(e::getMessage);
		}
	}, Requirement::key);

	public static final Codec<RitualFile> CODEC = RecordCodecBuilder.create(i -> i.group(
			Codec.intRange(1, Tier.values().length).xmap(Tier::ofLevel, Tier::level).fieldOf("tier").forGetter(RitualFile::tier),
			OFFSET.listOf().fieldOf("pedestals").forGetter(RitualFile::pedestals),
			PlacedBlock.CODEC.listOf().optionalFieldOf("blocks", List.of()).forGetter(RitualFile::blocks),
			REQUIREMENT.listOf().fieldOf("offerings").forGetter(RitualFile::offerings),
			RitualEffect.CODEC.fieldOf("effect").forGetter(RitualFile::effect)).apply(i, RitualFile::new));

	/** @throws IllegalArgumentException if the ritual could never be performed as written */
	public RitualDefinition toDefinition(Identifier id) {
		Map<Offset, Requirement> layout = new LinkedHashMap<>();
		for (PlacedBlock placed : blocks) {
			mustExist(BuiltInRegistries.BLOCK, placed.block());
			if (layout.put(placed.at(), placed.block()) != null) {
				throw new IllegalArgumentException("Two blocks share the place " + placed.at());
			}
		}
		offerings.forEach(offering -> mustExist(BuiltInRegistries.ITEM, offering));
		return new RitualDefinition(new Ritual(id.toString(), tier,
				new RitualLayout(new LinkedHashSet<>(pedestals), layout), offerings), effect);
	}

	private static void mustExist(Registry<?> registry, Requirement requirement) {
		if (!requirement.isGroup() && !registry.containsKey(Identifier.parse(requirement.id()))) {
			throw new IllegalArgumentException("Nothing is called " + requirement.key());
		}
	}
}
