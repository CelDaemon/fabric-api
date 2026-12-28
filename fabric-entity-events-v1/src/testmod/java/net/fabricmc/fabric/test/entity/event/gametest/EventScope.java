package net.fabricmc.fabric.test.entity.event.gametest;

import net.fabricmc.fabric.api.event.Event;

import java.lang.invoke.LambdaMetafactory;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

public class EventScope {
	private static final Map<Event<?>, List<?>> CACHE = new HashMap<>();
	private static boolean inScope;

	public static <T> ScopedEvent<T> createScoped(Function<List<T>, T> merger, Event<T> event) {
		return new ScopedEvent<>(getHandlers(merger, event));
	}

	private static void clear() {
		for (List<?> eventListEntry : CACHE.values()) {
			eventListEntry.clear();
		}
	}

	public static Scope open() {
		if (inScope) throw new IllegalStateException();
		inScope = true;
		return new Scope();
	}

	private static void close() {
		clear();
		inScope = false;
	}

	@SuppressWarnings("unchecked")
	private static <T> List<T> getHandlers(Function<List<T>, T> merger, Event<T> event) {
		return (List<T>) CACHE.computeIfAbsent(event, _ -> setUpHandler(merger, event));
	}

	private static <T> List<T> setUpHandler(Function<List<T>, T> merger, Event<T> event) {
		final var list = new ArrayList<T>();
		event.register(merger.apply(list));
		return list;
	}

	private static <T> void register(ScopedEvent<T> event, T handler) {
		event.getBacking().add(handler);
	}

	public static class Scope implements AutoCloseable {
		private Scope() {}

		public <T> void register(ScopedEvent<T> event, T handler) {
			EventScope.register(event, handler);
		}

		@Override
		public void close() {
			EventScope.close();
		}
	}

	public static class ScopedEvent<T> {
		private final List<T> backing;
		private ScopedEvent(List<T> backing) {
			this.backing = backing;
		}

		private List<T> getBacking() {
			return backing;
		}
	}
}
