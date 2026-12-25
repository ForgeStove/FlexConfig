package io.github.forgestove.flexconfig.api.registration;
import org.jspecify.annotations.Nullable;

import java.awt.Point;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
public class ConfigValueRegistry {
	private static final List<Entry> ADAPTERS = new CopyOnWriteArrayList<>();
	static {
		register(Boolean.class, new BooleanAdapter());
		var numbers = new NumberAdapter();
		register(Byte.class, numbers);
		register(Short.class, numbers);
		register(Integer.class, numbers);
		register(Long.class, numbers);
		register(Float.class, numbers);
		register(Double.class, numbers);
		register(Character.class, new CharacterAdapter());
		register(String.class, new StringAdapter());
		register(Enum.class, new EnumAdapter());
		register(Point.class, new PointAdapter());
	}
	public static void register(Class<?> type, ConfigValueAdapter<?> adapter) {
		var boxed = boxed(type);
		ADAPTERS.removeIf(entry -> entry.type == boxed);
		ADAPTERS.add(new Entry(boxed, adapter));
	}
	@SuppressWarnings("unchecked")
	public static @Nullable ConfigValueAdapter<Object> adapterFor(Class<?> type) {
		var boxed = boxed(type);
		for (var entry : ADAPTERS) if (entry.type == boxed) return (ConfigValueAdapter<Object>) entry.adapter;
		for (var entry : ADAPTERS) if (entry.type.isAssignableFrom(boxed)) return (ConfigValueAdapter<Object>) entry.adapter;
		return null;
	}
	private static Class<?> boxed(Class<?> type) {
		if (type == int.class) return Integer.class;
		if (type == boolean.class) return Boolean.class;
		if (type == long.class) return Long.class;
		if (type == float.class) return Float.class;
		if (type == double.class) return Double.class;
		if (type == byte.class) return Byte.class;
		if (type == short.class) return Short.class;
		if (type == char.class) return Character.class;
		return type;
	}
	private record Entry(Class<?> type, ConfigValueAdapter<?> adapter) {}
	private static final class BooleanAdapter implements ConfigValueAdapter<Object> {
		@Override
		public Object encode(Object value) {
			return value;
		}
		@Override
		public Object decode(Class<?> type, Object value) {
			return value instanceof Boolean bool ? bool : null;
		}
		@Override
		public String format(Class<?> type, Object value) {
			return String.valueOf(value);
		}
		@Override
		public Object parse(Class<?> type, String text) {
			if (text.equals("true")) return Boolean.TRUE;
			if (text.equals("false")) return Boolean.FALSE;
			return null;
		}
	}
	private static final class NumberAdapter implements ConfigValueAdapter<Object> {
		private static boolean isIntegral(Class<?> type) {
			return type == int.class || type == Integer.class
				|| type == long.class || type == Long.class
				|| type == byte.class || type == Byte.class
				|| type == short.class || type == Short.class;
		}
		@Override
		public Object encode(Object value) {
			return value;
		}
		@Override
		public Object decode(Class<?> type, Object value) {
			if (!(value instanceof Number num)) return null;
			if (isIntegral(type) && !Double.isFinite(num.doubleValue())) return null;
			if (type == int.class || type == Integer.class) return num.intValue();
			if (type == long.class || type == Long.class) return num.longValue();
			if (type == double.class || type == Double.class) return num.doubleValue();
			if (type == float.class || type == Float.class) return num.floatValue();
			if (type == byte.class || type == Byte.class) return num.byteValue();
			if (type == short.class || type == Short.class) return num.shortValue();
			return null;
		}
		@Override
		public String format(Class<?> type, Object value) {
			return String.valueOf(value);
		}
		@Override
		public Object parse(Class<?> type, String text) {
			try {
				if (type == int.class || type == Integer.class) return Integer.decode(text);
				if (type == long.class || type == Long.class) return Long.decode(text);
				if (type == double.class || type == Double.class) return Double.parseDouble(text);
				if (type == float.class || type == Float.class) return Float.parseFloat(text);
				if (type == byte.class || type == Byte.class) return Byte.parseByte(text);
				if (type == short.class || type == Short.class) return Short.parseShort(text);
			} catch (NumberFormatException ignored) {}
			return null;
		}
	}
	private static final class CharacterAdapter implements ConfigValueAdapter<Object> {
		@Override
		public Object encode(Object value) {
			return String.valueOf(value);
		}
		@Override
		public Object decode(Class<?> type, Object value) {
			return value instanceof String string && string.length() == 1 ? string.charAt(0) : null;
		}
		@Override
		public String format(Class<?> type, Object value) {
			return String.valueOf(value);
		}
		@Override
		public Object parse(Class<?> type, String text) {
			return text.length() == 1 ? text.charAt(0) : null;
		}
	}
	private static final class StringAdapter implements ConfigValueAdapter<Object> {
		@Override
		public Object encode(Object value) {
			return value;
		}
		@Override
		public Object decode(Class<?> type, Object value) {
			if (value instanceof String string) return string;
			if (!(value instanceof Number number)) return null;
			return Double.isFinite(number.doubleValue()) ? number.toString() : null;
		}
		@Override
		public String format(Class<?> type, Object value) {
			return String.valueOf(value);
		}
		@Override
		public Object parse(Class<?> type, String text) {
			return text;
		}
	}
	private static final class EnumAdapter implements ConfigValueAdapter<Object> {
		private static Object enumValue(Class<?> type, String name) {
			for (var constant : type.getEnumConstants()) if (((Enum<?>) constant).name().equals(name)) return constant;
			throw new IllegalArgumentException("No enum constant %s.%s".formatted(type.getCanonicalName(), name));
		}
		@Override
		public Object encode(Object value) {
			return ((Enum<?>) value).name();
		}
		@Override
		public Object decode(Class<?> type, Object value) {
			return value instanceof String name ? enumValue(type, name) : null;
		}
		@Override
		public String format(Class<?> type, Object value) {
			return ((Enum<?>) value).name();
		}
		@Override
		public Object parse(Class<?> type, String text) {
			try {
				return enumValue(type, text);
			} catch (IllegalArgumentException exception) {
				return null;
			}
		}
	}
	private static final class PointAdapter implements ConfigValueAdapter<Object> {
		@Override
		public Object encode(Object value) {
			var point = (Point) value;
			return List.of(point.x, point.y);
		}
		@Override
		public Object decode(Class<?> type, Object value) {
			if (!(value instanceof List<?> list)
				|| list.size() != 2
				|| !(list.get(0) instanceof Number x)
				|| !(list.get(1) instanceof Number y)) return null;
			var px = coord(x);
			var py = coord(y);
			return px == null || py == null ? null : new Point(px, py);
		}
		private static @Nullable Integer coord(Number number) {
			if (number instanceof Double || number instanceof Float) {
				var value = number.doubleValue();
				if (!Double.isFinite(value) || value < Integer.MIN_VALUE || value > Integer.MAX_VALUE) return null;
				return (int) value;
			}
			var value = number.longValue();
			if (value < Integer.MIN_VALUE || value > Integer.MAX_VALUE) return null;
			return (int) value;
		}
		@Override
		public String format(Class<?> type, Object value) {
			var point = (Point) value;
			return point.x + ", " + point.y;
		}
		@Override
		public Object parse(Class<?> type, String text) {
			var parts = text.split(",");
			if (parts.length != 2) return null;
			try {
				return new Point(Integer.parseInt(parts[0].trim()), Integer.parseInt(parts[1].trim()));
			} catch (NumberFormatException exception) {
				return null;
			}
		}
	}
}
