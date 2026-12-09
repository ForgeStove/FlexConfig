package io.github.forgestove.flexconfig.foundation.client.screen;
import io.github.forgestove.flexconfig.api.menu.Accent;
import io.github.forgestove.flexconfig.api.registration.ConfigHandler;
import io.github.forgestove.flexconfig.foundation.client.ClientUtil;
import io.github.forgestove.flexconfig.foundation.ui.ConfigFileView;
import io.github.forgestove.flexconfig.foundation.ui.core.UiText;

import java.util.List;
public class ConfigFileScreen extends MinecraftScreen {
	private final List<ConfigHandler<?, ?>> handlers;
	public ConfigFileScreen(String modId, List<ConfigHandler<?, ?>> handlers) {
		super(UiText.from(ClientUtil.modName(modId)), ClientUtil.mc.screen);
		this.handlers = handlers;
		setView(new ConfigFileView(this, ui, uiTitle(), modId, handlers, parent instanceof MinecraftScreen));
	}
	@Override
	public Accent accent() {
		return handlers.isEmpty() ? Accent.DEFAULT : handlers.get(0).getAccent();
	}
}
