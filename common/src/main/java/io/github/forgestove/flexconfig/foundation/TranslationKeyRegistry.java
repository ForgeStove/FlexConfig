package io.github.forgestove.flexconfig.foundation;
import io.github.forgestove.flexconfig.platform.FlexConfigServices;

import java.util.Collections;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
public class TranslationKeyRegistry {
	private static final Set<String> KEYS = ConcurrentHashMap.newKeySet();
	private static final AtomicLong VERSION = new AtomicLong();
	public static void record(String key) {
		if (key == null || key.isBlank()) return;
		if (!FlexConfigServices.PLATFORM.isDevelopmentEnvironment()) return;
		if (KEYS.add(key)) VERSION.incrementAndGet();
	}
	public static Set<String> keys() {
		return Collections.unmodifiableSet(KEYS);
	}
	public static long version() {
		return VERSION.get();
	}
}
