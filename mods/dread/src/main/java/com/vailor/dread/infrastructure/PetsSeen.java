package com.vailor.dread.infrastructure;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.vailor.dread.DreadMod;
import com.vailor.dread.domain.HowOften;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.core.UUIDUtil;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.animal.Animal;
import org.jspecify.annotations.Nullable;

/**
 * The pets a player was last seen with, so that one waiting at home, where nothing is loaded, can still be imitated. Kept with the player.
 * One that dies is forgotten.
 */
public final class PetsSeen {
	/** @param look what it looked like */
	public record Pet(UUID id, WornShape look) {
		static final Codec<Pet> CODEC = RecordCodecBuilder.create(pet -> pet.group(
				UUIDUtil.CODEC.fieldOf("id").forGetter(Pet::id), WornShape.CODEC.fieldOf("look").forGetter(Pet::look)).apply(pet, Pet::new));
	}

	private static final double WITHIN = 16;
	private static final int MOST = 6;

	private static final AttachmentType<List<Pet>> SEEN = AttachmentRegistry.create(DreadMod.id("pets_seen"),
			builder -> builder.persistent(Pet.CODEC.listOf()).copyOnDeath());

	private PetsSeen() {
	}

	static void register() {
		ServerLivingEntityEvents.AFTER_DEATH.register((dead, source) -> {
			UUID owner = owner(dead);
			if (owner != null && dead.level().getServer() instanceof MinecraftServer server && server.getPlayerList().getPlayer(owner) instanceof ServerPlayer player) {
				forget(player, dead.getUUID());
			}
		});
	}

	static void tick(MinecraftServer server) {
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			if ((server.getTickCount() + player.getId()) % HowOften.TICKS_BETWEEN_CHANCES == 0) {
				look(player);
			}
		}
	}

	/** Remembers the pets beside a player. Public for tests, which cannot wait. */
	public static void look(ServerPlayer player) {
		List<Pet> pets = new ArrayList<>(of(player));
		for (Animal animal : player.level().getEntitiesOfClass(Animal.class, player.getBoundingBox().inflate(WITHIN),
				one -> one.isAlive() && !one.isBaby() && player.getUUID().equals(owner(one)))) {
			pets.removeIf(pet -> pet.id().equals(animal.getUUID()));
			pets.addFirst(new Pet(animal.getUUID(), WornShape.of(animal)));
		}
		if (!pets.equals(of(player))) {
			player.setAttached(SEEN, List.copyOf(pets.subList(0, Math.min(MOST, pets.size()))));
		}
	}

	public static List<Pet> of(ServerPlayer player) {
		return player.getAttachedOrElse(SEEN, List.of());
	}

	static void forget(ServerPlayer player, UUID pet) {
		player.setAttached(SEEN, of(player).stream().filter(one -> !one.id().equals(pet)).toList());
	}

	static @Nullable UUID owner(Entity one) {
		return one instanceof OwnableEntity owned && owned.getOwnerReference() != null ? owned.getOwnerReference().getUUID() : null;
	}
}
