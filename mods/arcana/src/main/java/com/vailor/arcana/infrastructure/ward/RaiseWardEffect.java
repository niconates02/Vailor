package com.vailor.arcana.infrastructure.ward;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.vailor.arcana.ArcanaMod;
import com.vailor.arcana.infrastructure.ritual.RitualEffect;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;

/** Raises a ward centred on the altar. Refused while that altar still holds one. */
public record RaiseWardEffect(double radius, int durationTicks) implements RitualEffect {
	private static final MapCodec<RaiseWardEffect> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
			Codec.doubleRange(1, 64).fieldOf("radius").forGetter(RaiseWardEffect::radius),
			Codec.intRange(20, Integer.MAX_VALUE).fieldOf("duration_ticks").forGetter(RaiseWardEffect::durationTicks))
			.apply(i, RaiseWardEffect::new));
	private static final Type TYPE = RitualEffect.register(ArcanaMod.id("raise_ward"), CODEC);

	/** Loads the class so the effect is known before rituals are read. */
	public static void register() {
	}

	@Override
	public Type type() {
		return TYPE;
	}

	@Override
	public Optional<Component> obstacle(ServerLevel level, BlockPos altar) {
		return Wards.heldBy(level, altar).map(ward -> Component.translatable("message.vailor_arcana.ward.already_held",
				Wards.timeLeft(ward, level)));
	}

	@Override
	public void apply(ServerLevel level, BlockPos altar) {
		Wards.raise(level, altar, radius, durationTicks);
	}
}
