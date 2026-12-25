package io.github.forgestove.flexconfig.foundation;
import com.mojang.logging.LogUtils;
import io.github.forgestove.flexconfig.api.registration.ConfigChangeHandler;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
public class ConfigChangeDispatcher {
	private static final Logger LOGGER = LogUtils.getLogger();
	private static final Map<Class<? extends ConfigChangeHandler>, Optional<ConfigChangeHandler>> INSTANCES = new ConcurrentHashMap<>();
	private static final ThreadLocal<Batch> STATE = ThreadLocal.withInitial(Batch::new);
	public static void begin() {
		STATE.get().depth++;
	}
	public static void end() {
		var state = STATE.get();
		if (state.depth > 0) state.depth--;
		if (state.depth > 0) return;
		flush(state);
	}
	private static void flush(Batch state) {
		if (state.pending.isEmpty()) return;
		var batch = state.pending;
		state.pending = new ArrayList<>();
		for (var change : batch) {
			var handler = instance(change.type());
			if (handler == null) continue;
			try {
				LOGGER.debug(
					"Config change handler [{}] fired at {} ({} -> {})",
					change.type().getSimpleName(),
					change.path(),
					change.oldValue(),
					change.newValue()
				);
				handler.onChange(change.oldValue(), change.newValue());
			} catch (Throwable t) {
				LOGGER.error("Config change handler [{}] failed at {}", change.type().getSimpleName(), change.path(), t);
			}
		}
	}
	@Nullable
	private static ConfigChangeHandler instance(Class<? extends ConfigChangeHandler> type) {
		return INSTANCES.computeIfAbsent(type, ConfigChangeDispatcher::create).orElse(null);
	}
	private static Optional<ConfigChangeHandler> create(Class<? extends ConfigChangeHandler> type) {
		try {
			return Optional.of(type.getDeclaredConstructor().newInstance());
		} catch (Exception e) {
			LOGGER.error("Failed to create config change handler [{}]", type.getName(), e);
			return Optional.empty();
		}
	}
	public static void record(Class<? extends ConfigChangeHandler> type, String path, Object oldValue, Object newValue) {
		var state = STATE.get();
		state.pending.add(new Pending(type, path, oldValue, newValue));
		if (state.depth == 0) flush(state);
	}
	private static final class Batch {
		private int depth;
		private List<Pending> pending = new ArrayList<>();
	}
	private record Pending(Class<? extends ConfigChangeHandler> type, String path, Object oldValue, Object newValue) {}
}
