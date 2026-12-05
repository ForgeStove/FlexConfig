package io.github.forgestove.flexconfig.foundation;
import com.mojang.logging.LogUtils;
import io.github.forgestove.flexconfig.api.annotation.DoubleRange;
import io.github.forgestove.flexconfig.api.annotation.FloatRange;
import io.github.forgestove.flexconfig.api.annotation.IntRange;
import io.github.forgestove.flexconfig.api.annotation.LongRange;
import io.github.forgestove.flexconfig.api.annotation.StringLength;
import io.github.forgestove.flexconfig.foundation.client.Translation;
import io.github.forgestove.flexconfig.foundation.tree.ValueConfigNode.SliderRange;
import io.github.forgestove.flexconfig.foundation.tree.ValueConfigNode.ValueValidator;
import io.github.forgestove.flexconfig.foundation.ui.core.UiText;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

import java.lang.annotation.Annotation;
import java.lang.reflect.Field;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Predicate;
public class FieldValidators {
	private static final Logger LOGGER = LogUtils.getLogger();
	private static final Map<Class<?>, ValidatorFactory<?>> VALIDATOR_FACTORIES = Map.of(
		Integer.class,
		(ValidatorFactory<Integer>) field -> validator(
			field,
			IntRange.class,
			r -> validate(v -> v < r.min(), v -> v > r.max(), r.min(), r.max())
		),
		Long.class,
		(ValidatorFactory<Long>) field -> validator(
			field,
			LongRange.class,
			r -> validate(v -> v < r.min(), v -> v > r.max(), r.min(), r.max())
		),
		Float.class,
		(ValidatorFactory<Float>) field -> validator(
			field,
			FloatRange.class,
			r -> validate(v -> v < r.min(), v -> v > r.max(), r.min(), r.max())
		),
		Double.class,
		(ValidatorFactory<Double>) field -> validator(
			field,
			DoubleRange.class,
			r -> validate(v -> v < r.min(), v -> v > r.max(), r.min(), r.max())
		),
		String.class,
		(ValidatorFactory<String>) field -> validator(
			field,
			StringLength.class,
			r -> validate(v -> v.length() < r.min(), v -> v.length() > r.max(), r.min(), r.max())
		)
	);
	@SuppressWarnings("unchecked")
	public static @Nullable ValueValidator validatorFor(Class<?> type, Field valueField) {
		var factory = (ValidatorFactory<Object>) VALIDATOR_FACTORIES.get(type);
		var validator = factory == null ? null : factory.create(valueField);
		return validator == null ? null : validator::validate;
	}
	private static <V, A extends Annotation> @Nullable TypedValidator<V> validator(
		Field valueField,
		Class<A> annotationType,
		Function<A, TypedValidator<V>> validatorFactory
	) {
		var annotation = valueField.getAnnotation(annotationType);
		return annotation == null ? null : validatorFactory.apply(annotation);
	}
	private static <V> TypedValidator<V> validate(Predicate<V> belowMin, Predicate<V> aboveMax, Number min, Number max) {
		return value -> {
			if (belowMin.test(value)) return Translation.VALIDATOR_MIN.copy().append(String.valueOf(min));
			if (aboveMax.test(value)) return Translation.VALIDATOR_MAX.copy().append(String.valueOf(max));
			return null;
		};
	}
	public static @Nullable SliderRange sliderRange(Field field) {
		var intRange = field.getAnnotation(IntRange.class);
		if (intRange != null && intRange.slider()) return bounds(
			field,
			intRange.min() != Integer.MIN_VALUE,
			intRange.max() != Integer.MAX_VALUE,
			intRange.min(),
			intRange.max(),
			intRange.step()
		);
		var longRange = field.getAnnotation(LongRange.class);
		if (longRange != null && longRange.slider()) return bounds(
			field,
			longRange.min() != Long.MIN_VALUE,
			longRange.max() != Long.MAX_VALUE,
			longRange.min(),
			longRange.max(),
			longRange.step()
		);
		var floatRange = field.getAnnotation(FloatRange.class);
		if (floatRange != null && floatRange.slider()) return bounds(
			field,
			floatRange.min() != -Float.MAX_VALUE,
			floatRange.max() != Float.MAX_VALUE,
			floatRange.min(),
			floatRange.max(),
			floatRange.step()
		);
		var doubleRange = field.getAnnotation(DoubleRange.class);
		if (doubleRange != null && doubleRange.slider()) return bounds(
			field,
			doubleRange.min() != -Double.MAX_VALUE,
			doubleRange.max() != Double.MAX_VALUE,
			doubleRange.min(),
			doubleRange.max(),
			doubleRange.step()
		);
		return null;
	}
	private static SliderRange bounds(Field field, boolean hasMin, boolean hasMax, double min, double max, double step) {
		if (!hasMin || !hasMax)
			throw new IllegalArgumentException("Option '%s' sets slider = true, so its range must spell out both min and max".formatted(
				field.getName()));
		if (step < 0) throw new IllegalArgumentException("Option '%s' has a negative slider step".formatted(field.getName()));
		return new SliderRange(min, max, step);
	}
	public static int correct(Field field, int value) {
		var range = field.getAnnotation(IntRange.class);
		if (range == null) return value;
		var corrected = Mth.clamp(value, range.min(), range.max());
		if (corrected != value) corrected(field, value, corrected, range.min(), range.max());
		return corrected;
	}
	private static void corrected(Field field, Object from, Object to, Object min, Object max) {
		LOGGER.warn("Corrected '{}' from {} to {} (allowed {}..{})", field.getName(), from, to, min, max);
	}
	public static long correct(Field field, long value) {
		var range = field.getAnnotation(LongRange.class);
		if (range == null) return value;
		var corrected = Math.max(range.min(), Math.min(range.max(), value));
		if (corrected != value) corrected(field, value, corrected, range.min(), range.max());
		return corrected;
	}
	public static float correct(Field field, float value) {
		var range = field.getAnnotation(FloatRange.class);
		if (range == null || Float.isNaN(value)) return value;
		var corrected = Mth.clamp(value, range.min(), range.max());
		if (corrected != value) corrected(field, value, corrected, range.min(), range.max());
		return corrected;
	}
	public static double correct(Field field, double value) {
		var range = field.getAnnotation(DoubleRange.class);
		if (range == null || Double.isNaN(value)) return value;
		var corrected = Mth.clamp(value, range.min(), range.max());
		if (corrected != value) corrected(field, value, corrected, range.min(), range.max());
		return corrected;
	}
	@Nullable
	public static String correct(Field field, String value) {
		var range = field.getAnnotation(StringLength.class);
		if (range == null) return value;
		if (value.length() > range.max()) {
			LOGGER.warn("Truncated '{}' to {} characters (allowed {}..{})", field.getName(), range.max(), range.min(), range.max());
			return value.substring(0, range.max());
		}
		if (value.length() < range.min()) {
			LOGGER.warn("Ignoring '{}': length {} is below the minimum {}", field.getName(), value.length(), range.min());
			return null;
		}
		return value;
	}
	@FunctionalInterface
	private interface ValidatorFactory<V> {
		@Nullable TypedValidator<V> create(Field valueField);
	}
	@FunctionalInterface
	private interface TypedValidator<V> {
		@Nullable UiText validate(V value);
	}
}
