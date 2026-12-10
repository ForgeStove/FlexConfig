package io.github.forgestove.flexconfig.foundation.schema;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
public final class Cell {
	private final String key;
	private final Object baseline;
	private final TriggerState trigger = new TriggerState();
	private final Map<String, TriggerState> fieldTriggers = new HashMap<>();
	private final Map<String, List<Cell>> nested = new HashMap<>();
	private final Map<String, ConfigValue> fieldViews = new HashMap<>();
	private Object value;
	private @Nullable ConfigValue valueView;
	public Cell(String key, Object value, Object baseline) {
		this.key = key;
		this.value = value;
		this.baseline = baseline;
	}
	public String key() {
		return key;
	}
	public Object value() {
		return value;
	}
	public Object baseline() {
		return baseline;
	}
	public void setValue(Object value) {
		this.value = value;
		fieldViews.clear();
		nested.clear();
	}
	public TriggerState trigger() {
		return trigger;
	}
	public TriggerState fieldTrigger(String key) {
		return fieldTriggers.computeIfAbsent(key, ignored -> new TriggerState());
	}
	public @Nullable List<Cell> nested(String key) {
		return nested.get(key);
	}
	public void nested(String key, List<Cell> cells) {
		nested.put(key, cells);
	}
	public @Nullable ConfigValue valueView() {
		return valueView;
	}
	public void valueView(ConfigValue view) {
		valueView = view;
	}
	public @Nullable ConfigValue fieldView(String key) {
		return fieldViews.get(key);
	}
	public void fieldView(String key, ConfigValue view) {
		fieldViews.put(key, view);
	}
}
