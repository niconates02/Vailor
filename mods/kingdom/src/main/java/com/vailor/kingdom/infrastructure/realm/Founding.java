package com.vailor.kingdom.infrastructure.realm;

import com.vailor.kingdom.domain.Spot;
import com.vailor.kingdom.domain.realm.Realm;
import com.vailor.kingdom.infrastructure.KingdomContent;
import com.vailor.kingdom.infrastructure.Spots;
import com.vailor.kingdom.infrastructure.save.RealmStore;
import com.vailor.kingdom.infrastructure.ui.Screens;
import com.vailor.kingdom.infrastructure.ui.Texts;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.StringUtil;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/** What happens when a hearthstone is set down, touched and taken away. */
public final class Founding {
	public static final int LONGEST_NAME = 24;

	private Founding() {
	}

	public static void placed(ServerLevel level, BlockPos pos, ServerPlayer player) {
		Component refusal = tryOut(level, pos, player);
		if (refusal != null) {
			player.sendSystemMessage(refusal, true);
			level.destroyBlock(pos, !player.hasInfiniteMaterials());
		}
	}

	public static void used(ServerLevel level, BlockPos pos, ServerPlayer player) {
		Optional<Town> here = heldBy(level, pos);
		if (here.isPresent()) {
			Realm realm = here.get().realm();
			if (here.get().isRuler(player)) {
				Screens.realm(player, here.get());
			} else {
				player.sendSystemMessage(Texts.text("hearth.of_another", realm.name(), realm.rulerName()), true);
			}
			return;
		}
		Component refusal = tryOut(level, pos, player);
		if (refusal != null) {
			player.sendSystemMessage(refusal, true);
		}
	}

	/** Lights a player's own lost realm here, or asks for the name of a new one. @return why neither can be done */
	private static @Nullable Component tryOut(ServerLevel level, BlockPos pos, ServerPlayer player) {
		Component refusal = refusal(level, pos, player);
		if (refusal != null) {
			return refusal;
		}
		Optional<Town> own = Realms.ruledBy(level.getServer(), player.getUUID());
		if (own.isEmpty()) {
			Screens.nameRealm(player, pos);
			return null;
		}
		Town town = own.get();
		if (!town.realm().relight(Spots.dimension(level), Spots.of(pos))) {
			return Texts.text("hearth.too_far", town.realm().name());
		}
		town.light(level);
		town.changed();
		player.sendSystemMessage(Texts.text("hearth.relit", town.realm().name()));
		return null;
	}

	private static @Nullable Component refusal(ServerLevel level, BlockPos pos, ServerPlayer player) {
		RealmStore store = RealmStore.of(level.getServer());
		Optional<Realm> own = store.ruledBy(player.getUUID());
		if (own.isPresent() && own.get().isLit()) {
			return Texts.text("hearth.already", own.get().name());
		}
		Spot spot = Spots.of(pos);
		return store.all().stream().filter(realm -> !realm.ruler().equals(player.getUUID()) && realm.isTooCloseTo(Spots.dimension(level), spot))
				.findFirst().map(near -> Texts.text("hearth.too_close", near.name())).orElse(null);
	}

	/** @return whether a realm now stands here */
	public static boolean found(ServerLevel level, BlockPos pos, ServerPlayer player, String wanted) {
		String name = tidy(wanted);
		if (name.isEmpty() || !level.getBlockState(pos).is(KingdomContent.HEARTHSTONE) || heldBy(level, pos).isPresent()
				|| Realms.ruledBy(level.getServer(), player.getUUID()).isPresent()) {
			return false;
		}
		Component refusal = refusal(level, pos, player);
		if (refusal != null) {
			player.sendSystemMessage(refusal, true);
			return false;
		}
		String colour = Screens.COLOURS.get(level.getRandom().nextInt(Screens.COLOURS.size()));
		Realm realm = Realm.found(player.getUUID(), player.getGameProfile().name(), name, colour, Spots.dimension(level), Spots.of(pos),
				level.getServer().overworld().getGameTime());
		RealmStore.of(level.getServer()).add(realm);
		Realms.town(level.getServer(), realm).light(level);
		player.sendSystemMessage(Texts.text("hearth.founded", name));
		player.handleExtraItemsCreatedOnUse(new ItemStack(KingdomContent.REALM_BOOK));
		return true;
	}

	/** A name on one line without colour codes, short enough for a book's page. */
	public static String tidy(String wanted) {
		String clean = StringUtil.filterText(wanted).strip();
		return clean.length() <= LONGEST_NAME ? clean : clean.substring(0, LONGEST_NAME).strip();
	}

	public static void removed(ServerLevel level, BlockPos pos) {
		heldBy(level, pos).ifPresent(Town::hearthLost);
	}

	private static Optional<Town> heldBy(ServerLevel level, BlockPos pos) {
		return Realms.at(level, pos).filter(town -> town.realm().isLit() && town.hearth().equals(pos));
	}
}
