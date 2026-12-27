package io.github.forgestove.flexconfig.foundation.keybind;
import com.mojang.blaze3d.platform.Window;
@FunctionalInterface
public interface KeybindPress {
	boolean isPressed(Window window, EntryKeybind keybind);
}
