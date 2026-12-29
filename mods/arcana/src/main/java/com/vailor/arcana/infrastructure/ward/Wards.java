package com.vailor.arcana.infrastructure.ward;

import com.vailor.arcana.domain.ward.Ward;
import com.vailor.arcana.domain.ward.WardFading;
import com.vailor.arcana.infrastructure.ArcanaContent;
import com.vailor.arcana.infrastructure.block.RitualAltarBlock;
import com.vailor.core.CoreMod;
import com.vailor.core.game.Positions;
import com.vailor.core.published.WorldPosition;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Raises, watches, shows and ends the wards of a running world. */
public final class Wards {
	private static final int SWEEP_EVERY = 20;
	private static final int SHOW_EVERY = 10;
	private static final int EDGE_POINTS = 48;
	private static final double SEEN_FROM = 28;
	/** A flame lights itself. Coloured dust is as dark as the night around it, when a ward matters most. */
	private static final SimpleParticleType EDGE = ParticleTypes.FLAME;

	private Wards() {
	}

	public static Ward raise(ServerLevel level, BlockPos altar, double radius, int durationTicks) {
		long now = level.getGameTime();
		Ward ward = new Ward(UUID.randomUUID(), centerOf(level, altar), radius, now + durationTicks);
		WardSavedData data = level.getDataStorage().computeIfAbsent(WardSavedData.TYPE);
		data.ledger().raise(ward, now);
		data.setDirty();
		RitualAltarBlock.light(level, altar);
		return ward;
	}

	/** The active ward held by the altar at this place. */
	public static Optional<Ward> heldBy(ServerLevel level, BlockPos altar) {
		return data(level).flatMap(data -> data.ledger().heldBy(centerOf(level, altar), level.getGameTime()));
	}

	/** The active ward covering this point. */
	public static Optional<Ward> covering(ServerLevel level, Vec3 point) {
		return data(level).flatMap(data -> data.ledger().covering(position(level, point), level.getGameTime()));
	}

	/** Lets every other context ask whether a place is warded. */
	public static void publish() {
		CoreMod.sanctuaries().add(place -> CoreMod.server()
				.map(server -> Positions.level(server, place))
				.flatMap(level -> covering(level, Positions.point(place)))
				.isPresent());
	}

	public static void tick(ServerLevel level) {
		long now = level.getGameTime();
		if (now % SHOW_EVERY != 0) {
			return;
		}
		data(level).ifPresent(data -> {
			if (now % SWEEP_EVERY == 0) {
				sweep(level, data, now);
				announceCrossings(level, data);
			}
			data.ledger().wards().forEach(ward -> showEdge(level, ward, now));
		});
	}

	private static void sweep(ServerLevel level, WardSavedData data, long now) {
		List<WardFading> faded = data.ledger().sweep(now, ward -> altarLost(level, ward));
		if (faded.isEmpty()) {
			return;
		}
		data.setDirty();
		for (WardFading fading : faded) {
			Ward ward = fading.ward();
			WorldPosition center = ward.center();
			level.playSound(null, center.x(), center.y(), center.z(), SoundEvents.BEACON_DEACTIVATE, SoundSource.BLOCKS, 1.0F, 0.6F);
			String key = fading.reason() == WardFading.Reason.EXPIRED ? "expired" : "altar_lost";
			for (ServerPlayer player : level.players()) {
				if (ward.covers(position(level, player.position()))) {
					data.sheltered().remove(player.getUUID());
					player.sendOverlayMessage(Component.translatable("message.vailor_arcana.ward." + key));
				}
			}
		}
	}

	/** An unlit altar here means the one holding the ward was broken and another put in its place. */
	private static boolean altarLost(ServerLevel level, Ward ward) {
		BlockPos pos = BlockPos.containing(ward.center().x(), ward.center().y(), ward.center().z());
		if (!level.isLoaded(pos)) {
			return false;
		}
		BlockState state = level.getBlockState(pos);
		return !state.is(ArcanaContent.RITUAL_ALTAR) || !state.getValue(RitualAltarBlock.LIT);
	}

	private static void announceCrossings(ServerLevel level, WardSavedData data) {
		data.sheltered().removeIf(id -> level.getPlayerByUUID(id) == null);
		for (ServerPlayer player : level.players()) {
			Optional<Ward> ward = covering(level, player.position());
			if (ward.isPresent() && data.sheltered().add(player.getUUID())) {
				player.sendOverlayMessage(Component.translatable("message.vailor_arcana.ward.entered", timeLeft(ward.get(), level)));
			} else if (ward.isEmpty() && data.sheltered().remove(player.getUUID())) {
				player.sendOverlayMessage(Component.translatable("message.vailor_arcana.ward.left"));
			}
		}
	}

	/** Draws the slice of the sphere at each nearby player's own height, so hills and caves never hide it. */
	private static void showEdge(ServerLevel level, Ward ward, long now) {
		WorldPosition center = ward.center();
		for (ServerPlayer player : level.players()) {
			double reach = ward.radius() + SEEN_FROM;
			if (center.distanceSquaredTo(position(level, player.position())) > reach * reach) {
				continue;
			}
			double y = Math.clamp(player.getY() + 0.2 + level.getRandom().nextDouble() * 1.8,
					center.y() - ward.radius(), center.y() + ward.radius());
			double slice = Math.sqrt(Math.max(0, ward.radius() * ward.radius() - (y - center.y()) * (y - center.y())));
			double turn = now * 0.01;
			for (int i = 0; i < EDGE_POINTS; i++) {
				double angle = turn + i * 2 * Math.PI / EDGE_POINTS;
				level.sendParticles(player, EDGE, false, false, center.x() + Math.cos(angle) * slice, y,
						center.z() + Math.sin(angle) * slice, 1, 0.05, 0.25, 0.05, 0);
			}
		}
	}

	static Component timeLeft(Ward ward, ServerLevel level) {
		long seconds = ward.ticksLeft(level.getGameTime()) / 20;
		return Component.literal(String.format(Locale.ROOT, "%d:%02d", seconds / 60, seconds % 60));
	}

	private static Optional<WardSavedData> data(ServerLevel level) {
		return Optional.ofNullable(level.getDataStorage().get(WardSavedData.TYPE));
	}

	private static WorldPosition centerOf(ServerLevel level, BlockPos altar) {
		return position(level, Vec3.atCenterOf(altar));
	}

	private static WorldPosition position(ServerLevel level, Vec3 point) {
		return new WorldPosition(level.dimension().identifier().toString(), point.x, point.y, point.z);
	}
}
