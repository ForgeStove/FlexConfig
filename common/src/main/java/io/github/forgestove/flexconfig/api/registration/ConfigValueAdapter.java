package io.github.forgestove.flexconfig.api.registration;
import org.jetbrains.annotations.Nullable;
public interface ConfigValueAdapter<T> {
	@Nullable Object encode(T value);
	@Nullable T decode(Class<?> type, Object value);
	String format(Class<?> type, T value);
	@Nullable T parse(Class<?> type, String text);
}
