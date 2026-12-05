package io.github.forgestove.flexconfig.foundation.client;
import com.mojang.logging.LogUtils;
import io.github.forgestove.flexconfig.foundation.TranslationKeyRegistry;
import io.github.forgestove.flexconfig.platform.FlexConfigServices;
import net.minecraft.client.resources.language.I18n;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
public class TranslationChecker {
	private static final Logger LOGGER = LogUtils.getLogger();
	private static final Set<String> CHECKED = ConcurrentHashMap.newKeySet();
	private static long checkedVersion = -1;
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
		if (!missing.isEmpty()) logMissing(missing);
	}
	private static List<String> unseenMissing(Collection<String> keys) {
		var missing = new ArrayList<String>();
		for (var key : keys) {
			if (key == null || key.isBlank() || !CHECKED.add(key)) continue;
			if (!I18n.exists(key)) missing.add(key);
		}
		return missing;
	}
	private static void logMissing(List<String> missing) {
		var language = ClientUtil.mc.getLanguageManager().getSelected();
		LOGGER.warn(
			"UI text is missing {} translation key(s) for language '{}'; the UI will show the raw keys:",
			missing.size(),
			language
		);
		missing.forEach(key -> LOGGER.warn("  \"{}\": \"\",", key));
	}
}
