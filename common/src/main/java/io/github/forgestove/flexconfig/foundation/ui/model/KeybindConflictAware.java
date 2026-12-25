package io.github.forgestove.flexconfig.foundation.ui.model;
import io.github.forgestove.flexconfig.foundation.keybind.EntryKeybind;
import io.github.forgestove.flexconfig.foundation.ui.core.UiText;
import io.github.forgestove.flexconfig.foundation.ui.factory.KeybindState;

import java.util.List;
public interface KeybindConflictAware {
	EntryKeybind keybind();
	UiText displayTitle();
	void applyConflict(KeybindState state, List<UiText> usages);
}
