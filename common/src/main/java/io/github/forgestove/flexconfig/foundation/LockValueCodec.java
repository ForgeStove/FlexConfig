package io.github.forgestove.flexconfig.foundation;
import io.github.forgestove.flexconfig.api.registration.ConfigValueRegistry;
import io.github.forgestove.flexconfig.foundation.schema.Option;
import io.github.forgestove.flexconfig.foundation.toml.TomlHexInt;
import io.github.forgestove.flexconfig.foundation.toml.TomlParseException;
import io.github.forgestove.flexconfig.foundation.toml.TomlParser;
import io.github.forgestove.flexconfig.foundation.toml.TomlTable;
import io.github.forgestove.flexconfig.foundation.toml.TomlWriter;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
public class LockValueCodec {
	public static String format(Option option, @Nullable Object value) {
		var alpha = colorAlpha(option);
		if (isListOption(option)) {
			var formatted = formatElements(option.elementType(), alpha, value);
			return formatted == null ? "null" : formatted;
		}
		if (value == null) return "null";
		if (alpha != null) return value instanceof Number color ? formatColor(color.intValue(), alpha) : "null";
		if (value instanceof Collection<?> || value.getClass().isArray()) return "null";
		var adapter = ConfigValueRegistry.adapterFor(value.getClass());
		return adapter == null ? String.valueOf(value) : adapter.format(value.getClass(), value);
	}
	private static boolean isListOption(Option option) {
		var type = option.valueType();
		return type == List.class || type.isArray() || option.elementType() != null;
	}
	private static boolean isIntType(Class<?> type) {
		return type == int.class || type == Integer.class;
	}
	private static @Nullable Boolean colorAlpha(Option option) {
		var color = option.colorValue();
		if (color == null) return null;
		var field = option.field();
		var isColor = field != null ? TomlConfigSerializer.isColorField(field) : fallbackIsColorField(option);
		return isColor ? color.value() : null;
	}
	private static boolean fallbackIsColorField(Option option) {
		if (isIntType(option.valueType())) return true;
		var shape = option.elementType();
		while (shape != null && shape.isCollection()) shape = shape.element();
		return shape != null && isIntType(shape.raw());
	}
	private static String formatColor(int argb, boolean alpha) {
		return alpha ? "0x%08X".formatted(argb) : "0x%06X".formatted(argb & 0xFFFFFF);
	}
	private static @Nullable String formatElements(@Nullable ElementType shape, @Nullable Boolean alpha, @Nullable Object value) {
		if (shape == null) return null;
		var elements = asElements(value);
		if (elements == null) return null;
		if (shape.isCollection()) {
			var inner = shape.element();
			if (inner == null) return null;
			var parts = new ArrayList<String>(elements.size());
			for (var element : elements) {
				if (element == null) return null;
				var formatted = formatElements(inner, alpha, element);
				if (formatted == null) return null;
				parts.add(formatted);
			}
			return "[" + String.join(", ", parts) + "]";
		}
		if (value instanceof Collection<?> || value.getClass().isArray()) return null;
		var rawType = shape.raw();
		String text;
		if (alpha != null) {
			if (!(value instanceof Number number)) return null;
			text = formatColor(number.intValue(), alpha);
		} else {
			var adapter = ConfigValueRegistry.adapterFor(rawType);
			if (adapter == null) return null;
			text = adapter.format(rawType, value);
		}
		return TomlWriter.quote(text);
	}
	private static @Nullable Collection<?> asElements(@Nullable Object value) {
		if (value == null) return null;
		if (value.getClass().isArray()) return FieldAccess.arrayToList(value);
		if (value instanceof Collection<?> collection) return collection;
		return null;
	}
	public static @Nullable Object toToml(Option option, String raw) {
		if (raw.isEmpty()) return null;
		var alpha = colorAlpha(option);
		if (isListOption(option)) return parseCollection(option.elementType(), raw, alpha);
		if (alpha != null) {
			var color = toInt(raw);
			return color == null ? null : new TomlHexInt(color, alpha);
		}
		var type = option.valueType();
		var adapter = ConfigValueRegistry.adapterFor(type);
		if (adapter == null) return null;
		var parsed = adapter.parse(type, raw);
		return parsed == null ? null : adapter.encode(parsed);
	}
	private static @Nullable Object parseCollection(@Nullable ElementType shape, String raw, @Nullable Boolean alpha) {
		if (shape == null) return null;
		var list = parseList(raw);
		return list == null ? null : parseElements(shape, alpha, list);
	}
	private static @Nullable List<Object> parseElements(ElementType shape, @Nullable Boolean alpha, List<?> list) {
		var result = new ArrayList<>(list.size());
		for (var element : list) {
			if (element == null) return null;
			if (shape.isCollection()) {
				var inner = shape.element();
				if (inner == null || !(element instanceof List<?> nested)) return null;
				var parsed = parseElements(inner, alpha, nested);
				if (parsed == null) return null;
				result.add(parsed);
				continue;
			}
			if (alpha != null) {
				if (!(element instanceof String) && !(element instanceof Number)) return null;
				var color = TomlConfigSerializer.parseColor(element, alpha);
				if (color == null) return null;
				result.add(new TomlHexInt(color, alpha));
				continue;
			}
			if (!(element instanceof String text)) return null;
			var rawType = shape.raw();
			var adapter = ConfigValueRegistry.adapterFor(rawType);
			if (adapter == null) return null;
			var parsed = adapter.parse(rawType, text);
			if (parsed == null) return null;
			var encoded = adapter.encode(parsed);
			if (encoded == null) return null;
			result.add(encoded);
		}
		return result;
	}
	private static @Nullable Integer toInt(String raw) {
		try {
			if (raw.startsWith("0x") || raw.startsWith("0X")) return Integer.parseUnsignedInt(raw.substring(2), 16);
			return Integer.decode(raw);
		} catch (NumberFormatException e) {
			return null;
		}
	}
	private static @Nullable List<?> parseList(String raw) {
		TomlTable document;
		try {
			document = TomlParser.parse("value = " + raw);
		} catch (TomlParseException e) {
			return null;
		}
		return document.get("value") instanceof List<?> list ? list : null;
	}
}
