package io.github.forgestove.flexconfig.foundation.descriptor;
import io.github.forgestove.flexconfig.api.ConfigTranslationKeys;
import io.github.forgestove.flexconfig.api.ConfigType;
import io.github.forgestove.flexconfig.api.RestartType;
import io.github.forgestove.flexconfig.api.annotation.Category;
import io.github.forgestove.flexconfig.api.annotation.ColorValue;
import io.github.forgestove.flexconfig.api.annotation.OnChange;
import io.github.forgestove.flexconfig.api.annotation.RequiresRestart;
import io.github.forgestove.flexconfig.api.annotation.WarnCheat;
import io.github.forgestove.flexconfig.api.registration.ConfigCondition;
import io.github.forgestove.flexconfig.foundation.ConfigChangeDispatcher;
import io.github.forgestove.flexconfig.foundation.ConfigText;
import io.github.forgestove.flexconfig.foundation.FieldAccess;
import io.github.forgestove.flexconfig.foundation.FieldValidators;
import io.github.forgestove.flexconfig.foundation.tree.ValueConfigNode;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.lang.invoke.VarHandle;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
public final class DescriptorRegistryBuilder {
	private final Object defaultConfig;
	private final String modId;
	private final String fileName;
	private final ConfigType type;
	private final ValueRegistry registry;
	private final Map<String, ValueConfigNode> bindings = new LinkedHashMap<>();
	private final Map<String, ValueConfigNode> bindingsByPath = new HashMap<>();
	private DescriptorRegistryBuilder(Object defaultConfig, String modId, String fileName, ConfigType type) {
		this.defaultConfig = defaultConfig;
		this.modId = modId;
		this.fileName = fileName;
		this.type = type;
		registry = new ValueRegistry(modId, fileName);
	}
	public static @NotNull Built build(Object defaultConfig, String modId, String fileName, ConfigType type) {
		return new DescriptorRegistryBuilder(defaultConfig, modId, fileName, type).build();
	}
	private @NotNull Built build() {
		Arrays.stream(FieldAccess.collectOrderedFields(defaultConfig.getClass()))
			.filter(field -> field.isAnnotationPresent(Category.class))
			.filter(ConfigCondition::evaluate)
			.forEach(this::createCategory);
		return new Built(registry, bindings, bindingsByPath);
	}
	private void createCategory(Field categoryField) {
		var key = categoryField.getName();
		var title = ConfigText.translatable(ConfigTranslationKeys.category(modId, key));
		var icon = categoryField.getAnnotation(Category.class).value();
		registry.addGroup(new DescriptorGroup(key, null, title, null, icon), true);
		var defaultCategory = FieldAccess.getFieldValue(categoryField, defaultConfig);
		addCategoryChildren(categoryField.getType(), defaultCategory, List.of(categoryField), key);
	}
	private void addCategoryChildren(Class<?> categoryType, Object defaultCategory, List<Field> path, String groupKey) {
		for (var valueField : FieldAccess.collectOrderedFields(categoryType)) {
			if (valueField.isAnnotationPresent(Category.class)) {
				if (!ConfigCondition.evaluate(valueField) || !evaluatePathCondition(path)) continue;
				var subPath = new ArrayList<>(path);
				subPath.add(valueField);
				var subKey = buildPathKey(subPath);
				var title = ConfigText.translatable(ConfigTranslationKeys.category(modId, subKey));
				var icon = valueField.getAnnotation(Category.class).value();
				registry.addGroup(new DescriptorGroup(subKey, groupKey, title, null, icon), false);
				var defaultSub = FieldAccess.getFieldValue(valueField, defaultCategory);
				addCategoryChildren(valueField.getType(), defaultSub, subPath, subKey);
			} else addValue(defaultCategory, path, valueField, groupKey);
		}
	}
	private void addValue(Object defaultCategory, List<Field> path, Field valueField, String groupKey) {
		if (!ConfigCondition.evaluate(valueField) || !evaluatePathCondition(path)) return;
		var rawType = valueField.getType();
		var defaultValue = FieldAccess.getFieldValue(valueField, defaultCategory);
		var valueType = rawType.isArray() ? List.class : FieldAccess.boxed(rawType);
		var treeDefault = rawType.isArray() ? FieldAccess.arrayToList(defaultValue) : defaultValue;
		var elementType = FieldAccess.elementShape(valueField);
		var valueName = valueField.getName();
		var pathKey = buildPathKey(path);
		var titleKey = ConfigTranslationKeys.option(modId, pathKey, valueName);
		var fullPath = (pathKey.isEmpty() ? "" : pathKey + ".") + valueName;
		var title = ConfigText.translatable(titleKey);
		var tooltip = ConfigText.translatable(ConfigTranslationKeys.tooltip(titleKey));
		var warnCheat = valueField.isAnnotationPresent(WarnCheat.class);
		var colorValue = valueField.getAnnotation(ColorValue.class);
		var restartType = restartTypeOf(valueField);
		var reader = makePathValueReader(valueType, path, valueField);
		var writer = makePathValueWriter(valueType, path, valueField);
		var validator = FieldValidators.validatorFor(valueType, valueField);
		var sliderRange = FieldValidators.sliderRange(valueField);
		var changeCallback = makeChangeCallback(valueField, fullPath);
		var binding = ValueConfigNode.builder()
			.valueType(valueType)
			.field(valueField)
			.name(valueName)
			.path(fullPath)
			.title(title)
			.tooltip(tooltip)
			.warnCheat(warnCheat)
			.defaultValue(treeDefault)
			.colorValue(colorValue)
			.elementType(elementType)
			.valueReader(reader)
			.valueWriter(writer)
			.restartType(restartType)
			.changeCallback(changeCallback)
			.sliderRange(sliderRange)
			.validator(validator)
			.build();
		bindings.put(fullPath, binding);
		bindingsByPath.put(fullPath, binding);
		var group = registry.group(groupKey);
		var order = group == null ? 0 : group.children().size();
		registry.addValue(
			new ValueDescriptor(
				fullPath,
				fullPath,
				groupKey,
				order,
				valueName,
				title,
				tooltip,
				warnCheat,
				valueType,
				valueField,
				elementType,
				restartType,
				colorValue,
				sliderRange,
				reader,
				writer,
				validator,
				changeCallback,
				treeDefault,
				true
			)
		);
	}
	private static boolean evaluatePathCondition(@NotNull List<Field> path) {
		for (var field : path) if (!ConfigCondition.evaluate(field)) return false;
		return true;
	}
	private @NotNull String buildPathKey(@NotNull List<Field> fields) {
		if (fields.isEmpty()) return "";
		var builder = new StringBuilder();
		for (var field : fields) {
			if (!builder.isEmpty()) builder.append('.');
			builder.append(field.getName());
		}
		return builder.toString();
	}
	private @Nullable RestartType restartTypeOf(Field field) {
		var annotation = field.getAnnotation(RequiresRestart.class);
		if (annotation == null) return null;
		var restartType = annotation.value();
		if (!restartType.isValid(type)) throw new IllegalArgumentException(
			"Option '%s' of %s config %s declares restart type %s, which cannot be used for that config type".formatted(
				field.getName(),
				type,
				fileName,
				restartType
			));
		return restartType;
	}
	private @Nullable ValueConfigNode.ConfigChangeCallback makeChangeCallback(Field valueField, String path) {
		var annotation = valueField.getAnnotation(OnChange.class);
		if (annotation == null) return null;
		var handlerType = annotation.value();
		return (oldValue, newValue) -> ConfigChangeDispatcher.record(handlerType, path, oldValue, newValue);
	}
	private @NotNull ValueConfigNode.ValueReader makePathValueReader(Class<?> type, @NotNull List<Field> path, Field valueField) {
		var pathHandles = path.stream().map(FieldAccess::varHandle).toArray(VarHandle[]::new);
		var valueHandle = FieldAccess.varHandle(valueField);
		var isArray = valueField.getType().isArray();
		return config -> {
			Object current = config;
			for (var handle : pathHandles) current = handle.get(current);
			Object value = FieldAccess.readField(valueHandle, current, valueField);
			if (isArray) value = FieldAccess.arrayToList(value);
			return type.cast(value);
		};
	}
	private @NotNull ValueConfigNode.ValueWriter makePathValueWriter(Class<?> type, @NotNull List<Field> path, Field valueField) {
		var pathHandles = path.stream().map(FieldAccess::varHandle).toArray(VarHandle[]::new);
		var valueHandle = FieldAccess.varHandle(valueField);
		var elementType = valueField.getType().isArray() ? valueField.getType().getComponentType() : null;
		return (config, value) -> {
			Object current = config;
			for (var handle : pathHandles) current = handle.get(current);
			var target = elementType != null ? value == null ? null : FieldAccess.listToArray(elementType, (List<?>) value)
				: type.cast(value);
			FieldAccess.writeField(valueHandle, current, target, valueField);
		};
	}
	public record Built(
		ValueRegistry registry, Map<String, ValueConfigNode> bindings, Map<String, ValueConfigNode> bindingsByPath
	) {}
}
