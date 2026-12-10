package io.github.forgestove.flexconfig.foundation.keybind;
import io.github.forgestove.flexconfig.api.registration.ConfigHandler;
import io.github.forgestove.flexconfig.foundation.tree.ValueConfigNode;
import org.jetbrains.annotations.Nullable;
public class TriggerActions {
	public static @Nullable Runnable create(ValueConfigNode node, ConfigHandler<?, ?> handler, @Nullable TriggerFeedback feedback) {
		return supports(node) ? () -> toggle(node, handler, feedback) : null;
	}
	public static boolean supports(ValueConfigNode node) {
		return node.getValueType() == Boolean.class || node.getValueType().isEnum();
	}
	public static void toggle(ValueConfigNode node, ConfigHandler<?, ?> handler, @Nullable TriggerFeedback feedback) {
		if (!handler.isEditable()) return;
		var typed = handler.cast();
		var config = typed.getConfig();
		var next = nextValue(node, config);
		if (next == null) return;
		node.setEditingValue(next);
		node.writeEditingToConfig(config);
		typed.save(config);
		if (feedback != null) feedback.show(node, next, typed.getModId());
	}
	private static @Nullable Object nextValue(ValueConfigNode node, Object config) {
		var type = node.getValueType();
		var current = node.getActiveValue(config);
		if (type == Boolean.class) return !Boolean.TRUE.equals(current);
		var constants = type.getEnumConstants();
		if (constants == null || constants.length == 0) return null;
		var ordinal = current instanceof Enum<?> value ? value.ordinal() : -1;
		return constants[(ordinal + 1) % constants.length];
	}
}
