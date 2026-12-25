package io.github.forgestove.flexconfig.foundation.ui.model;
import com.mojang.logging.LogUtils;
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
import io.github.forgestove.flexconfig.foundation.client.MinecraftKeybinds;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
public class EditingSession<C> {
	private static final Logger LOGGER = LogUtils.getLogger();
	private final ConfigHandler<C> handler;
	private final ConfigSchema schema;
	private ConfigSession session;
	private @Nullable KeybindCategory keybindCategory;
	private boolean initialized;
	public EditingSession(ConfigHandler<C> handler) {
		this.handler = handler;
		schema = handler.getSchema();
		session = new ConfigSession(schema, handler.getConfig(), handler.getState());
	}
	public ConfigHandler<C> handler() {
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
		keybindCategory = MinecraftKeybinds.INSTANCE.buildCategory(handler.getModId());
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
		var triggers = new LinkedHashMap<String, String>();
		try {
			session.preparePending();
			if (handler.supportsTriggerKeybinds()) session.collectTriggers(triggers);
			if (!handler.save(config, triggers)) return false;
		} catch (RuntimeException e) {
			LOGGER.error("Failed to save configuration '{}'", handler.getModId(), e);
			handler.resyncPending();
			return false;
		}
		postSave("flush pending locks", () -> ClientLockManager.flushPendingLocks(handler));
		if (keybindCategory != null) postSave("save keybind options", MinecraftKeybinds.INSTANCE::saveOptions);
		if (handler.supportsTriggerKeybinds()) {
			postSave("replace trigger keybinds", () -> handler.triggerKeybinds().replace(triggers));
			postSave("begin trigger keybind session", () -> handler.triggerKeybinds().beginSession());
			postSave("refresh trigger session", session::beginTriggers);
		}
		return true;
	}
	private void postSave(String action, Runnable task) {
		try {
			task.run();
		} catch (RuntimeException e) {
			LOGGER.error("Failed to {} after saving configuration '{}'", action, handler.getModId(), e);
		}
	}
	public void resetAll() {
		session.resetAll();
		if (keybindCategory != null) for (var option : keybindCategory.options().values())
			session.view(option).resetToActive();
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
			if (!session.view(option).isActiveValue()) return false;
		return !handler.supportsTriggerKeybinds() || !session.triggersChanged();
	}
	private void assignTriggers() {
		if (handler.supportsTriggerKeybinds()) session.assignTriggers(handler.triggerKeybinds().all());
	}
}
