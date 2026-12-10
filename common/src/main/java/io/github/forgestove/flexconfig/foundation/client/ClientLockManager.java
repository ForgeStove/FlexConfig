package io.github.forgestove.flexconfig.foundation.client;
import com.mojang.logging.LogUtils;
import io.github.forgestove.flexconfig.api.FileKey;
import io.github.forgestove.flexconfig.api.registration.ConfigHandler;
import io.github.forgestove.flexconfig.foundation.ConfigStore;
import io.github.forgestove.flexconfig.foundation.LockValueCodec;
import io.github.forgestove.flexconfig.foundation.network.ConfigLockPayload;
import io.github.forgestove.flexconfig.foundation.toml.TomlParser;
import io.github.forgestove.flexconfig.foundation.toml.TomlTable;
import io.github.forgestove.flexconfig.platform.FlexConfigServices;
import org.slf4j.Logger;

import java.util.HashSet;
import java.util.Set;
public class ClientLockManager {
	private static final Logger LOGGER = LogUtils.getLogger();
	private static boolean receivedSync = false;
	public static void setLocks(String modId, String fileName, String tomlContent) {
		if (ClientUtil.mc.getConnection() == null && !ClientUtil.mc.isSingleplayer()) return;
		var key = new FileKey(modId, fileName);
		if (!ConfigStore.isLockable(key)) return;
		receivedSync = true;
		TomlTable tomlConfig;
		try {
			tomlConfig = TomlParser.parse(tomlContent);
		} catch (Exception e) {
			LOGGER.error(e.getMessage());
			return;
		}
		var newLocks = new HashSet<String>();
		collectPaths(tomlConfig, "", newLocks);
		var handler = ConfigStore.getHandler(key).cast();
		var schema = handler.getSchema();
		var config = handler.getConfig();
		Object instance = null;
		try {
			instance = handler.getSerializer().deserializeFrom(tomlContent);
		} catch (Exception e) {
			LOGGER.error(e.getMessage());
		}
		for (var option : schema.options()) {
			var lock = handler.getState().lock(option.key());
			if (!lock.isLocked() || newLocks.contains(option.path())) continue;
			if (lock.hasOriginal()) option.write(config, lock.original());
			lock.unlock();
		}
		for (var path : newLocks) {
			var option = schema.byPath(path);
			if (option == null) continue;
			var lock = handler.getState().lock(option.key());
			if (lock.beginLock()) lock.captureOriginal(option.read(config));
			if (instance == null) continue;
			var value = option.read(instance);
			if (value == null) continue;
			lock.setValue(value);
			option.write(config, value);
		}
	}
	public static void reapply(FileKey key) {
		var handler = ConfigStore.getHandler(key).cast();
		var config = handler.getConfig();
		for (var option : handler.getSchema().options()) {
			var lock = handler.getState().lock(option.key());
			if (lock.isLocked() && lock.value() != null) option.write(config, lock.value());
		}
	}
	public static void flushPendingLocks(ConfigHandler<?, ?> handler) {
		var config = handler.getConfig();
		var player = ClientUtil.mc.player;
		var file = new FileKey(handler.getModId(), handler.getFileName());
		var lockable = player != null && ConfigStore.isLockable(file);
		for (var option : handler.getSchema().options()) {
			var lock = handler.getState().lock(option.key());
			if (!lock.hasPending()) continue;
			if (lockable) {
				var active = option.read(config);
				var value = lock.pendingLocked() && active != null ? LockValueCodec.format(option, active) : "";
				FlexConfigServices.NETWORK.sendToServer(new ConfigLockPayload(file.modId(), file.fileName(), option.path(), value));
			}
			lock.clearPending();
		}
	}
	public static boolean hasReceivedSync() {
		return receivedSync;
	}
	public static void clear() {
		for (var key : ConfigStore.getRegisteredFileKeys()) {
			ConfigStore.getHandler(key).cast().getState().clearLocks();
			ConfigStore.resetToSaved(key);
		}
		receivedSync = false;
	}
	private static void collectPaths(TomlTable config, String prefix, Set<String> result) {
		config.entrySet().forEach(entry -> {
			var key = entry.getKey();
			var value = entry.getValue();
			var path = prefix.isEmpty() ? key : prefix + "." + key;
			if (value instanceof TomlTable sub) collectPaths(sub, path, result);
			else result.add(path);
		});
	}
}
