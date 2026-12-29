package com.vailor.guide.client;

import com.google.gson.Gson;
import com.google.gson.JsonParser;
import com.vailor.guide.domain.Book;
import com.vailor.guide.infrastructure.ChapterFiles;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.client.StringSplitter;
import net.minecraft.network.chat.Style;

/** Writes what stands where on every leaf, for preview.py: BookDump resources-folder ascii.png output. */
final class BookDump {
	public static void main(String[] args) throws Exception {
		Path resources = Path.of(args[0]);
		var words = JsonParser.parseString(Files.readString(resources.resolve("assets/vailor_guide/lang/en_us.json"))).getAsJsonObject();
		Book book = new Book(ChapterFiles.readAll(resources.resolve(ChapterFiles.FOLDER)), mod -> true);
		StringSplitter splitter = new StringSplitter(new GlyphWidths(Path.of(args[1])));
		Layout layout = new Layout(book, key -> words.get(key).getAsString(), splitter);
		List<Object> leaves = new ArrayList<>();
		for (Book.Leaf leaf : book.leaves()) {
			int count = leaf.page() != null && leaf.page().plan() != null ? leaf.page().plan().steps().size() : 1;
			List<Object> steps = new ArrayList<>();
			for (int step = 0; step < count; step++) {
				List<Object> pieces = new ArrayList<>();
				int titles = 0;
				int lowest = 0;
				for (Layout.Piece piece : layout.of(leaf, step)) {
					Map<String, Object> out = new LinkedHashMap<>();
					out.put("piece", piece.getClass().getSimpleName());
					if (piece instanceof Layout.Line line) {
						List<Object> runs = new ArrayList<>();
						line.text().visitWithoutResult((style, text) -> {
							runs.add(List.of(text, style.isBold(), style.isUnderlined(), style.getColor() == null ? 0 : style.getColor().getValue()));
							return Optional.empty();
						}, Style.EMPTY);
						out.put("runs", runs);
						out.put("x", line.x());
						out.put("y", line.y());
						titles += line.y() == 0 ? 1 : 0;
						lowest = Math.max(lowest, line.y() + Layout.LINE);
						if (line.x() + splitter.stringWidth(line.text()) > Layout.WIDTH + 1) {
							System.out.println(leaf.address() + " is too wide: " + line.text().getString(200));
						}
					} else {
						out.put("at", piece);
					}
					pieces.add(out);
				}
				if (lowest > Layout.HEIGHT) {
					System.out.println(leaf.address() + " is " + (lowest - Layout.HEIGHT) + " too long at step " + (step + 1));
				}
				if (titles != 1) {
					System.out.println(leaf.address() + " has too long a title");
				}
				steps.add(pieces);
			}
			leaves.add(Map.of("address", leaf.address(), "kind", leaf.kind().name(), "pieces", steps.getFirst(), "steps", steps));
		}
		Files.writeString(Path.of(args[2]), new Gson().toJson(leaves));
	}
}
