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
	public static String format(Option option, Object value) {
		if (value.getClass().isArray()) return format(option, FieldAccess.arrayToList(value));
		var colorValue = option.colorValue();
		if (colorValue != null && value instanceof Number color) return formatColor(color.intValue(), colorValue.value());
		if (value instanceof Collection<?> collection) {
			var leaf = colorLeaf(option);
			if (colorValue != null && leaf != null) return joinColor(leaf, colorValue.value(), collection);
			return join(option, collection);
		}
		var adapter = ConfigValueRegistry.adapterFor(value.getClass());
		return adapter == null ? String.valueOf(value) : adapter.format(value.getClass(), value);
	}
	private static String formatColor(int argb, boolean alpha) {
		return alpha ? "0x%08X".formatted(argb) : "0x%06X".formatted(argb & 0xFFFFFF);
	}
	private static @Nullable ElementType colorLeaf(Option option) {
		if (option.colorValue() == null) return null;
		var shape = option.elementType();
		if (shape == null || shape.isCollection()) return null;
		var raw = shape.raw();
		return raw == int.class || raw == Integer.class ? shape : null;
	}
	private static String joinColor(ElementType shape, boolean alpha, Collection<?> values) {
		var parts = new ArrayList<String>(values.size());
		var elementType = shape.raw();
		var adapter = ConfigValueRegistry.adapterFor(elementType);
		for (var value : values)
			if (value instanceof Number number) parts.add(TomlWriter.quote(formatColor(number.intValue(), alpha)));
			else parts.add(TomlWriter.quote(adapter == null ? String.valueOf(value) : adapter.format(elementType, value)));
		return "[" + String.join(", ", parts) + "]";
	}
	private static String join(Option option, Collection<?> values) {
		var parts = new ArrayList<String>(values.size());
		var shape = option.elementType();
		for (var value : values) {
			if (value == null) continue;
			var adapter = shape == null ? null : ConfigValueRegistry.adapterFor(shape.raw());
			parts.add(TomlWriter.quote(adapter == null ? String.valueOf(value) : adapter.format(shape.raw(), value)));
		}
		return "[" + String.join(", ", parts) + "]";
	}
	public static @Nullable Object toToml(Option option, String raw) {
		if (raw.isEmpty()) return null;
		var type = option.valueType();
		var colorValue = option.colorValue();
		if (colorValue != null) {
			var leaf = colorLeaf(option);
			if (leaf != null) return toColorList(colorValue.value(), raw);
			var color = toInt(raw);
			return color == null ? null : new TomlHexInt(color, colorValue.value());
		}
		var adapter = ConfigValueRegistry.adapterFor(type);
		if (adapter != null) {
			var parsed = adapter.parse(type, raw);
			return parsed == null ? null : adapter.encode(parsed);
		}
		if (type == List.class) return toList(option.elementType(), raw);
		return null;
	}
	private static @Nullable Object toColorList(boolean alpha, String raw) {
		var list = parseList(raw);
		if (list == null) return null;
		var result = new ArrayList<TomlHexInt>(list.size());
		for (var element : list) {
			var color = TomlConfigSerializer.parseColor(element, alpha);
			if (color == null) return null;
			result.add(new TomlHexInt(color, alpha));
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
	private static @Nullable Object toList(@Nullable ElementType shape, String raw) {
		if (shape == null || shape.isCollection()) return null;
		var elementType = shape.raw();
		var adapter = ConfigValueRegistry.adapterFor(elementType);
		if (adapter == null) return null;
		var list = parseList(raw);
		if (list == null) return null;
		var result = new ArrayList<>();
		for (var element : list) {
			if (!(element instanceof String text)) return null;
			var parsed = adapter.parse(elementType, text);
			if (parsed == null) return null;
			var encoded = adapter.encode(parsed);
			if (encoded == null) return null;
			result.add(encoded);
		}
		return result;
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
