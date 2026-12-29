package com.vailor.kingdom.infrastructure.person;

import com.vailor.kingdom.domain.person.Memory;
import com.vailor.kingdom.domain.person.Orders;
import com.vailor.kingdom.domain.person.Subject;
import com.vailor.kingdom.domain.realm.Alarm;
import com.vailor.kingdom.infrastructure.Spots;
import com.vailor.kingdom.infrastructure.data.KingdomData;
import com.vailor.kingdom.infrastructure.realm.Realms;
import com.vailor.kingdom.infrastructure.realm.Town;
import com.vailor.kingdom.infrastructure.ui.Texts;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.level.block.BellBlock;
import org.jspecify.annotations.Nullable;

/** The alarm: a bell somebody rang, and somebody's word that it is over. */
public final class Bells {
	/** With nobody left who keeps watch, one of the others looks outside once it has been quiet for this long. */
	private static final int QUIET_BEFORE_OTHERS_LOOK = 600;

	private Bells() {
	}

	public static void register() {
		UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
			if (hand == InteractionHand.MAIN_HAND && player instanceof ServerPlayer ruler && level instanceof ServerLevel server && !player.isSpectator()
					&& !player.isSecondaryUseActive() && hit.getDirection().getAxis().isHorizontal()
					&& level.getBlockState(hit.getBlockPos()).getBlock() instanceof BellBlock) {
				Realms.at(server, hit.getBlockPos()).filter(town -> town.isRuler(ruler)).ifPresent(town -> rungByRuler(town, ruler, hit.getBlockPos()));
			}
			return InteractionResult.PASS;
		});
	}

	/** The first time it calls everyone, the second time it lets them go. */
	public static void rungByRuler(Town town, ServerPlayer ruler, BlockPos bell) {
		String name = ruler.getGameProfile().name();
		if (town.realm().defence().isAlarmed()) {
			allClear(town, name, Component.literal(name));
		} else {
			raise(town, name, Component.literal(name), bell, null);
		}
	}

	/** The nearest bell on the realm's land. */
	public static Optional<BlockPos> near(ServerLevel level, Town town, BlockPos from, int within) {
		return level.getPoiManager().findClosest(type -> type.is(PoiTypes.MEETING), pos -> town.realm().contains(Spots.dimension(level), Spots.of(pos)),
				from, within, PoiManager.Occupancy.ANY);
	}

	/** Someone of the realm rings it. */
	static void ring(Settler who, Town town, Subject subject, BlockPos bell) {
		var level = (ServerLevel) who.level();
		if (town.realm().defence().isAlarmed() || !(level.getBlockState(bell).getBlock() instanceof BellBlock block)) {
			return;
		}
		block.attemptToRing(who, level, bell, null);
		LivingEntity danger = who.seen() == null ? null : who.seen().danger();
		raise(town, subject.name().given(), town.nameOf(subject), bell, danger);
		who.say("alarm", null);
	}

	private static void raise(Town town, String by, Component shown, BlockPos bell, @Nullable LivingEntity danger) {
		town.realm().defence().raise(Alarm.rung(town.now(), by, Spots.of(bell), danger == null ? null : Spots.of(danger.blockPosition()),
				danger == null ? "" : called(danger)));
		town.tell(danger == null ? Texts.text("alarm.rung", shown)
				: Texts.text("alarm.rung_for", shown, danger.getType().getDescription(), danger.getBlockX(), danger.getBlockY(), danger.getBlockZ()));
		town.changed();
		town.bodies().forEach(Settler::reconsider);
	}

	private static String called(LivingEntity danger) {
		return danger.getType().getDescription().getString().toLowerCase(Locale.ROOT);
	}

	static void sighted(Town town, LivingEntity danger) {
		town.realm().defence().note(alarm -> alarm.sighted(town.now(), Spots.of(danger.blockPosition()), called(danger)));
	}

	/** Whose word ends it: the highest in rank of those who keep watch and can stand, or else whoever dares to look. */
	static @Nullable Settler leader(Town town) {
		List<Settler> able = town.bodies().stream().filter(body -> !body.isDown() && body.subject().filter(subject -> subject.orders() == Orders.NONE).isPresent()).toList();
		Optional<Settler> guard = able.stream().filter(Settler::isFighter).max(Comparator.comparingInt((Settler body) -> body.subject().orElseThrow().rank().ordinal())
				.thenComparingDouble(body -> body.subject().orElseThrow().service().beaten()).thenComparing(Settler::getUUID));
		Alarm alarm = town.realm().defence().alarm();
		if (guard.isPresent() || alarm == null || town.now() - alarm.lastSeen() < QUIET_BEFORE_OTHERS_LOOK) {
			return guard.orElse(null);
		}
		return able.stream().max(Comparator.comparingDouble((Settler body) -> KingdomData.current().temperOf(body.subject().orElseThrow().personality()).nerve())
				.thenComparing(Settler::getUUID)).orElse(null);
	}

	/** It is over, and everyone hears how it went. */
	static void allClear(Town town, String by, Component shown) {
		town.realm().defence().note(alarm -> alarm.ended(town.now(), by));
		Alarm alarm = town.realm().defence().alarm();
		if (alarm == null) {
			return;
		}
		for (Subject subject : town.realm().subjects()) {
			subject.memories().add(Memory.Kind.ALARM, null, alarm.what(), town.now(), alarm.what().isEmpty() ? 0.4 : alarm.wasHarmless() ? 0.7 : 1);
		}
		town.tell(alarm.what().isEmpty() ? Texts.text("alarm.over_nothing", shown) : Texts.text("alarm.over", shown, alarm.beaten(), alarm.downed(), alarm.died()));
		town.changed();
		town.bodies().forEach(Settler::reconsider);
	}
}
