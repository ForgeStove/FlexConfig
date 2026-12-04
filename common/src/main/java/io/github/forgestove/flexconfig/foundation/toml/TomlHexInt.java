package io.github.forgestove.flexconfig.foundation.toml;
/** 以十六进制整数写出的值；解析后仍是普通整数。 */
public record TomlHexInt(int value, boolean alpha) {}
