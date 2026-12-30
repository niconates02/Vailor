package com.vailor.dread.infrastructure;

import com.vailor.dread.DreadMod;
import java.util.Optional;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityDataRegistry;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.syncher.EntityDataSerializer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.world.level.Level;

/**
 * Whom a {@link Wight} looks like: a player, a pet, or, if both are empty, nobody but itself. Only a picture, and all that a client needs
 * to draw it. It names nobody to the game, so nothing can take the wight for the one it looks like.
 *
 * @param skinParts  the outer layers of the skin that are worn, as players choose them for themselves
 * @param leftHanded whether the player's main hand is the left one
 */
public record Guise(Optional<ResolvableProfile> player, byte skinParts, boolean leftHanded, Optional<WornShape> pet) {
	public static final Guise NONE = new Guise(Optional.empty(), (byte) 0, false, Optional.empty());

	private static final StreamCodec<RegistryFriendlyByteBuf, Guise> STREAM_CODEC = StreamCodec.composite(
			ResolvableProfile.STREAM_CODEC.apply(ByteBufCodecs::optional), Guise::player,
			ByteBufCodecs.BYTE, Guise::skinParts,
			ByteBufCodecs.BOOL, Guise::leftHanded,
			WornShape.STREAM_CODEC.apply(ByteBufCodecs::optional), Guise::pet, Guise::new);
	static final EntityDataSerializer<Guise> SERIALIZER = EntityDataSerializer.forValueType(STREAM_CODEC);

	static void register() {
		FabricEntityDataRegistry.register(DreadMod.id("guise"), SERIALIZER);
	}

	static Guise of(ServerPlayer player) {
		return new Guise(Optional.of(ResolvableProfile.createResolved(player.getGameProfile())), (byte) player.clientInformation().modelCustomisation(),
				player.getMainArm() == HumanoidArm.LEFT, Optional.empty());
	}

	static Guise of(WornShape pet) {
		return new Guise(Optional.empty(), (byte) 0, false, Optional.of(pet));
	}

	public boolean isNone() {
		return player.isEmpty() && pet.isEmpty();
	}

	EntityDimensions size() {
		return pet.map(shape -> shape.type().getDimensions()).orElseGet(EntityTypes.PLAYER::getDimensions);
	}

	/** The pet to draw or to lend its voice, tame as the real one is: never add it to the world. */
	public static Mob petModel(WornShape pet, Level level) {
		Mob model = pet.model(level);
		if (model instanceof TamableAnimal tame) {
			tame.setTame(true, false);
		}
		return model;
	}
}
