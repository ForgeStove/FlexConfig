package io.github.forgestove.flexconfig.foundation.ui.core;
import io.github.forgestove.flexconfig.foundation.ui.UiInputEvent.MouseDown;
import io.github.forgestove.flexconfig.foundation.ui.UiInputEvent.MouseDrag;
import io.github.forgestove.flexconfig.foundation.ui.UiInputEvent.MouseUp;
public interface UiPointerTarget {
	boolean mouseClicked(UiContext ctx, MouseDown event);
	/** 记录按下时的位置，释放时用来判断鼠标是否还在原处。 */
	default void markPressed() {}
	default boolean mouseDragged(UiContext ctx, MouseDrag event) {
		return false;
	}
	default boolean mouseReleased(UiContext ctx, MouseUp event) {
		return false;
	}
}
