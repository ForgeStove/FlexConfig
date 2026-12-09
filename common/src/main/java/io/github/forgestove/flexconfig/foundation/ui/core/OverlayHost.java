package io.github.forgestove.flexconfig.foundation.ui.core;
import io.github.forgestove.flexconfig.foundation.ui.UiInputEvent.Key;
import io.github.forgestove.flexconfig.foundation.ui.core.UiFocus.Target;
import io.github.forgestove.flexconfig.foundation.ui.core.UiOverlay.Space;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
public class OverlayHost {
	private final List<UiOverlay> overlays = new ArrayList<>();
	private @Nullable UiOverlay pressed;
	public OverlayHost add(UiOverlay overlay) {
		overlays.add(overlay);
		overlays.sort(Comparator.comparingInt(UiOverlay::z));
		return this;
	}
	public void tick(UiContext ui) {
		for (var overlay : overlays) if (overlay.visible()) overlay.tick(ui);
	}
	public void render(UiContext ui, Space space) {
		for (var overlay : overlays) {
			if (!overlay.visible() || overlay.space() != space) continue;
			var z = overlay.z();
			if (z != 0) ui.painter.pushZ(z);
			overlay.render(ui);
			if (z != 0) ui.painter.popZ();
		}
	}
	public boolean mouseDown(UiContext ui, double mouseX, double mouseY, int button) {
		pressed = null;
		for (var i = overlays.size() - 1; i >= 0; i--) {
			var overlay = overlays.get(i);
			if (!overlay.visible()) continue;
			var handled = overlay.mouseDown(ui, mouseX, mouseY, button);
			if (!handled && !overlay.modal()) continue;
			pressed = overlay;
			return true;
		}
		return false;
	}
	public boolean mouseUp(UiContext ui, double mouseX, double mouseY, int button) {
		var owner = pressed;
		pressed = null;
		if (owner == null) return false;
		owner.mouseUp(ui, mouseX, mouseY, button);
		return true;
	}
	public boolean scroll(UiContext ui, double mouseX, double mouseY, double amount) {
		for (var i = overlays.size() - 1; i >= 0; i--) {
			var overlay = overlays.get(i);
			if (!overlay.visible()) continue;
			if (overlay.scroll(ui, mouseX, mouseY, amount) || overlay.modal()) return true;
		}
		return false;
	}
	public boolean keyPressed(UiContext ui, Key key) {
		for (var i = overlays.size() - 1; i >= 0; i--) {
			var overlay = overlays.get(i);
			if (!overlay.visible()) continue;
			if (overlay.keyPressed(ui, key) || overlay.modal()) return true;
		}
		return false;
	}
	public boolean charTyped(UiContext ui, char codePoint) {
		for (var i = overlays.size() - 1; i >= 0; i--) {
			var overlay = overlays.get(i);
			if (!overlay.visible()) continue;
			if (overlay.charTyped(ui, codePoint) || overlay.modal()) return true;
		}
		return false;
	}
	public boolean capturesPointer() {
		return pressed != null;
	}
	public void collectFocusables(List<Target> out) {
		for (var overlay : overlays) if (overlay.visible()) overlay.collectFocusables(out);
	}
	public void clearInput() {
		pressed = null;
		for (var overlay : overlays) overlay.clearInput();
	}
}
