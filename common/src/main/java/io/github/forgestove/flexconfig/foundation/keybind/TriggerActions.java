package io.github.forgestove.flexconfig.foundation.keybind;
import io.github.forgestove.flexconfig.api.registration.ConfigHandler;
import io.github.forgestove.flexconfig.foundation.schema.Option;
import org.jetbrains.annotations.Nullable;
public class TriggerActions {
	public static @Nullable Runnable create(Option option, ConfigHandler<?, ?> handler, @Nullable TriggerFeedback feedback) {
		return supports(option) ? () -> toggle(option, handler, feedback) : null;
	}
	public static boolean supports(Option option) {
		return option.valueType() == Boolean.class || option.valueType().isEnum();
	}
	public static void toggle(Option option, ConfigHandler<?, ?> handler, @Nullable TriggerFeedback feedback) {
		if (!handler.isEditable()) return;
		var typed = handler.cast();
		var config = typed.getConfig();
		var oldValue = option.read(config);
		var next = nextValue(option, oldValue);
		if (next == null) return;
		option.write(config, next);
		var callback = option.changeCallback();
		if (callback != null) callback.onChange(oldValue, next);
		typed.save(config);
		if (feedback != null) feedback.show(option, next, typed.getModId());
	}
	private static @Nullable Object nextValue(Option option, @Nullable Object current) {
		var type = option.valueType();
		if (type == Boolean.class) return !Boolean.TRUE.equals(current);
		var constants = type.getEnumConstants();
		if (constants == null || constants.length == 0) return null;
		var ordinal = current instanceof Enum<?> value ? value.ordinal() : -1;
		return constants[(ordinal + 1) % constants.length];
	}
}
