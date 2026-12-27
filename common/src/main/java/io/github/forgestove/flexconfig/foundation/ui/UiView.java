package io.github.forgestove.flexconfig.foundation.ui;
public interface UiView {
	default void init() {}
	default void resize() {}
	void frame();
	boolean input(UiInputEvent event);
	void onClose();
	default void onRemoved() {}
	default void refresh() {}
	default boolean showTooltip() {
		return true;
	}
}
