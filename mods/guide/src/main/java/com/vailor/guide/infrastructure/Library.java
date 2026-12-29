package com.vailor.guide.infrastructure;

import com.vailor.guide.GuideMod;
import com.vailor.guide.domain.Book;
import com.vailor.guide.domain.Chapter;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import net.fabricmc.loader.api.FabricLoader;

/** The chapters as they are written, and the book this game has of them. Both sides have the same file. */
public final class Library {
	private static final List<Chapter> WRITTEN = ChapterFiles.readAll(
			FabricLoader.getInstance().getModContainer(GuideMod.MOD_ID).orElseThrow().findPath(ChapterFiles.FOLDER).orElseThrow());
	private static final Book BOOK = new Book(WRITTEN, FabricLoader.getInstance()::isModLoaded);

	private Library() {
	}

	/** The book with what this game has. On a client the server decides instead: see {@link #book(Set)}. */
	public static Book book() {
		return BOOK;
	}

	public static Book book(Set<String> mods) {
		return new Book(WRITTEN, mods::contains);
	}

	/** Our own mods in this game. */
	static Set<String> mods() {
		return FabricLoader.getInstance().getAllMods().stream().map(mod -> mod.getMetadata().getId())
				.filter(id -> id.startsWith("vailor_")).collect(Collectors.toUnmodifiableSet());
	}

	public static List<Chapter> written() {
		return WRITTEN;
	}
}
