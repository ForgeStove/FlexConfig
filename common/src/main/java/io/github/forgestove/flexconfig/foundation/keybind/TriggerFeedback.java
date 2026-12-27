package io.github.forgestove.flexconfig.foundation.keybind;
import io.github.forgestove.flexconfig.foundation.schema.Option;
@FunctionalInterface
public interface TriggerFeedback {
	void show(Option option, Object value, String modId);
}
