package io.github.forgestove.flexconfig.foundation.tree;
import com.google.common.collect.ImmutableList;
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
import io.github.forgestove.flexconfig.foundation.FieldAccess;
import io.github.forgestove.flexconfig.foundation.FieldValidators;
import io.github.forgestove.flexconfig.foundation.client.Translation;
import io.github.forgestove.flexconfig.foundation.tree.ValueConfigNode.ConfigChangeCallback;
import io.github.forgestove.flexconfig.foundation.tree.ValueConfigNode.ValueReader;
import io.github.forgestove.flexconfig.foundation.tree.ValueConfigNode.ValueWriter;
import io.github.forgestove.flexconfig.foundation.ui.core.UiStyle;
import io.github.forgestove.flexconfig.foundation.ui.core.UiText;
import io.github.forgestove.flexconfig.platform.FlexConfigServices;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.lang.invoke.VarHandle;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
public record RootConfigNode(
	String modId, String fileName, ImmutableList<CategoryConfigNode> categories
) implements ConfigNode {
	public static @NotNull RootConfigNode create(Object defaultConfig, String modId, String fileName, ConfigType type) {
		return new Builder(defaultConfig, modId, fileName, type).build();
	}
	public @NotNull UiText getTitle() {
		return UiText.empty();
	}
	@Override
	public @Nullable UiText getTooltip() {
		return null;
	}
	@Override
	public void resetToDefault() {
		categories.forEach(ConfigNode::resetToDefault);
	}
	@Override
	public void resetToActive(Object config) {
		categories.forEach(category -> category.resetToActive(config));
	}
	@Nullable
	@Override
	public RestartType restartType(Object config) {
		RestartType worst = null;
		for (var category : categories) {
			var type = category.restartType(config);
			if (type == RestartType.GAME) return RestartType.GAME;
			if (type == RestartType.WORLD) worst = RestartType.WORLD;
		}
		return worst;
	}
	@Override
	public boolean isDefaultValue(Object config) {
		return categories.stream().allMatch(node -> node.isDefaultValue(config));
	}
	@Override
	public boolean isActiveValue(Object config) {
		return categories.stream().allMatch(node -> node.isActiveValue(config));
	}
	@Override
	public @Nullable UiText validate(Object config) {
		UiText error = null;
		for (var node : categories) {
			var result = node.validate(config);
			if (result == null) continue;
			if (error == null) error = result;
			else return Translation.MULTIPLE_ERRORS;
		}
		return error;
	}
	@Override
	public void copy(Object from, Object to) {
		categories.forEach(node -> node.copy(from, to));
	}
	@Override
	public void copyForRuntime(Object from, Object to) {
		categories.forEach(node -> node.copyForRuntime(from, to));
	}
	@Override
	public void flushPending(Object to) {
		categories.forEach(node -> node.flushPending(to));
	}
	@Override
	public void applyRestart(Object saved, Object active, RestartType restartType) {
		ConfigChangeDispatcher.begin();
		try {
			categories.forEach(node -> node.applyRestart(saved, active, restartType));
		} finally {
			ConfigChangeDispatcher.end();
		}
	}
	@Override
	public void syncPending(Object saved, Object active) {
		categories.forEach(node -> node.syncPending(saved, active));
	}
	@Override
	public void writeEditingToConfig(Object config) {
		ConfigChangeDispatcher.begin();
		try {
			categories.forEach(node -> node.writeEditingToConfig(config));
		} finally {
			ConfigChangeDispatcher.end();
		}
	}
	@Override
	@NotNull
	public ImmutableList<CategoryConfigNode> categories() {
		return categories;
	}
	public List<ValueConfigNode> valueNodes() {
		var nodes = new ArrayList<ValueConfigNode>();
		for (var category : categories) collectValueNodes(category, nodes);
		return nodes;
	}
	public void clearPendingLocks() {
		valueNodes().forEach(ValueConfigNode::clearPendingLock);
	}
	public boolean hasPendingLocks() {
		for (var node : valueNodes()) if (node.hasPendingLock()) return true;
		return false;
	}
	public void clearLocks() {
		valueNodes().forEach(ValueConfigNode::clearLockState);
	}
	public void assignTriggerKeybinds(Map<String, String> bindings) {
		valueNodes().forEach(node -> node.assignTriggerKeybinds(bindings));
	}
	public void beginTriggerSession() {
		valueNodes().forEach(ValueConfigNode::beginTriggerSession);
	}
	public boolean triggerKeybindsChanged() {
		for (var node : valueNodes()) if (node.triggerKeybindsChanged()) return true;
		return false;
	}
	public Map<String, String> collectTriggerKeybinds() {
		var bindings = new LinkedHashMap<String, String>();
		valueNodes().forEach(node -> node.collectTriggerKeybinds(bindings));
		return bindings;
	}
	private static void collectValueNodes(ConfigNode node, List<ValueConfigNode> out) {
		if (node instanceof ValueConfigNode valueNode) {
			out.add(valueNode);
			return;
		}
		if (node instanceof CategoryConfigNode categoryNode) for (var child : categoryNode.getChildren()) collectValueNodes(child, out);
	}
	@Nullable
	public ValueConfigNode getValueNode(String path) {
		for (var category : categories) {
			var result = findValueNode(category, path);
			if (result != null) return result;
		}
		return null;
	}
	@Nullable
	private ValueConfigNode findValueNode(ConfigNode node, String path) {
		if (node instanceof ValueConfigNode valueNode && valueNode.getPath().equals(path)) return valueNode;
		if (node instanceof CategoryConfigNode categoryNode) for (var child : categoryNode.getChildren()) {
			var result = findValueNode(child, path);
			if (result != null) return result;
		}
		return null;
	}
	private static class Builder {
		private final String modId;
		private final String fileName;
		private final ConfigType type;
		private Object defaultConfig;
		private Builder(Object defaultConfig, String modId, String fileName, ConfigType type) {
			this.defaultConfig = defaultConfig;
			this.modId = modId;
			this.fileName = fileName;
			this.type = type;
		}
		private static boolean evaluatePathCondition(@NotNull List<Field> path) {
			for (var field : path)
				if (!ConfigCondition.evaluate(field)) return false;
			return true;
		}
		@NotNull
		public RootConfigNode build() {
			var categories = Arrays.stream(FieldAccess.collectOrderedFields(defaultConfig.getClass()))
				.filter(field -> field.isAnnotationPresent(Category.class))
				.filter(ConfigCondition::evaluate)
				.map(this::createCategoryNode)
				.collect(ImmutableList.toImmutableList());
			defaultConfig = null;
			return new RootConfigNode(modId, fileName, categories);
		}
		private CategoryConfigNode createCategoryNode(Field categoryField) {
			var defaultCategory = FieldAccess.getFieldValue(categoryField, defaultConfig);
			var categoryKey = ConfigTranslationKeys.category(modId, categoryField.getName());
			var categoryBuilder = CategoryConfigNode.builder()
				.title(UiText.translatable(categoryKey))
				.icon(categoryField.getAnnotation(Category.class).value());
			for (var valueField : FieldAccess.collectOrderedFields(categoryField.getType()))
				if (valueField.isAnnotationPresent(Category.class)) {
					if (!ConfigCondition.evaluate(valueField)) continue;
					var subBuilder = createSubCategoryNode(List.of(categoryField), valueField);
					categoryBuilder.category(b -> subBuilder);
				} else addValueNode(defaultCategory, List.of(categoryField), valueField, categoryBuilder);
			return categoryBuilder.build();
		}
		private CategoryConfigNode.Builder createSubCategoryNode(List<Field> parentPath, Field subCategoryField) {
			var path = new ArrayList<>(parentPath);
			path.add(subCategoryField);
			Object defaultParent = defaultConfig;
			for (var field : parentPath) defaultParent = FieldAccess.getFieldValue(field, defaultParent);
			var defaultSubCategory = FieldAccess.getFieldValue(subCategoryField, defaultParent);
			var pathKey = buildPathKey(path);
			var categoryKey = ConfigTranslationKeys.category(modId, pathKey);
			var builder = CategoryConfigNode.builder()
				.title(UiText.translatable(categoryKey))
				.icon(subCategoryField.getAnnotation(Category.class).value());
			for (var valueField : FieldAccess.collectOrderedFields(subCategoryField.getType()))
				if (valueField.isAnnotationPresent(Category.class)) {
					if (!ConfigCondition.evaluate(valueField)) continue;
					if (!evaluatePathCondition(path)) continue;
					var subBuilder = createSubCategoryNode(path, valueField);
					builder.category(b -> subBuilder);
				} else addValueNode(defaultSubCategory, path, valueField, builder);
			return builder;
		}
		private @NotNull String buildPathKey(@NotNull List<Field> fields) {
			if (fields.isEmpty()) return "";
			var sb = new StringBuilder();
			for (var f : fields) {
				if (!sb.isEmpty()) sb.append('.');
				sb.append(f.getName());
			}
			return sb.toString();
		}
		private void addValueNode(Object defaultCategory, List<Field> path, Field valueField, CategoryConfigNode.Builder categoryBuilder) {
			if (!ConfigCondition.evaluate(valueField)) return;
			if (!evaluatePathCondition(path)) return;
			var rawType = valueField.getType();
			var defaultValue = FieldAccess.getFieldValue(valueField, defaultCategory);
			var type = rawType.isArray() ? List.class : FieldAccess.boxed(rawType);
			var treeDefault = rawType.isArray() ? FieldAccess.arrayToList(defaultValue) : defaultValue;
			var elementType = FieldAccess.elementShape(valueField);
			var valueName = valueField.getName();
			var pathKey = buildPathKey(path);
			var titleKey = ConfigTranslationKeys.option(modId, pathKey, valueName);
			var fullPath = (pathKey.isEmpty() ? "" : pathKey + ".") + valueName;
			var tooltip = UiText.translatable(ConfigTranslationKeys.tooltip(titleKey));
			if (valueField.isAnnotationPresent(WarnCheat.class))
				tooltip = tooltip.copy().append("\n").append(Translation.WARN_CHEAT_TOOLTIP.copy().withStyle(UiStyle.RED));
			final var finalTooltip = tooltip;
			categoryBuilder.value(valueBuilder -> valueBuilder.valueType(type)
				.field(valueField)
				.name(valueName)
				.path(fullPath)
				.title(UiText.translatable(titleKey))
				.tooltip(finalTooltip)
				.defaultValue(treeDefault)
				.colorValue(valueField.getAnnotation(ColorValue.class))
				.elementType(elementType)
				.valueReader(makePathValueReader(type, path, valueField))
				.valueWriter(makePathValueWriter(type, path, valueField))
				.restartType(restartTypeOf(valueField))
				.changeCallback(makeChangeCallback(valueField, fullPath))
				.sliderRange(FieldValidators.sliderRange(valueField))
				.validator(FieldValidators.validatorFor(type, valueField)));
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
		private @Nullable ConfigChangeCallback makeChangeCallback(Field valueField, String path) {
			if (!FlexConfigServices.PLATFORM.isClient()) return null;
			var annotation = valueField.getAnnotation(OnChange.class);
			if (annotation == null) return null;
			var type = annotation.value();
			return (oldValue, newValue) -> ConfigChangeDispatcher.record(type, path, oldValue, newValue);
		}
		private @NotNull ValueReader makePathValueReader(Class<?> type, @NotNull List<Field> path, Field valueField) {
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
		private @NotNull ValueWriter makePathValueWriter(Class<?> type, @NotNull List<Field> path, Field valueField) {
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
}
