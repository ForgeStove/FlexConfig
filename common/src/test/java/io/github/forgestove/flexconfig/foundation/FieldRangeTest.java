package io.github.forgestove.flexconfig.foundation;
import io.github.forgestove.flexconfig.api.annotation.Range;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.util.Objects;
class FieldRangeTest {
	private static FieldRange range(String name) throws NoSuchFieldException {
		return Objects.requireNonNull(FieldRange.of(field(name)), "range for " + name);
	}
	private static String errorOf(String name) {
		return Assertions.assertThrows(IllegalArgumentException.class, () -> FieldRange.of(field(name))).getMessage();
	}
	private static Field field(String name) throws NoSuchFieldException {
		return Fixture.class.getDeclaredField(name);
	}
	@Test
	void returnsNullForUnannotatedField() throws NoSuchFieldException {
		Assertions.assertNull(FieldRange.of(field("unannotated")));
	}
	@Test
	void inclusiveIntIntervalDisplaysAllowsClampsAndSupportsSlider() throws NoSuchFieldException {
		var range = range("inclusiveInt");
		Assertions.assertEquals("[0, 100]", range.display());
		Assertions.assertTrue(range.sliderCompatible());
		Assertions.assertTrue(range.allows(0));
		Assertions.assertTrue(range.allows(100));
		Assertions.assertFalse(range.allows(-1));
		Assertions.assertFalse(range.allows(101));
		Assertions.assertTrue(range.allows(5.5));
		Assertions.assertTrue(range.allows(100.0));
		Assertions.assertFalse(range.allows(100.1));
		Assertions.assertEquals(0, range.clamp(-5));
		Assertions.assertEquals(100, range.clamp(150));
		Assertions.assertEquals(50, range.clamp(50));
	}
	@Test
	void openIntIntervalExcludesEndpointsAndClampsInward() throws NoSuchFieldException {
		var range = range("openInt");
		Assertions.assertEquals("(0, 10)", range.display());
		Assertions.assertFalse(range.sliderCompatible());
		Assertions.assertFalse(range.allows(0));
		Assertions.assertFalse(range.allows(10));
		Assertions.assertTrue(range.allows(1));
		Assertions.assertTrue(range.allows(9));
		Assertions.assertFalse(range.allows(-1));
		Assertions.assertFalse(range.allows(11));
		Assertions.assertEquals(1, range.clamp(-1));
		Assertions.assertEquals(1, range.clamp(0));
		Assertions.assertEquals(5, range.clamp(5));
		Assertions.assertEquals(9, range.clamp(10));
		Assertions.assertEquals(9, range.clamp(11));
	}
	@Test
	void singlePointInclusiveIntervalAllowsOnlyThatValue() throws NoSuchFieldException {
		var range = range("singlePoint");
		Assertions.assertEquals("[3, 3]", range.display());
		Assertions.assertTrue(range.sliderCompatible());
		Assertions.assertTrue(range.allows(3));
		Assertions.assertFalse(range.allows(2));
		Assertions.assertFalse(range.allows(4));
		Assertions.assertEquals(3, range.clamp(1));
		Assertions.assertEquals(3, range.clamp(5));
	}
	@Test
	void halfOpenDoubleIntervalTrimsDisplayAndClampsToBounds() throws NoSuchFieldException {
		var range = range("openMinDouble");
		Assertions.assertEquals("(0, 1.5]", range.display());
		Assertions.assertFalse(range.sliderCompatible());
		Assertions.assertFalse(range.allows(0.0));
		Assertions.assertTrue(range.allows(0.0001));
		Assertions.assertTrue(range.allows(1.5));
		Assertions.assertFalse(range.allows(1.6));
		Assertions.assertEquals(1.5, range.clamp(10.0));
		Assertions.assertTrue(range.allows(range.clamp(0.0)));
		Assertions.assertEquals(0.5, range.clamp(0.5));
	}
	@Test
	void doubleIntervalWithTrailingZeroBoundsDropsZeroFractionInDisplay() throws NoSuchFieldException {
		var range = range("decimalDouble");
		Assertions.assertEquals("[0, 2]", range.display());
		Assertions.assertTrue(range.sliderCompatible());
		Assertions.assertTrue(range.allows(0.0));
		Assertions.assertTrue(range.allows(2.0));
		Assertions.assertFalse(range.allows(2.1));
		Assertions.assertEquals(2.0, range.clamp(3.0));
	}
	@Test
	void omittedMinUsesTypeMinimumAndIsNotSliderCompatible() throws NoSuchFieldException {
		var range = range("omittedMin");
		Assertions.assertEquals("[-2147483648, 10]", range.display());
		Assertions.assertFalse(range.sliderCompatible());
		Assertions.assertTrue(range.allows(Integer.MIN_VALUE));
		Assertions.assertTrue(range.allows(10));
		Assertions.assertFalse(range.allows(11));
		Assertions.assertFalse(range.allows(-2147483649L));
		Assertions.assertEquals(10, range.clamp(100));
		Assertions.assertEquals(Integer.MIN_VALUE, range.clamp(Integer.MIN_VALUE));
	}
	@Test
	void omittedMaxFloatUsesTypeMaximumAndIsNotSliderCompatible() throws NoSuchFieldException {
		var range = range("omittedMax");
		Assertions.assertEquals("[-5.5, 3.4028235E38]", range.display());
		Assertions.assertFalse(range.sliderCompatible());
		Assertions.assertTrue(range.allows(-5.5f));
		Assertions.assertTrue(range.allows(0f));
		Assertions.assertTrue(range.allows(Float.MAX_VALUE));
		Assertions.assertFalse(range.allows(-6f));
		Assertions.assertEquals(-5.5f, range.clamp(-10f));
		Assertions.assertEquals(Float.MAX_VALUE, range.clamp(Float.MAX_VALUE));
	}
	@Test
	void allowedSetChecksMembershipWithNumericEqualityAndClampRejectsNonMembers() throws NoSuchFieldException {
		var range = range("allowedInt");
		Assertions.assertEquals("{1, 2, 3}", range.display());
		Assertions.assertFalse(range.sliderCompatible());
		Assertions.assertTrue(range.allows(1));
		Assertions.assertTrue(range.allows(2L));
		Assertions.assertTrue(range.allows(2.0));
		Assertions.assertFalse(range.allows(2.5));
		Assertions.assertFalse(range.allows(4));
		Assertions.assertEquals(3, range.clamp(3));
		Assertions.assertNull(range.clamp(4));
	}
	@Test
	void allowedDoubleSetFormatsDecimalsAndRejectsNonMembers() throws NoSuchFieldException {
		var range = range("allowedDouble");
		Assertions.assertEquals("{0.5, 1.5}", range.display());
		Assertions.assertFalse(range.sliderCompatible());
		Assertions.assertTrue(range.allows(0.5));
		Assertions.assertFalse(range.allows(2.0));
		Assertions.assertEquals(0.5, range.clamp(0.5));
		Assertions.assertNull(range.clamp(0.0));
	}
	@Test
	void stringLengthRangeAcceptsNonNegativeBounds() throws NoSuchFieldException {
		var range = range("lengthRange");
		Assertions.assertEquals("[0, 10]", range.display());
		Assertions.assertTrue(range.sliderCompatible());
		Assertions.assertTrue(range.allows(10));
		Assertions.assertFalse(range.allows(11));
		Assertions.assertEquals(10, range.clamp(20));
	}
	@Test
	void negativeLengthBoundsAreRejected() {
		Assertions.assertEquals("Option 'negativeLength' has a negative length bound", errorOf("negativeLength"));
		Assertions.assertEquals("Option 'negativeLengthSet' has a negative length bound", errorOf("negativeLengthSet"));
	}
	@Test
	void longIntervalsAndOpenLongClampingWork() throws NoSuchFieldException {
		var range = range("longRange");
		Assertions.assertEquals("[0, 5000000000]", range.display());
		Assertions.assertTrue(range.allows(3_000_000_000L));
		Assertions.assertFalse(range.allows(5_000_000_001L));
		Assertions.assertEquals(5_000_000_000L, range.clamp(6_000_000_000L));
		var open = range("openLong");
		Assertions.assertEquals("(0, 10)", open.display());
		Assertions.assertEquals(1L, open.clamp(0L));
		Assertions.assertEquals(9L, open.clamp(10L));
	}
	@Test
	void rangeExpressionIsTrimmedBeforeParsing() throws NoSuchFieldException {
		var range = range("trimmed");
		Assertions.assertEquals("[0, 10]", range.display());
		Assertions.assertTrue(range.sliderCompatible());
	}
	@Test
	void rejectsEmptyRangeExpression() {
		Assertions.assertEquals("Option 'emptyRange' has an empty range", errorOf("emptyRange"));
	}
	@Test
	void rejectsUnsupportedFieldTypes() {
		Assertions.assertEquals("Option 'unsupportedRange' uses a range on unsupported type Object", errorOf("unsupportedRange"));
	}
	@Test
	void rejectsEmptyAndInvertedIntervals() {
		Assertions.assertEquals("Option 'invertedRange' has an invalid range '[5, 1]': empty interval", errorOf("invertedRange"));
		Assertions.assertEquals("Option 'emptyOpenInterval' has an invalid range '[1, 1)': empty interval", errorOf("emptyOpenInterval"));
	}
	@Test
	void rejectsMalformedIntervalSyntax() {
		Assertions.assertEquals("Option 'missingBracket' has an invalid range '0, 10': missing brackets", errorOf("missingBracket"));
		Assertions.assertEquals("Option 'tooShort' has an invalid range '1': missing brackets", errorOf("tooShort"));
		Assertions.assertEquals("Option 'missingComma' has an invalid range '[10]': expected 'min,max'", errorOf("missingComma"));
		Assertions.assertEquals(
			"Option 'bothBoundsEmpty' has an invalid range '[,]': at least one bound is required",
			errorOf("bothBoundsEmpty")
		);
	}
	@Test
	void rejectsMalformedSetSyntax() {
		Assertions.assertEquals("Option 'duplicateSet' has an invalid range '{1, 1}': duplicate value 1", errorOf("duplicateSet"));
		Assertions.assertEquals("Option 'trailingCommaSet' has an invalid range '{1,}': empty value", errorOf("trailingCommaSet"));
		Assertions.assertEquals("Option 'emptySet' has an invalid range '{}': empty set", errorOf("emptySet"));
	}
	@Test
	void rejectsNonFiniteAndNonNumericBounds() {
		Assertions.assertEquals(
			"Option 'nonFiniteBound' has an invalid range '[0, Infinity]': non-finite bound Infinity",
			errorOf("nonFiniteBound")
		);
		var badNumber = Assertions.assertThrows(IllegalArgumentException.class, () -> FieldRange.of(field("badNumber")));
		Assertions.assertEquals("Option 'badNumber' has an invalid range '[a, 10]'", badNumber.getMessage());
		Assertions.assertInstanceOf(NumberFormatException.class, badNumber.getCause());
		var badSetNumber = Assertions.assertThrows(IllegalArgumentException.class, () -> FieldRange.of(field("badSetNumber")));
		Assertions.assertEquals("Option 'badSetNumber' has an invalid range '{1, oops}'", badSetNumber.getMessage());
		Assertions.assertInstanceOf(NumberFormatException.class, badSetNumber.getCause());
	}
	@SuppressWarnings("unused")
	private static class Fixture {
		@Range("[0, 100]") static int inclusiveInt;
		@Range("(0, 10)") static int openInt;
		@Range("[3, 3]") static int singlePoint;
		@Range("(0, 1.5]") static double openMinDouble;
		@Range("[0.0, 2.0]") static double decimalDouble;
		@Range("[, 10]") static int omittedMin;
		@Range("[-5.5, )") static float omittedMax;
		@Range("{1, 2, 3}") static int allowedInt;
		@Range("{ 0.5, 1.5 }") static double allowedDouble;
		@Range("[0, 10]") static String lengthRange;
		@Range("[-1, 5]") static String negativeLength;
		@Range("{-1, 2}") static String negativeLengthSet;
		@Range("[0, 5000000000]") static long longRange;
		@Range("(0, 10)") static long openLong;
		@Range("  [ 0 , 10 ]  ") static int trimmed;
		@Range("") static int emptyRange;
		@Range("[0, 10]") static Object unsupportedRange;
		@Range("[5, 1]") static int invertedRange;
		@Range("[1, 1)") static int emptyOpenInterval;
		@Range("0, 10") static int missingBracket;
		@Range("1") static int tooShort;
		@Range("[10]") static int missingComma;
		@Range("[,]") static int bothBoundsEmpty;
		@Range("{1, 1}") static int duplicateSet;
		@Range("{1,}") static int trailingCommaSet;
		@Range("{}") static int emptySet;
		@Range("[0, Infinity]") static double nonFiniteBound;
		@Range("[a, 10]") static int badNumber;
		@Range("{1, oops}") static int badSetNumber;
		static int unannotated;
	}
}
