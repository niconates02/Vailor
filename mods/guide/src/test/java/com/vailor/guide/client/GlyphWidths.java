package com.vailor.guide.client;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.imageio.ImageIO;
import net.minecraft.client.StringSplitter;
import net.minecraft.network.chat.Style;

/** How wide the game's ordinary letters are, read from its own picture of them. Knows plain ASCII only. */
final class GlyphWidths implements StringSplitter.WidthProvider {
	private static final int CELL = 8;
	private static final int SPACE = 4;
	private final int[] widths = new int[128];

	GlyphWidths(Path picture) throws IOException {
		this(Files.newInputStream(picture));
	}

	GlyphWidths(InputStream picture) throws IOException {
		try (picture) {
			BufferedImage letters = ImageIO.read(picture);
			for (int letter = 33; letter < 127; letter++) {
				widths[letter] = 1 + inked(letters, letter % 16 * CELL, letter / 16 * CELL);
			}
		}
		widths[' '] = SPACE;
	}

	private static int inked(BufferedImage letters, int left, int top) {
		for (int x = CELL - 1; x >= 0; x--) {
			for (int y = 0; y < CELL; y++) {
				if (letters.getRGB(left + x, top + y) >>> 24 != 0) {
					return x + 1;
				}
			}
		}
		return 0;
	}

	@Override
	public float getWidth(int codepoint, Style style) {
		if (codepoint == '\n') {
			return 0;
		}
		if (codepoint >= widths.length || widths[codepoint] == 0) {
			throw new IllegalArgumentException("not a plain letter: " + Character.toString(codepoint));
		}
		return widths[codepoint] + (style.isBold() ? 1 : 0);
	}
}
