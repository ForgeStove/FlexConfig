package io.github.forgestove.flexconfig.foundation.ui.widget;
import io.github.forgestove.flexconfig.foundation.ui.UiInputEvent.Key;
import io.github.forgestove.flexconfig.foundation.ui.core.UiBounds;
import io.github.forgestove.flexconfig.foundation.ui.core.UiContext;
import io.github.forgestove.flexconfig.foundation.ui.core.UiFocus.Target;
import io.github.forgestove.flexconfig.foundation.ui.core.UiOverlay;
import org.jetbrains.annotations.Nullable;

import java.util.List;
public class UiPopupHost implements UiOverlay {
	private static final int Z = 200;
	private @Nullable UiDropdown openDropdown;
	private @Nullable UiDropdown fadingDropdown;
	private @Nullable UiPopup openMenu;
	private @Nullable UiPopup fadingMenu;
	public @Nullable UiPopup active() {
		return openMenu != null ? openMenu : openDropdown;
	}
	public @Nullable UiDropdown openDropdown() {
		return openDropdown;
	}
	public void open(UiPopup popup) {
		close();
		openMenu = popup;
	}
	public void open(UiDropdown dropdown, UiBounds viewport) {
		if (openDropdown == dropdown) {
			close();
			return;
		}
		close();
		dropdown.setViewport(viewport);
		dropdown.setOpen(true);
		openDropdown = dropdown;
	}
	public void close() {
		if (openDropdown != null) {
			openDropdown.beginClose();
			fadingDropdown = openDropdown;
		}
		if (openMenu != null) {
			openMenu.close();
			fadingMenu = openMenu;
		}
		openDropdown = null;
		openMenu = null;
	}
	public void clear() {
		openDropdown = null;
		fadingDropdown = null;
		openMenu = null;
		fadingMenu = null;
	}
	@Override
	public Space space() {
		return Space.WINDOW;
	}
	@Override
	public int z() {
		return Z;
	}
	@Override
	public boolean visible() {
		return openMenu != null || openDropdown != null || fadingMenu != null || fadingDropdown != null;
	}
	@Override
	public boolean mouseDown(UiContext ui, double mouseX, double mouseY, int button) {
		var popup = active();
		if (popup == null) return false;
		if (button == 1) {
			close();
			return false;
		}
		if (button != 0) return false;
		if (popup.isOverPopup(mouseX, mouseY)) return popup.popupMouseClicked(ui, mouseX, mouseY, button);
		var onCell = openDropdown != null && openDropdown.bounds().contains(mouseX, mouseY);
		close();
		return onCell;
	}
	@Override
	public void mouseUp(UiContext ui, double mouseX, double mouseY, int button) {
		var popup = active();
		if (popup != null) popup.popupMouseReleased(ui, mouseX, mouseY, button);
	}
	@Override
	public boolean scroll(UiContext ui, double mouseX, double mouseY, double amount) {
		var popup = active();
		return popup != null && popup.isOverPopup(mouseX, mouseY) && popup.popupMouseScrolled(amount);
	}
	@Override
	public boolean keyPressed(UiContext ui, Key key) {
		var popup = active();
		return popup != null && popup.popupKeyPressed(ui, key);
	}
	@Override
	public boolean charTyped(UiContext ui, char codePoint) {
		var popup = active();
		return popup != null && popup.popupCharTyped(ui, codePoint);
	}
	@Override
	public void collectFocusables(List<Target> out) {
		if (openDropdown != null) out.add(openDropdown.filterField());
	}
	@Override
	public void render(UiContext ui) {
		if (openMenu != null && openMenu.closing()) {
			fadingMenu = openMenu;
			openMenu = null;
		}
		var popup = active();
		if (popup != null) popup.renderPopup(ui);
		if (fadingMenu != null) {
			fadingMenu.renderPopup(ui);
			if (!fadingMenu.closing()) fadingMenu = null;
		}
		if (fadingDropdown != null) {
			fadingDropdown.renderPopup(ui);
			if (!fadingDropdown.closing()) fadingDropdown = null;
		}
	}
}
