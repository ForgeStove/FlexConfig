package io.github.forgestove.flexconfig.foundation.client.screen;
import io.github.forgestove.flexconfig.api.FileKey;
import io.github.forgestove.flexconfig.api.menu.Accent;
import io.github.forgestove.flexconfig.api.registration.ConfigHandler;
import io.github.forgestove.flexconfig.foundation.client.ClientUtil;
import io.github.forgestove.flexconfig.foundation.tree.RootConfigNode;
import io.github.forgestove.flexconfig.foundation.ui.ConfigShell;
import io.github.forgestove.flexconfig.foundation.ui.core.UiText;

import java.util.Set;
public class ConfigScreen<C, V> extends MinecraftScreen {
	public final RootConfigNode root;
	private final ConfigHandler<C, V> handler;
	public ConfigScreen(ConfigHandler<C, V> handler) {
		super(UiText.from(handler.getConfigTree().getTitle()), ClientUtil.mc.screen);
		this.handler = handler;
		root = handler.getConfigTree();
		setView(new ConfigShell(this, handler, parent instanceof MinecraftScreen, ui));
	}
	public void refresh() {
		view().refresh();
	}
	public Set<FileKey> editedFiles() {
		return Set.of(new FileKey(root.modId(), root.fileName()));
	}
	@Override
	public Accent accent() {
		return handler.getAccent();
	}
}
