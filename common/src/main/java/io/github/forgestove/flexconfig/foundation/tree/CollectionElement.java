package io.github.forgestove.flexconfig.foundation.tree;
import io.github.forgestove.flexconfig.foundation.FieldAccess;
import org.jetbrains.annotations.Nullable;

import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
public class CollectionElement {
	private final Object baseline;
	private final TriggerBinding binding = new TriggerBinding();
	private final Map<String, TriggerBinding> fieldBindings = new HashMap<>();
	private final Map<String, List<CollectionElement>> nestedElements = new HashMap<>();
	private Object value;
	private @Nullable List<CollectionElement> listElements;
	CollectionElement(Object value, Object baseline) {
		this.value = value;
		this.baseline = baseline;
	}
	private static void syncCells(List<CollectionElement> cells, List<?> values) {
		var size = values.size();
		for (var i = 0; i < size; i++) {
			var value = values.get(i);
			if (i < cells.size()) cells.get(i).syncValue(value);
			else cells.add(new CollectionElement(value, FieldAccess.deepCopy(value)));
		}
		if (cells.size() > size) cells.subList(size, cells.size()).clear();
	}
	private static @Nullable List<?> resolveField(@Nullable Object target, String key) {
		var current = target;
		for (var name : key.split("\\.")) {
			if (current == null) return null;
			var field = fieldOf(current.getClass(), name);
			if (field == null) return null;
			current = FieldAccess.getFieldValue(field, current);
		}
		return listValue(current);
	}
	private static @Nullable List<?> listValue(@Nullable Object value) {
		if (value instanceof List<?> list) return list;
		if (value != null && value.getClass().isArray()) return FieldAccess.arrayToList(value);
		return null;
	}
	private static @Nullable Field fieldOf(Class<?> type, String name) {
		for (var field : FieldAccess.collectOrderedFields(type)) if (field.getName().equals(name)) return field;
		return null;
	}
	public Object value() {
		return value;
	}
	public Object baseline() {
		return baseline;
	}
	public TriggerBinding binding() {
		return binding;
	}
	public TriggerBinding fieldBinding(String key) {
		return fieldBindings.computeIfAbsent(key, ignored -> new TriggerBinding());
	}
	public @Nullable List<CollectionElement> nestedElements(String key) {
		return nestedElements.get(key);
	}
	public void putNestedElements(String key, List<CollectionElement> elements) {
		nestedElements.put(key, elements);
	}
	public @Nullable List<CollectionElement> listElements() {
		return listElements;
	}
	public void putListElements(List<CollectionElement> elements) {
		listElements = elements;
	}
	void setValue(Object value) {
		syncValue(value);
	}
	void setSyncedValue(Object value) {
		this.value = value;
	}
	private void syncValue(Object value) {
		this.value = value;
		nestedElements.entrySet().removeIf(entry -> {
			var values = resolveField(value, entry.getKey());
			if (values == null) return true;
			syncCells(entry.getValue(), values);
			return false;
		});
		if (listElements == null) return;
		var values = listValue(value);
		if (values == null) listElements = null;
		else syncCells(listElements, values);
	}
	void assignTriggerKeybinds(String path, Map<String, String> bindings) {
		binding.set(bindings.get(path));
		binding.beginSession();
		fieldBindings.forEach((key, binding) -> {
			binding.set(bindings.get(path + "." + key));
			binding.beginSession();
		});
		nestedElements.forEach((key, list) -> {
			for (var i = 0; i < list.size(); i++) list.get(i).assignTriggerKeybinds(path + "." + key + "[" + i + "]", bindings);
		});
		if (listElements != null)
			for (var i = 0; i < listElements.size(); i++) listElements.get(i).assignTriggerKeybinds(path + "[" + i + "]", bindings);
	}
	void beginTriggerSession() {
		binding.beginSession();
		fieldBindings.values().forEach(TriggerBinding::beginSession);
		nestedElements.values().forEach(list -> list.forEach(CollectionElement::beginTriggerSession));
		if (listElements != null) listElements.forEach(CollectionElement::beginTriggerSession);
	}
	boolean triggerKeybindsChanged() {
		if (binding.changed()) return true;
		for (var binding : fieldBindings.values()) if (binding.changed()) return true;
		for (var list : nestedElements.values()) for (var element : list) if (element.triggerKeybindsChanged()) return true;
		if (listElements != null) for (var element : listElements) if (element.triggerKeybindsChanged()) return true;
		return false;
	}
	void clearTriggerKeybinds() {
		binding.set(null);
		fieldBindings.values().forEach(binding -> binding.set(null));
		nestedElements.values().forEach(list -> list.forEach(CollectionElement::clearTriggerKeybinds));
		if (listElements != null) listElements.forEach(CollectionElement::clearTriggerKeybinds);
	}
	void collectTriggerKeybinds(String path, Map<String, String> out) {
		var value = binding.serialized();
		if (value != null) out.put(path, value);
		fieldBindings.forEach((key, binding) -> {
			var serialized = binding.serialized();
			if (serialized != null) out.put(path + "." + key, serialized);
		});
		nestedElements.forEach((key, list) -> {
			for (var i = 0; i < list.size(); i++) list.get(i).collectTriggerKeybinds(path + "." + key + "[" + i + "]", out);
		});
		if (listElements != null)
			for (var i = 0; i < listElements.size(); i++) listElements.get(i).collectTriggerKeybinds(path + "[" + i + "]", out);
	}
}
