package io.github.forgestove.flexconfig.foundation.ui.model;
import io.github.forgestove.flexconfig.api.registration.ConfigHandler;
import io.github.forgestove.flexconfig.foundation.schema.ConfigSchema;
import io.github.forgestove.flexconfig.foundation.schema.ConfigValue;
import io.github.forgestove.flexconfig.foundation.ui.widget.UiDropdown;

import java.util.function.IntConsumer;
public interface RowContext {
	ConfigHandler<?, ?> handler();
	ConfigSchema schema();
	ConfigValue value(String key);
	Object config();
	String modId();
	boolean editable();
	boolean lockable();
	boolean supportsTriggerKeybinds();
	void refresh();
	void rebuildTab();
	void beginCapture(CaptureTarget target);
	void endCapture(CaptureTarget target);
	void openColorPicker(int color, boolean alpha, IntConsumer onSelected);
	void openDropdown(UiDropdown dropdown);
	void closeDropdown();
}
