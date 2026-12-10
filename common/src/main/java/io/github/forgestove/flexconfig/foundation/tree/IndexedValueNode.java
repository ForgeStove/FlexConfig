package io.github.forgestove.flexconfig.foundation.tree;
import io.github.forgestove.flexconfig.api.ConfigTranslationKeys;
import io.github.forgestove.flexconfig.foundation.ConfigText;
import io.github.forgestove.flexconfig.foundation.FieldAccess;
import io.github.forgestove.flexconfig.foundation.descriptor.ValueRegistry;
import org.jetbrains.annotations.Nullable;

import java.lang.reflect.Array;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
public class IndexedValueNode {
	private static final String INDEX_PREFIX = " #";
	public static @Nullable ValueConfigNode resolve(ValueRegistry registry, String path, Object config) {
		var parts = parse(path);
		if (parts == null) return null;
		var first = firstIndexed(parts);
		if (first < 0) return null;
		var basePath = join(parts, first + 1);
		var base = registry.byPath(basePath);
		if (base == null || base.elementType() == null) return null;
		var selectors = new ArrayList<Selector>();
		var declared = base.valueType();
		var shape = base.elementType();
		var keyPrefix = ConfigTranslationKeys.option(registry.modId(), basePath);
		var collectionTitle = base.title();
		var title = collectionTitle;
		for (var p = first; p < parts.size(); p++) {
			var part = parts.get(p);
			if (p > first) {
				var field = fieldOf(declared, part.name());
				if (field == null) return null;
				selectors.add(new FieldSelector(field));
				declared = FieldAccess.boxed(field.getType());
				shape = FieldAccess.elementShape(field);
				keyPrefix = keyPrefix + "." + part.name();
				if (shape == null) title = ConfigText.translatable(keyPrefix);
				else {
					collectionTitle = ConfigText.translatable(keyPrefix);
					title = collectionTitle;
				}
			}
			for (var index : part.indices()) {
				if (shape == null) return null;
				selectors.add(new IndexSelector(index));
				declared = shape.raw();
				shape = shape.element();
				if (shape != null) {
					collectionTitle = collectionTitle.copy().append(INDEX_PREFIX + (index + 1));
					title = collectionTitle;
				} else if (FieldAccess.isSimpleType(declared)) title = collectionTitle.copy().append(INDEX_PREFIX + (index + 1));
				else keyPrefix = keyPrefix + "." + declared.getSimpleName();
			}
		}
		if (selectors.isEmpty()) return null;
		var terminal = declared;
		var terminalTitle = title;
		return ValueConfigNode.builder()
			.valueType(terminal)
			.name(parts.get(parts.size() - 1).name())
			.path(path)
			.title(terminalTitle)
			.hasDefault(false)
			.writeThrough(true)
			.element(true)
			.valueReader(ignored -> read(base.reader().read(config), selectors))
			.valueWriter((ignored, value) -> {
				var current = base.reader().read(config);
				if (current == null) return;
				base.writer().write(config, writeAt(current, selectors, 0, value));
			})
			.build();
	}
	private static @Nullable Object read(@Nullable Object value, List<Selector> selectors) {
		var current = value;
		for (var selector : selectors) {
			if (current == null) return null;
			switch (selector) {
				case FieldSelector field -> current = FieldAccess.getFieldValue(field.field(), current);
				case IndexSelector index -> {
					var i = index.index();
					if (current instanceof List<?> list) {
						if (i >= list.size()) return null;
						current = list.get(i);
					} else if (current.getClass().isArray()) {
						if (i >= Array.getLength(current)) return null;
						current = Array.get(current, i);
					} else return null;
				}
			}
		}
		return current;
	}
	private static @Nullable Object writeAt(@Nullable Object node, List<Selector> selectors, int depth, @Nullable Object value) {
		if (depth == selectors.size()) return value;
		if (node == null) return null;
		if (selectors.get(depth) instanceof FieldSelector(Field field)) {
			var child = FieldAccess.getFieldValue(field, node);
			var updated = writeAt(child, selectors, depth + 1, value);
			if (updated != child) FieldAccess.setFieldValue(field, node, updated);
			return node;
		}
		var index = ((IndexSelector) selectors.get(depth)).index();
		if (node instanceof List<?> list) {
			@SuppressWarnings("unchecked") var mutable = (List<Object>) list;
			mutable.set(index, writeAt(mutable.get(index), selectors, depth + 1, value));
			return node;
		}
		var length = Array.getLength(node);
		var copy = Array.newInstance(node.getClass().getComponentType(), length);
		for (var i = 0; i < length; i++)
			Array.set(copy, i, i == index ? writeAt(Array.get(node, i), selectors, depth + 1, value) : Array.get(node, i));
		return copy;
	}
	private static @Nullable Field fieldOf(Class<?> type, String name) {
		for (var current = type; current != null && current != Object.class; current = current.getSuperclass())
			try {
				return current.getDeclaredField(name);
			} catch (NoSuchFieldException ignored) {}
		return null;
	}
	private static @Nullable List<Part> parse(String path) {
		var parts = new ArrayList<Part>();
		var i = 0;
		while (i < path.length()) {
			var start = i;
			while (i < path.length() && path.charAt(i) != '.' && path.charAt(i) != '[') i++;
			if (i == start) return null;
			var name = path.substring(start, i);
			var indices = new ArrayList<Integer>();
			while (i < path.length() && path.charAt(i) == '[') {
				var close = path.indexOf(']', i + 1);
				if (close < 0) return null;
				try {
					var index = Integer.parseInt(path.substring(i + 1, close));
					if (index < 0) return null;
					indices.add(index);
				} catch (NumberFormatException e) {
					return null;
				}
				i = close + 1;
			}
			parts.add(new Part(name, indices));
			if (i == path.length()) break;
			if (path.charAt(i) != '.') return null;
			if (++i == path.length()) return null;
		}
		return parts.isEmpty() ? null : parts;
	}
	private static int firstIndexed(List<Part> parts) {
		for (var i = 0; i < parts.size(); i++) if (!parts.get(i).indices().isEmpty()) return i;
		return -1;
	}
	private static String join(List<Part> parts, int endExclusive) {
		var builder = new StringBuilder();
		for (var i = 0; i < endExclusive; i++) {
			if (i > 0) builder.append('.');
			builder.append(parts.get(i).name());
		}
		return builder.toString();
	}
	private sealed interface Selector permits FieldSelector, IndexSelector {}
	private record Part(String name, List<Integer> indices) {}
	private record FieldSelector(Field field) implements Selector {}
	private record IndexSelector(int index) implements Selector {}
}
