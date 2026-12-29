package com.vailor.arcana.infrastructure.ritual;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;

/**
 * What a completed ritual does. A new kind of effect is one small record plus one
 * {@link #register} call; rituals that reuse an effect are JSON only.
 */
public interface RitualEffect {
	record Type(Identifier id, MapCodec<? extends RitualEffect> codec) {
	}

	Map<Identifier, Type> TYPES = new HashMap<>();

	Codec<RitualEffect> CODEC = Identifier.CODEC.comapFlatMap(RitualEffect::findType, Type::id)
			.dispatch(RitualEffect::type, Type::codec);

	static Type register(Identifier id, MapCodec<? extends RitualEffect> codec) {
		Type type = new Type(id, codec);
		if (TYPES.putIfAbsent(id, type) != null) {
			throw new IllegalStateException("Ritual effect registered twice: " + id);
		}
		return type;
	}

	private static DataResult<Type> findType(Identifier id) {
		Type type = TYPES.get(id);
		return type != null ? DataResult.success(type) : DataResult.error(() -> "Unknown ritual effect: " + id);
	}

	Type type();

	/** A reason to refuse before anything is consumed, or empty if the effect can happen. */
	default Optional<Component> obstacle(ServerLevel level, BlockPos altar) {
		return Optional.empty();
	}

	void apply(ServerLevel level, BlockPos altar);
}
