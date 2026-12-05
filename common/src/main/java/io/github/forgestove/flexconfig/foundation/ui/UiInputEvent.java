package io.github.forgestove.flexconfig.foundation.ui;
public sealed interface UiInputEvent {
	record MouseDown(double x, double y, int button) implements UiInputEvent {}
	record MouseUp(double x, double y, int button) implements UiInputEvent {}
	record MouseDrag(double x, double y, int button, double dragX, double dragY) implements UiInputEvent {}
	record Scroll(double x, double y, double scrollX, double scrollY) implements UiInputEvent {}
	record Key(int keyCode, int scanCode, int modifiers) implements UiInputEvent {}
	record Char(char codePoint, int modifiers) implements UiInputEvent {}
}
