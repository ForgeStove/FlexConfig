package io.github.forgestove.flexconfig.foundation;
import io.github.forgestove.flexconfig.api.registration.ConfigHandler;
import io.github.forgestove.flexconfig.foundation.keybind.EntryKeybind;
import io.github.forgestove.flexconfig.foundation.keybind.KeybindPress;
import io.github.forgestove.flexconfig.foundation.keybind.TriggerActions;
import io.github.forgestove.flexconfig.foundation.keybind.TriggerFeedback;
import io.github.forgestove.flexconfig.foundation.schema.IndexedPath;
import org.jspecify.annotations.Nullable;

import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
public class TriggerKeybinds {
	private final Map<String, String> bindings = new LinkedHashMap<>();
	private final Map<String, Runnable> actions = new LinkedHashMap<>();
	private Map<String, String> session;
	public @Nullable String get(String path) {
		return bindings.get(path);
	}
	public Map<String, String> all() {
		return Collections.unmodifiableMap(bindings);
	}
	public void load(Map<String, String> loaded) {
		bindings.clear();
		actions.clear();
		bindings.putAll(loaded);
	}
	public void replace(Map<String, String> loaded) {
		bindings.clear();
		actions.clear();
		bindings.putAll(loaded);
	}
	public void beginSession() {
		session = new LinkedHashMap<>(bindings);
	}
	public void restoreSession() {
		if (session == null) return;
		bindings.clear();
		actions.clear();
		bindings.putAll(session);
	}
	public void clearPrefix(String prefix) {
		var pathPrefix = prefix + "[";
		bindings.keySet().removeIf(path -> path.startsWith(pathPrefix));
		actions.keySet().removeIf(path -> path.startsWith(pathPrefix));
	}
	public void clearAll() {
		bindings.clear();
		actions.clear();
		session = null;
	}
	public void tick(
		ConfigHandler<?> handler,
		KeybindPress press,
		@Nullable TriggerFeedback feedback,
		long window,
		Map<String, Boolean> previousStates
	) {
		var activePaths = new HashSet<String>();
		bindings.forEach((path, value) -> {
			var keybind = EntryKeybind.deserialize(value);
			if (keybind.isUnbound()) return;
			activePaths.add(path);
			var isPressed = press.isPressed(window, keybind);
			var wasPressed = previousStates.getOrDefault(path, false);
			previousStates.put(path, isPressed);
			if (!isPressed || wasPressed) return;
			var action = actions.get(path);
			if (action == null) action = resolve(handler, path, feedback);
			if (action != null) action.run();
		});
		previousStates.keySet().retainAll(activePaths);
	}
	private @Nullable Runnable resolve(ConfigHandler<?> handler, String path, @Nullable TriggerFeedback feedback) {
		var option = handler.getSchema().byPath(path);
		if (option == null) option = IndexedPath.resolve(handler.getSchema(), path, handler.getConfig());
		if (option == null) return null;
		var action = TriggerActions.create(option, handler, feedback);
		if (action != null) actions.put(path, action);
		return action;
	}
}
