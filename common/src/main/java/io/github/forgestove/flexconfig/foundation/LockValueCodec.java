package io.github.forgestove.flexconfig.foundation;
import io.github.forgestove.flexconfig.api.registration.ConfigValueRegistry;
import io.github.forgestove.flexconfig.foundation.toml.TomlHexInt;
import io.github.forgestove.flexconfig.foundation.toml.TomlParseException;
import io.github.forgestove.flexconfig.foundation.toml.TomlParser;
import io.github.forgestove.flexconfig.foundation.toml.TomlTable;
import io.github.forgestove.flexconfig.foundation.toml.TomlWriter;
import io.github.forgestove.flexconfig.foundation.schema.Option;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
public class LockValueCodec {
	public static String format(Option option, Object value) {
		if (option.colorValue() != null) return String.format(option.colorValue().value() ? "0x%08X" : "0x%06X", value);
		if (value instanceof Collection<?> collection) return join(option, collection);
		var adapter = ConfigValueRegistry.adapterFor(value.getClass());
		return adapter == null ? String.valueOf(value) : adapter.format(value.getClass(), value);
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
		if (option.colorValue() != null) {
			var color = toInt(raw);
			return color == null ? null : new TomlHexInt(color, option.colorValue().value());
		}
		var adapter = ConfigValueRegistry.adapterFor(type);
		if (adapter != null) {
			var parsed = adapter.parse(type, raw);
			return parsed == null ? null : adapter.encode(parsed);
		}
		if (type == List.class) return toList(option.elementType(), raw);
		return null;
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
		TomlTable document;
		try {
			document = TomlParser.parse("value = " + raw);
		} catch (TomlParseException e) {
			return null;
		}
		if (!(document.get("value") instanceof List<?> list)) return null;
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
}
