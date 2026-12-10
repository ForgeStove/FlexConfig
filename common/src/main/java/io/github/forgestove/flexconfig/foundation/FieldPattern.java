package io.github.forgestove.flexconfig.foundation;
import io.github.forgestove.flexconfig.api.annotation.Regex;
import org.jetbrains.annotations.Nullable;

import java.lang.reflect.Field;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;
final class FieldPattern {
	private final Pattern pattern;
	private FieldPattern(Pattern pattern) {
		this.pattern = pattern;
	}
	static @Nullable FieldPattern of(Field field) {
		var annotation = field.getAnnotation(Regex.class);
		if (annotation == null) return null;
		if (field.getType() != String.class)
			throw new IllegalArgumentException("Option '%s' uses a pattern on unsupported type %s".formatted(
				field.getName(),
				field.getType().getSimpleName()
			));
		try {
			return new FieldPattern(Pattern.compile(annotation.value()));
		} catch (PatternSyntaxException exception) {
			throw new IllegalArgumentException(
				"Option '%s' has an invalid pattern '%s': %s".formatted(field.getName(), annotation.value(), exception.getDescription()),
				exception
			);
		}
	}
	boolean matches(String value) {
		return pattern.matcher(value).matches();
	}
	String display() {
		return pattern.pattern();
	}
}
