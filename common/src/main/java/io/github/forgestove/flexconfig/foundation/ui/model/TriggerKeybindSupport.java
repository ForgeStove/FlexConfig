package io.github.forgestove.flexconfig.foundation.ui.model;
import io.github.forgestove.flexconfig.foundation.client.ClientTriggerActions;
import io.github.forgestove.flexconfig.foundation.tree.ConfigPathNode;
import io.github.forgestove.flexconfig.foundation.tree.ValueConfigNode;
import io.github.forgestove.flexconfig.foundation.ui.factory.EntryKeybind;
import io.github.forgestove.flexconfig.foundation.ui.factory.Keybinds;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

import java.util.Objects;
public class TriggerKeybindSupport implements CaptureTarget {
	private final ValueConfigNode node;
	private final RowContext ctx;
	private final @Nullable String initialSerialized;
	private boolean capturing;
	public TriggerKeybindSupport(ValueConfigNode node, RowContext ctx) {
		this.node = node;
		this.ctx = ctx;
		initialSerialized = ctx.handler().getTriggerKeybind(node.getPath());
	}
	public void register(Runnable valueChanger) {
		var handler = ctx.handler();
		var path = node.getPath();
		var serialized = handler.getTriggerKeybind(path);
		// 列表元素直接读写生效配置，避免写进编辑缓存后无法保存
		var pathAction = elementAction();
		handler.setTriggerKeybind(
			path, serialized, () -> {
				if (!ClientTriggerActions.canTrigger(handler, node)) return;
				if (pathAction != null) {
					pathAction.run();
					return;
				}
				valueChanger.run();
				writeEditing();
				ctx.saveByKeybind();
			}
		);
	}
	private @Nullable Runnable elementAction() {
		if (!node.isElement()) return null;
		var handler = ctx.handler();
		var pathNode = ConfigPathNode.create(handler.getConfigClass(), handler.getModId(), node.getPath());
		return pathNode == null ? null : ClientTriggerActions.create(handler, pathNode);
	}
	private void writeEditing() {
		node.writeEditingToConfig(ctx.config());
	}
	public boolean capturing() {
		return capturing;
	}
	public void beginCapture() {
		capturing = true;
		ctx.beginCapture(this);
		ctx.refresh();
	}
	private void finishCapture() {
		capturing = false;
		ctx.endCapture(this);
		ctx.refresh();
	}
	public EntryKeybind current() {
		var serialized = ctx.handler().getTriggerKeybind(node.getPath());
		return serialized != null ? EntryKeybind.deserialize(serialized) : EntryKeybind.UNBOUND;
	}
	public @Nullable String serialized() {
		return ctx.handler().getTriggerKeybind(node.getPath());
	}
	public boolean changed() {
		return !Objects.equals(serialized(), initialSerialized);
	}
	@Override
	public boolean captureKey(int keyCode) {
		if (!capturing) return false;
		if (Keybinds.support().isModifier(keyCode)) return true;
		var handler = ctx.handler();
		if (keyCode == GLFW.GLFW_KEY_ESCAPE) handler.setTriggerKeybind(node.getPath(), null, null);
		else handler.setTriggerKeybind(node.getPath(), Keybinds.support().captureKey(keyCode).serialize(), null);
		finishCapture();
		return true;
	}
	@Override
	public void captureMouse(int button) {
		if (!capturing) return;
		ctx.handler().setTriggerKeybind(node.getPath(), Keybinds.support().captureMouse(button).serialize(), null);
		finishCapture();
	}
	public void resetToDefault() {
		ctx.handler().setTriggerKeybind(node.getPath(), null, null);
	}
	public void resetToActive() {
		ctx.handler().setTriggerKeybind(node.getPath(), initialSerialized, null);
	}
}
