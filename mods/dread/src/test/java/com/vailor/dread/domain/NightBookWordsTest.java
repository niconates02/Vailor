package com.vailor.dread.domain;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

/** Every page has words, and the writer never knew what the creatures are called. */
class NightBookWordsTest {
	private static String words(String key) throws IOException {
		try (var file = NightBookWordsTest.class.getResourceAsStream("/assets/vailor_dread/lang/en_us.json")) {
			String all = new String(file.readAllBytes(), StandardCharsets.UTF_8);
			Matcher entry = Pattern.compile("\"night_book\\.vailor_dread\\." + Pattern.quote(key) + "\": \"(.*)\"").matcher(all);
			assertTrue(entry.find(), "no words for " + key);
			return entry.group(1);
		}
	}

	@Test
	void everyPageHasWordsAndNoNames() throws IOException {
		for (Page page : Page.ALL) {
			noNames(words(page.id()));
		}
		for (Horror horror : Horror.values()) {
			noNames(words(horror.id()));
			String outlived = words(horror.id() + ".outlived");
			noNames(outlived);
			assertTrue(outlived.contains("%s"), "the night is missing from " + outlived);
		}
	}

	private static void noNames(String words) {
		for (Horror horror : Horror.values()) {
			assertFalse(words.toLowerCase().contains(horror.id()), words);
		}
	}
}
