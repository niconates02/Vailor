package com.vailor.core.event;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

/**
 * Synchronous publish/subscribe between bounded contexts. Handlers run on the publishing
 * thread, which for gameplay is the server thread. One failing handler never stops the others.
 */
public final class DomainEventBus {
	private final Map<Class<?>, List<Consumer<Object>>> handlers = new ConcurrentHashMap<>();
	private final Consumer<RuntimeException> onHandlerError;

	public DomainEventBus(Consumer<RuntimeException> onHandlerError) {
		this.onHandlerError = onHandlerError;
	}

	public <E extends DomainEvent> void subscribe(Class<E> type, Consumer<? super E> handler) {
		handlers.computeIfAbsent(type, t -> new CopyOnWriteArrayList<>())
				.add(event -> handler.accept(type.cast(event)));
	}

	public void publish(DomainEvent event) {
		for (Consumer<Object> handler : handlers.getOrDefault(event.getClass(), List.of())) {
			try {
				handler.accept(event);
			} catch (RuntimeException e) {
				onHandlerError.accept(e);
			}
		}
	}
}
