package io.github.forgestove.flexconfig.foundation.client.screen;
import io.github.forgestove.flexconfig.api.FileKey;
import io.github.forgestove.flexconfig.api.menu.Accent;
import io.github.forgestove.flexconfig.api.registration.ConfigHandler;
import io.github.forgestove.flexconfig.foundation.client.ClientUtil;
import io.github.forgestove.flexconfig.foundation.descriptor.ConfigRuntime;
import io.github.forgestove.flexconfig.foundation.ui.ConfigShell;
import io.github.forgestove.flexconfig.foundation.ui.core.UiText;

import java.util.Set;
public class ConfigScreen<C, V> extends MinecraftScreen {
	public final ConfigRuntime runtime;
	private final ConfigHandler<C, V> handler;
	public ConfigScreen(ConfigHandler<C, V> handler) {
		super(UiText.empty(), ClientUtil.mc.screen);
		this.handler = handler;
		runtime = handler.getRuntime();
		setView(new ConfigShell(this, handler, parent instanceof MinecraftScreen, ui));
	}
	public void refresh() {
		view().refresh();
	}
	public Set<FileKey> editedFiles() {
		return Set.of(new FileKey(handler.getModId(), handler.getFileName()));
	}
	@Override
	public Accent accent() {
		return handler.getAccent();
	}
}
