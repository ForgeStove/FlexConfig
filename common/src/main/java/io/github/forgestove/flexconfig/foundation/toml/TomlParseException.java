package io.github.forgestove.flexconfig.foundation.toml;
/** 解析失败，包含出错位置的行列号（从 1 开始）。 */
public class TomlParseException extends RuntimeException {
	private final int line;
	private final int column;
	public TomlParseException(String message, int line, int column) {
		super("line %d, column %d: %s".formatted(line, column, message));
		this.line = line;
		this.column = column;
	}
	public int line() {
		return line;
	}
	public int column() {
		return column;
	}
}
