package io.github.forgestove.flexconfig.foundation;
import io.github.forgestove.flexconfig.api.annotation.Regex;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.util.Objects;
import java.util.regex.PatternSyntaxException;
class FieldPatternTest {
	private static FieldPattern pattern(String name) throws NoSuchFieldException {
		return Objects.requireNonNull(FieldPattern.of(field(name)), "pattern for " + name);
	}
	private static Field field(String name) throws NoSuchFieldException {
		return Fixture.class.getDeclaredField(name);
	}
	@Test
	void returnsNullForUnannotatedField() throws NoSuchFieldException {
		Assertions.assertNull(FieldPattern.of(field("unannotated")));
	}
	@Test
	void matchesWholeValueAgainstPattern() throws NoSuchFieldException {
		var pattern = pattern("lowerOnly");
		Assertions.assertEquals("[a-z]+", pattern.display());
		Assertions.assertTrue(pattern.matches("abc"));
		Assertions.assertFalse(pattern.matches("ABC"));
		Assertions.assertFalse(pattern.matches("abc1"));
		Assertions.assertFalse(pattern.matches(""));
	}
	@Test
	void matchesDigitsAndDisplaysEscapedSource() throws NoSuchFieldException {
		var pattern = pattern("threeDigits");
		Assertions.assertEquals("\\d{3}", pattern.display());
		Assertions.assertTrue(pattern.matches("123"));
		Assertions.assertFalse(pattern.matches("12"));
		Assertions.assertFalse(pattern.matches("1234"));
		Assertions.assertFalse(pattern.matches("12a"));
	}
	@Test
	void emptyPatternMatchesOnlyEmptyString() throws NoSuchFieldException {
		var pattern = pattern("emptyPattern");
		Assertions.assertEquals("", pattern.display());
		Assertions.assertTrue(pattern.matches(""));
		Assertions.assertFalse(pattern.matches("a"));
	}
	@Test
	void rejectsInvalidRegexWithFieldNameInMessage() {
		var exception = Assertions.assertThrows(IllegalArgumentException.class, () -> FieldPattern.of(field("unclosedClass")));
		Assertions.assertEquals("Option 'unclosedClass' has an invalid pattern '[': Unclosed character class", exception.getMessage());
		Assertions.assertInstanceOf(PatternSyntaxException.class, exception.getCause());
	}
	@Test
	void rejectsPatternOnNonStringField() {
		var exception = Assertions.assertThrows(IllegalArgumentException.class, () -> FieldPattern.of(field("wrongType")));
		Assertions.assertEquals("Option 'wrongType' uses a pattern on unsupported type int", exception.getMessage());
	}
	@SuppressWarnings("unused")
	private static class Fixture {
		@Regex("[a-z]+") static String lowerOnly;
		@Regex("\\d{3}") static String threeDigits;
		@Regex("") static String emptyPattern;
		@Regex("[") static String unclosedClass;
		@Regex(".*") static int wrongType;
		static String unannotated;
	}
}
