package com.vailor.guide.infrastructure;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.Optional;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.TagValueInput;

/**
 * A creature as a page names it: its id, and behind it what the summon command would take, if it is to look different
 * from one that has just been made: {@code minecraft:sheep{Color:14b}}.
 */
public record ShownCreature(Identifier type, CompoundTag data) {
	/** @throws IllegalArgumentException if it is not written that way */
	public static ShownCreature read(String written) {
		int brace = written.indexOf('{');
		try {
			return brace < 0 ? new ShownCreature(Identifier.parse(written), new CompoundTag())
					: new ShownCreature(Identifier.parse(written.substring(0, brace)), TagParser.parseCompoundFully(written.substring(brace)));
		} catch (CommandSyntaxException e) {
			throw new IllegalArgumentException("not a creature: " + written, e);
		}
	}

	public boolean isKnown() {
		return BuiltInRegistries.ENTITY_TYPE.containsKey(type);
	}

	/** One of them, that is in no world. */
	public Optional<Entity> born(Level level) {
		EntityType<?> kind = BuiltInRegistries.ENTITY_TYPE.getValue(type);
		Optional<Entity> one = Optional.ofNullable(kind.create(level, EntitySpawnReason.LOAD));
		if (!data.isEmpty()) {
			one.ifPresent(creature -> creature.load(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), data)));
		}
		return one;
	}
}
