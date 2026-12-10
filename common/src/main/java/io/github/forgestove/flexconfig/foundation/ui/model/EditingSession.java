package io.github.forgestove.flexconfig.foundation.ui.model;
import io.github.forgestove.flexconfig.api.FileKey;
import io.github.forgestove.flexconfig.api.RestartType;
import io.github.forgestove.flexconfig.api.registration.ConfigHandler;
import io.github.forgestove.flexconfig.foundation.ConfigStore;
import io.github.forgestove.flexconfig.foundation.client.ClientLockManager;
import io.github.forgestove.flexconfig.foundation.tree.CategoryConfigNode;
import io.github.forgestove.flexconfig.foundation.tree.RootConfigNode;
import io.github.forgestove.flexconfig.foundation.ui.core.UiText;
import io.github.forgestove.flexconfig.foundation.ui.factory.Keybinds;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
public class EditingSession<C, V> {
	private final ConfigHandler<C, V> handler;
	private final RootConfigNode root;
	private final C config;
	public @Nullable CategoryConfigNode keybindCategory;
	private boolean initialized;
	public EditingSession(ConfigHandler<C, V> handler) {
		this.handler = handler;
		root = handler.getConfigTree();
		config = handler.getConfig();
	}
	public ConfigHandler<C, V> handler() {
		return handler;
	}
	public RootConfigNode root() {
		return root;
	}
	public C config() {
		return config;
	}
	public void begin() {
		if (initialized) return;
		initialized = true;
		root.clearPendingLocks();
		handler.triggerKeybinds().beginSession();
		root.beginTriggerSession();
		root.resetToActive(config);
	}
	public void buildKeybindCategory() {
		var built = Keybinds.support().buildCategory(root.modId());
		if (built == null) {
			keybindCategory = null;
			return;
		}
		built.resetToActive(config);
		keybindCategory = built;
	}
	public List<CategoryConfigNode> categories() {
		var list = new ArrayList<>(root.categories());
		if (keybindCategory != null) list.add(keybindCategory);
		return list;
	}
	public boolean editable() {
		return handler.isEditable();
	}
	public boolean lockable() {
		return ConfigStore.isLockable(new FileKey(root.modId(), root.fileName()));
	}
	public @Nullable UiText validate() {
		var rootError = root.validate(config);
		if (rootError != null) return rootError;
		return keybindCategory == null ? null : keybindCategory.validate(config);
	}
	public void writeEditingToConfig() {
		root.writeEditingToConfig(config);
		if (keybindCategory != null) keybindCategory.writeEditingToConfig(config);
	}
	public @Nullable RestartType restartType() {
		return root.restartType(config);
	}
	public boolean save() {
		writeEditingToConfig();
		Keybinds.support().saveOptions();
		handler.triggerKeybinds().replace(root.collectTriggerKeybinds());
		if (!handler.save(config)) return false;
		ClientLockManager.flushPendingLocks(handler);
		handler.triggerKeybinds().beginSession();
		root.beginTriggerSession();
		return true;
	}
	public void resetAll() {
		root.resetToActive(config);
		if (keybindCategory != null) keybindCategory.resetToActive(config);
		handler.triggerKeybinds().restoreSession();
		root.assignTriggerKeybinds(handler.triggerKeybinds().all());
		root.clearPendingLocks();
	}
	public void restoreTriggerKeybinds() {
		handler.triggerKeybinds().restoreSession();
		root.assignTriggerKeybinds(handler.triggerKeybinds().all());
	}
	public boolean isActiveValue() {
		if (root.hasPendingLocks()) return false;
		if (!root.isActiveValue(config)) return false;
		if (keybindCategory != null && !keybindCategory.isActiveValue(config)) return false;
		return !root.triggerKeybindsChanged();
	}
}
