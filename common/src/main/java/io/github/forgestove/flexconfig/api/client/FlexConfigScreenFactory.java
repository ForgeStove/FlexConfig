package io.github.forgestove.flexconfig.api.client;
import io.github.forgestove.flexconfig.api.ConfigType;
import io.github.forgestove.flexconfig.api.registration.ConfigHandler;
import io.github.forgestove.flexconfig.api.registration.ConfigRegistry;
import io.github.forgestove.flexconfig.foundation.ConfigStore;
import io.github.forgestove.flexconfig.foundation.client.ClientUtil;
import io.github.forgestove.flexconfig.foundation.client.screen.ConfigFileScreen;
import io.github.forgestove.flexconfig.foundation.client.screen.ConfigScreen;
import io.github.forgestove.flexconfig.platform.FlexConfigClientServices;
import net.minecraft.client.gui.screens.Screen;
import org.jspecify.annotations.NonNull;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
public class FlexConfigScreenFactory {
	private static final Set<String> REGISTERED_MODS = ConcurrentHashMap.newKeySet();
	private static volatile long scannedVersion = -1L;
	/** 为当前已注册的所有 modId 登记屏幕工厂；注册集未变化时直接返回。 */
	public static void registerRegisteredScreens() {
		var version = ConfigStore.getRegistrationVersion();
		if (version == scannedVersion) return;
		ConfigStore.getRegisteredFileKeys().forEach(key -> ensureRegistered(key.modId()));
		scannedVersion = version;
	}
	private static void ensureRegistered(String modId) {
		if (!REGISTERED_MODS.add(modId)) return;
		FlexConfigClientServices.CLIENT_UI.registerConfigScreen(modId, () -> createConfigScreen(modId));
	}
	public static @NonNull Screen createConfigScreen(String modId) {
		ensureRegistered(modId);
		var handlers = ConfigRegistry.getHandlers(modId);
		if (handlers.size() == 1 && available(handlers.getFirst())) return new ConfigScreen<>(handlers.getFirst());
		return new ConfigFileScreen(modId, handlers);
	}
	public static boolean available(@NonNull ConfigHandler<?> handler) {
		return handler.getType() != ConfigType.SERVER || ClientUtil.mc.level != null;
	}
}
