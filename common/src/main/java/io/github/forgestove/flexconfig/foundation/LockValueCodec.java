package io.github.forgestove.flexconfig.foundation;
import io.github.forgestove.flexconfig.api.registration.ConfigValueRegistry;
import io.github.forgestove.flexconfig.foundation.toml.TomlHexInt;
import io.github.forgestove.flexconfig.foundation.toml.TomlParseException;
import io.github.forgestove.flexconfig.foundation.toml.TomlParser;
import io.github.forgestove.flexconfig.foundation.toml.TomlTable;
import io.github.forgestove.flexconfig.foundation.toml.TomlWriter;
import io.github.forgestove.flexconfig.foundation.tree.ValueConfigNode;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
public class LockValueCodec {
	public static String format(ValueConfigNode node, Object value) {
		if (node.isColorValue()) return String.format(node.colorHasAlpha() ? "0x%08X" : "0x%06X", value);
		if (value instanceof Collection<?> collection) return join(node, collection);
		var adapter = ConfigValueRegistry.adapterFor(value.getClass());
		return adapter == null ? String.valueOf(value) : adapter.format(value.getClass(), value);
	}
	/** 元素逐个按适配器格式化成 TOML 字符串，元素内出现逗号或引号也不会破坏边界。 */
	private static String join(ValueConfigNode node, Collection<?> values) {
		var parts = new ArrayList<String>(values.size());
		var shape = node.getElementType();
		for (var value : values) {
			if (value == null) continue;
			var adapter = shape == null ? null : ConfigValueRegistry.adapterFor(shape.raw());
			parts.add(TomlWriter.quote(adapter == null ? String.valueOf(value) : adapter.format(shape.raw(), value)));
		}
		return "[" + String.join(", ", parts) + "]";
	}
	public static @Nullable Object toToml(ValueConfigNode node, String raw) {
		if (raw.isEmpty()) return null;
		var type = node.getValueType();
		if (node.isColorValue()) {
			var color = toInt(raw);
			return color == null ? null : new TomlHexInt(color, node.colorHasAlpha());
		}
		var adapter = ConfigValueRegistry.adapterFor(type);
		if (adapter != null) {
			var parsed = adapter.parse(type, raw);
			return parsed == null ? null : adapter.encode(parsed);
		}
		if (type == List.class) return toList(node.getElementType(), raw);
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
	/** 集合按 TOML 字符串数组解析；嵌套集合不支持锁定。 */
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
