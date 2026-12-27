package io.github.forgestove.flexconfig.foundation.ui.core;
import io.github.forgestove.flexconfig.foundation.ConfigText;
import io.github.forgestove.flexconfig.foundation.TranslationKeyRegistry;
import org.jspecify.annotations.Nullable;
public sealed interface UiText {
	static UiText empty() {
		return literal("");
	}
	static UiText literal(String text) {
		return new Literal(text, UiStyle.EMPTY);
	}
	static UiText translatable(@com.demonwav.mcdev.annotations.Translatable(foldMethod = true) String key, Object... args) {
		TranslationKeyRegistry.record(key);
		return new Translatable(key, fallbackName(key), args, UiStyle.EMPTY);
	}
	private static String fallbackName(String key) {
		if (key.endsWith(".tooltip") || key.endsWith(".unit")) return "";
		var dot = key.lastIndexOf('.');
		return key.substring(dot + 1);
	}
	static UiText nativeText(Object value) {
		return new Native(value, UiStyle.EMPTY);
	}
	static UiText from(ConfigText text) {
		if (text instanceof ConfigText.Literal literal) return literal(literal.text());
		if (text instanceof ConfigText.Translatable translatable) return translatable(translatable.key(), translatable.args());
		var composite = (ConfigText.Composite) text;
		return from(composite.left()).append(from(composite.right()));
	}
	static @Nullable UiText fromNullable(@Nullable ConfigText text) {
		return text == null ? null : from(text);
	}
	static @Nullable UiText from(@Nullable Object component) {
		return component == null ? null : nativeText(component);
	}
	UiStyle style();
	default UiText copy() {
		return this;
	}
	default UiText append(UiText sibling) {
		return new Composite(this, sibling, UiStyle.EMPTY);
	}
	default UiText append(String text) {
		return append(literal(text));
	}
	default UiText withStyle(UiStyle extra) {
		var merged = style().merge(extra);
		if (this instanceof Literal text) return new Literal(text.text(), merged);
		if (this instanceof Translatable text) return new Translatable(text.key(), text.fallback(), text.args(), merged);
		if (this instanceof Native text) return new Native(text.value(), merged);
		var text = (Composite) this;
		return new Composite(text.left(), text.right(), merged);
	}
	default UiText replaceText(String content) {
		return new Literal(content, style());
	}
	default String getString() {
		return UiTexts.getString(this);
	}
	default int width() {
		return UiTexts.width(this);
	}
	default boolean isEmpty() {
		return getString().isEmpty();
	}
	record Literal(String text, UiStyle style) implements UiText {}
	record Translatable(String key, @Nullable String fallback, Object[] args, UiStyle style) implements UiText {}
	record Native(Object value, UiStyle style) implements UiText {}
	record Composite(UiText left, UiText right, UiStyle style) implements UiText {}
}
