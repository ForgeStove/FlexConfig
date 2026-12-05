package io.github.forgestove.flexconfig.foundation.client;
import com.mojang.logging.LogUtils;
import io.github.forgestove.flexconfig.foundation.TranslationKeyRegistry;
import io.github.forgestove.flexconfig.platform.FlexConfigServices;
import net.minecraft.client.resources.language.I18n;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;
@SuppressWarnings("unused")
public class TranslationChecker {
	private static final Logger LOGGER = LogUtils.getLogger();
	private static final Map<String, Supplier<Collection<String>>> SOURCES = new ConcurrentHashMap<>();
	private static final Set<String> CHECKED = ConcurrentHashMap.newKeySet();
	private static long checkedVersion = -1;
	public static void registerSource(String name, Supplier<Collection<String>> keys) {
		SOURCES.put(name, keys);
	}
	public static void unregisterSource(String name) {
		SOURCES.remove(name);
	}
	public static void check(String sourceName, Collection<String> keys) {
		report("Translation source '" + sourceName + "'", keys);
	}
	static void checkExternalSources() {
		SOURCES.forEach((name, source) -> {
			try {
				var keys = source.get();
				if (keys != null) check(name, keys);
			} catch (Exception e) {
				LOGGER.warn("Translation source '{}' failed to provide keys", name, e);
			}
		});
	}
	/** 语言切换后允许所有键在新语言下重新检查。 */
	static void reset() {
		CHECKED.clear();
		checkedVersion = -1;
	}
	/** 增量检查 {@link io.github.forgestove.flexconfig.foundation.ui.core.UiText} 构造过的键，没有新键时直接返回。 */
	static void checkRecorded() {
		var version = TranslationKeyRegistry.version();
		if (version == checkedVersion) return;
		checkedVersion = version;
		if (!FlexConfigServices.PLATFORM.isDevelopmentEnvironment()) return;
		var missing = unseenMissing(TranslationKeyRegistry.keys());
		if (!missing.isEmpty()) logMissing("UI text", missing);
	}
	private static void report(String source, Collection<String> keys) {
		if (!FlexConfigServices.PLATFORM.isDevelopmentEnvironment()) return;
		if (keys == null || keys.isEmpty()) return;
		var missing = unseenMissing(keys);
		if (!missing.isEmpty()) logMissing(source, missing);
	}
	private static List<String> unseenMissing(Collection<String> keys) {
		var missing = new ArrayList<String>();
		for (var key : keys) {
			if (key == null || key.isBlank() || !CHECKED.add(key)) continue;
			if (!I18n.exists(key)) missing.add(key);
		}
		return missing;
	}
	private static void logMissing(String source, List<String> missing) {
		var language = ClientUtil.mc.getLanguageManager().getSelected();
		LOGGER.warn(
			"{} is missing {} translation key(s) for language '{}'; the UI will show the raw keys:", source,
			missing.size(),
			language
		);
		missing.forEach(key -> LOGGER.warn("  \"{}\": \"\",", key));
	}
}
