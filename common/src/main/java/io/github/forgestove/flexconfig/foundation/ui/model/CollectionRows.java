package io.github.forgestove.flexconfig.foundation.ui.model;
import io.github.forgestove.flexconfig.api.ConfigTranslationKeys;
import io.github.forgestove.flexconfig.foundation.ElementType;
import io.github.forgestove.flexconfig.foundation.FieldAccess;
import io.github.forgestove.flexconfig.foundation.tree.CollectionElement;
import io.github.forgestove.flexconfig.foundation.tree.ValueConfigNode;
import io.github.forgestove.flexconfig.foundation.tree.ValueConfigNode.ValueReader;
import io.github.forgestove.flexconfig.foundation.tree.ValueConfigNode.ValueWriter;
import io.github.forgestove.flexconfig.foundation.ui.core.UiText;
import io.github.forgestove.flexconfig.foundation.ui.core.UiTheme;
import io.github.forgestove.flexconfig.foundation.ui.row.CollectionHeaderRow;
import io.github.forgestove.flexconfig.foundation.ui.row.ConfigRow;
import io.github.forgestove.flexconfig.foundation.ui.row.ValueRow;
import io.github.forgestove.flexconfig.foundation.ui.widget.UiButton;
import io.github.forgestove.flexconfig.foundation.ui.widget.UiButton.Style;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
public class CollectionRows {
	public static void append(RowContext ctx, ValueConfigNode node, int depth, List<ConfigRow> out) {
		var header = new CollectionHeaderRow(ctx, node);
		header.setDepth(depth);
		out.add(header);
		appendElements(ctx, node, depth + 1, out);
	}
	public static @Nullable Object defaultValueOf(Class<?> type) {
		type = FieldAccess.boxed(type);
		if (type == Boolean.class) return false;
		if (type == Integer.class) return 0;
		if (type == Long.class) return 0L;
		if (type == Float.class) return 0F;
		if (type == Double.class) return 0D;
		if (type == Byte.class) return (byte) 0;
		if (type == Short.class) return (short) 0;
		if (type == Character.class) return '\0';
		if (type == String.class) return "";
		if (type.isEnum()) {
			var constants = type.getEnumConstants();
			return constants.length == 0 ? null : constants[0];
		}
		return FieldAccess.newInstance(type);
	}
	private static List<CollectionElement> elementsOf(ValueConfigNode node, RowContext ctx) {
		return node.getElements(ctx.config());
	}
	@Nullable
	private static Object defaultElement(ValueConfigNode node, int index) {
		var defaults = node.getDefaultValue();
		if (defaults instanceof List<?> list && index < list.size()) return FieldAccess.deepCopy(list.get(index));
		var shape = node.getElementType();
		return shape == null || shape.isCollection() ? null : defaultValueOf(shape.raw());
	}
	private static boolean hasDefaultElement(ValueConfigNode node, int index) {
		return node.getDefaultValue() instanceof List<?> list && index < list.size();
	}
	public static void add(RowContext ctx, ValueConfigNode node) {
		var shape = node.getElementType();
		if (shape == null || isReadOnly(ctx, node)) return;
		var element = shape.isCollection() ? newNestedElement(shape) : defaultValueOf(shape.raw());
		if (element == null) element = FieldAccess.deepCopy(defaultElement(node, 0));
		if (element == null) return;
		node.addElement(ctx.config(), element).binding().initialize(null);
		ctx.rebuildTab();
	}
	private static Object newNestedElement(ElementType shape) {
		return shape.isArray() ? FieldAccess.listToArray(shape.raw().getComponentType(), List.of()) : new ArrayList<>();
	}
	public static void remove(RowContext ctx, ValueConfigNode node, CollectionElement element) {
		if (isReadOnly(ctx, node)) return;
		var index = node.indexOfElement(ctx.config(), element);
		if (index < 0) return;
		ctx.exitRow(
			elementPath(node, index), () -> {
				var current = node.indexOfElement(ctx.config(), element);
				if (current < 0) return;
				node.removeElement(ctx.config(), element);
			}
		);
	}
	private static String elementPath(ValueConfigNode node, int index) {
		return "%s[%d]".formatted(node.getPath(), index);
	}
	private static boolean isReadOnly(RowContext ctx, ValueConfigNode node) {
		return !ctx.editable() || node.effectiveLocked();
	}
	private static ValueConfigNode elementNode(ValueConfigNode node, CollectionElement element, int index, Class<?> elementType) {
		return ValueConfigNode.builder()
			.valueType(FieldAccess.boxed(elementType))
			.name("%s[%d]".formatted(node.getName(), index))
			.path(elementPath(node, index))
			.title(node.getTitle().copy().append(" #" + (index + 1)))
			.defaultValue(defaultElement(node, index))
			.hasDefault(hasDefaultElement(node, index))
			.valueReader(ignored -> element.value())
			.valueWriter((ignored, value) -> node.setElementValue(element, value))
			.triggerBinding(element.binding())
			.writeThrough(true)
			.element(true)
			.lockOwner(node.lockOwner())
			.baselineValue(element.baseline())
			.build();
	}
	private static ValueConfigNode nestedElementNode(ValueConfigNode node, CollectionElement element, int index, ElementType shape) {
		var raw = shape.raw();
		var array = raw.isArray();
		Object defaultValue = defaultElement(node, index);
		if (defaultValue != null && defaultValue.getClass().isArray()) defaultValue = FieldAccess.arrayToList(defaultValue);
		ValueReader reader;
		ValueWriter writer;
		Object baseline;
		if (array) {
			var componentType = raw.getComponentType();
			var holder = new WriteBackList[1];
			var source = new Object[1];
			reader = ignored -> {
				var current = element.value();
				if (current != source[0]) {
					source[0] = current;
					var values = current == null ? new ArrayList<>() : FieldAccess.arrayToList(current);
					holder[0] = new WriteBackList(
						values,
						() -> node.setElementSyncedValue(element, FieldAccess.listToArray(componentType, holder[0]))
					);
				}
				return holder[0];
			};
			writer = (ignored, value) -> ((WriteBackList) reader.read(null)).replaceContents(value instanceof List<?> values
				? values
				: List.of());
		} else {
			reader = ignored -> element.value();
			writer = (ignored, value) -> node.setElementSyncedValue(element, value);
		}
		baseline = FieldAccess.deepCopy(reader.read(null));
		if (defaultValue == null) defaultValue = new ArrayList<>();
		var nested = ValueConfigNode.builder()
			.valueType(List.class)
			.name("%s[%d]".formatted(node.getName(), index))
			.path(elementPath(node, index))
			.title(node.getTitle().copy().append(" #" + (index + 1)))
			.defaultValue(defaultValue)
			.hasDefault(hasDefaultElement(node, index))
			.elementType(shape.element())
			.writeThrough(true)
			.element(true)
			.lockOwner(node.lockOwner())
			.baselineValue(baseline)
			.valueReader(reader)
			.valueWriter(writer)
			.build();
		var cached = element.listElements();
		if (cached != null) nested.setElements(cached);
		return nested;
	}
	private static void appendElements(RowContext ctx, ValueConfigNode node, int depth, List<ConfigRow> out) {
		var shape = node.getElementType();
		if (shape == null) return;
		var elements = elementsOf(node, ctx);
		for (var i = 0; i < elements.size(); i++) {
			var element = elements.get(i);
			element.binding().initialize(ctx.handler().triggerKeybinds().get(elementPath(node, i)));
			if (shape.isCollection()) {
				var start = out.size();
				var nested = nestedElementNode(node, element, i, shape);
				append(ctx, nested, depth, out);
				element.putListElements(nested.getElements(ctx.config()));
				if (out.size() > start) addDelete(out.get(start), ctx, node, element);
				continue;
			}
			if (shape.isSimple()) {
				var row = RowTypeRegistry.create(ctx, elementNode(node, element, i, shape.raw()));
				row.setDepth(depth);
				addDelete(row, ctx, node, element);
				out.add(row);
				continue;
			}
			var key = "%s.%s".formatted(optionKey(ctx, node), element.value().getClass().getSimpleName());
			var path = elementPath(node, i);
			GroupRows.appendGroup(
				ctx,
				element,
				defaultElement(node, i),
				UiText.translatable(key),
				path,
				key,
				"",
				node.lockOwner(),
				depth,
				() -> remove(ctx, node, element),
				!isReadOnly(ctx, node),
				out
			);
		}
	}
	private static String optionKey(RowContext ctx, ValueConfigNode node) {
		return ConfigTranslationKeys.option(ctx.modId(), node.getPath());
	}
	private static void addDelete(ConfigRow row, RowContext ctx, ValueConfigNode node, CollectionElement element) {
		if (!(row instanceof ValueRow valueRow)) return;
		var delete = new UiButton(UiText.literal("-"), Style.DANGER, () -> remove(ctx, node, element));
		delete.setEnabled(!isReadOnly(ctx, node));
		valueRow.addAction(delete, UiTheme.ACTION_SIZE);
	}
}
