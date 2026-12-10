package io.github.forgestove.flexconfig.foundation.keybind;
import io.github.forgestove.flexconfig.foundation.tree.ValueConfigNode;
@FunctionalInterface
public interface TriggerFeedback {
	void show(ValueConfigNode node, Object value, String modId);
}
