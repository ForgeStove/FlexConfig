package io.github.forgestove.flexconfig.foundation.toml;
/** 保留原始文本的日期时间值，反序列化时不会被视为字符串。 */
public record TomlTemporal(String text) {}
