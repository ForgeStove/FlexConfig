package io.github.forgestove.flexconfig.foundation.tree;
import io.github.forgestove.flexconfig.api.ConfigTranslationKeys;
import io.github.forgestove.flexconfig.api.registration.ConfigCondition;
import io.github.forgestove.flexconfig.foundation.ElementType;
import io.github.forgestove.flexconfig.foundation.FieldAccess;
import io.github.forgestove.flexconfig.foundation.ui.core.UiText;
import org.jetbrains.annotations.Nullable;

import java.lang.reflect.Array;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
/** 按配置路径（含 {@code [index]}）为列表元素等临时节点构建值节点，供触发器重启后恢复行为。 */
public final class ConfigPathNode {
	private ConfigPathNode() {}
	public static @Nullable ValueConfigNode create(Class<?> rootType, String modId, String path) {
		var tokens = parse(path);
		if (tokens == null) return null;
		var steps = new ArrayList<Step>(tokens.size());
		var titlePrefix = new StringBuilder();
		var current = FieldAccess.boxed(rootType);
		ElementType shape = null;
		var lastIndex = -1;
		var endsWithIndex = false;
		for (var token : tokens) {
			if (token.name() != null) {
				var field = findField(current, token.name());
				if (field == null || !ConfigCondition.evaluate(field)) return null;
				steps.add(new FieldStep(field));
				if (!titlePrefix.isEmpty()) titlePrefix.append('.');
				titlePrefix.append(field.getName());
				current = FieldAccess.boxed(field.getType());
				shape = FieldAccess.elementShape(field);
				endsWithIndex = false;
				continue;
			}
			if (shape == null) return null;
			var element = shape;
			steps.add(new IndexStep(token.index()));
			// 与 GroupRows 的翻译键保持一致：对象列表元素会插入一层类型名
			if (!element.isSimple() && !element.isCollection() && !titlePrefix.isEmpty())
				titlePrefix.append('.').append(element.raw().getSimpleName());
			current = FieldAccess.boxed(element.raw());
			shape = element.element();
			lastIndex = token.index();
			endsWithIndex = true;
		}
		if (current == void.class) return null;
		var title = UiText.translatable(ConfigTranslationKeys.option(modId, titlePrefix.toString()));
		if (endsWithIndex) title = title.append(" #" + (lastIndex + 1));
		var bracket = path.indexOf('[');
		var lockPath = bracket < 0 ? path : path.substring(0, bracket);
		return ValueConfigNode.builder()
			.valueType(current)
			.name(path)
			.path(path)
			.title(title)
			.valueReader(config -> read(config, steps))
			.valueWriter((config, value) -> write(config, steps, value))
			.element(bracket >= 0)
			.lockPath(lockPath)
			.build();
	}
	private static @Nullable List<Token> parse(String path) {
		if (path == null || path.isEmpty()) return null;
		var tokens = new ArrayList<Token>();
		var i = 0;
		while (i < path.length()) {
			var c = path.charAt(i);
			if (c == '.') {
				i++;
				continue;
			}
			if (c == '[') {
				var end = path.indexOf(']', i);
				if (end < 0) return null;
				int index;
				try {
					index = Integer.parseInt(path.substring(i + 1, end));
				} catch (NumberFormatException e) {
					return null;
				}
				if (index < 0) return null;
				tokens.add(Token.index(index));
				i = end + 1;
				continue;
			}
			var start = i;
			while (i < path.length() && path.charAt(i) != '.' && path.charAt(i) != '[') i++;
			if (i == start) return null;
			tokens.add(Token.name(path.substring(start, i)));
		}
		return tokens.isEmpty() ? null : tokens;
	}
	private static @Nullable Field findField(Class<?> type, String name) {
		for (var field : FieldAccess.collectOrderedFields(type))
			if (field.getName().equals(name)) return field;
		for (var parent = type.getSuperclass(); parent != null && parent != Object.class; parent = parent.getSuperclass())
			for (var field : FieldAccess.collectOrderedFields(parent))
				if (field.getName().equals(name)) return field;
		return null;
	}
	private static @Nullable Object read(Object config, List<Step> steps) {
		var current = config;
		for (var step : steps) {
			current = readStep(current, step);
			if (current == null) return null;
		}
		return current;
	}
	private static @Nullable Object readStep(@Nullable Object current, Step step) {
		if (current == null) return null;
		if (step instanceof FieldStep fieldStep) {
			var field = fieldStep.field();
			return field.getDeclaringClass().isInstance(current) ? FieldAccess.getFieldValue(field, current) : null;
		}
		var index = ((IndexStep) step).index();
		if (current instanceof List<?> list) return index < list.size() ? list.get(index) : null;
		if (current.getClass().isArray()) return index < Array.getLength(current) ? Array.get(current, index) : null;
		return null;
	}
	private static void write(Object config, List<Step> steps, @Nullable Object value) {
		if (config == null || steps.isEmpty()) return;
		writePath(config, steps, 0, value);
	}
	/** 写入 steps[from..] 指向的位置并返回可能被替换后的容器，不可变列表会复制后交给上层替换。 */
	private static Object writePath(Object current, List<Step> steps, int from, @Nullable Object value) {
		var step = steps.get(from);
		if (from == steps.size() - 1) return replaceStep(current, step, value);
		var child = readStep(current, step);
		if (child == null) return current;
		var replaced = writePath(child, steps, from + 1, value);
		return replaced == child ? current : replaceStep(current, step, replaced);
	}
	private static Object replaceStep(Object current, Step step, @Nullable Object value) {
		if (step instanceof FieldStep fieldStep) {
			var field = fieldStep.field();
			if (field.getDeclaringClass().isInstance(current)) FieldAccess.setFieldValue(field, current, value);
			return current;
		}
		var index = ((IndexStep) step).index();
		if (current instanceof List<?> list) return withElement(list, index, value);
		if (current.getClass().isArray() && index < Array.getLength(current)) Array.set(current, index, value);
		return current;
	}
	@SuppressWarnings("unchecked")
	private static Object withElement(List<?> list, int index, @Nullable Object value) {
		if (index >= list.size()) return list;
		var mutable = (List<Object>) list;
		try {
			mutable.set(index, value);
			return list;
		} catch (UnsupportedOperationException ignored) {
			var copy = new ArrayList<Object>(list);
			copy.set(index, value);
			return copy;
		}
	}
	private sealed interface Step permits FieldStep, IndexStep {}
	private record FieldStep(Field field) implements Step {}
	private record IndexStep(int index) implements Step {}
	private record Token(@Nullable String name, int index) {
		private static Token name(String value) {
			return new Token(value, -1);
		}
		private static Token index(int value) {
			return new Token(null, value);
		}
	}
}
