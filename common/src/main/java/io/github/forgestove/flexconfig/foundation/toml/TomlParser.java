package io.github.forgestove.flexconfig.foundation.toml;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
public class TomlParser {
	private static final Pattern INTEGER = Pattern.compile("[+-]?(0|[1-9](_?[0-9])*)");
	private static final Pattern FLOAT = Pattern.compile(
		"[+-]?(0|[1-9](_?[0-9])*)(\\.[0-9](_?[0-9])*([eE][+-]?[0-9](_?[0-9])*)?|[eE][+-]?[0-9](_?[0-9])*)");
	private static final Pattern PREFIXED_INTEGER = Pattern.compile("0x[0-9A-Fa-f](_?[0-9A-Fa-f])*|0o[0-7](_?[0-7])*|0b[01](_?[01])*");
	private static final Pattern DATE = Pattern.compile("\\d{4}-\\d{2}-\\d{2}");
	private static final Pattern TIME = Pattern.compile("\\d{2}:\\d{2}:\\d{2}(\\.\\d+)?");
	private static final Pattern DATETIME = Pattern.compile(
		"(\\d{4}-\\d{2}-\\d{2})[Tt ](\\d{2}:\\d{2}:\\d{2}(?:\\.\\d+)?)([Zz]|[+-]\\d{2}:\\d{2})?");
	private static final Pattern TIME_HEAD = Pattern.compile("\\d{2}:\\d{2}:\\d{2}");
	private final String text;
	private final int length;
	private int position;
	private int line = 1;
	private int column = 1;
	private TomlParser(String text) {
		this.text = text;
		length = text.length();
	}
	public static TomlTable parse(String text) throws TomlParseException {
		return new TomlParser(text).parseDocument();
	}
	private static boolean isBareKeyChar(char character) {
		return character >= 'A' && character <= 'Z'
			|| character >= 'a' && character <= 'z'
			|| character >= '0' && character <= '9'
			|| character == '_'
			|| character == '-';
	}
	private TomlTable parseDocument() {
		if (!text.isEmpty() && text.charAt(0) == 0xFEFF) advance();
		var root = new TomlTable();
		var current = root;
		skipAll();
		while (!atEnd()) {
			if (peek() == '[') current = peek(1) == '[' ? parseArrayTable(root) : parseTable(root);
			else parseKeyValue(current);
			skipAll();
		}
		return root;
	}
	private TomlTable parseTable(TomlTable root) {
		advance();
		var path = parseKeyPath();
		expect(']');
		finishLine();
		return resolveTable(root, path);
	}
	private TomlTable parseArrayTable(TomlTable root) {
		advance();
		advance();
		var path = parseKeyPath();
		expect(']');
		expect(']');
		finishLine();
		if (path.isEmpty()) throw error("array table path is empty");
		var parent = resolveTable(root, path.subList(0, path.size() - 1));
		var key = path.get(path.size() - 1);
		var existing = parent.get(key);
		List<Object> list;
		if (existing == null) {
			list = new ArrayList<>();
			parent.set(key, list);
		} else if (existing instanceof List<?> raw) {
			for (var element : raw) if (!(element instanceof TomlTable)) throw error("'" + key + "' is not an array table");
			@SuppressWarnings("unchecked") var unchecked = (List<Object>) raw;
			list = unchecked;
		} else throw error("'" + key + "' is not an array table");
		var table = new TomlTable();
		list.add(table);
		return table;
	}
	private TomlTable resolveTable(TomlTable root, List<String> path) {
		var current = root;
		for (var key : path) {
			var existing = current.get(key);
			if (existing == null) {
				var table = new TomlTable();
				current.set(key, table);
				current = table;
			} else if (existing instanceof TomlTable table) current = table;
			else if (existing instanceof List<?> list && !list.isEmpty() && list.get(list.size() - 1) instanceof TomlTable last)
				current = last;
			else throw error("'" + key + "' is not a table");
		}
		return current;
	}
	private void parseKeyValue(TomlTable table) {
		var startLine = line;
		var startColumn = column;
		var path = parseKeyPath();
		skipInlineWhitespace();
		expect('=');
		skipInlineWhitespace();
		var value = parseValue();
		setPathValue(table, path, value, startLine, startColumn);
		finishLine();
	}
	private void setPathValue(TomlTable table, List<String> path, Object value, int line, int column) {
		if (path.isEmpty()) throw new TomlParseException("key path is empty", line, column);
		var parent = table;
		for (var index = 0; index < path.size() - 1; index++) {
			var key = path.get(index);
			var existing = parent.get(key);
			if (existing == null) {
				var child = new TomlTable();
				parent.set(key, child);
				parent = child;
			} else if (existing instanceof TomlTable child) parent = child;
			else throw new TomlParseException("'" + key + "' is not a table", line, column);
		}
		var key = path.get(path.size() - 1);
		if (parent.containsKey(key)) throw new TomlParseException("duplicate key '" + key + "'", line, column);
		parent.set(key, value);
	}
	private List<String> parseKeyPath() {
		var keys = new ArrayList<String>();
		while (true) {
			skipInlineWhitespace();
			keys.add(parseKeySegment());
			skipInlineWhitespace();
			if (peek() != '.') return keys;
			advance();
		}
	}
	private String parseKeySegment() {
		if (peek() == '"') return parseBasicString();
		if (peek() == '\'') return parseLiteralString();
		var start = position;
		while (!atEnd() && isBareKeyChar(peek())) advance();
		if (start == position) throw error("expected a key");
		return text.substring(start, position);
	}
	private Object parseValue() {
		skipInlineWhitespace();
		var valueLine = line;
		var valueColumn = column;
		return switch (peek()) {
			case '"' -> startsWith("\"\"\"") ? parseMultilineBasic() : parseBasicString();
			case '\'' -> startsWith("'''") ? parseMultilineLiteral() : parseLiteralString();
			case '[' -> parseArray();
			case '{' -> parseInlineTable();
			default -> classifyScalar(readScalarToken(), valueLine, valueColumn);
		};
	}
	private List<Object> parseArray() {
		expect('[');
		var list = new ArrayList<>();
		skipAll();
		if (peek() == ']') {
			advance();
			return list;
		}
		while (true) {
			list.add(parseValue());
			skipAll();
			if (peek() == ',') {
				advance();
				skipAll();
				if (peek() == ']') {
					advance();
					return list;
				}
				continue;
			}
			if (peek() == ']') {
				advance();
				return list;
			}
			throw error("expected ',' or ']'");
		}
	}
	private TomlTable parseInlineTable() {
		expect('{');
		var table = new TomlTable();
		skipInlineWhitespace();
		if (peek() == '}') {
			advance();
			return table;
		}
		while (true) {
			skipInlineWhitespace();
			var keyLine = line;
			var keyColumn = column;
			var path = parseKeyPath();
			skipInlineWhitespace();
			expect('=');
			skipInlineWhitespace();
			var value = parseValue();
			setPathValue(table, path, value, keyLine, keyColumn);
			skipInlineWhitespace();
			if (peek() == ',') {
				advance();
				continue;
			}
			if (peek() == '}') {
				advance();
				return table;
			}
			if (peek() == '\n' || peek() == '\r') throw error("inline table must stay on one line");
			throw error("expected ',' or '}'");
		}
	}
	private String parseBasicString() {
		expect('"');
		var builder = new StringBuilder();
		while (!atEnd()) {
			var character = peek();
			if (character == '"') {
				advance();
				return builder.toString();
			}
			if (character == '\\') {
				parseEscape(builder);
				continue;
			}
			if (character == '\n' || character == '\r') throw error("unterminated string");
			if (character < 0x20 && character != '\t') throw error("control character in string");
			builder.append(character);
			advance();
		}
		throw error("unterminated string");
	}
	private String parseMultilineBasic() {
		advance();
		advance();
		advance();
		skipFirstNewline();
		var builder = new StringBuilder();
		while (!atEnd()) {
			if (startsWith("\"\"\"")) {
				var count = countRun('"');
				if (count > 5) throw error("too many quotes");
				builder.append("\"".repeat(Math.max(0, count - 3)));
				for (var index = 0; index < count; index++) advance();
				return builder.toString();
			}
			var character = peek();
			if (character == '\\') {
				parseMultilineEscape(builder);
				continue;
			}
			if (character == '\r') {
				consumeNewline();
				builder.append('\n');
				continue;
			}
			builder.append(character);
			advance();
		}
		throw error("unterminated multiline string");
	}
	private String parseLiteralString() {
		expect('\'');
		var builder = new StringBuilder();
		while (!atEnd()) {
			var character = peek();
			if (character == '\'') {
				advance();
				return builder.toString();
			}
			if (character == '\n' || character == '\r') throw error("unterminated string");
			if (character < 0x20 && character != '\t') throw error("control character in string");
			builder.append(character);
			advance();
		}
		throw error("unterminated string");
	}
	private String parseMultilineLiteral() {
		advance();
		advance();
		advance();
		skipFirstNewline();
		var builder = new StringBuilder();
		while (!atEnd()) {
			if (startsWith("'''")) {
				var count = countRun('\'');
				if (count > 5) throw error("too many quotes");
				builder.append("'".repeat(Math.max(0, count - 3)));
				for (var index = 0; index < count; index++) advance();
				return builder.toString();
			}
			var character = peek();
			if (character == '\r') {
				consumeNewline();
				builder.append('\n');
				continue;
			}
			builder.append(character);
			advance();
		}
		throw error("unterminated multiline string");
	}
	private void skipFirstNewline() {
		if (peek() == '\r') consumeNewline();
		else if (peek() == '\n') advance();
	}
	private void parseEscape(StringBuilder builder) {
		advance();
		if (atEnd()) throw error("unterminated escape");
		var character = peek();
		switch (character) {
			case 'b' -> builder.append('\b');
			case 't' -> builder.append('\t');
			case 'n' -> builder.append('\n');
			case 'f' -> builder.append('\f');
			case 'r' -> builder.append('\r');
			case '"' -> builder.append('"');
			case '\\' -> builder.append('\\');
			case 'u' -> {
				appendCodePoint(builder, 4);
				return;
			}
			case 'U' -> {
				appendCodePoint(builder, 8);
				return;
			}
			default -> throw error("invalid escape '\\" + character + "'");
		}
		advance();
	}
	private void parseMultilineEscape(StringBuilder builder) {
		advance();
		if (atEnd()) throw error("unterminated escape");
		var character = peek();
		if (character == ' ' || character == '\t' || character == '\n' || character == '\r') {
			skipInlineWhitespace();
			if (peek() != '\n' && peek() != '\r') throw error("invalid escape");
			consumeNewline();
			while (true) {
				skipInlineWhitespace();
				if (peek() == '\n' || peek() == '\r') {
					consumeNewline();
					continue;
				}
				return;
			}
		}
		parseEscapeAfterBackslash(builder);
	}
	private void parseEscapeAfterBackslash(StringBuilder builder) {
		var character = peek();
		switch (character) {
			case 'b' -> builder.append('\b');
			case 't' -> builder.append('\t');
			case 'n' -> builder.append('\n');
			case 'f' -> builder.append('\f');
			case 'r' -> builder.append('\r');
			case '"' -> builder.append('"');
			case '\\' -> builder.append('\\');
			case 'u' -> {
				appendCodePoint(builder, 4);
				return;
			}
			case 'U' -> {
				appendCodePoint(builder, 8);
				return;
			}
			default -> throw error("invalid escape '\\" + character + "'");
		}
		advance();
	}
	private void appendCodePoint(StringBuilder builder, int digits) {
		advance();
		if (position + digits > length) throw error("Incomplete Unicode escape");
		var value = 0;
		for (var index = 0; index < digits; index++) {
			var digit = Character.digit(peek(), 16);
			if (digit < 0) throw error("Invalid Unicode escape");
			value = value * 16 + digit;
			advance();
		}
		if (value > 0x10FFFF || value >= 0xD800 && value <= 0xDFFF) throw error("Invalid code point in escape");
		builder.appendCodePoint(value);
	}
	private String readScalarToken() {
		var start = position;
		while (!atEnd() && (peek() == ' ' || !isValueTerminator(peek()))) {
			if (peek() == ' ') {
				var soFar = text.substring(start, position);
				if (DATE.matcher(soFar).matches() && startsWithTimeAfterSpace()) {
					advance();
					continue;
				}
				break;
			}
			advance();
		}
		if (start == position) throw error("expected a value");
		return text.substring(start, position);
	}
	private boolean startsWithTimeAfterSpace() {
		var matcher = TIME_HEAD.matcher(text);
		matcher.region(position + 1, length);
		return matcher.lookingAt();
	}
	private boolean isValueTerminator(char character) {
		return character == ' '
			|| character == '\t'
			|| character == '\n'
			|| character == '\r'
			|| character == '#'
			|| character == ','
			|| character == ']'
			|| character == '}';
	}
	private Object classifyScalar(String token, int line, int column) {
		return switch (token) {
			case "true" -> Boolean.TRUE;
			case "false" -> Boolean.FALSE;
			case "inf", "+inf" -> Double.POSITIVE_INFINITY;
			case "-inf" -> Double.NEGATIVE_INFINITY;
			case "nan", "+nan", "-nan" -> Double.NaN;
			default -> classifyValue(token, line, column);
		};
	}
	private Object classifyValue(String token, int line, int column) {
		if (isDateTime(token)) return new TomlTemporal(token);
		if (PREFIXED_INTEGER.matcher(token).matches()) return parsePrefixedInteger(token, line, column);
		if (INTEGER.matcher(token).matches()) return parseInteger(token, line, column);
		if (FLOAT.matcher(token).matches()) return Double.parseDouble(token.replace("_", ""));
		throw new TomlParseException("invalid value '" + token + "'", line, column);
	}
	private Object parseInteger(String token, int line, int column) {
		try {
			var value = Long.parseLong(token.replace("_", ""));
			if (value >= Integer.MIN_VALUE && value <= Integer.MAX_VALUE) return (int) value;
			return value;
		} catch (NumberFormatException exception) {
			throw new TomlParseException("integer out of range '" + token + "'", line, column);
		}
	}
	private Object parsePrefixedInteger(String token, int line, int column) {
		try {
			var radix = token.startsWith("0x") ? 16 : token.startsWith("0o") ? 8 : 2;
			var value = Long.parseLong(token.substring(2).replace("_", ""), radix);
			if (value >= Integer.MIN_VALUE && value <= Integer.MAX_VALUE) return (int) value;
			return value;
		} catch (NumberFormatException exception) {
			throw new TomlParseException("integer out of range '" + token + "'", line, column);
		}
	}
	private boolean isDateTime(String token) {
		if (DATE.matcher(token).matches()) return isValidDate(token);
		if (TIME.matcher(token).matches()) return isValidTime(token);
		var matcher = DATETIME.matcher(token);
		if (!matcher.matches()) return false;
		if (!isValidDate(matcher.group(1)) || !isValidTime(matcher.group(2))) return false;
		var offset = matcher.group(3);
		if (offset == null || offset.equalsIgnoreCase("Z")) return true;
		var hours = Integer.parseInt(offset.substring(1, 3));
		var minutes = Integer.parseInt(offset.substring(4, 6));
		return hours <= 23 && minutes <= 59;
	}
	private boolean isValidDate(String token) {
		try {
			LocalDate.parse(token);
			return true;
		} catch (DateTimeParseException exception) {
			return false;
		}
	}
	private boolean isValidTime(String token) {
		var hours = Integer.parseInt(token.substring(0, 2));
		var minutes = Integer.parseInt(token.substring(3, 5));
		var seconds = Integer.parseInt(token.substring(6, 8));
		return hours <= 23 && minutes <= 59 && seconds <= 60;
	}
	private void skipAll() {
		while (!atEnd()) {
			var character = peek();
			if (character == ' ' || character == '\t' || character == '\n') advance();
			else if (character == '\r') consumeNewline();
			else if (character == '#') skipComment();
			else return;
		}
	}
	private void skipInlineWhitespace() {
		while (peek() == ' ' || peek() == '\t') advance();
	}
	private void skipComment() {
		while (!atEnd() && peek() != '\n' && peek() != '\r') advance();
	}
	private void finishLine() {
		skipInlineWhitespace();
		if (peek() == '#') skipComment();
		if (atEnd()) return;
		if (peek() == '\n' || peek() == '\r') {
			consumeNewline();
			return;
		}
		throw error("expected end of line");
	}
	private void consumeNewline() {
		if (peek() == '\r') {
			advance();
			if (peek() != '\n') throw error("bare carriage return");
			advance();
			return;
		}
		if (peek() == '\n') {
			advance();
			return;
		}
		throw error("expected a newline");
	}
	private int countRun(char character) {
		var count = 0;
		while (position + count < length && text.charAt(position + count) == character) count++;
		return count;
	}
	private boolean startsWith(String value) {
		return text.startsWith(value, position);
	}
	private char peek() {
		return peek(0);
	}
	private char peek(int offset) {
		var index = position + offset;
		return index < length ? text.charAt(index) : '\0';
	}
	private void expect(char character) {
		if (peek() != character) throw error("expected '" + character + "'");
		advance();
	}
	private boolean atEnd() {
		return position >= length;
	}
	private void advance() {
		var character = text.charAt(position++);
		if (character == '\n') {
			line++;
			column = 1;
		} else column++;
	}
	private TomlParseException error(String message) {
		return new TomlParseException(message, line, column);
	}
}
