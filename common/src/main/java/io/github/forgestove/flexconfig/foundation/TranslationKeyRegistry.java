package io.github.forgestove.flexconfig.foundation;
import java.util.Collections;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
/**
 * 记录所有经过 {@code UiText.translatable} 构造的翻译键。
 * <p>只保存字符串，不接触客户端类，可在双端安全调用；实际检查由客户端 {@code TranslationChecker} 完成。</p>
 */
public final class TranslationKeyRegistry {
	private static final Set<String> KEYS = ConcurrentHashMap.newKeySet();
	private static final AtomicLong VERSION = new AtomicLong();
	private TranslationKeyRegistry() {}
	public static void record(String key) {
		if (key == null || key.isBlank()) return;
		if (KEYS.add(key)) VERSION.incrementAndGet();
	}
	public static Set<String> keys() {
		return Collections.unmodifiableSet(KEYS);
	}
	public static long version() {
		return VERSION.get();
	}
}
