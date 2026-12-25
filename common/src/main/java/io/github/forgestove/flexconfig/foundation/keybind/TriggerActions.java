package io.github.forgestove.flexconfig.foundation.keybind;
import io.github.forgestove.flexconfig.api.registration.ConfigHandler;
import io.github.forgestove.flexconfig.foundation.FieldAccess;
import io.github.forgestove.flexconfig.foundation.schema.Option;
import org.jspecify.annotations.Nullable;
public class TriggerActions {
	public static @Nullable Runnable create(Option option, ConfigHandler<?> handler, @Nullable TriggerFeedback feedback) {
		return supports(option) ? () -> toggle(option, handler, feedback) : null;
	}
	public static boolean supports(Option option) {
		return option.valueType() == Boolean.class || option.valueType().isEnum();
	}
	public static void toggle(Option option, ConfigHandler<?> handler, @Nullable TriggerFeedback feedback) {
		if (!handler.isEditable()) return;
		var typed = handler.cast();
		var config = typed.getConfig();
		var state = handler.getState();
		var restart = option.restartType() != null;
		var oldValue = restart && state.hasPending(option.key()) ? state.pending(option.key()) : option.read(config);
		var next = nextValue(option, oldValue);
		if (next == null) return;
		var candidate = FieldAccess.deepCopy(config);
		if (candidate == null || candidate == config) return;
		option.write(candidate, next);
		if (!restart) {
			if (!typed.save(candidate)) return;
			if (feedback != null) feedback.show(option, next, typed.getModId());
			return;
		}
		var hadPending = state.hasPending(option.key());
		var previousPending = state.pending(option.key());
		state.pending(option.key(), FieldAccess.deepEquals(next, option.read(config)) ? null : next);
		if (!typed.save(candidate)) {
			state.pending(option.key(), hadPending ? previousPending : null);
			return;
		}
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
