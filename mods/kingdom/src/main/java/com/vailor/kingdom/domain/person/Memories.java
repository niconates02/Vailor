package com.vailor.kingdom.domain.person;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/** What a person remembers, strongest first. The weakest give way when there are too many. */
public final class Memories {
	public static final int MOST = 24;

	private final List<Memory> memories = new ArrayList<>();

	public Memories() {
	}

	public Memories(Collection<Memory> saved) {
		memories.addAll(saved);
		tidy();
	}

	/** The same thing with the same person again freshens the memory instead of adding one. */
	public void add(Memory.Kind kind, @Nullable UUID about, String detail, long now, double weight) {
		double strength = Math.clamp(kind.impact() * weight, 0, 1);
		var same = memories.stream().filter(m -> m.kind() == kind && Objects.equals(m.about(), about)).findFirst();
		if (same.isPresent()) {
			memories.remove(same.get());
			strength = Math.min(1, Math.max(strength, same.get().strength()) + 0.1 * strength);
		}
		memories.add(new Memory(kind, about, detail, now, strength));
		tidy();
	}

	public void fade(double ticks, Temper temper) {
		memories.replaceAll(memory -> memory.faded(ticks, temper));
		tidy();
	}

	private void tidy() {
		memories.removeIf(Memory::isForgotten);
		memories.sort(Comparator.comparingDouble(Memory::strength).reversed().thenComparing(Comparator.comparingLong(Memory::at).reversed()));
		while (memories.size() > MOST) {
			memories.removeLast();
		}
	}

	public List<Memory> all() {
		return List.copyOf(memories);
	}

	/** The strongest memory of this kind. */
	public Optional<Memory> strongest(Memory.Kind kind) {
		return memories.stream().filter(memory -> memory.kind() == kind).findFirst();
	}

	public Optional<Memory> strongest(Memory.Kind kind, UUID about) {
		return memories.stream().filter(memory -> memory.kind() == kind && about.equals(memory.about())).findFirst();
	}

	/** How heavily recent deaths weigh, from 0 to 1. */
	public double grief() {
		return strongest(Memory.Kind.LOSS).map(memory -> Math.max(0, memory.strength() - Memory.Kind.LOSS.remains()) / (1 - Memory.Kind.LOSS.remains()))
				.orElse(0.0);
	}
}
