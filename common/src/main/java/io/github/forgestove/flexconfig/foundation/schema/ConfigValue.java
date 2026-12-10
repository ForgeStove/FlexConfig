package io.github.forgestove.flexconfig.foundation.schema;
import io.github.forgestove.flexconfig.api.RestartType;
import io.github.forgestove.flexconfig.foundation.ConfigText;
import io.github.forgestove.flexconfig.foundation.ElementType;
import io.github.forgestove.flexconfig.foundation.FieldAccess;
import io.github.forgestove.flexconfig.foundation.schema.Option.SliderRange;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
public final class ConfigValue {
	private final Option option;
	private final ConfigSession session;
	private final @Nullable Cell cell;
	private final @Nullable ConfigValue owner;
	private final @Nullable Object element;
	private final boolean elementView;
	private final boolean simpleCell;
	private final boolean writeThrough;
	private final @Nullable Object baseline;
	private String name;
	private String path;
	private ConfigText title;
	private Object defaultValue;
	private boolean hasDefault;
	private int index;
	public ConfigValue(Option option, ConfigSession session) {
		this.option = option;
		this.session = session;
		cell = null;
		owner = null;
		element = null;
		elementView = false;
		simpleCell = false;
		writeThrough = option.field() == null;
		baseline = writeThrough ? option.read(session.active()) : null;
		name = option.name();
		path = option.path();
		title = option.title();
		defaultValue = option.defaultValue();
		hasDefault = option.hasDefault();
	}
	private ConfigValue(Option option, ConfigSession session, Cell cell, ConfigValue owner, boolean simpleCell) {
		this.option = option;
		this.session = session;
		this.cell = cell;
		this.owner = owner;
		element = null;
		elementView = true;
		this.simpleCell = simpleCell;
		writeThrough = false;
		baseline = cell.baseline();
		name = option.name();
		path = option.path();
		title = option.title();
		defaultValue = null;
		hasDefault = true;
	}
	private ConfigValue(Option option, ConfigSession session, Cell cell, ConfigValue owner, Object element, Object baseline) {
		this.option = option;
		this.session = session;
		this.cell = cell;
		this.owner = owner;
		this.element = element;
		elementView = true;
		simpleCell = false;
		writeThrough = false;
		this.baseline = baseline;
		name = option.name();
		path = option.path();
		title = option.title();
		defaultValue = option.defaultValue();
		hasDefault = true;
	}
	public static @NotNull ConfigValue top(Option option, ConfigSession session) {
		return session.view(option);
	}
	public static @NotNull ConfigValue cell(ConfigValue collection, Cell cell, int index) {
		var session = collection.session();
		var view = cell.valueView();
		if (view == null) {
			view = new ConfigValue(collection.option(), session, cell, collection, true);
			cell.valueView(view);
		}
		view.updateDisplay(
			index,
			collection.getPath() + "[" + index + "]",
			collection.getName() + "[" + index + "]",
			collection.getTitle().copy().append(" #" + (index + 1)),
			session.defaultElement(collection.option(), index),
			session.hasDefaultElement(collection.option(), index)
		);
		return view;
	}
	public static @NotNull ConfigValue field(
		Option field,
		ConfigSession session,
		Cell cell,
		ConfigValue owner,
		@Nullable Object element,
		int index
	) {
		var view = cell.fieldView(field.path());
		if (view == null || view.element != element) {
			var baseline = element == null ? null : FieldAccess.deepCopy(field.read(element));
			view = new ConfigValue(field, session, cell, owner, element, baseline);
			cell.fieldView(field.path(), view);
		}
		return view;
	}
	private static List<Object> values(List<Cell> cells) {
		var values = new ArrayList<Object>(cells.size());
		for (var cell : cells) values.add(cell.value());
		return values;
	}
	public void updateDisplay(int index, String path, String name, ConfigText title, Object defaultValue, boolean hasDefault) {
		this.index = index;
		this.path = path;
		this.name = name;
		this.title = title;
		this.defaultValue = defaultValue;
		this.hasDefault = hasDefault;
	}
	public @NotNull Option option() {
		return option;
	}
	public @NotNull ConfigSession session() {
		return session;
	}
	public @NotNull ConfigText getTitle() {
		return title;
	}
	public @Nullable ConfigText getTooltip() {
		return simpleCell ? null : option.tooltip();
	}
	public boolean isWarnCheat() {
		return !simpleCell && option.warnCheat();
	}
	public @NotNull String getPath() {
		return path;
	}
	public @NotNull String getName() {
		return name;
	}
	public @NotNull Class<?> getValueType() {
		return simpleCell ? FieldAccess.boxed(Objects.requireNonNull(option.elementType()).raw()) : option.valueType();
	}
	public @Nullable Field getField() {
		return simpleCell ? null : option.field();
	}
	public @Nullable ElementType getElementType() {
		return simpleCell ? null : option.elementType();
	}
	public @Nullable SliderRange getSliderRange() {
		return simpleCell ? null : option.sliderRange();
	}
	public boolean isColorValue() {
		return !simpleCell && option.colorValue() != null;
	}
	public boolean colorHasAlpha() {
		var color = option.colorValue();
		return color != null && color.value();
	}
	public Object getDefaultValue() {
		return defaultValue;
	}
	public boolean hasDefault() {
		return hasDefault;
	}
	public boolean isElement() {
		return elementView;
	}
	public @Nullable ConfigValue getElementParent() {
		return elementView ? owner : null;
	}
	public @Nullable RestartType restartType(Object ignored) {
		if (elementView) return null;
		return session.state().hasPending(option.key()) ? option.restartType() : null;
	}
	public Object getEditingValue(Object ignored) {
		if (simpleCell) return Objects.requireNonNull(cell).value();
		if (elementView) {
			if (option.isCollection()) return values(nestedCells());
			return option.read(Objects.requireNonNull(element));
		}
		if (option.isCollection()) return values(session.cells(option));
		return session.read(option);
	}
	public void setEditingValue(Object value) {
		if (simpleCell) {
			session.setCellValue(option, Objects.requireNonNull(cell), value);
			return;
		}
		if (elementView) {
			if (option.isCollection()) session.setNestedCells(option, Objects.requireNonNull(cell), Objects.requireNonNull(element), value);
			else option.write(Objects.requireNonNull(element), value);
			return;
		}
		if (option.isCollection()) session.setCells(option, value);
		else session.write(option, value);
	}
	public Object getActiveValue(Object instance) {
		if (simpleCell) return Objects.requireNonNull(cell).value();
		if (elementView) {
			if (option.isCollection()) return values(nestedCells());
			return option.read(Objects.requireNonNull(element));
		}
		return option.read(instance);
	}
	public void setActiveValue(Object instance, Object value) {
		if (simpleCell) {
			Objects.requireNonNull(cell).setValue(value);
			return;
		}
		if (elementView) {
			if (option.isCollection()) session.setNestedCells(option, Objects.requireNonNull(cell), Objects.requireNonNull(element), value);
			else option.write(Objects.requireNonNull(element), value);
			return;
		}
		option.write(instance, value);
	}
	public Object copyForEditing(Object value) {
		return session.copyForEditing(value);
	}
	public boolean isDefaultValue(Object ignored) {
		if (elementView) return hasDefault && FieldAccess.deepEquals(defaultValue, getEditingValue(null));
		return session.isDefault(option);
	}
	public boolean isActiveValue(Object ignored) {
		if (elementView) return FieldAccess.deepEquals(baseline, getEditingValue(null));
		if (writeThrough) return FieldAccess.deepEquals(baseline, session.read(option));
		return session.isActive(option);
	}
	public @Nullable ConfigText validate(Object ignored) {
		var validator = option.validator();
		return validator == null ? null : validator.validate(getEditingValue(null));
	}
	public void resetToDefault() {
		if (elementView) {
			setEditingValue(copyForEditing(defaultValue));
			return;
		}
		session.resetDefault(option);
	}
	public void resetToActive(Object ignored) {
		if (simpleCell) {
			setEditingValue(Objects.requireNonNull(cell).baseline());
			return;
		}
		if (elementView) {
			setEditingValue(copyForEditing(baseline));
			return;
		}
		if (writeThrough) {
			setEditingValue(baseline);
			return;
		}
		session.resetActive(option);
	}
	public boolean isLockOwner() {
		return !elementView;
	}
	public @NotNull ConfigValue lockOwner() {
		var root = this;
		while (root.elementView && root.owner != null) root = root.owner;
		return root;
	}
	private String lockKey() {
		return lockOwner().option.key();
	}
	private LockState lockState() {
		return session.state().lock(lockKey());
	}
	public boolean isLocked() {
		return lockState().isLocked();
	}
	public boolean hasPendingLock() {
		return lockState().hasPending();
	}
	public boolean effectiveLocked() {
		return lockState().effectiveLocked();
	}
	public boolean pendingLocked() {
		return lockState().pendingLocked();
	}
	public void togglePendingLock() {
		lockState().togglePending();
	}
	public void clearPendingLock() {
		lockState().clearPending();
	}
	public void applyLock(Object config, @Nullable Object value) {
		var state = lockState();
		if (state.beginLock()) state.captureOriginal(getActiveValue(config));
		if (value == null) return;
		state.setValue(value);
		setActiveValue(config, value);
	}
	public void applyUnlock(Object config) {
		var state = lockState();
		if (!state.isLocked()) return;
		var hadOriginal = state.hasOriginal();
		var original = state.original();
		state.unlock();
		if (hadOriginal) setActiveValue(config, original);
	}
	public void reapplyLocked(Object config) {
		var state = lockState();
		if (state.isLocked() && state.value() != null) setActiveValue(config, state.value());
	}
	public void clearLockState() {
		lockState().clear();
	}
	public @NotNull TriggerState triggerBinding() {
		if (simpleCell) return Objects.requireNonNull(cell).trigger();
		if (elementView) return Objects.requireNonNull(cell).fieldTrigger(option.path());
		return session.state().trigger(option.key());
	}
	public void assignTriggerKeybinds(Map<String, String> bindings) {
		var binding = triggerBinding();
		binding.set(bindings.get(path));
		binding.beginSession();
		if (option.isCollection() && !simpleCell) assignCollection(bindings, cells(), path);
	}
	private void assignCollection(Map<String, String> bindings, List<Cell> cells, String basePath) {
		var elementSchema = option.elementSchema();
		for (var i = 0; i < cells.size(); i++) {
			var cell = cells.get(i);
			var cellPath = basePath + "[" + i + "]";
			cell.trigger().set(bindings.get(cellPath));
			cell.trigger().beginSession();
			if (elementSchema != null) assignFields(elementSchema, cell, cellPath, bindings);
		}
	}
	private void assignFields(ElementSchema schema, Cell cell, String cellPath, Map<String, String> bindings) {
		for (var field : schema.options()) {
			var binding = cell.fieldTrigger(field.path());
			binding.set(bindings.get(cellPath + "." + field.path()));
			binding.beginSession();
			if (!field.isCollection()) continue;
			var nested = session.nestedCells(field, cell, schema.target(cell.value(), field.path()));
			for (var i = 0; i < nested.size(); i++) {
				var child = nested.get(i);
				var childPath = cellPath + "." + field.path() + "[" + i + "]";
				child.trigger().set(bindings.get(childPath));
				child.trigger().beginSession();
				if (field.elementSchema() != null) assignFields(field.elementSchema(), child, childPath, bindings);
			}
		}
	}
	public void beginTriggerSession() {
		triggerBinding().beginSession();
		if (option.isCollection() && !simpleCell) for (var cell : cells()) {
			cell.trigger().beginSession();
			beginFields(cell, option.elementSchema());
		}
	}
	private void beginFields(Cell cell, @Nullable ElementSchema schema) {
		if (schema == null) return;
		for (var field : schema.options()) {
			cell.fieldTrigger(field.path()).beginSession();
			if (!field.isCollection()) continue;
			for (var nested : session.nestedCells(field, cell, schema.target(cell.value(), field.path()))) {
				nested.trigger().beginSession();
				beginFields(nested, field.elementSchema());
			}
		}
	}
	public boolean triggerKeybindsChanged() {
		if (triggerBinding().changed()) return true;
		if (option.isCollection() && !simpleCell) for (var cell : cells()) {
			if (cell.trigger().changed()) return true;
			if (fieldsChanged(cell, option.elementSchema())) return true;
		}
		return false;
	}
	private boolean fieldsChanged(Cell cell, @Nullable ElementSchema schema) {
		if (schema == null) return false;
		for (var field : schema.options()) {
			if (cell.fieldTrigger(field.path()).changed()) return true;
			if (!field.isCollection()) continue;
			for (var nested : session.nestedCells(field, cell, schema.target(cell.value(), field.path())))
				if (nested.trigger().changed() || fieldsChanged(nested, field.elementSchema())) return true;
		}
		return false;
	}
	public void collectTriggerKeybinds(Map<String, String> out) {
		var value = triggerBinding().serialized();
		if (value != null) out.put(path, value);
		if (option.isCollection() && !simpleCell) collectCollection(out, cells(), path);
	}
	private void collectCollection(Map<String, String> out, List<Cell> cells, String basePath) {
		var schema = option.elementSchema();
		for (var i = 0; i < cells.size(); i++) {
			var cell = cells.get(i);
			var cellPath = basePath + "[" + i + "]";
			var value = cell.trigger().serialized();
			if (value != null) out.put(cellPath, value);
			if (schema != null) collectFields(schema, cell, cellPath, out);
		}
	}
	private void collectFields(ElementSchema schema, Cell cell, String cellPath, Map<String, String> out) {
		for (var field : schema.options()) {
			var value = cell.fieldTrigger(field.path()).serialized();
			if (value != null) out.put(cellPath + "." + field.path(), value);
			if (!field.isCollection()) continue;
			var nested = session.nestedCells(field, cell, schema.target(cell.value(), field.path()));
			for (var i = 0; i < nested.size(); i++) {
				var child = nested.get(i);
				var childPath = cellPath + "." + field.path() + "[" + i + "]";
				var childValue = child.trigger().serialized();
				if (childValue != null) out.put(childPath, childValue);
				if (field.elementSchema() != null) collectFields(field.elementSchema(), child, childPath, out);
			}
		}
	}
	public void clearElementTriggerKeybinds() {
		if (option.isCollection() && !simpleCell) for (var cell : cells()) {
			cell.trigger().set(null);
			clearFields(cell, option.elementSchema());
		}
	}
	private void clearFields(Cell cell, @Nullable ElementSchema schema) {
		if (schema == null) return;
		for (var field : schema.options()) {
			cell.fieldTrigger(field.path()).set(null);
			if (!field.isCollection()) continue;
			for (var nested : session.nestedCells(field, cell, schema.target(cell.value(), field.path()))) {
				nested.trigger().set(null);
				clearFields(nested, field.elementSchema());
			}
		}
	}
	public @NotNull List<Cell> getElements(Object ignored) {
		if (!option.isCollection() || simpleCell) return List.of();
		return elementView
			? session.nestedCells(option, Objects.requireNonNull(cell), Objects.requireNonNull(element))
			: session.cells(option);
	}
	public int indexOfElement(Object ignored, Cell cell) {
		return getElements(ignored).indexOf(cell);
	}
	public Cell addElement(Object ignored, Object value) {
		if (elementView) return session.addNestedCell(option, Objects.requireNonNull(cell), Objects.requireNonNull(element), value);
		return session.addCell(option, value);
	}
	public void removeElement(Object ignored, Cell cell) {
		if (elementView) session.removeNestedCell(option, Objects.requireNonNull(this.cell), Objects.requireNonNull(element), cell);
		else session.removeCell(option, cell);
	}
	public void setElementValue(Cell cell, Object value) {
		if (elementView)
			session.setNestedCellValue(option, Objects.requireNonNull(this.cell), Objects.requireNonNull(element), cell, value);
		else session.setCellValue(option, cell, value);
	}
	public void setElements(List<Cell> cells) {
		if (elementView) session.setNestedCells(option, Objects.requireNonNull(cell), Objects.requireNonNull(element), values(cells));
		else session.setCells(option, values(cells));
	}
	private List<Cell> cells() {
		if (elementView) return session.nestedCells(option, Objects.requireNonNull(cell), Objects.requireNonNull(element));
		return session.cells(option);
	}
	private List<Cell> nestedCells() {
		return session.nestedCells(option, Objects.requireNonNull(cell), Objects.requireNonNull(element));
	}
}
