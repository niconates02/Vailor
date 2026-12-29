package com.vailor.wilds.infrastructure.pets;

import com.vailor.wilds.infrastructure.kit.AnimalType;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.DyeColor;
import org.jspecify.annotations.Nullable;

/** Looks after pets that ride on shoulders: tells every screen who is up there, and lets the pet act. */
public final class Shoulders {
	/** What a client needs to draw it. */
	public record Rider(EntityType<?> type, int variant, Optional<DyeColor> collar) {
		static final StreamCodec<RegistryFriendlyByteBuf, Rider> CODEC = StreamCodec.composite(
				ByteBufCodecs.registry(Registries.ENTITY_TYPE), Rider::type, ByteBufCodecs.VAR_INT, Rider::variant,
				ByteBufCodecs.optional(DyeColor.STREAM_CODEC), Rider::collar, Rider::new);
	}

	public record Riders(Optional<Rider> left, Optional<Rider> right) {
		static final StreamCodec<RegistryFriendlyByteBuf, Riders> CODEC = StreamCodec.composite(
				ByteBufCodecs.optional(Rider.CODEC), Riders::left, ByteBufCodecs.optional(Rider.CODEC), Riders::right, Riders::new);
	}

	/** Something a pet does every tick while it rides. */
	public interface Aboard {
		void tick(ServerPlayer owner);
	}

	public static final AttachmentType<Riders> RIDERS = AttachmentRegistry.create(AnimalType.id("shoulder_riders"),
			builder -> builder.syncWith(Riders.CODEC, AttachmentSyncPredicate.all()));
	/** A longer fall than this shakes a pet off. */
	private static final double HOLDS_ON_FOR = 3;
	private static final Map<EntityType<?>, Aboard> PETS = new HashMap<>();

	private Shoulders() {
	}

	/** Call once for every kind of {@link ShoulderPet}. */
	public static void allow(EntityType<? extends ShoulderPet> type, Aboard aboard) {
		PETS.put(type, aboard);
	}

	static void register() {
		ServerTickEvents.END_SERVER_TICK.register(server -> server.getPlayerList().getPlayers().forEach(Shoulders::tick));
	}

	private static void tick(ServerPlayer player) {
		Rider left = read(player.getShoulderEntityLeft());
		Rider right = read(player.getShoulderEntityRight());
		Riders before = player.getAttached(RIDERS);
		if (left == null && right == null) {
			if (before != null) {
				player.removeAttached(RIDERS);
			}
			return;
		}
		Riders now = new Riders(Optional.ofNullable(left), Optional.ofNullable(right));
		if (!now.equals(before)) {
			player.setAttached(RIDERS, now);
		}
		if (left != null) {
			PETS.get(left.type()).tick(player);
		}
		if (right != null && (left == null || left.type() != right.type())) {
			PETS.get(right.type()).tick(player);
		}
	}

	private static @Nullable Rider read(CompoundTag saved) {
		if (saved.isEmpty()) {
			return null;
		}
		EntityType<?> type = saved.read("id", EntityType.CODEC).orElse(null);
		return type != null && PETS.containsKey(type) ? new Rider(type, saved.getIntOr("Variant", 0),
				saved.read("Collar", DyeColor.CODEC)) : null;
	}

	static boolean hasRoom(ServerPlayer player) {
		return player.getShoulderEntityLeft().isEmpty() || player.getShoulderEntityRight().isEmpty();
	}

	/**
	 * The game drops shoulder pets at the slightest step down. Ours hold on through hops and stairs,
	 * unless the player crouches, which sets them down for good.
	 *
	 * @return whether they stay
	 */
	public static boolean holdOn(ServerPlayer player) {
		CompoundTag left = player.getShoulderEntityLeft();
		CompoundTag right = player.getShoulderEntityRight();
		boolean leftOurs = read(left) != null;
		boolean rightOurs = read(right) != null;
		if (!leftOurs && !rightOurs || !leftOurs && !left.isEmpty() || !rightOurs && !right.isEmpty()) {
			return false;
		}
		boolean merelyAHop = player.isAlive() && !player.isSpectator() && !player.isInWater() && !player.isInPowderSnow
				&& !player.isSleeping() && !player.getAbilities().flying && player.fallDistance <= HOLDS_ON_FOR;
		if (merelyAHop && player.isShiftKeyDown()) {
			setDown(left);
			setDown(right);
			return false;
		}
		return merelyAHop;
	}

	/** Leaves the tag of a free shoulder empty, which is how the game knows that it is free. */
	private static void setDown(CompoundTag saved) {
		if (!saved.isEmpty()) {
			saved.putBoolean(ShoulderPet.RIDES, false);
		}
	}
}
