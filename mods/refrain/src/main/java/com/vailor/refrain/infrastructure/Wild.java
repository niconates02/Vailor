package com.vailor.refrain.infrastructure;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.vailor.refrain.RefrainMod;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.core.GlobalPos;

/** Written on an allay that came by itself and is nobody's yet: where it appeared, and when somebody was near for the last time. Only these ever leave. */
public record Wild(GlobalPos home, long seen) {
	private static final Codec<Wild> CODEC = RecordCodecBuilder.create(wild -> wild.group(
			GlobalPos.CODEC.fieldOf("home").forGetter(Wild::home),
			Codec.LONG.fieldOf("seen").forGetter(Wild::seen)).apply(wild, Wild::new));

	public static final AttachmentType<Wild> WILD = AttachmentRegistry.createPersistent(RefrainMod.id("wild"), CODEC);

	/** Makes the game know this before the first world is read. */
	static void register() {
	}

	public Wild seenAt(long now) {
		return new Wild(home, now);
	}
}
