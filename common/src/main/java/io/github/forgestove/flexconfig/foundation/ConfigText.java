package io.github.forgestove.flexconfig.foundation;
public sealed interface ConfigText {
	ConfigText MULTIPLE_ERRORS = translatable("flexconfig.validator.multiple_errors");
	ConfigText WARN_CHEAT_TOOLTIP = translatable("flexconfig.warn.cheat.tooltip");
	ConfigText KEYBINDS_LABEL = translatable("flexconfig.keybinds");
	static ConfigText empty() {
		return literal("");
	}
	static ConfigText literal(String text) {
		return new Literal(text);
	}
	static ConfigText translatable(String key, Object... args) {
		TranslationKeyRegistry.record(key);
		return new Translatable(key, args);
	}
	default ConfigText copy() {
		return this;
	}
	default ConfigText append(ConfigText sibling) {
		return new Composite(this, sibling);
	}
	default ConfigText append(String text) {
		return append(literal(text));
	}
	record Literal(String text) implements ConfigText {}
	record Translatable(String key, Object[] args) implements ConfigText {}
	record Composite(ConfigText left, ConfigText right) implements ConfigText {}
}
