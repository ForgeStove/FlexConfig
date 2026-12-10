package io.github.forgestove.flexconfig.foundation.keybind;
@FunctionalInterface
public interface KeybindPress {
	boolean isPressed(long window, EntryKeybind keybind);
}
