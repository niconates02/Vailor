package com.vailor.dread.infrastructure.book;

import com.mojang.serialization.Codec;
import com.vailor.dread.DreadMod;
import com.vailor.dread.domain.Horror;
import com.vailor.dread.domain.NightNotes;
import com.vailor.dread.domain.Ordeal;
import com.vailor.dread.infrastructure.Haunts;
import com.vailor.dread.infrastructure.HouseCalls;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.WeakHashMap;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

/** Writes a line into a player's night book when they have faced a horror and lived. Without a book it waits until they carry one. */
public final class Survivors {
	private static final int TICKS_BETWEEN_LOOKS = 20;
	/** As far as any horror may be from the one it is after. */
	private static final double REACH = 48;

	/** Horror ids with the night, not yet in any book. */
	private static final AttachmentType<Map<String, Long>> UNWRITTEN = AttachmentRegistry.create(DreadMod.id("unwritten"),
			builder -> builder.persistent(Codec.unboundedMap(Codec.STRING, Codec.LONG)).copyOnDeath());

	/** By player object, and a player who dies comes back as another one: the dead have outlived nothing. */
	private static final Map<ServerPlayer, Ordeal> ORDEALS = new WeakHashMap<>();

	private Survivors() {
	}

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(Survivors::tick);
	}

	private static void tick(MinecraftServer server) {
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			if (player.isAlive() && (server.getTickCount() + player.getId()) % TICKS_BETWEEN_LOOKS == 0) {
				look(player);
			}
		}
	}

	/** Public for tests, whose players do not live through time by themselves. */
	public static void look(ServerPlayer player) {
		Map<Horror, Double> after = new EnumMap<>(Horror.class);
		for (Entity entity : player.level().getEntities((Entity) player, player.getBoundingBox().inflate(REACH),
				e -> e.isAlive() && e instanceof Haunts.Haunter haunter && haunter.haunts(player))) {
			Horror.ofCreature(BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).getPath())
					.ifPresent(horror -> after.merge(horror, (double) entity.distanceTo(player), Math::min));
		}
		Set<Horror> outlived = ORDEALS.computeIfAbsent(player, p -> new Ordeal()).pass(after, TICKS_BETWEEN_LOOKS / 20.0);
		for (Horror horror : outlived) {
			remember(player, horror);
		}
		write(player);
	}

	private static void remember(ServerPlayer player, Horror horror) {
		Map<String, Long> unwritten = new TreeMap<>(player.getAttachedOrElse(UNWRITTEN, Map.of()));
		unwritten.putIfAbsent(horror.id(), HouseCalls.tonight(player.level()) + 1);
		player.setAttached(UNWRITTEN, Map.copyOf(unwritten));
	}

	private static void write(ServerPlayer player) {
		Map<String, Long> unwritten = player.getAttachedOrElse(UNWRITTEN, Map.of());
		if (unwritten.isEmpty()) {
			return;
		}
		List<Horror> horrors = unwritten.keySet().stream().map(Horror::byId).flatMap(Optional::stream).toList();
		NightBooks.carriedBy(player, notes -> !notes.outlived().keySet().containsAll(horrors)).ifPresent(book -> {
			NightNotes before = NightBooks.notes(book);
			NightNotes notes = before;
			for (Horror horror : horrors) {
				notes = notes.withOutlived(horror, unwritten.get(horror.id()));
			}
			player.removeAttached(UNWRITTEN);
			if (!notes.equals(before)) {
				book.set(NightBooks.NOTES, notes);
				player.sendOverlayMessage(Component.translatable("message.vailor_dread.outlived"));
			}
		});
	}
}
