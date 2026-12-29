package com.vailor.dread.infrastructure.book;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.vailor.dread.DreadMod;
import com.vailor.dread.domain.Horror;
import com.vailor.dread.domain.NightNotes;
import com.vailor.dread.domain.Page;
import com.vailor.dread.infrastructure.DreadItems;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** What pages and books carry, and where a player keeps their book. */
public final class NightBooks {
	/** Anything this version does not know is left out, so that a book from another version still opens. */
	private static final Codec<NightNotes> NOTES_CODEC = RecordCodecBuilder.create(i -> i.group(
			Codec.STRING.listOf().optionalFieldOf("pages", List.of())
					.forGetter(notes -> notes.pages().stream().map(Page::id).toList()),
			Codec.unboundedMap(Codec.STRING, Codec.LONG).optionalFieldOf("outlived", Map.of())
					.forGetter(notes -> notes.outlived().entrySet().stream()
							.collect(Collectors.toMap(entry -> entry.getKey().id(), Map.Entry::getValue, (a, b) -> a, TreeMap::new)))
	).apply(i, NightBooks::read));

	public static final DataComponentType<NightNotes> NOTES = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, DreadMod.id("night_notes"),
			DataComponentType.<NightNotes>builder().persistent(NOTES_CODEC).networkSynchronized(ByteBufCodecs.fromCodecTrusted(NOTES_CODEC)).build());
	/** The id of the horror a torn page speaks of. */
	public static final DataComponentType<String> ABOUT = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, DreadMod.id("about"),
			DataComponentType.<String>builder().persistent(Codec.STRING).networkSynchronized(ByteBufCodecs.STRING_UTF8).build());

	private NightBooks() {
	}

	/** Loads this class. Loot tables and saved items name its components, so they must exist when the game starts. */
	public static void register() {
	}

	private static NightNotes read(List<String> pages, Map<String, Long> outlived) {
		return new NightNotes(pages.stream().map(Page::byId).flatMap(Optional::stream).collect(Collectors.toSet()),
				outlived.entrySet().stream().filter(entry -> Horror.byId(entry.getKey()).isPresent())
						.collect(Collectors.toMap(entry -> Horror.byId(entry.getKey()).orElseThrow(), Map.Entry::getValue)));
	}

	public static NightNotes notes(ItemStack book) {
		return book.getOrDefault(NOTES, NightNotes.EMPTY);
	}

	/** The first book a player carries that lacks something, or else the first at all. */
	static Optional<ItemStack> carriedBy(Player player, Predicate<NightNotes> lacksIt) {
		Inventory inventory = player.getInventory();
		ItemStack any = null;
		for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
			ItemStack stack = inventory.getItem(slot);
			if (stack.is(DreadItems.NIGHT_BOOK)) {
				if (lacksIt.test(notes(stack))) {
					return Optional.of(stack);
				}
				any = any == null ? stack : any;
			}
		}
		return Optional.ofNullable(any);
	}
}
