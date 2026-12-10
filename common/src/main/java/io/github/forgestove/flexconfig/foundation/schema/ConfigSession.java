package io.github.forgestove.flexconfig.foundation.schema;
import io.github.forgestove.flexconfig.api.RestartType;
import io.github.forgestove.flexconfig.foundation.ConfigText;
import io.github.forgestove.flexconfig.foundation.FieldAccess;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
public final class ConfigSession {
	private final ConfigSchema schema;
	private final Object active;
	private final Object draft;
	private final ConfigState state;
	private final Map<String, List<Cell>> cells = new HashMap<>();
	private final Map<String, ConfigValue> views = new HashMap<>();
	private long cellSequence;
	public ConfigSession(ConfigSchema schema, Object active, ConfigState state) {
		this.schema = schema;
		this.active = active;
		this.state = state;
		draft = FieldAccess.newInstance(active.getClass());
		if (draft == null) throw new IllegalStateException("Failed to create draft for " + active.getClass().getName());
		for (var option : schema.options()) {
			var value = state.hasPending(option.key()) ? state.pending(option.key()) : option.read(active);
			option.write(draft, option.isCollection() ? copyForEditing(value) : value);
		}
	}
	private static List<Object> values(List<Cell> cells) {
		var values = new ArrayList<Object>(cells.size());
		for (var cell : cells) values.add(cell.value());
		return values;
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
	public @NotNull ConfigSchema schema() {
		return schema;
	}
	public @NotNull Object active() {
		return active;
	}
	public @NotNull Object draft() {
		return draft;
	}
	public @NotNull ConfigState state() {
		return state;
	}
	public @Nullable ConfigValue view(String key) {
		return views.get(key);
	}
	public @NotNull ConfigValue view(Option option) {
		return views.computeIfAbsent(option.key(), ignored -> new ConfigValue(option, this));
	}
	public Object read(Option option) {
		return option.read(draft);
	}
	public void write(Option option, Object value) {
		option.write(draft, value);
	}
	public Object readActive(Option option) {
		return option.read(active);
	}
	public @Nullable Object currentBase(Option option) {
		return state.hasPending(option.key()) ? state.pending(option.key()) : readActive(option);
	}
	public boolean isDefault(Option option) {
		return option.hasDefault() && FieldAccess.deepEquals(option.defaultValue(), read(option));
	}
	public boolean isActive(Option option) {
		return FieldAccess.deepEquals(currentBase(option), read(option));
	}
	public @Nullable ConfigText validate(Option option) {
		var validator = option.validator();
		return validator == null ? null : validator.validate(read(option));
	}
	public @Nullable ConfigText validateAll() {
		ConfigText error = null;
		for (var option : schema.options()) {
			var result = validate(option);
			if (result == null) continue;
			if (error == null) error = result;
			else return ConfigText.MULTIPLE_ERRORS;
		}
		return error;
	}
	public boolean isActiveAll() {
		for (var option : schema.options()) if (!isActive(option)) return false;
		return true;
	}
	public void assignTriggers(Map<String, String> bindings) {
		for (var option : schema.options()) view(option).assignTriggerKeybinds(bindings);
	}
	public void collectTriggers(Map<String, String> out) {
		for (var option : schema.options()) view(option).collectTriggerKeybinds(out);
	}
	public void beginTriggers() {
		for (var option : schema.options()) view(option).beginTriggerSession();
	}
	public boolean triggersChanged() {
		for (var option : schema.options()) if (view(option).triggerKeybindsChanged()) return true;
		return false;
	}
	public void resetAll() {
		for (var option : schema.options()) resetActive(option);
	}
	public void preparePending() {
		for (var option : schema.options()) {
			if (option.restartType() == null) {
				state.pending(option.key(), null);
				continue;
			}
			var draftValue = option.read(draft);
			var activeValue = option.read(active);
			state.pending(option.key(), FieldAccess.deepEquals(draftValue, activeValue) ? null : draftValue);
		}
	}
	public @Nullable RestartType restartTypeAll() {
		RestartType worst = null;
		for (var option : schema.options()) {
			if (!state.hasPending(option.key())) continue;
			var type = option.restartType();
			if (type == null) continue;
			if (type == RestartType.GAME) return type;
			worst = type;
		}
		return worst;
	}
	public void resetDefault(Option option) {
		write(option, copyForEditing(option.defaultValue()));
		cells.remove(option.key());
	}
	public void resetActive(Option option) {
		write(option, copyForEditing(currentBase(option)));
		cells.remove(option.key());
	}
	public Object copyForEditing(@Nullable Object value) {
		return value instanceof List<?> ? FieldAccess.deepCopy(value) : value;
	}
	public @NotNull List<Cell> cells(Option collection) {
		return cells.computeIfAbsent(
			collection.key(), ignored -> {
				var list = new ArrayList<Cell>();
				var value = collection.read(draft);
				if (value instanceof List<?> values) for (var element : values) list.add(newCell(collection.key(), element));
				return list;
			}
		);
	}
	public Cell addCell(Option collection, Object value) {
		var list = cells(collection);
		var cell = newCell(collection.key(), value);
		list.add(cell);
		writeCells(collection, list);
		return cell;
	}
	public void removeCell(Option collection, Cell cell) {
		var list = cells(collection);
		if (!list.remove(cell)) return;
		writeCells(collection, list);
	}
	public void setCellValue(Option collection, Cell cell, Object value) {
		cell.setValue(value);
		writeCells(collection, cells(collection));
	}
	public void setCells(Option collection, @Nullable Object value) {
		var list = cells(collection);
		if (!(value instanceof List<?> values)) return;
		for (var i = 0; i < values.size(); i++)
			if (i < list.size()) list.get(i).setValue(values.get(i));
			else list.add(newCell(collection.key(), values.get(i)));
		if (list.size() > values.size()) list.subList(values.size(), list.size()).clear();
		writeCells(collection, list);
	}
	public @NotNull List<Cell> nestedCells(Option field, Cell owner, Object element) {
		var nested = owner.nested(field.key());
		return nested != null ? nested : initializeNested(field, owner, element);
	}
	private List<Cell> initializeNested(Option field, Cell owner, Object element) {
		var list = new ArrayList<Cell>();
		var value = element == null ? null : field.read(element);
		if (value instanceof List<?> values)
			for (var elementValue : values) list.add(newCell(owner.key() + "$" + field.key(), elementValue));
		owner.nested(field.key(), list);
		return list;
	}
	public Cell addNestedCell(Option field, Cell owner, Object element, Object value) {
		var list = nestedCells(field, owner, element);
		var cell = newCell(owner.key() + "$" + field.key(), value);
		list.add(cell);
		writeNested(field, element, list);
		return cell;
	}
	public void removeNestedCell(Option field, Cell owner, Object element, Cell cell) {
		var list = nestedCells(field, owner, element);
		if (!list.remove(cell)) return;
		writeNested(field, element, list);
	}
	public void setNestedCellValue(Option field, Cell owner, Object element, Cell cell, Object value) {
		cell.setValue(value);
		writeNested(field, element, nestedCells(field, owner, element));
	}
	public void setNestedCells(Option field, Cell owner, Object element, @Nullable Object value) {
		var list = nestedCells(field, owner, element);
		if (!(value instanceof List<?> values)) return;
		for (var i = 0; i < values.size(); i++)
			if (i < list.size()) list.get(i).setValue(values.get(i));
			else list.add(newCell(owner.key() + "$" + field.key(), values.get(i)));
		if (list.size() > values.size()) list.subList(values.size(), list.size()).clear();
		writeNested(field, element, list);
	}
	private void writeCells(Option collection, List<Cell> list) {
		collection.write(draft, values(list));
	}
	private void writeNested(Option field, Object element, List<Cell> list) {
		if (element == null) return;
		field.write(element, values(list));
	}
	private Cell newCell(String prefix, Object value) {
		return new Cell(prefix + "#" + cellSequence++, value, FieldAccess.deepCopy(value));
	}
	public @Nullable Object defaultElement(Option collection, int index) {
		var defaults = collection.defaultValue();
		if (defaults instanceof List<?> list && index < list.size()) return FieldAccess.deepCopy(list.get(index));
		var shape = collection.elementType();
		return shape == null ? null : defaultValueOf(shape.raw());
	}
	public boolean hasDefaultElement(Option collection, int index) {
		return collection.defaultValue() instanceof List<?> list && index < list.size();
	}
	public @Nullable Object newElement(Option collection) {
		var shape = collection.elementType();
		if (shape == null) return null;
		var element = defaultValueOf(shape.raw());
		return element == null ? defaultElement(collection, 0) : element;
	}
}
