package io.github.forgestove.flexconfig.foundation.descriptor;
import io.github.forgestove.flexconfig.api.RestartType;
import io.github.forgestove.flexconfig.foundation.ConfigChangeDispatcher;
import io.github.forgestove.flexconfig.foundation.ConfigText;
import io.github.forgestove.flexconfig.foundation.tree.ValueConfigNode;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
public final class ConfigRuntime {
	private final ValueRegistry registry;
	private final Map<String, ValueConfigNode> bindings;
	private final Map<String, ValueConfigNode> bindingsByPath;
	public ConfigRuntime(DescriptorRegistryBuilder.Built built) {
		registry = built.registry();
		bindings = new LinkedHashMap<>(built.bindings());
		bindingsByPath = new LinkedHashMap<>(built.bindingsByPath());
	}
	public @NotNull ValueRegistry registry() {
		return registry;
	}
	public @Nullable ValueConfigNode binding(String key) {
		return bindings.get(key);
	}
	public @Nullable ValueConfigNode bindingByPath(String path) {
		return bindingsByPath.get(path);
	}
	public @NotNull List<ValueConfigNode> bindings() {
		return List.copyOf(bindings.values());
	}
	public void copy(Object from, Object to) {
		for (var binding : bindings.values()) binding.copy(from, to);
	}
	public void copyForRuntime(Object from, Object to) {
		for (var binding : bindings.values()) binding.copyForRuntime(from, to);
	}
	public void flushPending(Object to) {
		for (var binding : bindings.values()) binding.flushPending(to);
	}
	public void syncPending(Object saved, Object active) {
		for (var binding : bindings.values()) binding.syncPending(saved, active);
	}
	public void applyRestart(Object saved, Object active, RestartType restartType) {
		ConfigChangeDispatcher.begin();
		try {
			for (var binding : bindings.values()) binding.applyRestart(saved, active, restartType);
		} finally {
			ConfigChangeDispatcher.end();
		}
	}
	public void writeEditingToConfig(Object config) {
		ConfigChangeDispatcher.begin();
		try {
			for (var binding : bindings.values()) binding.writeEditingToConfig(config);
		} finally {
			ConfigChangeDispatcher.end();
		}
	}
	public void resetToActive(Object config) {
		for (var binding : bindings.values()) binding.resetToActive(config);
	}
	public boolean isDefaultValue(Object config) {
		for (var binding : bindings.values()) if (!binding.isDefaultValue(config)) return false;
		return true;
	}
	public boolean isActiveValue(Object config) {
		for (var binding : bindings.values()) if (!binding.isActiveValue(config)) return false;
		return true;
	}
	public @Nullable ConfigText validate(Object config) {
		ConfigText error = null;
		for (var binding : bindings.values()) {
			var result = binding.validate(config);
			if (result == null) continue;
			if (error == null) error = result;
			else return ConfigText.MULTIPLE_ERRORS;
		}
		return error;
	}
	public @Nullable RestartType restartType(Object config) {
		RestartType worst = null;
		for (var binding : bindings.values()) {
			var type = binding.restartType(config);
			if (type == null) continue;
			if (type == RestartType.GAME) return RestartType.GAME;
			worst = type;
		}
		return worst;
	}
	public void clearPendingLocks() {
		for (var binding : bindings.values()) binding.clearPendingLock();
	}
	public boolean hasPendingLocks() {
		for (var binding : bindings.values()) if (binding.hasPendingLock()) return true;
		return false;
	}
	public void clearLocks() {
		for (var binding : bindings.values()) binding.clearLockState();
	}
	public void assignTriggerKeybinds(Map<String, String> keybinds) {
		for (var binding : bindings.values()) binding.assignTriggerKeybinds(keybinds);
	}
	public void beginTriggerSession() {
		for (var binding : bindings.values()) binding.beginTriggerSession();
	}
	public boolean triggerKeybindsChanged() {
		for (var binding : bindings.values()) if (binding.triggerKeybindsChanged()) return true;
		return false;
	}
	public void collectTriggerKeybinds(Map<String, String> out) {
		for (var binding : bindings.values()) binding.collectTriggerKeybinds(out);
	}
	public @NotNull List<ValueConfigNode> bindingsInGroup(String groupKey) {
		var group = registry.group(groupKey);
		if (group == null) return List.of();
		var list = new ArrayList<ValueConfigNode>(group.children().size());
		for (var key : group.children()) {
			var binding = bindings.get(key);
			if (binding != null) list.add(binding);
		}
		return list;
	}
}
