package com.vailor.core.event;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class DomainEventBusTest {
	record Happened(int n) implements DomainEvent {
	}

	record Other() implements DomainEvent {
	}

	@Test
	void deliversOnlyToSubscribersOfThatType() {
		List<Integer> seen = new ArrayList<>();
		DomainEventBus bus = new DomainEventBus(e -> { throw e; });
		bus.subscribe(Happened.class, e -> seen.add(e.n()));
		bus.publish(new Other());
		bus.publish(new Happened(3));
		assertEquals(List.of(3), seen);
	}

	@Test
	void oneFailingHandlerDoesNotStopTheNext() {
		List<String> log = new ArrayList<>();
		DomainEventBus bus = new DomainEventBus(e -> log.add("error"));
		bus.subscribe(Happened.class, e -> { throw new IllegalStateException(); });
		bus.subscribe(Happened.class, e -> log.add("ok"));
		bus.publish(new Happened(1));
		assertEquals(List.of("error", "ok"), log);
	}
}
