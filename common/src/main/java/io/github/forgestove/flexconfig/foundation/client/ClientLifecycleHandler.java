package io.github.forgestove.flexconfig.foundation.client;
import io.github.forgestove.flexconfig.api.ConfigType;
import io.github.forgestove.flexconfig.api.FileKey;
import io.github.forgestove.flexconfig.foundation.ConfigStore;
import io.github.forgestove.flexconfig.foundation.ConfigWatchService;
import io.github.forgestove.flexconfig.foundation.client.screen.ConfigScreen;
import io.github.forgestove.flexconfig.foundation.keybind.TriggerFeedback;
import io.github.forgestove.flexconfig.platform.FlexConfigServices;
import net.minecraft.client.resources.language.I18n;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
public class ClientLifecycleHandler {
	private static final Map<FileKey, Map<String, Boolean>> PREVIOUS_STATES = new HashMap<>();
	private static final TriggerFeedback TRIGGER_FEEDBACK = new ClientTriggerFeedback();
	private static int watchTicks;
	private static String scannedLanguage;
	public static void tick() {
		checkTranslations();
		watchConfigFiles();
		if (ClientUtil.mc.screen != null) return;
		var window = ClientUtil.mc.getWindow().getWindow();
		for (var key : ConfigStore.getRegisteredFileKeys()) {
			var handler = ConfigStore.getHandler(key);
			var previousStates = PREVIOUS_STATES.computeIfAbsent(key, ignored -> new HashMap<>());
			handler.triggerKeybinds().tick(handler, MinecraftKeybinds.INSTANCE, TRIGGER_FEEDBACK, window, previousStates);
		}
	}
	private static void checkTranslations() {
		if (!FlexConfigServices.PLATFORM.isDevelopmentEnvironment()) return;
		if (!I18n.exists("menu.singleplayer")) return;
		var language = ClientUtil.mc.getLanguageManager().getSelected();
		if (!language.equals(scannedLanguage)) {
			scannedLanguage = language;
			TranslationChecker.reset();
			TranslationChecker.checkExternalSources();
		}
		TranslationChecker.checkRecorded();
	}
	private static void watchConfigFiles() {
		if (++watchTicks % ConfigWatchService.INTERVAL_TICKS != 0) return;
		var editing = ClientUtil.mc.screen instanceof ConfigScreen<?> screen ? screen.editedFiles() : Set.<FileKey>of();
		for (var key : ConfigWatchService.poll(editing, ConfigType.CLIENT, ConfigType.COMMON)) ClientLockManager.reloadAndApply(key);
	}
	public static void onLoggingOut() {
		PREVIOUS_STATES.clear();
		ClientServerConfigCache.clear();
		ClientLockManager.clear();
		ConfigStore.applyWorldRestart();
	}
}
