package io.github.forgestove.flexconfig.foundation.ui.factory;
import io.github.forgestove.flexconfig.foundation.tree.CategoryConfigNode;
import io.github.forgestove.flexconfig.foundation.ui.core.UiText;
import org.jetbrains.annotations.Nullable;

import java.util.List;
public interface KeybindSupport {
	UiText displayName(EntryKeybind keybind);
	@Nullable UiText displayValue(Object value);
	EntryKeybind fromRaw(Object key);
	Object rawKey(EntryKeybind keybind);
	Object unboundRawKey();
	EntryKeybind captureKey(int keyCode);
	EntryKeybind captureMouse(int button);
	boolean isModifier(int keyCode);
	boolean isPressed(long window, EntryKeybind keybind);
	List<UiText> registeredUsages(EntryKeybind keybind);
	@Nullable CategoryConfigNode buildCategory(String modId);
	void saveOptions();
	boolean singleplayerServer();
}
