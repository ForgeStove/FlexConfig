package io.github.forgestove.flexconfig.foundation.ui.model;
import io.github.forgestove.flexconfig.api.FileKey;
import io.github.forgestove.flexconfig.api.RestartType;
import io.github.forgestove.flexconfig.api.registration.ConfigHandler;
import io.github.forgestove.flexconfig.foundation.ConfigStore;
import io.github.forgestove.flexconfig.foundation.ConfigText;
import io.github.forgestove.flexconfig.foundation.client.ClientLockManager;
import io.github.forgestove.flexconfig.foundation.descriptor.ConfigRuntime;
import io.github.forgestove.flexconfig.foundation.descriptor.DescriptorGroup;
import io.github.forgestove.flexconfig.foundation.descriptor.KeybindCategory;
import io.github.forgestove.flexconfig.foundation.tree.ValueConfigNode;
import io.github.forgestove.flexconfig.foundation.ui.factory.Keybinds;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.function.Consumer;
public class EditingSession<C, V> {
	private final ConfigHandler<C, V> handler;
	private final ConfigRuntime runtime;
	private final C config;
	public @Nullable KeybindCategory keybindCategory;
	private boolean initialized;
	public EditingSession(ConfigHandler<C, V> handler) {
		this.handler = handler;
		runtime = handler.getRuntime();
		config = handler.getConfig();
	}
	public ConfigHandler<C, V> handler() {
		return handler;
	}
	public ConfigRuntime runtime() {
		return runtime;
	}
	public C config() {
		return config;
	}
	public String modId() {
		return handler.getModId();
	}
	public String fileName() {
		return handler.getFileName();
	}
	public void begin() {
		if (initialized) return;
		initialized = true;
		runtime.clearPendingLocks();
		handler.triggerKeybinds().beginSession();
		runtime.beginTriggerSession();
		runtime.resetToActive(config);
		forEachKeybind(node -> node.resetToActive(config));
	}
	public void buildKeybindCategory() {
		var built = Keybinds.support().buildCategory(handler.getModId());
		if (built == null) {
			keybindCategory = null;
			return;
		}
		built.bindings().values().forEach(node -> node.resetToActive(config));
		keybindCategory = built;
	}
	public List<DescriptorGroup> categories() {
		var list = new ArrayList<>(runtime.registry().groups());
		if (keybindCategory != null) list.add(keybindCategory.group());
		return list;
	}
	public @Nullable ValueConfigNode binding(String key) {
		if (keybindCategory != null) {
			var node = keybindCategory.bindings().get(key);
			if (node != null) return node;
		}
		return runtime.binding(key);
	}
	public boolean editable() {
		return handler.isEditable();
	}
	public boolean lockable() {
		return ConfigStore.isLockable(new FileKey(handler.getModId(), handler.getFileName()));
	}
	public @Nullable ConfigText validate() {
		var error = runtime.validate(config);
		if (error != null) return error;
		if (keybindCategory != null) for (var node : keybindCategory.bindings().values()) {
			var result = node.validate(config);
			if (result != null) return result;
		}
		return null;
	}
	public void writeEditingToConfig() {
		runtime.writeEditingToConfig(config);
		forEachKeybind(node -> node.writeEditingToConfig(config));
	}
	public @Nullable RestartType restartType() {
		var worst = runtime.restartType(config);
		if (keybindCategory != null) for (var node : keybindCategory.bindings().values()) {
			var type = node.restartType(config);
			if (type == RestartType.GAME) return RestartType.GAME;
			if (type != null) worst = type;
		}
		return worst;
	}
	public boolean save() {
		writeEditingToConfig();
		Keybinds.support().saveOptions();
		var bindings = new LinkedHashMap<String, String>();
		runtime.collectTriggerKeybinds(bindings);
		forEachKeybind(node -> node.collectTriggerKeybinds(bindings));
		handler.triggerKeybinds().replace(bindings);
		if (!handler.save(config)) return false;
		ClientLockManager.flushPendingLocks(handler);
		handler.triggerKeybinds().beginSession();
		runtime.beginTriggerSession();
		forEachKeybind(ValueConfigNode::beginTriggerSession);
		return true;
	}
	public void resetAll() {
		runtime.resetToActive(config);
		forEachKeybind(node -> node.resetToActive(config));
		handler.triggerKeybinds().restoreSession();
		assignTriggerKeybinds();
		runtime.clearPendingLocks();
	}
	public void restoreTriggerKeybinds() {
		handler.triggerKeybinds().restoreSession();
		assignTriggerKeybinds();
	}
	public boolean isActiveValue() {
		if (runtime.hasPendingLocks()) return false;
		if (!runtime.isActiveValue(config)) return false;
		if (keybindCategory != null) for (var node : keybindCategory.bindings().values()) {
			if (!node.isActiveValue(config)) return false;
			if (node.triggerKeybindsChanged()) return false;
		}
		return !runtime.triggerKeybindsChanged();
	}
	private void assignTriggerKeybinds() {
		var bindings = handler.triggerKeybinds().all();
		runtime.assignTriggerKeybinds(bindings);
		forEachKeybind(node -> node.assignTriggerKeybinds(bindings));
	}
	private void forEachKeybind(Consumer<ValueConfigNode> action) {
		if (keybindCategory == null) return;
		keybindCategory.bindings().values().forEach(action);
	}
}
