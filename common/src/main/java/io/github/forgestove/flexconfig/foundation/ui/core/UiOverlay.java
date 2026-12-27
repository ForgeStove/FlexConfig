package io.github.forgestove.flexconfig.foundation.ui.core;
import io.github.forgestove.flexconfig.foundation.ui.UiInputEvent.Key;
import io.github.forgestove.flexconfig.foundation.ui.core.UiFocus.Target;

import java.util.List;
public interface UiOverlay {
	Space space();
	int z();
	boolean visible();
	void render(UiContext ui);
	default boolean modal() {
		return false;
	}
	default void tick(UiContext ui) {}
	default boolean mouseDown(UiContext ui, double mouseX, double mouseY, int button) {
		return false;
	}
	default void mouseUp(UiContext ui, double mouseX, double mouseY, int button) {}
	default boolean scroll(UiContext ui, double mouseX, double mouseY, double amount) {
		return false;
	}
	default boolean keyPressed(UiContext ui, Key key) {
		return false;
	}
	default boolean charTyped(UiContext ui, char codePoint) {
		return false;
	}
	default void collectFocusables(List<Target> out) {}
	default void clearInput() {}
	enum Space {
		WINDOW,
		SCREEN
	}
}
