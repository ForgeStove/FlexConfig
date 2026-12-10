package io.github.forgestove.flexconfig.foundation;
import io.github.forgestove.flexconfig.api.registration.ConfigHandler;
import io.github.forgestove.flexconfig.foundation.keybind.EntryKeybind;
import io.github.forgestove.flexconfig.foundation.keybind.KeybindPress;
import io.github.forgestove.flexconfig.foundation.keybind.TriggerActions;
import io.github.forgestove.flexconfig.foundation.keybind.TriggerFeedback;
import io.github.forgestove.flexconfig.foundation.tree.IndexedValueNode;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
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
		ConfigHandler<?, ?> handler,
		KeybindPress press,
		@Nullable TriggerFeedback feedback,
		long window,
		Map<String, Boolean> previousStates
	) {
		bindings.forEach((path, value) -> {
			var keybind = EntryKeybind.deserialize(value);
			if (keybind.isUnbound()) return;
			var isPressed = press.isPressed(window, keybind);
			var wasPressed = previousStates.getOrDefault(path, false);
			previousStates.put(path, isPressed);
			if (!isPressed || wasPressed) return;
			var action = actions.get(path);
			if (action == null) action = resolve(handler, path, feedback);
			if (action != null) action.run();
		});
	}
	private @Nullable Runnable resolve(ConfigHandler<?, ?> handler, String path, @Nullable TriggerFeedback feedback) {
		var node = handler.getConfigTree().getValueNode(path);
		if (node == null) node = IndexedValueNode.resolve(handler.getConfigTree(), path, handler.getConfig());
		if (node == null) return null;
		var action = TriggerActions.create(node, handler, feedback);
		if (action != null) actions.put(path, action);
		return action;
	}
}
