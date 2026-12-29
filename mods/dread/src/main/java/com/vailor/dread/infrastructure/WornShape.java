package com.vailor.dread.infrastructure;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.vailor.dread.DreadMod;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityDataRegistry;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.syncher.EntityDataSerializer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.DefaultAttributes;
import net.minecraft.world.level.Level;

/**
 * An animal's appearance: its type and whatever sets it apart from others of its type, such as
 * wool colour or the breed that lives in warm country.
 */
public record WornShape(EntityType<?> type, DataComponentPatch look) {
	/** Every animal that may be worn. Other packs can add to it. */
	public static final TagKey<EntityType<?>> ALLOWED = TagKey.create(Registries.ENTITY_TYPE, DreadMod.id("worn_shapes"));
	/** Used whenever a shape is missing or makes no sense. */
	public static final WornShape FALLBACK = new WornShape(EntityTypes.COW, DataComponentPatch.EMPTY);

	/** A look that no longer exists is dropped; an animal that no longer exists is an error for the reader to handle. */
	static final Codec<WornShape> CODEC = RecordCodecBuilder.create(shape -> shape.group(
			EntityType.CODEC.fieldOf("type").forGetter(WornShape::type),
			DataComponentPatch.CODEC.lenientOptionalFieldOf("look", DataComponentPatch.EMPTY).forGetter(WornShape::look)
	).apply(shape, WornShape::new));
	private static final StreamCodec<RegistryFriendlyByteBuf, WornShape> STREAM_CODEC = StreamCodec.composite(
			EntityType.STREAM_CODEC, WornShape::type, DataComponentPatch.STREAM_CODEC, WornShape::look, WornShape::new);
	static final EntityDataSerializer<WornShape> SERIALIZER = EntityDataSerializer.forValueType(STREAM_CODEC);

	static void register() {
		FabricEntityDataRegistry.register(DreadMod.id("worn_shape"), SERIALIZER);
	}

	static WornShape of(Mob animal) {
		var look = DataComponentPatch.builder();
		for (DataComponentType<?> trait : BuiltInRegistries.DATA_COMPONENT_TYPE) {
			if (!trait.isTransient() && trait != DataComponents.CUSTOM_NAME && trait != DataComponents.CUSTOM_DATA) {
				copy(animal, trait, look);
			}
		}
		return new WornShape(animal.getType(), look.build());
	}

	private static <T> void copy(Entity from, DataComponentType<T> trait, DataComponentPatch.Builder to) {
		T value = from.get(trait);
		if (value != null) {
			to.set(trait, value);
		}
	}

	/** Only creatures count, whatever the tag says: there is no way to pass for a boat. */
	static boolean canWear(EntityType<?> type) {
		return BuiltInRegistries.ENTITY_TYPE.wrapAsHolder(type).is(ALLOWED) && type.getCategory() != MobCategory.MISC && DefaultAttributes.hasSupplier(type);
	}

	@SuppressWarnings("unchecked")
	double walkingSpeed() {
		return DefaultAttributes.getSupplier((EntityType<? extends LivingEntity>) type).getValue(Attributes.MOVEMENT_SPEED);
	}

	/** One of these animals, for looks only: never add it to the world. A cow if this is not an animal. */
	public Mob model(Level level) {
		if (type.create(level, EntitySpawnReason.LOAD) instanceof Mob animal) {
			look.split().added().forEach(trait -> animal.setComponent(trait.type(), cast(trait.value())));
			return animal;
		}
		return FALLBACK.model(level);
	}

	@SuppressWarnings("unchecked")
	private static <T> T cast(Object value) {
		return (T) value;
	}
}
