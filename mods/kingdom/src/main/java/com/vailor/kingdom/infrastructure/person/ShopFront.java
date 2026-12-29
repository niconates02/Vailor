package com.vailor.kingdom.infrastructure.person;

import com.vailor.kingdom.domain.building.Building;
import com.vailor.kingdom.domain.building.Post;
import com.vailor.kingdom.domain.mind.Activity;
import com.vailor.kingdom.domain.mind.Hours;
import com.vailor.kingdom.domain.mind.Reason;
import com.vailor.kingdom.domain.person.Subject;
import com.vailor.kingdom.infrastructure.Spots;
import com.vailor.kingdom.infrastructure.realm.Town;
import com.vailor.kingdom.infrastructure.ui.Texts;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.AABB;

/** What a customer finds at a shop: somebody to serve them, or at least the reason why there is nobody. */
public final class ShopFront {
	/** The same thing is not said twice within this time. */
	private static final int SAID_FOR = 1200;
	/** The shopkeeper serves within this distance of the shop's walls. */
	private static final double AT_THE_COUNTER = 2;

	private record Said(Component what, long at) {
	}

	private final Map<UUID, Said> said = new HashMap<>();

	/** Tells whoever stands in a shop without being served what is keeping the shopkeeper. */
	public void look(ServerLevel level, Town town) {
		said.values().removeIf(last -> town.now() - last.at > SAID_FOR);
		for (Building shop : town.realm().buildings()) {
			if (shop.kind().equals("shop") && shop.isSound()) {
				customer(level, shop).filter(player -> player.containerMenu == player.inventoryMenu).ifPresent(player ->
						whyNobodyServes(town, shop).filter(why -> !said.containsKey(player.getUUID()) || !said.get(player.getUUID()).what.equals(why)).ifPresent(why -> {
							said.put(player.getUUID(), new Said(why, town.now()));
							player.sendSystemMessage(why);
						}));
			}
		}
	}

	static AABB counter(Building shop) {
		return AABB.encapsulatingFullBlocks(Spots.pos(shop.survey().bounds().min()), Spots.pos(shop.survey().bounds().max())).inflate(AT_THE_COUNTER);
	}

	/** Somebody who stands in the shop. */
	static Optional<ServerPlayer> customer(ServerLevel level, Building shop) {
		AABB counter = counter(shop);
		return level.players().stream().filter(player -> player.isAlive() && !player.isSpectator() && counter.contains(player.position())).findFirst();
	}

	/** @return nothing if there is somebody at the counter with something to trade */
	public static Optional<Component> whyNobodyServes(Town town, Building shop) {
		Subject keeper = town.realm().subjects().stream().filter(subject -> subject.job() != null && subject.job().building().equals(shop.id())).findFirst().orElse(null);
		Post post = keeper == null ? null : town.postOf(keeper).orElse(null);
		Settler body = keeper == null ? null : town.body(keeper.id()).orElse(null);
		if (post == null || body == null) {
			return Optional.of(Texts.text("shop.nobody"));
		}
		Component who = town.nameOf(keeper);
		if (body.isDown()) {
			return Optional.of(Texts.text("shop.hurt", who));
		}
		ShopErrand errand = body.shop();
		if (errand == null) {
			double hour = Hours.ofDayTime(((ServerLevel) body.level()).getOverworldClockTime());
			return Optional.of(!Hours.isBetween(hour, post.from(), post.until()) ? Texts.text("shop.hours", (int) post.from(), (int) post.until())
					: body.decision().activity() == Activity.WORK ? Texts.text("shop.fetching", who)
					: body.snag() != null && body.snag().why() == Reason.NOTHING_READY ? Texts.text("shop.nothing") : Texts.text("shop.break", who));
		}
		if (!counter(shop).contains(body.position())) {
			return Optional.of(Texts.text(errand.hasWares() ? "shop.coming" : "shop.fetching", who));
		}
		return errand.hasWares() ? Optional.empty() : Optional.of(Texts.text("shop.nothing"));
	}
}
