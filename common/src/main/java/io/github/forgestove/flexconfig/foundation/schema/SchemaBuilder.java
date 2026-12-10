package io.github.forgestove.flexconfig.foundation.schema;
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
import io.github.forgestove.flexconfig.foundation.schema.Option.ChangeCallback;
import io.github.forgestove.flexconfig.foundation.schema.Option.Reader;
import io.github.forgestove.flexconfig.foundation.schema.Option.SliderRange;
import io.github.forgestove.flexconfig.foundation.schema.Option.Validator;
import io.github.forgestove.flexconfig.foundation.schema.Option.Writer;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.lang.invoke.VarHandle;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
public final class SchemaBuilder {
	private final Object defaultConfig;
	private final String modId;
	private final String fileName;
	private final ConfigType type;
	private final ConfigSchema schema;
	private SchemaBuilder(Object defaultConfig, String modId, String fileName, ConfigType type) {
		this.defaultConfig = defaultConfig;
		this.modId = modId;
		this.fileName = fileName;
		this.type = type;
		schema = new ConfigSchema(modId, fileName);
	}
	public static @NotNull ConfigSchema build(Object defaultConfig, String modId, String fileName, ConfigType type) {
		return new SchemaBuilder(defaultConfig, modId, fileName, type).build();
	}
	private static @Nullable Validator validatorFor(Class<?> type, Field field) {
		return FieldValidators.validatorFor(type, field);
	}
	private static @Nullable SliderRange sliderRange(Field field) {
		var range = FieldValidators.sliderRange(field);
		return range == null ? null : new SliderRange(range.min(), range.max(), range.step());
	}
	private static boolean evaluatePathCondition(@NotNull List<Field> path) {
		for (var field : path) if (!ConfigCondition.evaluate(field)) return false;
		return true;
	}
	private static @NotNull Reader makeFieldReader(Field field, boolean isArray) {
		return instance -> {
			var value = FieldAccess.getFieldValue(field, instance);
			return isArray ? FieldAccess.arrayToList(value) : value;
		};
	}
	private static @NotNull Writer makeFieldWriter(Field field, boolean isArray) {
		var elementType = isArray ? field.getType().getComponentType() : null;
		return (instance, value) -> {
			var target = elementType != null ? value == null ? null : FieldAccess.listToArray(elementType, (List<?>) value) : value;
			FieldAccess.setFieldValue(field, instance, target);
		};
	}
	private @NotNull ConfigSchema build() {
		Arrays.stream(FieldAccess.collectOrderedFields(defaultConfig.getClass()))
			.filter(field -> field.isAnnotationPresent(Category.class))
			.filter(ConfigCondition::evaluate)
			.forEach(this::createCategory);
		return schema;
	}
	private void createCategory(Field categoryField) {
		var key = categoryField.getName();
		var title = ConfigText.translatable(ConfigTranslationKeys.category(modId, key));
		var icon = categoryField.getAnnotation(Category.class).value();
		schema.addGroup(new Group(key, null, title, null, icon), true);
		var defaultCategory = FieldAccess.getFieldValue(categoryField, defaultConfig);
		addCategoryChildren(categoryField.getType(), defaultCategory, List.of(categoryField), key);
	}
	private void addCategoryChildren(Class<?> categoryType, Object defaultCategory, List<Field> path, String groupKey) {
		for (var valueField : FieldAccess.collectOrderedFields(categoryType))
			if (valueField.isAnnotationPresent(Category.class)) {
				if (!ConfigCondition.evaluate(valueField) || !evaluatePathCondition(path)) continue;
				var subPath = new ArrayList<>(path);
				subPath.add(valueField);
				var subKey = buildPathKey(subPath);
				var title = ConfigText.translatable(ConfigTranslationKeys.category(modId, subKey));
				var icon = valueField.getAnnotation(Category.class).value();
				schema.addGroup(new Group(subKey, groupKey, title, null, icon), false);
				var defaultSub = FieldAccess.getFieldValue(valueField, defaultCategory);
				addCategoryChildren(valueField.getType(), defaultSub, subPath, subKey);
			} else addValue(defaultCategory, path, valueField, groupKey);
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
		var validator = validatorFor(valueType, valueField);
		var sliderRange = sliderRange(valueField);
		var changeCallback = makeChangeCallback(valueField, fullPath);
		var elementSchema = elementType != null && !elementType.isSimple() ? buildElementSchema(elementType.raw(), fullPath) : null;
		var group = schema.group(groupKey);
		var order = group == null ? 0 : group.children().size();
		schema.addOption(new Option(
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
			validator,
			changeCallback,
			treeDefault,
			true,
			reader,
			writer,
			elementSchema
		));
	}
	private @NotNull ElementSchema buildElementSchema(Class<?> elementRaw, String collectionPath) {
		var elementSchema = new ElementSchema(elementRaw);
		var rootPrefix = ConfigTranslationKeys.option(modId, collectionPath) + "." + elementRaw.getSimpleName();
		var defaults = FieldAccess.newInstance(elementRaw);
		addElementChildren(elementSchema, elementRaw, defaults, "", rootPrefix, collectionPath);
		return elementSchema;
	}
	private void addElementChildren(
		ElementSchema elementSchema,
		Class<?> elementType,
		@Nullable Object defaults,
		String parentKey,
		String rootPrefix,
		String collectionPath
	) {
		for (var field : FieldAccess.collectOrderedFields(elementType)) {
			if (!ConfigCondition.evaluate(field)) continue;
			var name = field.getName();
			var relativeKey = parentKey.isEmpty() ? name : parentKey + "." + name;
			var titleKey = rootPrefix + "." + relativeKey;
			if (field.isAnnotationPresent(Category.class)) {
				var group = new Group(
					relativeKey,
					parentKey.isEmpty() ? null : parentKey,
					ConfigText.translatable(titleKey),
					null,
					field.getAnnotation(Category.class).value(),
					field,
					config -> FieldAccess.getFieldValue(field, config),
					(config, value) -> FieldAccess.setFieldValue(field, config, value)
				);
				elementSchema.addGroup(group);
				var childDefaults = defaults == null ? null : FieldAccess.getFieldValue(field, defaults);
				addElementChildren(elementSchema, field.getType(), childDefaults, relativeKey, rootPrefix, collectionPath);
				continue;
			}
			elementSchema.addOption(buildElementOption(field, defaults, relativeKey, parentKey, titleKey, collectionPath));
		}
	}
	private @NotNull Option buildElementOption(
		Field field,
		@Nullable Object defaults,
		String relativeKey,
		String parentKey,
		String titleKey,
		String collectionPath
	) {
		var rawType = field.getType();
		var isArray = rawType.isArray();
		var valueType = isArray ? List.class : FieldAccess.boxed(rawType);
		var elementType = FieldAccess.elementShape(field);
		if (elementType != null && elementType.isCollection())
			throw new IllegalArgumentException("Option '%s' declares a nested collection, which is not supported".formatted(collectionPath
				+ "."
				+ relativeKey));
		var value = defaults == null ? null : FieldAccess.getFieldValue(field, defaults);
		var defaultValue = isArray ? FieldAccess.arrayToList(value) : value;
		var reader = makeFieldReader(field, isArray);
		var writer = makeFieldWriter(field, isArray);
		var nestedSchema = elementType != null && !elementType.isSimple() ? buildElementSchema(
			elementType.raw(),
			collectionPath + "." + relativeKey
		) : null;
		return new Option(
			collectionPath + "#" + relativeKey,
			relativeKey,
			parentKey,
			0,
			field.getName(),
			ConfigText.translatable(titleKey),
			ConfigText.translatable(ConfigTranslationKeys.tooltip(titleKey)),
			false,
			valueType,
			field,
			elementType,
			null,
			field.getAnnotation(ColorValue.class),
			sliderRange(field),
			validatorFor(valueType, field),
			null,
			defaultValue,
			true,
			reader,
			writer,
			nestedSchema
		);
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
	private @Nullable ChangeCallback makeChangeCallback(Field valueField, String path) {
		var annotation = valueField.getAnnotation(OnChange.class);
		if (annotation == null) return null;
		var handlerType = annotation.value();
		return (oldValue, newValue) -> ConfigChangeDispatcher.record(handlerType, path, oldValue, newValue);
	}
	private @NotNull Reader makePathValueReader(Class<?> type, @NotNull List<Field> path, Field valueField) {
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
	private @NotNull Writer makePathValueWriter(Class<?> type, @NotNull List<Field> path, Field valueField) {
		var pathHandles = path.stream().map(FieldAccess::varHandle).toArray(VarHandle[]::new);
		var valueHandle = FieldAccess.varHandle(valueField);
		var elementType = valueField.getType().isArray() ? valueField.getType().getComponentType() : null;
		return (config, value) -> {
			Object current = config;
			for (var handle : pathHandles) current = handle.get(current);
			var target = elementType != null
				? value == null ? null : FieldAccess.listToArray(elementType, (List<?>) value)
				: type.cast(value);
			FieldAccess.writeField(valueHandle, current, target, valueField);
		};
	}
}
