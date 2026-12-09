package io.github.forgestove.flexconfig.foundation;
import com.mojang.logging.LogUtils;
import io.github.forgestove.flexconfig.api.ConfigTranslationKeys;
import io.github.forgestove.flexconfig.api.annotation.Category;
import io.github.forgestove.flexconfig.api.annotation.ColorValue;
import io.github.forgestove.flexconfig.api.annotation.DoubleRange;
import io.github.forgestove.flexconfig.api.annotation.FloatRange;
import io.github.forgestove.flexconfig.api.annotation.IntRange;
import io.github.forgestove.flexconfig.api.annotation.LongRange;
import io.github.forgestove.flexconfig.api.annotation.StringLength;
import io.github.forgestove.flexconfig.api.registration.ConfigValueRegistry;
import io.github.forgestove.flexconfig.foundation.client.Translation;
import io.github.forgestove.flexconfig.foundation.toml.TomlHexInt;
import io.github.forgestove.flexconfig.foundation.toml.TomlParser;
import io.github.forgestove.flexconfig.foundation.toml.TomlTable;
import io.github.forgestove.flexconfig.foundation.toml.TomlWriter;
import io.github.forgestove.flexconfig.platform.FlexConfigServices;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
public class ConfigSerializer<C> {
	private static final String KEYBINDS_SECTION = "-keybinds-";
	private static final Logger LOGGER = LogUtils.getLogger();
	private final Class<C> configClass;
	private final String translationPrefix;
	private Path targetPath;
	private ConfigSerializer(Builder<C> builder) {
		configClass = builder.configClass;
		validateTypes(configClass);
		translationPrefix = ConfigStore.getModId(configClass) + ".config";
	}
	public static <C> Builder<C> builder(Class<C> configClass) {
		return new Builder<>(configClass);
	}
	public static void validateTypes(Class<?> configClass) {
		validateType(configClass, new HashSet<>());
	}
	private static void validateType(Class<?> type, Set<Class<?>> visited) {
		if (!visited.add(type)) return;
		for (var field : FieldAccess.collectOrderedFields(type)) {
			var shape = FieldAccess.elementShape(field);
			if (shape == null) validateInstantiable(field.getType(), field, visited);
			else validateShape(shape, field, visited);
		}
	}
	private static void validateShape(ElementType shape, Field field, Set<Class<?>> visited) {
		validateInstantiable(shape.raw(), field, visited);
		if (shape.element() != null) validateShape(shape.element(), field, visited);
	}
	private static void validateInstantiable(Class<?> type, Field field, Set<Class<?>> visited) {
		type = FieldAccess.boxed(type);
		if (ConfigValueRegistry.adapterFor(type) != null || FieldAccess.isSimpleType(type) || !isConfigObject(type)) return;
		try {
			var constructor = type.getDeclaredConstructor();
			if (!constructor.trySetAccessible())
				throw new IllegalArgumentException("Config type %s used by field '%s' must have an accessible no-arg constructor".formatted(
					type.getName(),
					field.getName()
				));
		} catch (NoSuchMethodException e) {
			throw new IllegalArgumentException(
				"Config type %s used by field '%s' must declare a no-arg constructor".formatted(
					type.getName(),
					field.getName()
			), e
			);
		}
		validateType(type, visited);
	}
	private static @Nullable Object toTomlValue(Field field, @Nullable Object value) {
		if (value == null) return warnNull(field, "value is null");
		return toTomlElement(field, value);
	}
	@Nullable
	private static Object toTomlElement(Field field, @Nullable Object value) {
		if (value == null) return warnNull(field, "value is null");
		if ((field.getType() == int.class || field.getType() == Integer.class) && field.isAnnotationPresent(ColorValue.class)) {
			if (!(value instanceof Integer color)) return warnNull(field, "color value is not an integer");
			return new TomlHexInt(color, field.getAnnotation(ColorValue.class).value());
		}
		if (value instanceof Double number && !Double.isFinite(number)) return warnNull(field, "value is not a finite number");
		if (value instanceof Float number && !Float.isFinite(number)) return warnNull(field, "value is not a finite number");
		var adapter = ConfigValueRegistry.adapterFor(value.getClass());
		if (adapter != null) return adapter.encode(value);
		if (value.getClass().isArray()) return toTomlList(field, FieldAccess.arrayToList(value));
		if (value instanceof List<?> list) return toTomlList(field, list);
		if (!isConfigObject(value.getClass())) return warnNull(field, "unsupported type " + value.getClass().getName());
		return objectConfig(value);
	}
	private static boolean isConfigObject(Class<?> type) {
		var name = type.getName();
		return !name.startsWith("java.") && !name.startsWith("javax.") && !name.startsWith("com.mojang.") && !name.startsWith(
			"net.minecraft.");
	}
	@Nullable
	private static List<Object> toTomlList(Field field, List<?> list) {
		var result = new ArrayList<>(list.size());
		for (var element : list) {
			if (element == null) {
				warnNull(field, "list contains a null element");
				return null;
			}
			var converted = toTomlElement(field, element);
			if (converted == null) return null;
			result.add(converted);
		}
		return result;
	}
	private static TomlTable objectConfig(Object value) {
		var config = inMemory();
		for (var subField : FieldAccess.collectOrderedFields(value.getClass())) {
			var subValue = toTomlElement(subField, FieldAccess.getFieldValue(subField, value));
			if (subValue != null) config.set(subField.getName(), subValue);
		}
		return config;
	}
	@Nullable
	private static Object warnNull(Field field, String reason) {
		LOGGER.warn("Skipping option '{}': {}", field.getName(), reason);
		return null;
	}
	@Nullable
	private static List<Object> toList(Field field, @Nullable ElementType shape, List<?> raw) {
		if (shape == null) {
			LOGGER.warn("Skipping option '{}': raw List without an element type is not supported", field.getName());
			return null;
		}
		var result = new ArrayList<>(raw.size());
		for (var element : raw) {
			var converted = toElement(field, shape, element);
			if (converted == null) return null;
			result.add(converted);
		}
		return result;
	}
	@Nullable
	private static Object toElement(Field field, ElementType shape, @Nullable Object element) {
		if (element == null) return warnNull(field, "list contains a null element");
		if (shape.isList()) {
			if (!(element instanceof List<?> nested)) return warnNull(field, "nested list element is not a list");
			return toList(field, shape.element(), nested);
		}
		if (shape.isArray()) {
			if (!(element instanceof List<?> nested)) return warnNull(field, "nested array element is not a list");
			var list = toList(field, shape.element(), nested);
			return list == null ? null : FieldAccess.listToArray(shape.raw().getComponentType(), list);
		}
		var converted = convert(field, shape.raw(), element, false);
		return converted == null ? warnNull(field, "list element does not match " + shape.raw().getSimpleName()) : converted;
	}
	private static @Nullable Object convert(Field field, Class<?> type, Object value, boolean validate) {
		if ((field.getType() == int.class || field.getType() == Integer.class) && field.isAnnotationPresent(ColorValue.class)) {
			var color = parseColor(value, field.getAnnotation(ColorValue.class).value());
			if (color == null) return null;
			return validate ? correct(field, type, color) : color;
		}
		var adapter = ConfigValueRegistry.adapterFor(type);
		if (adapter != null) {
			var converted = adapter.decode(type, value);
			if (converted == null) return null;
			return validate ? correct(field, type, converted) : converted;
		}
		if (type.isArray()) {
			if (!(value instanceof List<?> raw)) return null;
			var shape = FieldAccess.elementShape(field);
			if (shape == null) return null;
			var list = toList(field, shape, raw);
			return list == null ? null : FieldAccess.listToArray(type.getComponentType(), list);
		}
		if (List.class.isAssignableFrom(type)) {
			if (!(value instanceof List<?> raw)) return null;
			var shape = FieldAccess.elementShape(field);
			if (shape == null) {
				LOGGER.warn("Option '{}' uses a raw List; declare a generic element type", field.getName());
				return null;
			}
			return toList(field, shape, raw);
		}
		if (value instanceof TomlTable config && !FieldAccess.isSimpleType(type) && isConfigObject(type))
			return readObject(field, type, config);
		return type.isInstance(value) ? value : null;
	}
	private static @Nullable Object correct(Field field, Class<?> type, Object value) {
		if (type == int.class || type == Integer.class) return FieldValidators.correct(field, (Integer) value);
		if (type == long.class || type == Long.class) return FieldValidators.correct(field, (Long) value);
		if (type == double.class || type == Double.class) return FieldValidators.correct(field, (Double) value);
		if (type == float.class || type == Float.class) return FieldValidators.correct(field, (Float) value);
		if (type == String.class) return FieldValidators.correct(field, (String) value);
		return value;
	}
	/** 颜色写成 {@code "#RRGGBB"} 或 {@code "#AARRGGBB"}；读取也接受 {@code [r, g, b]} 和 {@code [r, g, b, a]}。 */
	private static @Nullable Integer parseColor(Object value, boolean hasAlpha) {
		if (value instanceof Number number) return number.intValue();
		if (value instanceof String text) {
			var hex = text.startsWith("#") ? text.substring(1) : text;
			if (hex.startsWith("0x") || hex.startsWith("0X")) hex = hex.substring(2);
			if (hex.length() != 6 && hex.length() != 8) return null;
			try {
				var color = (int) Long.parseLong(hex, 16);
				return hex.length() == 6 && hasAlpha ? color | 0xFF000000 : color;
			} catch (NumberFormatException exception) {
				return null;
			}
		}
		if (value instanceof List<?> list && (list.size() == 3 || list.size() == 4)) {
			var red = channel(list.get(0));
			var green = channel(list.get(1));
			var blue = channel(list.get(2));
			var alpha = list.size() == 4 ? channel(list.get(3)) : Integer.valueOf(hasAlpha ? 255 : 0);
			if (red == null || green == null || blue == null || alpha == null) return null;
			return alpha << 24 | red << 16 | green << 8 | blue;
		}
		return null;
	}
	private static @Nullable Integer channel(Object value) {
		return value instanceof Number number ? Math.clamp(number.intValue(), 0, 255) : null;
	}
	@Nullable
	private static Object readObject(Field field, Class<?> type, TomlTable config) {
		var instance = FieldAccess.newInstance(type);
		if (instance == null) return warnNull(field, "cannot instantiate nested object type " + type.getSimpleName());
		for (var subField : FieldAccess.collectOrderedFields(type)) {
			var raw = config.get(subField.getName());
			if (raw == null) continue;
			try {
				if (!applyValue(instance, subField, raw)) LOGGER.warn(
					"Ignoring nested field '{}': value '{}' does not match type {}",
					subField.getName(),
					raw,
					subField.getType().getSimpleName()
				);
			} catch (Exception e) {
				LOGGER.warn("Ignoring option '{}': failed to read nested value", subField.getName(), e);
			}
		}
		return instance;
	}
	private static void writeKeybinds(TomlTable toml, Map<String, String> keybinds) {
		if (keybinds.isEmpty()) return;
		var section = inMemory();
		keybinds.forEach(section::set);
		toml.set(KEYBINDS_SECTION, section);
	}
	public static Map<String, String> readKeybinds(@Nullable TomlTable toml) {
		var result = new LinkedHashMap<String, String>();
		Object raw = toml == null ? null : toml.get(KEYBINDS_SECTION);
		if (raw instanceof TomlTable section) flatten(section, "", result);
		return result;
	}
	private static void flatten(TomlTable config, String prefix, Map<String, String> out) {
		for (var entry : config.entrySet()) {
			var path = prefix.isEmpty() ? entry.getKey() : prefix + "." + entry.getKey();
			var value = entry.getValue();
			if (value instanceof TomlTable sub) flatten(sub, path, out);
			else if (value instanceof String string) out.put(path, string);
		}
	}
	public static @Nullable TomlTable read(Path path) throws SerializationException {
		if (!Files.exists(path)) return null;
		try {
			return TomlParser.parse(Files.readString(path, StandardCharsets.UTF_8));
		} catch (Exception e) {
			throw new SerializationException(e);
		}
	}
	public static TomlTable inMemory() {
		return new TomlTable();
	}
	private static boolean applyValue(Object category, Field field, Object value) throws IllegalAccessException {
		field.setAccessible(true);
		var converted = convert(field, field.getType(), value, true);
		if (converted == null) return false;
		field.set(category, converted);
		return true;
	}
	public void setTargetPath(Path targetPath) {
		this.targetPath = targetPath;
	}
	public void serialize(C config, Map<String, String> keybinds) throws SerializationException {
		try {
			var toml = toConfig(config);
			writeKeybinds(toml, keybinds);
			var target = targetPath();
			Files.createDirectories(target.getParent());
			new TomlWriter().write(toml, target);
		} catch (Exception e) {
			throw new SerializationException(e);
		}
	}
	public String writeToString(C config) throws SerializationException {
		try {
			return new TomlWriter().writeToString(toConfig(config));
		} catch (Exception e) {
			throw new SerializationException(e);
		}
	}
	public @Nullable TomlTable read() throws SerializationException {
		return read(targetPath());
	}
	private Path targetPath() {
		if (targetPath == null) throw new IllegalStateException("Config target path has not been resolved yet");
		return targetPath;
	}
	private TomlTable toConfig(C config) throws SerializationException {
		var toml = inMemory();
		try {
			for (var categoryField : getCategoryFields()) {
				categoryField.setAccessible(true);
				writeCategory(toml, categoryField.get(config), categoryField.getName());
			}
			return toml;
		} catch (Exception e) {
			throw new SerializationException(e);
		}
	}
	public C deserializeFrom(TomlTable config) throws SerializationException {
		try {
			var instance = newInstance();
			var fallbackValues = buildFlatValueMap(config);
			for (var categoryField : getCategoryFields()) {
				categoryField.setAccessible(true);
				readCategory(config, categoryField.getName(), categoryField.get(instance), fallbackValues);
			}
			return instance;
		} catch (Exception e) {
			throw new SerializationException(e);
		}
	}
	private Field[] getCategoryFields() {
		List<Field> list = new ArrayList<>();
		for (var field : FieldAccess.collectOrderedFields(configClass))
			if (field.isAnnotationPresent(Category.class)) list.add(field);
		return list.toArray(new Field[0]);
	}
	private C newInstance() throws SerializationException {
		try {
			return configClass.getDeclaredConstructor().newInstance();
		} catch (ReflectiveOperationException e) {
			throw new SerializationException(e);
		}
	}
	private void writeCategory(TomlTable parent, Object category, String path) throws IllegalAccessException {
		var name = path.substring(path.lastIndexOf('.') + 1);
		var comment = translate("category." + path);
		if (comment != null) parent.setComment(name, " " + comment.trim());
		var section = inMemory();
		parent.set(name, section);
		for (var field : FieldAccess.collectOrderedFields(category.getClass())) {
			field.setAccessible(true);
			var fieldName = field.getName();
			if (field.isAnnotationPresent(Category.class)) {
				writeCategory(section, field.get(category), "%s.%s".formatted(path, fieldName));
				continue;
			}
			var value = toTomlValue(field, field.get(category));
			if (value == null) continue;
			var fieldComment = buildFieldComment(path, field);
			if (!fieldComment.isEmpty()) section.setComment(fieldName, fieldComment);
			section.set(fieldName, value);
		}
	}
	private String buildFieldComment(String categorySnake, Field field) {
		var optionKey = "option.%s.%s".formatted(categorySnake, field.getName());
		var title = translate(optionKey);
		var tooltip = translate(ConfigTranslationKeys.tooltip(optionKey));
		var sb = new StringBuilder();
		appendCommentLine(sb, title);
		appendCommentLine(sb, rangeComment(field));
		if (tooltip != null) for (var line : tooltip.split("\n")) appendCommentLine(sb, line);
		return sb.toString();
	}
	private static void appendCommentLine(StringBuilder sb, @Nullable String line) {
		if (line == null) return;
		if (!sb.isEmpty()) sb.append("\n");
		sb.append(" ").append(line);
	}
	private @Nullable String rangeComment(Field field) {
		var range = range(field);
		if (range == null) return null;
		var template = FlexConfigServices.PLATFORM.isClient() ? Translation.getString("flexconfig.comment.range") : null;
		return template == null ? null : template.formatted(range.min(), range.max());
	}
	private static @Nullable Range range(Field field) {
		var intRange = field.getAnnotation(IntRange.class);
		if (intRange != null) {
			if (intRange.min() == Integer.MIN_VALUE && intRange.max() == Integer.MAX_VALUE) return null;
			return new Range(Integer.toString(intRange.min()), Integer.toString(intRange.max()));
		}
		var longRange = field.getAnnotation(LongRange.class);
		if (longRange != null) {
			if (longRange.min() == Long.MIN_VALUE && longRange.max() == Long.MAX_VALUE) return null;
			return new Range(Long.toString(longRange.min()), Long.toString(longRange.max()));
		}
		var floatRange = field.getAnnotation(FloatRange.class);
		if (floatRange != null) {
			if (floatRange.min() == -Float.MAX_VALUE && floatRange.max() == Float.MAX_VALUE) return null;
			return new Range(decimal(floatRange.min()), decimal(floatRange.max()));
		}
		var doubleRange = field.getAnnotation(DoubleRange.class);
		if (doubleRange != null) {
			if (doubleRange.min() == -Double.MAX_VALUE && doubleRange.max() == Double.MAX_VALUE) return null;
			return new Range(decimal(doubleRange.min()), decimal(doubleRange.max()));
		}
		var stringLength = field.getAnnotation(StringLength.class);
		if (stringLength != null) {
			if (stringLength.min() == 0 && stringLength.max() == Integer.MAX_VALUE) return null;
			return new Range(Integer.toString(stringLength.min()), Integer.toString(stringLength.max()));
		}
		return null;
	}
	private static String decimal(float value) {
		return trimZero(Float.toString(value));
	}
	private static String decimal(double value) {
		return trimZero(Double.toString(value));
	}
	private static String trimZero(String value) {
		return value.endsWith(".0") ? value.substring(0, value.length() - 2) : value;
	}
	private record Range(String min, String max) {}
	private String translate(String key) {
		if (translationPrefix == null || !FlexConfigServices.PLATFORM.isClient()) return null;
		key = "%s.%s".formatted(translationPrefix, key);
		return Translation.getString(key);
	}
	private Map<String, Object> buildFlatValueMap(TomlTable config) {
		var map = new HashMap<String, Object>();
		buildFlatValueMapRecursive(config, map);
		return map;
	}
	private void buildFlatValueMapRecursive(TomlTable config, Map<String, Object> map) {
		for (var entry : config.entrySet()) {
			var key = entry.getKey();
			var value = entry.getValue();
			if (value instanceof TomlTable sub) buildFlatValueMapRecursive(sub, map);
			else map.putIfAbsent(key, value);
		}
	}
	private void readCategory(TomlTable config, String categoryName, Object category, Map<String, Object> fallbackValues) throws
		IllegalAccessException {
		TomlTable subConfig = config.getTable(categoryName);
		for (var field : FieldAccess.collectOrderedFields(category.getClass())) {
			field.setAccessible(true);
			if (field.isAnnotationPresent(Category.class)) {
				readCategory(subConfig != null ? subConfig : config, field.getName(), field.get(category), fallbackValues);
				continue;
			}
			Object value = subConfig != null ? subConfig.get(field.getName()) : null;
			if (value == null && fallbackValues != null) value = fallbackValues.get(field.getName());
			if (value == null) continue;
			try {
				if (!applyValue(category, field, value)) LOGGER.warn(
					"Ignoring option '{}': value '{}' does not match type {}",
					field.getName(),
					value,
					field.getType().getSimpleName()
				);
			} catch (Exception e) {
				LOGGER.warn("Ignoring option '{}': failed to read value '{}'", field.getName(), value, e);
			}
		}
	}
	public static class Builder<C> {
		private final Class<C> configClass;
		private Builder(Class<C> configClass) {
			this.configClass = configClass;
		}
		public ConfigSerializer<C> build() {
			return new ConfigSerializer<>(this);
		}
	}
}
