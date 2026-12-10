package io.github.forgestove.flexconfig.foundation.schema;
import io.github.forgestove.flexconfig.api.RestartType;
import io.github.forgestove.flexconfig.api.annotation.ColorValue;
import io.github.forgestove.flexconfig.foundation.ConfigText;
import io.github.forgestove.flexconfig.foundation.ElementType;
import org.jetbrains.annotations.Nullable;

import java.lang.reflect.Field;
public record Option(
	String key,
	String path,
	String groupKey,
	int order,
	String name,
	ConfigText title,
	ConfigText tooltip,
	boolean warnCheat,
	Class<?> valueType,
	Field field,
	@Nullable ElementType elementType,
	@Nullable RestartType restartType,
	@Nullable ColorValue colorValue,
	@Nullable SliderRange sliderRange,
	@Nullable Validator validator,
	@Nullable ChangeCallback changeCallback,
	Object defaultValue,
	boolean hasDefault,
	Reader reader,
	Writer writer,
	@Nullable ElementSchema elementSchema
) {
	public boolean isCollection() {
		return elementType != null;
	}
	public Object read(Object instance) {
		return reader.read(instance);
	}
	public void write(Object instance, Object value) {
		writer.write(instance, value);
	}
	public interface Reader {
		Object read(Object instance);
	}
	public interface Writer {
		void write(Object instance, Object value);
	}
	public interface Validator {
		@Nullable ConfigText validate(Object value);
	}
	public interface ChangeCallback {
		void onChange(Object oldValue, Object newValue);
	}
	public record SliderRange(double min, double max, double step) {
		public double stepOrAuto() {
			return step > 0 ? step : Math.max(0.01, (max - min) / 100);
		}
	}
}
