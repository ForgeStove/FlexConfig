package io.github.forgestove.flexconfig.foundation.ui.model;
import io.github.forgestove.flexconfig.api.ConfigTranslationKeys;
import io.github.forgestove.flexconfig.api.annotation.Category;
import io.github.forgestove.flexconfig.api.annotation.ColorValue;
import io.github.forgestove.flexconfig.api.registration.ConfigCondition;
import io.github.forgestove.flexconfig.foundation.ConfigText;
import io.github.forgestove.flexconfig.foundation.FieldAccess;
import io.github.forgestove.flexconfig.foundation.FieldValidators;
import io.github.forgestove.flexconfig.foundation.tree.CollectionElement;
import io.github.forgestove.flexconfig.foundation.tree.ValueConfigNode;
import io.github.forgestove.flexconfig.foundation.tree.ValueConfigNode.ValueReader;
import io.github.forgestove.flexconfig.foundation.tree.ValueConfigNode.ValueWriter;
import io.github.forgestove.flexconfig.foundation.ui.core.UiText;
import io.github.forgestove.flexconfig.foundation.ui.row.ConfigRow;
import io.github.forgestove.flexconfig.foundation.ui.row.GroupHeaderRow;
import org.jetbrains.annotations.Nullable;

import java.lang.reflect.Field;
import java.util.List;
public class GroupRows {
	public static void appendGroup(
		RowContext ctx,
		CollectionElement element,
		Object target,
		@Nullable Object defaults,
		UiText label,
		String path,
		String keyPrefix,
		String bindingPrefix,
		ValueConfigNode lockOwner,
		int depth,
		@Nullable Runnable onDelete,
		boolean canDelete,
		List<ConfigRow> out
	) {
		var header = new GroupHeaderRow(ctx, path, label, depth, canDelete, onDelete);
		header.stableKey(new GroupKey(element, bindingPrefix));
		out.add(header);
		appendChildren(ctx, element, target, defaults, path, keyPrefix, bindingPrefix, lockOwner, depth + 1, out);
	}
	public static void appendChildren(
		RowContext ctx,
		CollectionElement element,
		Object target,
		@Nullable Object defaults,
		String path,
		String keyPrefix,
		String bindingPrefix,
		ValueConfigNode lockOwner,
		int depth,
		List<ConfigRow> out
	) {
		for (var field : FieldAccess.collectOrderedFields(target.getClass())) {
			if (!ConfigCondition.evaluate(field)) continue;
			var bindingKey = bindingPrefix.isEmpty() ? field.getName() : bindingPrefix + "." + field.getName();
			if (field.isAnnotationPresent(Category.class)) {
				var childTarget = FieldAccess.getFieldValue(field, target);
				if (childTarget == null) {
					childTarget = FieldAccess.newInstance(field.getType());
					if (childTarget == null) continue;
					FieldAccess.setFieldValue(field, target, childTarget);
				}
				var childDefaults = defaults == null ? null : FieldAccess.getFieldValue(field, defaults);
				var childKey = "%s.%s".formatted(keyPrefix, field.getName());
				appendGroup(
					ctx,
					element,
					childTarget,
					childDefaults,
					UiText.translatable(childKey),
					"%s.%s".formatted(path, field.getName()),
					childKey,
					bindingKey,
					lockOwner,
					depth,
					null,
					false,
					out
				);
				continue;
			}
			var node = fieldNode(ctx, field, element, target, defaults, path, keyPrefix, bindingKey, lockOwner);
			var collection = node.getValueType() == List.class;
			if (collection) {
				var cached = element.nestedElements(bindingKey);
				if (cached != null) node.setElements(cached);
			}
			out.addAll(RowRegistry.get(ctx, node, depth));
			if (collection) element.putNestedElements(bindingKey, node.getElements(ctx.config()));
		}
	}
	private static ValueConfigNode fieldNode(
		RowContext ctx,
		Field field,
		CollectionElement element,
		Object target,
		@Nullable Object defaults,
		String path,
		String keyPrefix,
		String bindingKey,
		ValueConfigNode lockOwner
	) {
		var rawType = field.getType();
		var isArray = rawType.isArray();
		var valueType = isArray ? List.class : FieldAccess.boxed(rawType);
		var elementType = FieldAccess.elementShape(field);
		var fieldName = field.getName();
		var fullPath = "%s.%s".formatted(path, fieldName);
		var fieldKey = "%s.%s".formatted(keyPrefix, fieldName);
		Object defaultValue = defaults == null ? null : FieldAccess.getFieldValue(field, defaults);
		if (isArray) defaultValue = FieldAccess.arrayToList(defaultValue);
		var title = ConfigText.translatable(fieldKey);
		var cachedNode = element.fieldNode(bindingKey);
		if (cachedNode != null) {
			cachedNode.updateDisplay(fieldName, fullPath, title, defaultValue, true);
			return cachedNode;
		}
		Object baseline = FieldAccess.getFieldValue(field, target);
		if (isArray) baseline = FieldAccess.arrayToList(baseline);
		ValueReader reader;
		ValueWriter writer;
		if (isArray) {
			var componentType = rawType.getComponentType();
			var holder = new WriteBackList[1];
			var cached = new WriteBackList(
				FieldAccess.arrayToList(FieldAccess.getFieldValue(field, target)),
				() -> FieldAccess.setFieldValue(field, target, FieldAccess.listToArray(componentType, holder[0]))
			);
			holder[0] = cached;
			reader = ignored -> cached;
			writer = (ignored, value) -> cached.replaceContents(value instanceof List<?> values ? values : List.of());
		} else {
			reader = ignored -> FieldAccess.getFieldValue(field, target);
			writer = (ignored, value) -> FieldAccess.setFieldValue(field, target, value);
		}
		var binding = element.fieldBinding(bindingKey);
		binding.initialize(ctx.handler().triggerKeybinds().get(fullPath));
		var built = ValueConfigNode.builder()
			.valueType(valueType)
			.field(field)
			.name(fieldName)
			.path(fullPath)
			.title(title)
			.tooltip(ConfigText.translatable(ConfigTranslationKeys.tooltip(fieldKey)))
			.defaultValue(defaultValue)
			.elementType(elementType)
			.colorValue(field.getAnnotation(ColorValue.class))
			.sliderRange(FieldValidators.sliderRange(field))
			.validator(FieldValidators.validatorFor(valueType, field))
			.triggerBinding(binding)
			.writeThrough(true)
			.element(true)
			.lockOwner(lockOwner)
			.baselineValue(FieldAccess.deepCopy(baseline))
			.valueReader(reader)
			.valueWriter(writer)
			.build();
		element.fieldNode(bindingKey, built);
		return built;
	}
	private record GroupKey(CollectionElement element, String prefix) {}
}
