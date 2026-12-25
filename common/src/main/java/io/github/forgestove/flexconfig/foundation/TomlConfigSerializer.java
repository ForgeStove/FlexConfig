package io.github.forgestove.flexconfig.foundation;
import com.mojang.logging.LogUtils;
import io.github.forgestove.flexconfig.api.ConfigTranslationKeys;
import io.github.forgestove.flexconfig.api.annotation.Category;
import io.github.forgestove.flexconfig.api.annotation.ColorValue;
import io.github.forgestove.flexconfig.api.registration.ConfigCondition;
import io.github.forgestove.flexconfig.api.registration.ConfigValueRegistry;
import io.github.forgestove.flexconfig.foundation.FieldRange.Allowed;
import io.github.forgestove.flexconfig.foundation.toml.TomlHexInt;
import io.github.forgestove.flexconfig.foundation.toml.TomlParser;
import io.github.forgestove.flexconfig.foundation.toml.TomlTable;
import io.github.forgestove.flexconfig.foundation.toml.TomlWriter;
import io.github.forgestove.flexconfig.platform.FlexConfigClientServices;
import io.github.forgestove.flexconfig.platform.FlexConfigServices;
import io.github.forgestove.flexconfig.platform.services.CommentService;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;

import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
public class TomlConfigSerializer<C> implements ConfigSerializer<C> {
	private static final String KEYBINDS_SECTION = "-keybinds-";
	private static final Logger LOGGER = LogUtils.getLogger();
	private final Class<C> configClass;
	private final String translationPrefix;
	private Path targetPath;
	public TomlConfigSerializer(Class<C> configClass, String modId) {
		this.configClass = configClass;
		validateTypes(configClass);
		translationPrefix = modId + ".config";
	}
	private static void validateTypes(Class<?> configClass) {
		validateType(configClass, new HashSet<>());
	}
	private static void validateType(Class<?> type, Set<Class<?>> visited) {
		if (!visited.add(type)) return;
		for (var field : FieldAccess.collectOrderedFields(type)) {
			if (!isEnabled(field)) continue;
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
	private static boolean isEnabled(Field field) {
		return isEnabled(field, field.getDeclaringClass().getSimpleName() + "." + field.getName());
	}
	private static boolean isEnabled(Field field, String path) {
		try {
			return ConfigCondition.evaluate(field);
		} catch (RuntimeException e) {
			LOGGER.warn("Failed to evaluate condition of option '{}', skipping it", path, e);
			return false;
		}
	}
	private static boolean isColorField(Field field) {
		if (!field.isAnnotationPresent(ColorValue.class)) return false;
		var type = field.getType();
		if (type == int.class || type == Integer.class) return true;
		var shape = FieldAccess.elementShape(field);
		while (shape != null && shape.isCollection()) shape = shape.element();
		return shape != null && (shape.raw() == int.class || shape.raw() == Integer.class);
	}
	private static @Nullable Object toTomlValue(Field field, @Nullable Object value, String path) {
		if (value == null) return warnNull(path, "value is null");
		return toTomlElement(field, value, path);
	}
	@Nullable
	private static Object toTomlElement(Field field, @Nullable Object value, String path) {
		if (value == null) return warnNull(path, "value is null");
		if (isColorField(field)) {
			if (value instanceof Integer color) return new TomlHexInt(color, field.getAnnotation(ColorValue.class).value());
			if (!(value instanceof List<?>) && !value.getClass().isArray()) return warnNull(path, "color value is not an integer");
		}
		var adapter = ConfigValueRegistry.adapterFor(value.getClass());
		if (adapter != null) return adapter.encode(value);
		if (value.getClass().isArray()) return toTomlList(field, FieldAccess.arrayToList(value), path);
		if (value instanceof List<?> list) return toTomlList(field, list, path);
		if (!isConfigObject(value.getClass())) return warnNull(path, "unsupported type " + value.getClass().getName());
		return objectConfig(value, path);
	}
	private static boolean isConfigObject(Class<?> type) {
		var name = type.getName();
		return !name.startsWith("java.") && !name.startsWith("javax.") && !name.startsWith("com.mojang.") && !name.startsWith(
			"net.minecraft.");
	}
	@Nullable
	private static List<Object> toTomlList(Field field, List<?> list, String path) {
		var result = new ArrayList<>(list.size());
		for (var i = 0; i < list.size(); i++) {
			var element = list.get(i);
			var elementPath = path + "[" + i + "]";
			if (element == null) {
				warnNull(elementPath, "list contains a null element");
				return null;
			}
			var converted = toTomlElement(field, element, elementPath);
			if (converted == null) return null;
			result.add(converted);
		}
		return result;
	}
	private static TomlTable objectConfig(Object value, String path) {
		var config = table();
		for (var subField : FieldAccess.collectOrderedFields(value.getClass())) {
			var subPath = path + "." + subField.getName();
			if (!isEnabled(subField, subPath)) continue;
			var subValue = toTomlElement(subField, FieldAccess.getFieldValue(subField, value), subPath);
			if (subValue != null) config.set(subField.getName(), subValue);
		}
		return config;
	}
	@Nullable
	private static Object warnNull(String path, String reason) {
		LOGGER.warn("Skipping option '{}': {}", path, reason);
		return null;
	}
	private static List<Object> toList(Field field, @Nullable ElementType shape, List<?> raw, String path) {
		if (shape == null) throw invalid(path, raw, "raw List without an element type is not supported");
		var result = new ArrayList<>(raw.size());
		for (var i = 0; i < raw.size(); i++) result.add(toElement(field, shape, raw.get(i), path + "[" + i + "]"));
		return result;
	}
	private static Object toElement(Field field, ElementType shape, @Nullable Object element, String path) {
		if (element == null) throw invalid(path, null, "list contains a null element");
		if (shape.isList()) {
			if (!(element instanceof List<?> nested)) throw invalid(path, element, "nested list element is not a list");
			return toList(field, shape.element(), nested, path);
		}
		if (shape.isArray()) {
			if (!(element instanceof List<?> nested)) throw invalid(path, element, "nested array element is not a list");
			return FieldAccess.listToArray(shape.raw().getComponentType(), toList(field, shape.element(), nested, path));
		}
		return convert(field, shape.raw(), element, path);
	}
	private static Object convert(Field field, Class<?> type, Object value, String path) {
		var colorValue = field.getAnnotation(ColorValue.class);
		if (colorValue != null && (type == int.class || type == Integer.class)) {
			var color = parseColor(value, colorValue.value());
			if (color == null) throw invalid(path, value, "is not a valid color");
			var corrected = correct(field, type, color, path);
			if (corrected == null) throw invalid(path, value, "does not satisfy the field constraints");
			return corrected;
		}
		var adapter = ConfigValueRegistry.adapterFor(type);
		if (adapter != null) {
			Object converted;
			try {
				converted = adapter.decode(type, value);
			} catch (RuntimeException e) {
				throw invalid(path, value, "does not match type " + type.getSimpleName(), e);
			}
			if (converted == null) throw invalid(path, value, "does not match type " + type.getSimpleName());
			var corrected = correct(field, type, converted, path);
			if (corrected == null) throw invalid(path, converted, "does not satisfy the field constraints");
			return corrected;
		}
		if (type.isArray()) {
			if (!(value instanceof List<?> raw)) throw invalid(path, value, "does not match type " + type.getSimpleName());
			var shape = FieldAccess.elementShape(field);
			if (shape == null) throw invalid(path, value, "array element type is missing");
			return FieldAccess.listToArray(type.getComponentType(), toList(field, shape, raw, path));
		}
		if (List.class.isAssignableFrom(type)) {
			if (!(value instanceof List<?> raw)) throw invalid(path, value, "does not match type List");
			var shape = FieldAccess.elementShape(field);
			if (shape == null) throw invalid(path, value, "uses a raw List; declare a generic element type");
			return toList(field, shape, raw, path);
		}
		if (value instanceof TomlTable config && !FieldAccess.isSimpleType(type) && isConfigObject(type))
			return readObject(type, config, path);
		if (type.isInstance(value)) return value;
		throw invalid(path, value, "does not match type " + type.getSimpleName());
	}
	private static @Nullable Object correct(Field field, Class<?> type, Object value, String path) {
		if (type == int.class || type == Integer.class) return FieldValidators.correct(field, (Integer) value, path);
		if (type == long.class || type == Long.class) return FieldValidators.correct(field, (Long) value, path);
		if (type == double.class || type == Double.class) return FieldValidators.correct(field, (Double) value, path);
		if (type == float.class || type == Float.class) return FieldValidators.correct(field, (Float) value, path);
		if (type == String.class) return FieldValidators.correct(field, (String) value, path);
		return value;
	}
	/**
	 * 颜色写成 {@code "#RRGGBB"} 或 {@code "#AARRGGBB"}；读取也接受 {@code [r, g, b]} 和 {@code [r, g, b, a]}。
	 * {@code hasAlpha} 为 {@code false} 时与写入（{@link TomlWriter} 只输出低 24 位）和 UI 保持一致：忽略 alpha，高 8 位清零。
	 */
	static @Nullable Integer parseColor(Object value, boolean hasAlpha) {
		if (value instanceof Number number) {
			var color = number.intValue();
			return hasAlpha ? color : color & 0xFFFFFF;
		}
		if (value instanceof String text) {
			var hex = text.startsWith("#") ? text.substring(1) : text;
			if (hex.startsWith("0x") || hex.startsWith("0X")) hex = hex.substring(2);
			if (hex.length() != 6 && hex.length() != 8) return null;
			try {
				var color = (int) Long.parseLong(hex, 16);
				if (!hasAlpha) return color & 0xFFFFFF;
				return hex.length() == 6 ? color | 0xFF000000 : color;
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
			if (!hasAlpha) return red << 16 | green << 8 | blue;
			return alpha << 24 | red << 16 | green << 8 | blue;
		}
		return null;
	}
	private static @Nullable Integer channel(Object value) {
		return value instanceof Number number ? Math.clamp(number.intValue(), 0, 255) : null;
	}
	private static Object readObject(Class<?> type, TomlTable config, String path) {
		var instance = FieldAccess.newInstance(type);
		if (instance == null) throw invalid(path, config, "cannot instantiate nested object type " + type.getSimpleName());
		for (var subField : FieldAccess.collectOrderedFields(type)) {
			var subPath = path + "." + subField.getName();
			if (!isEnabled(subField, subPath)) continue;
			var raw = config.get(subField.getName());
			if (raw == null) continue;
			applyValue(instance, subField, raw, subPath);
		}
		return instance;
	}
	private static IllegalArgumentException invalid(String path, @Nullable Object value, String reason) {
		return new IllegalArgumentException("Option '%s': %s (value: %s)".formatted(path, reason, value));
	}
	private static Object requireCategory(Field field, Object category, String path) {
		var value = FieldAccess.getFieldValue(field, category);
		if (value == null) throw invalid(path, null, "category must not be null");
		return value;
	}
	private static IllegalArgumentException invalid(String path, @Nullable Object value, String reason, Throwable cause) {
		return new IllegalArgumentException("Option '%s': %s (value: %s)".formatted(path, reason, value), cause);
	}
	private static void writeKeybinds(TomlTable toml, Map<String, String> keybinds) {
		if (keybinds.isEmpty()) return;
		var section = table();
		keybinds.forEach(section::set);
		toml.set(KEYBINDS_SECTION, section);
	}
	private static Map<String, String> readKeybinds(@Nullable TomlTable toml) {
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
	private static TomlTable table() {
		return new TomlTable();
	}
	private static void applyValue(Object category, Field field, Object value, String path) {
		try {
			FieldAccess.setFieldValue(field, category, convert(field, field.getType(), value, path));
		} catch (IllegalArgumentException e) {
			if (e.getMessage() != null && e.getMessage().startsWith("Option '")) throw e;
			throw invalid(path, value, "failed to read value", e);
		} catch (RuntimeException e) {
			throw invalid(path, value, "failed to read value", e);
		}
	}
	@Override
	public void setTargetPath(Path targetPath) {
		this.targetPath = targetPath;
	}
	@Override
	public @Nullable Loaded<C> load() throws SerializationException {
		var path = targetPath();
		if (!Files.exists(path)) return null;
		TomlTable table;
		try {
			table = TomlParser.parse(Files.readString(path, StandardCharsets.UTF_8));
		} catch (Exception e) {
			throw new SerializationException(e);
		}
		var config = deserializeFrom(table);
		return new Loaded<>(config, readKeybinds(table));
	}
	@Override
	public C deserializeFrom(String content) throws SerializationException {
		try {
			return deserializeFrom(TomlParser.parse(content));
		} catch (SerializationException e) {
			throw e;
		} catch (Exception e) {
			throw new SerializationException(e);
		}
	}
	@Override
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
	@Override
	public String serializeToString(C config, Map<String, String> keybinds) throws SerializationException {
		try {
			var toml = toConfig(config);
			writeKeybinds(toml, keybinds);
			return new TomlWriter().writeToString(toml);
		} catch (Exception e) {
			throw new SerializationException(e);
		}
	}
	private Path targetPath() {
		if (targetPath == null) throw new IllegalStateException("Config target path has not been resolved yet");
		return targetPath;
	}
	private TomlTable toConfig(C config) throws SerializationException {
		var toml = table();
		try {
			if (config == null) throw new IllegalArgumentException("Config instance must not be null");
			for (var categoryField : getCategoryFields()) {
				var path = categoryField.getName();
				if (!isEnabled(categoryField, path)) continue;
				categoryField.setAccessible(true);
				writeCategory(toml, categoryField.get(config), path);
			}
			return toml;
		} catch (Exception e) {
			throw new SerializationException(e);
		}
	}
	private C deserializeFrom(TomlTable config) throws SerializationException {
		try {
			var instance = newInstance();
			var flat = isFlatLayout(config);
			for (var categoryField : getCategoryFields()) {
				var path = categoryField.getName();
				if (!isEnabled(categoryField, path)) continue;
				readCategory(config, config, path, path, requireCategory(categoryField, instance, path), flat);
			}
			return instance;
		} catch (SerializationException e) {
			throw e;
		} catch (Exception e) {
			throw new SerializationException(e);
		}
	}
	private boolean isFlatLayout(TomlTable config) {
		for (var categoryField : getCategoryFields()) if (config.getTable(categoryField.getName()) != null) return false;
		return true;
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
	private void writeCategory(TomlTable parent, @Nullable Object category, String path) throws IllegalAccessException {
		if (category == null) throw invalid(path, null, "category must not be null");
		var name = path.substring(path.lastIndexOf('.') + 1);
		var comment = translate("category." + path);
		if (comment != null) parent.setComment(name, " " + comment.trim());
		var section = table();
		parent.set(name, section);
		for (var field : FieldAccess.collectOrderedFields(category.getClass())) {
			var fieldName = field.getName();
			var fieldPath = path + "." + fieldName;
			if (!isEnabled(field, fieldPath)) continue;
			field.setAccessible(true);
			if (field.isAnnotationPresent(Category.class)) {
				writeCategory(section, field.get(category), fieldPath);
				continue;
			}
			var value = toTomlValue(field, field.get(category), fieldPath);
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
		appendCommentLine(sb, patternComment(field));
		if (tooltip != null) for (var line : tooltip.split("\n")) appendCommentLine(sb, line);
		return sb.toString();
	}
	private static void appendCommentLine(StringBuilder sb, @Nullable String line) {
		if (line == null) return;
		if (!sb.isEmpty()) sb.append("\n");
		sb.append(" ").append(line);
	}
	private @Nullable String rangeComment(Field field) {
		var range = FieldRange.of(field);
		if (range == null) return null;
		var source = commentSource();
		if (source == null) return null;
		var key = range instanceof Allowed ? "flexconfig.comment.allowed" : "flexconfig.comment.range";
		var template = source.get(key);
		return template == null ? null : template.formatted(range.display());
	}
	private @Nullable String patternComment(Field field) {
		var pattern = FieldPattern.of(field);
		if (pattern == null) return null;
		var source = commentSource();
		if (source == null) return null;
		var template = source.get("flexconfig.comment.pattern");
		return template == null ? null : template.formatted(pattern.display());
	}
	private @Nullable String translate(String key) {
		var source = commentSource();
		return source == null ? null : source.get("%s.%s".formatted(translationPrefix, key));
	}
	private static @Nullable CommentService commentSource() {
		return FlexConfigServices.PLATFORM.isClient() ? ClientComments.SOURCE : null;
	}
	private static final class ClientComments {
		private static final CommentService SOURCE = FlexConfigClientServices.COMMENTS;
	}
	private void readCategory(TomlTable root, TomlTable config, String categoryName, String path, Object category, boolean flat) {
		TomlTable subConfig = config.getTable(categoryName);
		for (var field : FieldAccess.collectOrderedFields(category.getClass())) {
			var fieldName = field.getName();
			var fieldPath = path + "." + fieldName;
			if (!isEnabled(field, fieldPath)) continue;
			if (field.isAnnotationPresent(Category.class)) {
				var subCategory = requireCategory(field, category, fieldPath);
				if (subConfig != null) readCategory(root, subConfig, fieldName, fieldPath, subCategory, flat);
				else if (flat) readCategory(root, root, fieldName, fieldPath, subCategory, true);
				continue;
			}
			Object value = subConfig != null ? subConfig.get(fieldName) : null;
			if (value == null && flat) value = root.get(fieldName);
			if (value == null) continue;
			applyValue(category, field, value, fieldPath);
		}
	}
}
