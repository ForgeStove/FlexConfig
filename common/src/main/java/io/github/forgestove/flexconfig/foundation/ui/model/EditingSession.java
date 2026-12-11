package io.github.forgestove.flexconfig.foundation.ui.model;
import io.github.forgestove.flexconfig.api.FileKey;
import io.github.forgestove.flexconfig.api.RestartType;
import io.github.forgestove.flexconfig.api.registration.ConfigHandler;
import io.github.forgestove.flexconfig.foundation.ConfigStore;
import io.github.forgestove.flexconfig.foundation.ConfigText;
import io.github.forgestove.flexconfig.foundation.client.ClientLockManager;
import io.github.forgestove.flexconfig.foundation.schema.ConfigSchema;
import io.github.forgestove.flexconfig.foundation.schema.ConfigSession;
import io.github.forgestove.flexconfig.foundation.schema.ConfigValue;
import io.github.forgestove.flexconfig.foundation.schema.Group;
import io.github.forgestove.flexconfig.foundation.schema.KeybindCategory;
import io.github.forgestove.flexconfig.foundation.ui.factory.Keybinds;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
public class EditingSession<C, V> {
	private final ConfigHandler<C, V> handler;
	private final ConfigSchema schema;
	private ConfigSession session;
	private @Nullable KeybindCategory keybindCategory;
	private boolean initialized;
	public EditingSession(ConfigHandler<C, V> handler) {
		this.handler = handler;
		schema = handler.getSchema();
		session = new ConfigSession(schema, handler.getConfig(), handler.getState());
	}
	public ConfigHandler<C, V> handler() {
		return handler;
	}
	public ConfigSchema schema() {
		return schema;
	}
	public void reload() {
		session = new ConfigSession(schema, handler.getConfig(), handler.getState());
		assignTriggers();
	}
	public C config() {
		return handler.getConfig();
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
		handler.getState().clearPendingLocks();
		if (handler.supportsTriggerKeybinds()) handler.triggerKeybinds().beginSession();
		assignTriggers();
	}
	public void buildKeybindCategory() {
		if (!handler.supportsTriggerKeybinds()) return;
		keybindCategory = Keybinds.support().buildCategory(handler.getModId());
	}
	public List<Group> categories() {
		var list = new ArrayList<>(schema.groups());
		if (keybindCategory != null) list.add(keybindCategory.group());
		return list;
	}
	public @Nullable ConfigValue value(String key) {
		if (keybindCategory != null) {
			var option = keybindCategory.options().get(key);
			if (option != null) return session.view(option);
		}
		var option = schema.option(key);
		return option == null ? null : session.view(option);
	}
	public boolean editable() {
		return handler.isEditable();
	}
	public boolean lockable() {
		return ConfigStore.isLockable(new FileKey(handler.getModId(), handler.getFileName()));
	}
	public boolean supportsTriggerKeybinds() {
		return handler.supportsTriggerKeybinds();
	}
	public @Nullable ConfigText validate() {
		return session.validateAll();
	}
	public @Nullable RestartType restartType() {
		return session.restartTypeAll();
	}
	@SuppressWarnings("unchecked")
	public boolean save() {
		var config = (C) session.draft();
		session.preparePending();
		if (keybindCategory != null) Keybinds.support().saveOptions();
		if (handler.supportsTriggerKeybinds()) {
			var triggers = new LinkedHashMap<String, String>();
			session.collectTriggers(triggers);
			handler.triggerKeybinds().replace(triggers);
		}
		if (!handler.save(config)) return false;
		ClientLockManager.flushPendingLocks(handler);
		if (handler.supportsTriggerKeybinds()) {
			handler.triggerKeybinds().beginSession();
			session.beginTriggers();
		}
		return true;
	}
	public void resetAll() {
		session.resetAll();
		if (keybindCategory != null) for (var option : keybindCategory.options().values())
			session.view(option).resetToActive(handler.getConfig());
		handler.getState().clearPendingLocks();
		if (handler.supportsTriggerKeybinds()) handler.triggerKeybinds().restoreSession();
		assignTriggers();
	}
	public void restoreTriggerKeybinds() {
		if (!handler.supportsTriggerKeybinds()) return;
		handler.triggerKeybinds().restoreSession();
		assignTriggers();
	}
	public boolean isActiveValue() {
		if (handler.getState().hasPendingLocks()) return false;
		if (!session.isActiveAll()) return false;
		if (keybindCategory != null) for (var option : keybindCategory.options().values())
			if (!session.view(option).isActiveValue(handler.getConfig())) return false;
		return !handler.supportsTriggerKeybinds() || !session.triggersChanged();
	}
	private void assignTriggers() {
		if (handler.supportsTriggerKeybinds()) session.assignTriggers(handler.triggerKeybinds().all());
	}
}
