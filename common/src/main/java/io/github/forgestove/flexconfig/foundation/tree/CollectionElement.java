package io.github.forgestove.flexconfig.foundation.tree;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
public class CollectionElement {
	private Object value;
	private final Object baseline;
	private final TriggerBinding binding = new TriggerBinding();
	private final Map<String, TriggerBinding> fieldBindings = new HashMap<>();
	private final Map<String, List<CollectionElement>> nestedElements = new HashMap<>();
	private @Nullable List<CollectionElement> listElements;
	CollectionElement(Object value, Object baseline) {
		this.value = value;
		this.baseline = baseline;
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
		this.value = value;
		nestedElements.clear();
		listElements = null;
	}
	void setSyncedValue(Object value) {
		this.value = value;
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
		if (listElements != null) for (var i = 0; i < listElements.size(); i++) listElements.get(i).assignTriggerKeybinds(path + "[" + i + "]", bindings);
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
		if (listElements != null) for (var i = 0; i < listElements.size(); i++) listElements.get(i).collectTriggerKeybinds(path + "[" + i + "]", out);
	}
}
