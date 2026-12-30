package com.vailor.refrain.infrastructure;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.vailor.refrain.RefrainMod;
import com.vailor.refrain.domain.Cheer;
import com.vailor.refrain.domain.Color;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.allay.Allay;
import org.jspecify.annotations.Nullable;

/** The color of an allay: written beside the game's own data of it, and told to everybody who sees it. Without this mod it is simply not read. */
public final class Colors {
	public static final Codec<Color> CODEC = Codec.STRING.comapFlatMap(
			id -> Color.of(id).map(DataResult::success).orElseGet(() -> DataResult.error(() -> "No allay has the color " + id)), Color::id);

	public static final AttachmentType<Color> COLOR = AttachmentRegistry.create(RefrainMod.id("color"), builder -> builder
			.persistent(CODEC)
			.syncWith(ByteBufCodecs.idMapper(i -> Color.values()[i], Color::ordinal), AttachmentSyncPredicate.all()));

	/** Only a gray one ever has this. */
	public static final AttachmentType<Cheer> CHEER = AttachmentRegistry.create(RefrainMod.id("cheer"), builder -> builder
			.persistent(RecordCodecBuilder.create(cheer -> cheer.group(Codec.BOOL.fieldOf("up").forGetter(Cheer::isUp), Codec.LONG.fieldOf("since").forGetter(Cheer::since)).apply(cheer, Cheer::new)))
			.syncWith(StreamCodec.composite(ByteBufCodecs.BOOL, Cheer::isUp, ByteBufCodecs.LONG, Cheer::since, Cheer::new), AttachmentSyncPredicate.all()));

	private Colors() {
	}

	/** Makes the game know the color before the first world is read. */
	public static void register() {
	}

	/** @return null for a blue one, and for all that is no allay */
	public static @Nullable Color of(@Nullable Entity entity) {
		return entity instanceof Allay ? entity.getAttached(COLOR) : null;
	}

	public static void paint(Allay allay, @Nullable Color color) {
		allay.setAttached(COLOR, color);
	}

	public static Component name(Color color) {
		return Component.translatable("entity.vailor_refrain." + color.id() + "_allay");
	}
}
