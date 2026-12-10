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
		var runtime = handler.getRuntime();
		var config = handler.getConfig();
		Object instance = null;
		try {
			instance = handler.getSerializer().deserializeFrom(tomlContent);
		} catch (Exception e) {
			LOGGER.error(e.getMessage());
		}
		for (var node : runtime.bindings())
			if (node.isLocked() && !newLocks.contains(node.getPath())) {
				node.applyUnlock(config);
				node.resetToActive(config);
			}
		for (var path : newLocks) {
			var node = runtime.bindingByPath(path);
			if (node == null) continue;
			node.applyLock(config, instance == null ? null : node.getActiveValue(instance));
			node.resetToActive(config);
		}
	}
	public static void reapply(FileKey key) {
		var handler = ConfigStore.getHandler(key).cast();
		var runtime = handler.getRuntime();
		var config = handler.getConfig();
		for (var node : runtime.bindings())
			if (node.isLocked()) {
				node.reapplyLocked(config);
				node.resetToActive(config);
			}
	}
	public static void flushPendingLocks(ConfigHandler<?, ?> handler) {
		var runtime = handler.getRuntime();
		var config = handler.getConfig();
		var player = ClientUtil.mc.player;
		var file = new FileKey(handler.getModId(), handler.getFileName());
		var lockable = player != null && ConfigStore.isLockable(file);
		for (var node : runtime.bindings()) {
			if (!node.hasPendingLock()) continue;
			if (lockable) {
				var active = node.getActiveValue(config);
				var value = node.pendingLocked() && active != null ? LockValueCodec.format(node, active) : "";
				FlexConfigServices.NETWORK.sendToServer(new ConfigLockPayload(file.modId(), file.fileName(), node.getPath(), value));
			}
			node.clearPendingLock();
		}
	}
	public static boolean hasReceivedSync() {
		return receivedSync;
	}
	public static void clear() {
		for (var key : ConfigStore.getRegisteredFileKeys()) {
			ConfigStore.getHandler(key).cast().getRuntime().clearLocks();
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
