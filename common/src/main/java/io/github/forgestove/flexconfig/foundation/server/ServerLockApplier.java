package io.github.forgestove.flexconfig.foundation.server;
import com.mojang.logging.LogUtils;
import io.github.forgestove.flexconfig.api.FileKey;
import io.github.forgestove.flexconfig.api.registration.ConfigHandler;
import io.github.forgestove.flexconfig.foundation.ConfigChangeDispatcher;
import io.github.forgestove.flexconfig.foundation.ConfigStore;
import io.github.forgestove.flexconfig.foundation.FieldAccess;
import io.github.forgestove.flexconfig.foundation.network.ConfigNetwork;
import org.slf4j.Logger;

import java.util.HashMap;
import java.util.Map;
public class ServerLockApplier {
	private static final Logger LOGGER = LogUtils.getLogger();
	public static void applyAll(FileKey key, ServerConfigLockStore store) {
		if (!ConfigStore.getRegisteredFileKeys().contains(key)) return;
		var handler = ConfigStore.getHandler(key).cast();
		handler.reloadAndApply(lockedValues(handler, key, store));
	}
	private static Map<String, Object> lockedValues(ConfigHandler<?> handler, FileKey key, ServerConfigLockStore store) {
		if (!ConfigStore.isLockable(key)) return Map.of();
		var paths = store.lockedPaths();
		if (paths.isEmpty()) return Map.of();
		Object locked;
		try {
			locked = handler.getSerializer().deserializeFrom(store.toTomlString());
		} catch (Exception e) {
			LOGGER.error("Failed to apply config locks for '{}'", key, e);
			return Map.of();
		}
		var schema = handler.getSchema();
		Map<String, Object> values = new HashMap<>();
		for (var path : paths) {
			var option = schema.byPath(path);
			if (option == null) continue;
			var value = option.read(locked);
			if (value == null) continue;
			values.put(option.key(), FieldAccess.deepCopy(value));
		}
		return values;
	}
	private static void apply(FileKey key, ServerConfigLockStore store) {
		if (!ConfigStore.isLockable(key)) return;
		var paths = store.lockedPaths();
		if (paths.isEmpty()) return;
		var handler = ConfigStore.getHandler(key).cast();
		Object locked;
		try {
			locked = handler.getSerializer().deserializeFrom(store.toTomlString());
		} catch (Exception e) {
			LOGGER.error("Failed to apply config locks for '{}'", key, e);
			return;
		}
		var schema = handler.getSchema();
		ConfigChangeDispatcher.begin();
		try {
			for (var path : paths) {
				var option = schema.byPath(path);
				if (option == null) continue;
				var value = option.read(locked);
				if (value == null) continue;
				handler.writeActive(option, value);
			}
		} finally {
			ConfigChangeDispatcher.end();
		}
	}
	@SuppressWarnings("unused")
	public static void reapply(FileKey key) {
		var store = ConfigNetwork.getLockStore(key);
		if (store == null) return;
		apply(key, store);
	}
	/** 从磁盘重新加载配置，并把当前锁定值合并进最终活跃值，每个选项只通知一次。 */
	public static void reloadAndApply(FileKey key) {
		var store = ConfigNetwork.getLockStore(key);
		if (store == null) {
			if (ConfigStore.getRegisteredFileKeys().contains(key)) ConfigStore.getHandler(key).reloadAndCopy();
			return;
		}
		applyAll(key, store);
	}
}
