package io.github.forgestove.flexconfig.foundation.client;
import io.github.forgestove.flexconfig.api.ConfigType;
import io.github.forgestove.flexconfig.api.FileKey;
import io.github.forgestove.flexconfig.foundation.ConfigStore;
import io.github.forgestove.flexconfig.foundation.ConfigWatchService;
import io.github.forgestove.flexconfig.foundation.client.screen.ConfigScreen;
import io.github.forgestove.flexconfig.foundation.keybind.TriggerFeedback;
import io.github.forgestove.flexconfig.foundation.ui.factory.Keybinds;
import io.github.forgestove.flexconfig.platform.FlexConfigServices;
import net.minecraft.client.resources.language.I18n;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
public class ClientLifecycleHandler {
	private static final Map<String, Boolean> PREVIOUS_STATES = new HashMap<>();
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
			handler.triggerKeybinds().tick(handler, Keybinds.support(), TRIGGER_FEEDBACK, window, PREVIOUS_STATES);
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
		var editing = ClientUtil.mc.screen instanceof ConfigScreen<?, ?> screen ? screen.editedFiles() : Set.<FileKey>of();
		for (var key : ConfigWatchService.poll(editing, ConfigType.CLIENT, ConfigType.COMMON)) {
			ConfigStore.getHandler(key).reloadAndCopy();
			ClientLockManager.reapply(key);
		}
	}
	public static void onLoggingOut() {
		ClientServerConfigCache.clear();
		ClientLockManager.clear();
		ConfigStore.applyWorldRestart();
	}
}
