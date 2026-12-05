package io.github.forgestove.flexconfig.foundation.client;
import io.github.forgestove.flexconfig.api.ConfigType;
import io.github.forgestove.flexconfig.api.FileKey;
import io.github.forgestove.flexconfig.foundation.ConfigStore;

import java.util.HashSet;
import java.util.Set;
public class ClientServerConfigCache {
	private static final Set<FileKey> SYNCED = new HashSet<>();
	public static void accept(String modId, String fileName, String tomlContent) {
		var key = new FileKey(modId, fileName);
		if (!isServerConfig(key)) return;
		if (ConfigStore.getHandler(key).cast().applySynced(tomlContent)) SYNCED.add(key);
	}
	private static boolean isServerConfig(FileKey key) {
		return ConfigStore.getRegisteredFileKeys().contains(key) && ConfigStore.getHandler(key).getType() == ConfigType.SERVER;
	}
	public static void clear() {
		SYNCED.forEach(key -> ConfigStore.getHandler(key).unload());
		SYNCED.clear();
	}
}
