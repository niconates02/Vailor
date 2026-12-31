package com.vailor.wilds.domain.pets;

import java.util.ArrayList;
import java.util.List;
import java.util.OptionalInt;

/** A few notes a bird heard. When the player falls silent it whistles them back, in the same time. */
public final class Tune {
	/** More than this it cannot remember; it knows the beginning. */
	public static final int LONGEST = 6;
	/** Ticks of silence that end a tune. */
	public static final int SILENCE = 30;

	private record Note(int pitch, long at) {
	}

	private final List<Note> notes = new ArrayList<>();
	private long lastHeard;
	private int whistled;

	/** While it whistles it does not listen. */
	public void hear(int pitch, long now) {
		if (isWhistling(now)) {
			return;
		}
		if (notes.size() < LONGEST) {
			notes.add(new Note(pitch, now));
		}
		lastHeard = now;
	}

	public boolean isWhistling(long now) {
		return !notes.isEmpty() && now >= lastHeard + SILENCE;
	}

	/** Ask every tick: the note that is due now, if any. */
	public OptionalInt whistle(long now) {
		if (!isWhistling(now)) {
			return OptionalInt.empty();
		}
		Note note = notes.get(whistled);
		if (now < lastHeard + SILENCE + note.at - notes.getFirst().at) {
			return OptionalInt.empty();
		}
		if (++whistled == notes.size()) {
			forget();
		}
		return OptionalInt.of(note.pitch);
	}

	public void forget() {
		notes.clear();
		whistled = 0;
	}
}
