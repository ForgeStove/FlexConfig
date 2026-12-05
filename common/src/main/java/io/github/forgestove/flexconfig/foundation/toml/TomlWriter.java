package io.github.forgestove.flexconfig.foundation.toml;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Map.Entry;
import java.util.regex.Pattern;
/** 把有序的 {@link TomlTable} 写回 TOML 文本。 */
public class TomlWriter {
	private static final Pattern BARE_KEY = Pattern.compile("[A-Za-z0-9_-]+");
	public void write(TomlTable table, Path target) throws IOException {
		var text = writeToString(table);
		var absolute = target.toAbsolutePath();
		var temporary = Files.createTempFile(absolute.getParent(), ".flexconfig-", ".tmp");
		try {
			Files.writeString(temporary, text, StandardCharsets.UTF_8);
			try {
				Files.move(temporary, absolute, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
			} catch (AtomicMoveNotSupportedException exception) {
				Files.move(temporary, absolute, StandardCopyOption.REPLACE_EXISTING);
			}
		} finally {
			Files.deleteIfExists(temporary);
		}
	}
	public String writeToString(TomlTable table) {
		var builder = new StringBuilder();
		writeTable(builder, table, List.of());
		return builder.toString();
	}
	private void writeTable(StringBuilder builder, TomlTable table, List<String> path) {
		var scalars = new ArrayList<Entry<String, Object>>();
		var tables = new ArrayList<Entry<String, Object>>();
		var arrays = new ArrayList<Entry<String, Object>>();
		for (var entry : table.entrySet()) {
			var value = entry.getValue();
			if (value instanceof TomlTable child) if (child.isEmpty()) scalars.add(entry);
			else tables.add(entry);
			else if (isTableArray(value)) arrays.add(entry);
			else scalars.add(entry);
		}
		for (var entry : scalars) writeKeyValue(builder, table, entry.getKey(), entry.getValue());
		for (var entry : tables) {
			var childPath = append(path, entry.getKey());
			appendBlankLine(builder);
			writeComments(builder, table.getComment(entry.getKey()), "");
			builder.append('[').append(formatPath(childPath)).append("]\n");
			writeTable(builder, (TomlTable) entry.getValue(), childPath);
		}
		for (var entry : arrays) {
			var childPath = append(path, entry.getKey());
			var header = "[[" + formatPath(childPath) + "]]\n";
			var first = true;
			for (var element : (List<?>) entry.getValue()) {
				appendBlankLine(builder);
				if (first) {
					writeComments(builder, table.getComment(entry.getKey()), "");
					first = false;
				}
				builder.append(header);
				writeTable(builder, (TomlTable) element, childPath);
			}
		}
	}
	private void writeKeyValue(StringBuilder builder, TomlTable table, String key, Object value) {
		writeComments(builder, table.getComment(key), "\t");
		builder.append('\t').append(formatKey(key)).append(" = ").append(formatValue(value)).append('\n');
	}
	private void writeComments(StringBuilder builder, String comment, String indent) {
		if (comment == null) return;
		for (var line : comment.split("\n")) builder.append(indent).append('#').append(line).append('\n');
	}
	private void appendBlankLine(StringBuilder builder) {
		if (builder.isEmpty()) return;
		if (builder.charAt(builder.length() - 1) != '\n') builder.append('\n');
		if (builder.length() < 2 || builder.charAt(builder.length() - 2) != '\n') builder.append('\n');
	}
	private boolean isTableArray(Object value) {
		if (!(value instanceof List<?> list) || list.isEmpty()) return false;
		for (var element : list) if (!(element instanceof TomlTable)) return false;
		return true;
	}
	private List<String> append(List<String> path, String key) {
		var result = new ArrayList<String>(path.size() + 1);
		result.addAll(path);
		result.add(key);
		return result;
	}
	private String formatPath(List<String> path) {
		var builder = new StringBuilder();
		for (var index = 0; index < path.size(); index++) {
			if (index > 0) builder.append('.');
			builder.append(formatKey(path.get(index)));
		}
		return builder.toString();
	}
	private String formatKey(String key) {
		if (BARE_KEY.matcher(key).matches()) return key;
		return quote(key);
	}
	private String formatValue(Object value) {
		if (value == null) throw new IllegalArgumentException("null value");
		if (value instanceof Boolean bool) return bool.toString();
		if (value instanceof Byte || value instanceof Short || value instanceof Integer || value instanceof Long) return value.toString();
		if (value instanceof Double number) return formatDouble(number);
		if (value instanceof Float number) return formatFloat(number);
		if (value instanceof String text) return quote(text);
		if (value instanceof Character character) return quote(character.toString());
		if (value instanceof Enum<?> constant) return quote(constant.name());
		if (value instanceof TomlHexInt hex) return hex.alpha()
			? "0x%08X".formatted(hex.value())
			: "0x%06X".formatted(hex.value() & 0xFFFFFF);
		if (value instanceof TomlTemporal temporal) return temporal.text();
		if (value instanceof TomlTable table) return formatInlineTable(table);
		if (value instanceof List<?> list) return formatInlineArray(list);
		throw new IllegalArgumentException("unsupported value type: " + value.getClass().getName());
	}
	private String formatDouble(double value) {
		if (Double.isNaN(value)) return "nan";
		if (value == Double.POSITIVE_INFINITY) return "inf";
		if (value == Double.NEGATIVE_INFINITY) return "-inf";
		return Double.toString(value);
	}
	private String formatFloat(float value) {
		if (Float.isNaN(value)) return "nan";
		if (value == Float.POSITIVE_INFINITY) return "inf";
		if (value == Float.NEGATIVE_INFINITY) return "-inf";
		return Float.toString(value);
	}
	private String formatInlineArray(List<?> list) {
		var builder = new StringBuilder("[");
		for (var index = 0; index < list.size(); index++) {
			if (index > 0) builder.append(", ");
			builder.append(formatValue(list.get(index)));
		}
		return builder.append(']').toString();
	}
	private String formatInlineTable(TomlTable table) {
		if (table.isEmpty()) return "{}";
		var builder = new StringBuilder("{ ");
		var first = true;
		for (var entry : table.entrySet()) {
			if (!first) builder.append(", ");
			builder.append(formatKey(entry.getKey())).append(" = ").append(formatValue(entry.getValue()));
			first = false;
		}
		return builder.append(" }").toString();
	}
	public static String quote(String text) {
		var builder = new StringBuilder(text.length() + 2);
		builder.append('"');
		for (var index = 0; index < text.length(); index++) {
			var character = text.charAt(index);
			switch (character) {
				case '"' -> builder.append("\\\"");
				case '\\' -> builder.append("\\\\");
				case '\b' -> builder.append("\\b");
				case '\t' -> builder.append("\\t");
				case '\n' -> builder.append("\\n");
				case '\f' -> builder.append("\\f");
				case '\r' -> builder.append("\\r");
				default -> {
					if (character < 0x20 || character == 0x7F) builder.append(String.format("\\u%04X", (int) character));
					else builder.append(character);
				}
			}
		}
		return builder.append('"').toString();
	}
}
