package io.github.forgestove.flexconfig.foundation;
import com.mojang.logging.LogUtils;
import io.github.forgestove.flexconfig.api.annotation.Range;
import io.github.forgestove.flexconfig.foundation.FieldRange.Allowed;
import io.github.forgestove.flexconfig.foundation.FieldRange.Interval;
import io.github.forgestove.flexconfig.foundation.tree.ValueConfigNode.SliderRange;
import io.github.forgestove.flexconfig.foundation.tree.ValueConfigNode.ValueValidator;
import io.github.forgestove.flexconfig.foundation.ui.core.UiText;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

import java.lang.reflect.Field;
public class FieldValidators {
	private static final Logger LOGGER = LogUtils.getLogger();
	public static @Nullable ValueValidator validatorFor(Class<?> type, Field field) {
		var range = FieldRange.of(field);
		var pattern = FieldPattern.of(field);
		if (range == null && pattern == null) return null;
		if (type == String.class) return value -> {
			if (!(value instanceof String text)) return null;
			if (range != null && !range.allows(text.length())) return message(range);
			if (pattern != null && !pattern.matches(text)) return patternMessage(pattern);
			return null;
		};
		if (range == null || !isNumber(type)) return null;
		return value -> value instanceof Number number && !range.allows(number) ? message(range) : null;
	}
	private static boolean isNumber(Class<?> type) {
		return type == int.class || type == Integer.class || type == long.class || type == Long.class || type == float.class
			|| type == Float.class || type == double.class || type == Double.class;
	}
	private static UiText message(FieldRange range) {
		return UiText.translatable("flexconfig.validator.range", range.display());
	}
	private static UiText patternMessage(FieldPattern pattern) {
		return UiText.translatable("flexconfig.validator.pattern", pattern.display());
	}
	public static @Nullable SliderRange sliderRange(Field field) {
		var annotation = field.getAnnotation(Range.class);
		if (annotation == null || !annotation.slider()) return null;
		var type = field.getType();
		if (type == String.class)
			throw new IllegalArgumentException("Option '%s' sets slider = true on a String".formatted(field.getName()));
		var step = annotation.step();
		if (step < 0) throw new IllegalArgumentException("Option '%s' has a negative slider step".formatted(field.getName()));
		if ((type == int.class || type == Integer.class || type == long.class || type == Long.class) && step != Math.rint(step))
			throw new IllegalArgumentException(
				"Option '%s' has a fractional slider step for an integer option".formatted(field.getName()));
		var range = FieldRange.of(field);
		if (!(range instanceof Interval interval) || !interval.sliderCompatible())
			throw new IllegalArgumentException(
				"Option '%s' sets slider = true, so its range must be a closed interval with both bounds".formatted(field.getName()));
		return new SliderRange(interval.min().doubleValue(), interval.max().doubleValue(), step);
	}
	public static @Nullable Integer correct(Field field, int value) {
		var range = FieldRange.of(field);
		if (range == null) return value;
		var corrected = range.clamp(value);
		if (corrected == null) {
			rejected(field, value, range);
			return null;
		}
		if (corrected.intValue() != value) corrected(field, value, corrected, range.display());
		return corrected.intValue();
	}
	public static @Nullable Long correct(Field field, long value) {
		var range = FieldRange.of(field);
		if (range == null) return value;
		var corrected = range.clamp(value);
		if (corrected == null) {
			rejected(field, value, range);
			return null;
		}
		if (corrected.longValue() != value) corrected(field, value, corrected, range.display());
		return corrected.longValue();
	}
	public static @Nullable Float correct(Field field, float value) {
		if (Float.isNaN(value)) return value;
		var range = FieldRange.of(field);
		if (range == null) return value;
		var corrected = range.clamp(value);
		if (corrected == null) {
			rejected(field, value, range);
			return null;
		}
		if (corrected.floatValue() != value) corrected(field, value, corrected, range.display());
		return corrected.floatValue();
	}
	public static @Nullable Double correct(Field field, double value) {
		if (Double.isNaN(value)) return value;
		var range = FieldRange.of(field);
		if (range == null) return value;
		var corrected = range.clamp(value);
		if (corrected == null) {
			rejected(field, value, range);
			return null;
		}
		if (corrected.doubleValue() != value) corrected(field, value, corrected, range.display());
		return corrected.doubleValue();
	}
	public static @Nullable String correct(Field field, String value) {
		var range = FieldRange.of(field);
		var pattern = FieldPattern.of(field);
		if (range == null && pattern == null) return value;
		var corrected = range == null ? value : correctLength(field, value, range);
		if (corrected == null) return null;
		if (pattern != null && !pattern.matches(corrected)) {
			LOGGER.warn("Ignoring '{}': value '{}' does not match the pattern ({})", field.getName(), corrected, pattern.display());
			return null;
		}
		return corrected;
	}
	private static @Nullable String correctLength(Field field, String value, FieldRange range) {
		if (range instanceof Allowed) {
			if (range.allows(value.length())) return value;
			LOGGER.warn("Ignoring '{}': length {} is not allowed ({})", field.getName(), value.length(), range.display());
			return null;
		}
		var interval = (Interval) range;
		var length = value.length();
		var upper = FieldRange.compare(length, interval.max());
		if (upper > 0 || upper == 0 && !interval.maxInclusive()) {
			var max = interval.maxInclusive() ? interval.max().intValue() : FieldRange.decrement(interval.max()).intValue();
			var allowedMax = Math.max(0, max);
			if (length <= allowedMax) return value;
			LOGGER.warn("Truncated '{}' to {} characters (allowed {})", field.getName(), allowedMax, range.display());
			return value.substring(0, allowedMax);
		}
		var lower = FieldRange.compare(length, interval.min());
		if (lower < 0 || lower == 0 && !interval.minInclusive()) {
			LOGGER.warn("Ignoring '{}': length {} is outside the allowed range ({})", field.getName(), length, range.display());
			return null;
		}
		return value;
	}
	private static void rejected(Field field, Object value, FieldRange range) {
		LOGGER.warn("Ignoring '{}': value {} is not allowed ({})", field.getName(), value, range.display());
	}
	private static void corrected(Field field, Object from, Object to, String allowed) {
		LOGGER.warn("Corrected '{}' from {} to {} (allowed {})", field.getName(), from, to, allowed);
	}
}
