package io.github.forgestove.flexconfig.foundation.ui.compat;
import com.mojang.logging.LogUtils;
import org.slf4j.Logger;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
public class JEChMatch {
	private static final Logger LOGGER = LogUtils.getLogger();
	private static MethodHandle contains = lookup();
	private static MethodHandle lookup() {
		try {
			return MethodHandles.lookup().findStatic(
				Class.forName("me.towdium.jecharacters.utils.Match"),
				"contains",
				MethodType.methodType(boolean.class, String.class, String.class)
			);
		} catch (ReflectiveOperationException | LinkageError e) {
			LOGGER.warn("Jecharacters Match.contains is unavailable, falling back to substring matching", e);
			return null;
		}
	}
	public static boolean contains(String candidate, String query) {
		var handle = contains;
		if (handle == null) return candidate.contains(query);
		try {
			return (boolean) handle.invokeExact(candidate, query);
		} catch (Throwable e) {
			contains = null;
			LOGGER.warn("Jecharacters Match.contains failed, falling back to substring matching", e);
			return candidate.contains(query);
		}
	}
}
