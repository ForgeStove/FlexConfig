package io.github.forgestove.flexconfig.foundation;
import io.github.forgestove.flexconfig.api.annotation.Range;
import org.jspecify.annotations.Nullable;

import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
sealed interface FieldRange {
	String display();
	boolean allows(Number value);
	@Nullable Number clamp(Number value);
	boolean sliderCompatible();
	record Interval(Number min, boolean minInclusive, Number max, boolean maxInclusive, boolean minExplicit,
		boolean maxExplicit) implements FieldRange {
		@Override
		public String display() {
			return (minInclusive ? "[" : "(") + format(min) + ", " + format(max) + (maxInclusive ? "]" : ")");
		}
		@Override
		public boolean allows(Number value) {
			var lower = compare(value, min);
			if (lower < 0 || lower == 0 && !minInclusive) return false;
			var upper = compare(value, max);
			return upper < 0 || upper == 0 && maxInclusive;
		}
		@Override
		public @Nullable Number clamp(Number value) {
			var lower = compare(value, min);
			if (lower < 0) return minInclusive ? min : increment(min);
			if (lower == 0 && !minInclusive) return increment(min);
			var upper = compare(value, max);
			if (upper > 0) return maxInclusive ? max : decrement(max);
			if (upper == 0 && !maxInclusive) return decrement(max);
			return value;
		}
		@Override
		public boolean sliderCompatible() {
			return minInclusive && maxInclusive && minExplicit && maxExplicit;
		}
	}
	record Allowed(List<Number> values) implements FieldRange {
		@Override
		public String display() {
			var builder = new StringBuilder("{");
			for (var i = 0; i < values.size(); i++) {
				if (i > 0) builder.append(", ");
				builder.append(format(values.get(i)));
			}
			return builder.append('}').toString();
		}
		@Override
		public boolean allows(Number value) {
			for (var candidate : values) if (compare(candidate, value) == 0) return true;
			return false;
		}
		@Override
		public @Nullable Number clamp(Number value) {
			return allows(value) ? value : null;
		}
		@Override
		public boolean sliderCompatible() {
			return false;
		}
	}
	static @Nullable FieldRange of(Field field) {
		var annotation = field.getAnnotation(Range.class);
		if (annotation == null) return null;
		var text = annotation.value().trim();
		if (text.isEmpty()) throw new IllegalArgumentException("Option '%s' has an empty range".formatted(field.getName()));
		var type = field.getType();
		if (type == int.class || type == Integer.class) return parse(field, text, Integer::valueOf, Integer.MIN_VALUE, Integer.MAX_VALUE);
		if (type == long.class || type == Long.class) return parse(field, text, Long::valueOf, Long.MIN_VALUE, Long.MAX_VALUE);
		if (type == float.class || type == Float.class) return parse(field, text, Float::valueOf, -Float.MAX_VALUE, Float.MAX_VALUE);
		if (type == double.class || type == Double.class)
			return parse(field, text, Double::valueOf, -Double.MAX_VALUE, Double.MAX_VALUE);
		if (type == String.class) {
			var range = parse(field, text, Integer::valueOf, 0, Integer.MAX_VALUE);
			validateLengths(field, range);
			return range;
		}
		throw new IllegalArgumentException(
			"Option '%s' uses a range on unsupported type %s".formatted(field.getName(), type.getSimpleName()));
	}
	private static FieldRange parse(
		Field field,
		String expression,
		Function<String, Number> parser,
		Number defaultMin,
		Number defaultMax
	) {
		var text = expression.trim();
		try {
			return text.startsWith("{") ? parseSet(field, text, parser) : parseInterval(field, text, parser, defaultMin, defaultMax);
		} catch (NumberFormatException exception) {
			throw new IllegalArgumentException(
				"Option '%s' has an invalid range '%s'".formatted(field.getName(), expression),
				exception
			);
		}
	}
	private static FieldRange parseSet(Field field, String text, Function<String, Number> parser) {
		if (!text.endsWith("}")) throw error(field, text, "missing '}'");
		var body = text.substring(1, text.length() - 1).trim();
		if (body.isEmpty()) throw error(field, text, "empty set");
		var values = new ArrayList<Number>();
		for (var part : body.split(",", -1)) {
			var token = part.trim();
			if (token.isEmpty()) throw error(field, text, "empty value");
			var value = parseNumber(field, text, token, parser);
			for (var existing : values) if (compare(existing, value) == 0) throw error(field, text, "duplicate value " + token);
			values.add(value);
		}
		return new Allowed(List.copyOf(values));
	}
	private static FieldRange parseInterval(
		Field field,
		String text,
		Function<String, Number> parser,
		Number defaultMin,
		Number defaultMax
	) {
		if (text.length() < 2) throw error(field, text, "missing brackets");
		var start = text.charAt(0);
		var end = text.charAt(text.length() - 1);
		if (start != '[' && start != '(' || end != ']' && end != ')') throw error(field, text, "missing brackets");
		var body = text.substring(1, text.length() - 1);
		var comma = body.indexOf(',');
		if (comma < 0 || body.indexOf(',', comma + 1) >= 0) throw error(field, text, "expected 'min,max'");
		var minText = body.substring(0, comma).trim();
		var maxText = body.substring(comma + 1).trim();
		if (minText.isEmpty() && maxText.isEmpty()) throw error(field, text, "at least one bound is required");
		var min = minText.isEmpty() ? defaultMin : parseNumber(field, text, minText, parser);
		var max = maxText.isEmpty() ? defaultMax : parseNumber(field, text, maxText, parser);
		var minInclusive = minText.isEmpty() || start == '[';
		var maxInclusive = maxText.isEmpty() || end == ']';
		var comparison = compare(min, max);
		if (comparison > 0 || comparison == 0 && (!minInclusive || !maxInclusive)) throw error(field, text, "empty interval");
		return new Interval(min, minInclusive, max, maxInclusive, !minText.isEmpty(), !maxText.isEmpty());
	}
	private static Number parseNumber(Field field, String text, String token, Function<String, Number> parser) {
		var value = parser.apply(token);
		if (value instanceof Float number && !Float.isFinite(number)
			|| value instanceof Double other && !Double.isFinite(other))
			throw error(field, text, "non-finite bound " + token);
		return value;
	}
	private static void validateLengths(Field field, @Nullable FieldRange range) {
		var negative = range instanceof Interval interval
			? interval.min().intValue() < 0 || interval.max().intValue() < 0
			: range instanceof Allowed allowed && allowed.values().stream().anyMatch(value -> value.intValue() < 0);
		if (negative) throw new IllegalArgumentException("Option '%s' has a negative length bound".formatted(field.getName()));
	}
	private static IllegalArgumentException error(Field field, String expression, String reason) {
		return new IllegalArgumentException("Option '%s' has an invalid range '%s': %s".formatted(field.getName(), expression, reason));
	}
	static String format(Number value) {
		if (value instanceof Float number) return trimZero(Float.toString(number));
		if (value instanceof Double number) return trimZero(Double.toString(number));
		return value.toString();
	}
	private static String trimZero(String value) {
		return value.endsWith(".0") ? value.substring(0, value.length() - 2) : value;
	}
	static int compare(Number left, Number right) {
		if (left instanceof Integer a && right instanceof Integer b) return Integer.compare(a, b);
		if (left instanceof Long a && right instanceof Long b) return Long.compare(a, b);
		if (left instanceof Float a && right instanceof Float b) return Float.compare(a, b);
		if (left instanceof Double a && right instanceof Double b) return Double.compare(a, b);
		return new BigDecimal(left.toString()).compareTo(new BigDecimal(right.toString()));
	}
	static Number increment(Number value) {
		if (value instanceof Integer number) return number + 1;
		if (value instanceof Long number) return number + 1;
		if (value instanceof Float number) return Math.nextUp(number);
		if (value instanceof Double number) return Math.nextUp(number);
		throw new IllegalArgumentException("Unsupported number type: " + value.getClass().getName());
	}
	static Number decrement(Number value) {
		if (value instanceof Integer number) return number - 1;
		if (value instanceof Long number) return number - 1;
		if (value instanceof Float number) return Math.nextDown(number);
		if (value instanceof Double number) return Math.nextDown(number);
		throw new IllegalArgumentException("Unsupported number type: " + value.getClass().getName());
	}
}
