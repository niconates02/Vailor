package com.vailor.dread.infrastructure.book;

import com.vailor.dread.domain.Horror;
import com.vailor.dread.domain.NightNotes;
import com.vailor.dread.domain.Page;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.network.Filterable;
import net.minecraft.world.item.component.WrittenBookContent;

/** Lays out a night book. All words are in the language file, and the writer never says a creature's name. */
public final class NightBookPages {
	private NightBookPages() {
	}

	/** What the writer called it. */
	static Component title(Horror horror) {
		return Component.translatable("night_book.vailor_dread." + horror.id());
	}

	public static WrittenBookContent write(NightNotes notes) {
		List<Component> leaves = new ArrayList<>();
		leaves.add(Component.translatable("night_book.vailor_dread.cover").withStyle(ChatFormatting.BOLD)
				.append(quiet("\n\n").append(cover(notes.pages().size()))));
		for (Horror horror : Horror.values()) {
			for (Page page : notes.pages()) {
				if (page.about() == horror) {
					leaves.add(leaf(horror, Component.translatable("night_book.vailor_dread." + page.id())));
				}
			}
			Long night = notes.outlived().get(horror);
			if (night != null) {
				leaves.add(leaf(horror, Component.translatable("night_book.vailor_dread." + horror.id() + ".outlived", night)
						.withStyle(ChatFormatting.ITALIC)));
			}
		}
		return new WrittenBookContent(Filterable.passThrough(""), "", 0, leaves.stream().map(Filterable::passThrough).toList(), true);
	}

	private static MutableComponent cover(int pages) {
		return pages == 0 ? Component.translatable("night_book.vailor_dread.cover.empty")
				: pages == Page.ALL.size() ? Component.translatable("night_book.vailor_dread.cover.whole")
				: Component.translatable("night_book.vailor_dread.cover.some", Page.ALL.size(), pages);
	}

	private static Component leaf(Horror horror, Component words) {
		return Component.empty().append(title(horror).copy().withStyle(ChatFormatting.BOLD)).append(quiet("\n\n").append(words));
	}

	private static MutableComponent quiet(String text) {
		return Component.literal(text).withStyle(style -> style.withBold(false));
	}
}
