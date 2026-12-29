package com.vailor.kingdom;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.gson.JsonParser;
import com.vailor.kingdom.domain.building.Requirement;
import com.vailor.kingdom.domain.mind.Activity;
import com.vailor.kingdom.domain.mind.Reason;
import com.vailor.kingdom.domain.realm.Arrivals;
import com.vailor.kingdom.domain.realm.Contentment;
import com.vailor.kingdom.domain.realm.Decree;
import com.vailor.kingdom.domain.realm.Feasts;
import com.vailor.kingdom.domain.realm.Wish;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/** Every sentence the code can show has English in the lang file, so no player ever reads a key. */
class TextsTest {
	private static final Path MAIN = Path.of("src/main");
	private static final String PREFIX = "vailor_kingdom.";
	private static final Pattern KEY = Pattern.compile("text\\(\\s*\"([a-z_.]+)\"\\s*[,)]");

	private static Set<String> english() throws IOException {
		return JsonParser.parseString(Files.readString(MAIN.resolve("resources/assets/vailor_kingdom/lang/en_us.json"))).getAsJsonObject().keySet();
	}

	@Test
	void everySentenceIsWritten() throws IOException {
		var wanted = new TreeSet<String>();
		try (Stream<Path> files = Files.walk(MAIN.resolve("java"))) {
			for (Path file : files.filter(path -> path.toString().endsWith(".java")).toList()) {
				KEY.matcher(Files.readString(file)).results().forEach(found -> wanted.add(found.group(1)));
			}
		}
		Stream.of(Activity.values()).forEach(activity -> wanted.add("doing." + activity.key()));
		Stream.of(Reason.values()).forEach(reason -> wanted.add("because." + reason.key()));
		Stream.of(Decree.values()).forEach(decree -> {
			wanted.add("decree." + decree.key());
			wanted.add("decree." + decree.key() + ".about");
		});
		Stream.of(Feasts.Refusal.values()).forEach(refusal -> wanted.add("feast.refused." + refusal.key()));
		Stream.of(Wish.Kind.values()).forEach(kind -> wanted.add("wish." + kind.key()));
		Stream.of(Contentment.Level.values()).forEach(level -> wanted.add("town.mood." + level.key()));
		for (Contentment.Reason reason : Contentment.Reason.values()) {
			String how = reason.isGood() ? "glad." : "sorry.";
			wanted.add(how + reason.key());
			wanted.add(how + reason.key() + ".all");
		}
		Stream.of(Arrivals.Hindrance.values()).forEach(hindrance -> wanted.add("hindrance." + hindrance.key()));
		Stream.of(Requirement.Subject.values()).forEach(what -> {
			wanted.add("requirement." + what.key());
			wanted.add("shortfall." + what.key());
		});
		for (String key : List.of("newcomers.1", "newcomers.2", "newcomers.3", "newcomers.4", "newcomers.5", "newcomers.6", "newcomers.many", "mood.weighs", "town.mood.weighs", "mood.helps", "comfort.cosy", "comfort.plain", "comfort.bare", "mood.happy", "mood.content", "mood.uneasy", "mood.miserable",
				"bond.friend", "bond.disliked", "bond.new", "bond.known", "taste.bread", "taste.meat", "taste.fish", "taste.fruit", "taste.vegetables",
				"taste.sweets", "taste.soup")) {
			wanted.add(key);
		}
		try (Stream<Path> traits = Files.list(MAIN.resolve("resources/data/vailor_kingdom/vailor_trait"))) {
			traits.forEach(file -> wanted.add("trait." + file.getFileName().toString().replace(".json", "")));
		}
		TestData.DATA.kinds().forEach((id, kind) -> {
			wanted.add("kind." + id);
			wanted.add("about." + id);
			kind.posts().forEach(post -> wanted.add("post." + post.id()));
		});
		Set<String> english = english();
		var missing = new ArrayList<>(wanted);
		missing.removeIf(key -> english.contains(PREFIX + key));
		assertEquals(List.of(), missing);
	}
}
