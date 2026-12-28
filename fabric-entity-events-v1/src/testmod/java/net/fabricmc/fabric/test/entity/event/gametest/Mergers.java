package net.fabricmc.fabric.test.entity.event.gametest;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandleProxies;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.List;
import java.util.function.Function;

public class Mergers {
	private static MethodType getMethodType(Method method) {
		return MethodType.methodType(method.getReturnType(), method.getParameterTypes());
	}

	private static Method getFunctionalMethod(Class<?> clazz) {
		if (!clazz.isInterface())
			throw new IllegalArgumentException();

		final var methods = Arrays.stream(clazz.getMethods())
				.filter(x -> !x.isDefault()).toList();

		if (methods.size() != 1)
			throw new IllegalArgumentException();

		return methods.getFirst();
	}

	private static MethodHandle getHandle(Method method) throws IllegalAccessException {
		return MethodHandles.lookup().unreflect(method);
	}

	private static <T> T buildMerger(Class<?> clazz, List<T> handlers) throws Throwable {
		// MethodHandle(MethodHandle,List,Object[])void
		final var merger = MethodHandles.lookup().findStatic(Mergers.class, "invokeAll", MethodType.methodType(void.class, MethodHandle.class, List.class, Object[].class));
		final var functionalMethod = getFunctionalMethod(clazz);

		// MethodHandle(IntConsumer,int)void
		final var functionalHandle = getHandle(functionalMethod);

		// MethodHandle(IntConsumer,Object[])void
		final var collectedHandle = MethodHandles.insertArguments(MethodHandles.spreadInvoker(functionalHandle.type(), 1), 0, functionalHandle);

		// MethodHandle(Object[])void
		final var boundMerger = MethodHandles.insertArguments(merger, 0, collectedHandle, handlers);

		// MethodHandle(Object)void
		final var collectedMerger = boundMerger.asCollector(Object[].class, functionalMethod.getParameterCount());

		// MethodHandle(int)void
		final var finalMerger = collectedMerger.asType(getMethodType(functionalMethod));

		return (T) MethodHandleProxies.asInterfaceInstance(clazz, finalMerger);
	}

	public static <T> Function<List<T>, T> forClass(Class<T> clazz) {
		return handlers -> {
			try {
				return buildMerger(clazz, handlers);
			} catch (Throwable e) {
				throw new RuntimeException(e);
			}
		};
	}

	private static void invokeAll(MethodHandle functionalHandle, List<Object> handlers, Object[] args) throws Throwable {
		for (final var handler : handlers) {
			functionalHandle.invoke(handler, args);
		}
	}
}
