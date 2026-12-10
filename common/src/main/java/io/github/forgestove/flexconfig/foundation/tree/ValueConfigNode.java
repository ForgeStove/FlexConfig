package io.github.forgestove.flexconfig.foundation.tree;
import io.github.forgestove.flexconfig.api.RestartType;
import io.github.forgestove.flexconfig.api.annotation.ColorValue;
import io.github.forgestove.flexconfig.foundation.ConfigText;
import io.github.forgestove.flexconfig.foundation.ElementType;
import io.github.forgestove.flexconfig.foundation.FieldAccess;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
public class ValueConfigNode implements ConfigNode {
	private String name;
	private String path;
	private ConfigText title;
	private ConfigText tooltip;
	private boolean warnCheat;
	private Class<?> valueType;
	private Field field;
	private ElementType elementType;
	private RestartType requiredRestart;
	private Object pendingValue;
	private ColorValue colorValue;
	private SliderRange sliderRange;
	private ValueReader valueReader;
	private ValueWriter valueWriter;
	private ValueValidator validator;
	private ConfigChangeCallback changeCallback;
	private Object defaultValue;
	private boolean hasDefault = true;
	private Object editingValue;
	private boolean editingInitialized;
	private Object baselineValue;
	private boolean writeThrough;
	private boolean element;
	private List<CollectionElement> elements;
	private @Nullable ValueConfigNode elementParent;
	private @Nullable TriggerBinding triggerBinding;
	private final NodeLock lock = new NodeLock();
	private @Nullable ValueConfigNode lockOwner;
	public static Builder builder() {
		return new Builder();
	}
	@NotNull
	public Class<?> getValueType() {
		return valueType;
	}
	@Nullable
	public Field getField() {
		return field;
	}
	public @Nullable ElementType getElementType() {
		return elementType;
	}
	public boolean isElement() {
		return element;
	}
	public ValueConfigNode lockOwner() {
		return lockOwner != null ? lockOwner : this;
	}
	public boolean isLockOwner() {
		return lockOwner == null;
	}
	private NodeLock lockState() {
		return lockOwner != null ? lockOwner.lock : lock;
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
		lock.clear();
	}
	@NotNull
	public ConfigText getTitle() {
		return title;
	}
	public boolean isWarnCheat() {
		return warnCheat;
	}
	public @Nullable ValueConfigNode getElementParent() {
		return elementParent;
	}
	public void updateDisplay(String name, String path, ConfigText title, @Nullable Object defaultValue, boolean hasDefault) {
		this.name = name;
		this.path = path;
		this.title = title;
		this.defaultValue = defaultValue;
		this.hasDefault = hasDefault;
	}
	@NotNull
	public String getName() {
		return name;
	}
	@Nullable
	@Override
	public ConfigText getTooltip() {
		return tooltip;
	}
	@Override
	public void resetToDefault() {
		setEditingValue(copyForEditing(getDefaultValue()));
	}
	@Override
	public void resetToActive(Object config) {
		setEditingValue(copyForEditing(writeThrough ? baselineValue : currentBase(config)));
	}
	@Override
	public @Nullable RestartType restartType(Object config) {
		return pendingValue != null ? requiredRestart : null;
	}
	@Override
	public boolean isDefaultValue(Object config) {
		return hasDefault && FieldAccess.deepEquals(getDefaultValue(), getEditingValue(config));
	}
	@Override
	public boolean isActiveValue(Object config) {
		return FieldAccess.deepEquals(writeThrough ? baselineValue : currentBase(config), getEditingValue(config));
	}
	@Override
	public @Nullable ConfigText validate(Object config) {
		return validator == null ? null : validator.validate(getEditingValue(config));
	}
	@Override
	public void copy(Object from, Object to) {
		setActiveValue(to, getActiveValue(from));
	}
	@Override
	public void copyForRuntime(Object from, Object to) {
		if (pendingValue != null) return;
		setActiveValue(to, getActiveValue(from));
	}
	@Override
	public void flushPending(Object to) {
		if (pendingValue == null) return;
		setActiveValue(to, pendingValue);
	}
	@Override
	public void applyRestart(Object saved, Object active, RestartType restartType) {
		if (writeThrough || requiredRestart != restartType || pendingValue == null) return;
		var oldValue = getActiveValue(active);
		var newValue = getActiveValue(saved);
		pendingValue = null;
		if (Objects.equals(oldValue, newValue)) return;
		setActiveValue(active, newValue);
		if (changeCallback != null) changeCallback.onChange(oldValue, newValue);
	}
	@Override
	public void syncPending(Object saved, Object active) {
		if (writeThrough || requiredRestart == null) return;
		var savedValue = getActiveValue(saved);
		pendingValue = Objects.equals(getActiveValue(active), savedValue) ? null : savedValue;
	}
	@Override
	public void writeEditingToConfig(Object config) {
		if (writeThrough) return;
		var oldValue = getActiveValue(config);
		var newValue = getEditingValue(config);
		if (requiredRestart == null) {
			setActiveValue(config, newValue);
			if (changeCallback != null && !Objects.equals(oldValue, newValue)) changeCallback.onChange(oldValue, newValue);
			return;
		}
		pendingValue = Objects.equals(oldValue, newValue) ? null : newValue;
	}
	@Override
	public String getPath() {
		return path;
	}
	public void setEditingValue(Object value) {
		if (elements != null) {
			replaceElementValues(value);
			return;
		}
		if (writeThrough) {
			valueWriter.write(null, value);
			return;
		}
		editingValue = value;
		editingInitialized = true;
	}
	public Object getDefaultValue() {
		return defaultValue;
	}
	private Object currentBase(Object config) {
		return pendingValue != null ? pendingValue : getActiveValue(config);
	}
	public Object getActiveValue(Object config) {
		return valueReader.read(config);
	}
	public Object getEditingValue(Object config) {
		if (elements != null) return editingValues();
		if (writeThrough) return valueReader.read(config);
		if (!editingInitialized) {
			editingValue = copyForEditing(currentBase(config));
			editingInitialized = true;
		}
		return editingValue;
	}
	public Object copyForEditing(Object value) {
		return valueType == List.class ? FieldAccess.deepCopy(value) : value;
	}
	public void setActiveValue(Object config, Object value) {
		valueWriter.write(config, value);
	}
	public List<CollectionElement> getElements(Object config) {
		if (elements == null) initializeElements(config);
		return elements;
	}
	public int indexOfElement(Object config, CollectionElement element) {
		return getElements(config).indexOf(element);
	}
	public CollectionElement addElement(Object config, Object value) {
		var list = getElements(config);
		var element = new CollectionElement(value, FieldAccess.deepCopy(value));
		list.add(element);
		syncElements();
		return element;
	}
	public void setElements(List<CollectionElement> elements) {
		this.elements = elements;
	}
	public void removeElement(Object config, CollectionElement element) {
		if (!getElements(config).remove(element)) return;
		syncElements();
	}
	public void setElementValue(CollectionElement element, Object value) {
		element.setValue(value);
		syncElements();
	}
	private void initializeElements(Object config) {
		var raw = getEditingValue(config);
		var current = raw instanceof List<?> list ? list : List.of();
		var built = new ArrayList<CollectionElement>(current.size());
		for (var value : current) built.add(new CollectionElement(FieldAccess.deepCopy(value), FieldAccess.deepCopy(value)));
		elements = built;
		syncElements();
	}
	private List<Object> editingValues() {
		var values = new ArrayList<>(elements.size());
		for (var element : elements) values.add(element.value());
		return values;
	}
	private void replaceElementValues(Object value) {
		if (!(value instanceof List<?> list)) return;
		var size = list.size();
		for (var i = 0; i < size; i++)
			if (i < elements.size()) elements.get(i).setValue(list.get(i));
			else elements.add(new CollectionElement(list.get(i), FieldAccess.deepCopy(list.get(i))));
		if (elements.size() > size) elements.subList(size, elements.size()).clear();
		syncElements();
	}
	private void syncElements() {
		if (!writeThrough || elements == null) return;
		valueWriter.write(null, editingValues());
	}
	public TriggerBinding triggerBinding() {
		if (triggerBinding == null) triggerBinding = new TriggerBinding();
		return triggerBinding;
	}
	public void assignTriggerKeybinds(Map<String, String> bindings) {
		var binding = triggerBinding();
		binding.set(bindings.get(path));
		binding.beginSession();
		if (elements == null) return;
		for (var i = 0; i < elements.size(); i++) elements.get(i).assignTriggerKeybinds(path + "[" + i + "]", bindings);
	}
	public void beginTriggerSession() {
		if (triggerBinding != null) triggerBinding.beginSession();
		if (elements != null) elements.forEach(CollectionElement::beginTriggerSession);
	}
	public boolean triggerKeybindsChanged() {
		if (triggerBinding != null && triggerBinding.changed()) return true;
		if (elements != null) for (var element : elements) if (element.triggerKeybindsChanged()) return true;
		return false;
	}
	public void clearElementTriggerKeybinds() {
		if (elements != null) elements.forEach(CollectionElement::clearTriggerKeybinds);
	}
	public void collectTriggerKeybinds(Map<String, String> out) {
		if (triggerBinding != null) {
			var value = triggerBinding.serialized();
			if (value != null) out.put(path, value);
		}
		if (elements == null) return;
		for (var i = 0; i < elements.size(); i++) elements.get(i).collectTriggerKeybinds(path + "[" + i + "]", out);
	}
	@Nullable
	public SliderRange getSliderRange() {
		return sliderRange;
	}
	public boolean colorHasAlpha() {
		return isColorValue() && colorValue.value();
	}
	public boolean isColorValue() {
		return colorValue != null;
	}
	@FunctionalInterface
	public interface ValueReader {
		Object read(Object source);
	}
	@FunctionalInterface
	public interface ValueWriter {
		void write(Object source, Object value);
	}
	public interface ValueValidator {
		@Nullable ConfigText validate(Object value);
	}
	@FunctionalInterface
	public interface ConfigChangeCallback {
		void onChange(Object oldValue, Object newValue);
	}
	public record SliderRange(double min, double max, double step) {
		public double stepOrAuto() {
			return step > 0 ? step : Math.max(0.01, (max - min) / 100);
		}
	}
	public static class Builder {
		private ValueConfigNode node;
		private Builder() {
			node = new ValueConfigNode();
		}
		public Builder valueType(Class<?> valueType) {
			node.valueType = valueType;
			return this;
		}
		public Builder field(Field field) {
			node.field = field;
			return this;
		}
		public Builder elementType(@Nullable ElementType elementType) {
			node.elementType = elementType;
			return this;
		}
		public Builder name(String name) {
			node.name = name;
			return this;
		}
		public Builder path(String path) {
			node.path = path;
			return this;
		}
		public Builder title(ConfigText title) {
			node.title = title;
			return this;
		}
		public Builder tooltip(ConfigText tooltip) {
			node.tooltip = tooltip;
			return this;
		}
		public Builder warnCheat(boolean warnCheat) {
			node.warnCheat = warnCheat;
			return this;
		}
		public Builder defaultValue(Object defaultValue) {
			node.defaultValue = defaultValue;
			return this;
		}
		public Builder hasDefault(boolean hasDefault) {
			node.hasDefault = hasDefault;
			return this;
		}
		public Builder restartType(@Nullable RestartType requiredRestart) {
			node.requiredRestart = requiredRestart;
			return this;
		}
		public Builder colorValue(ColorValue colorValue) {
			node.colorValue = colorValue;
			return this;
		}
		public Builder valueReader(ValueReader valueReader) {
			node.valueReader = valueReader;
			return this;
		}
		public Builder valueWriter(ValueWriter valueWriter) {
			node.valueWriter = valueWriter;
			return this;
		}
		public Builder sliderRange(@Nullable SliderRange sliderRange) {
			node.sliderRange = sliderRange;
			return this;
		}
		public Builder validator(ValueValidator validator) {
			node.validator = validator;
			return this;
		}
		public Builder changeCallback(ConfigChangeCallback changeCallback) {
			node.changeCallback = changeCallback;
			return this;
		}
		public Builder writeThrough(boolean writeThrough) {
			node.writeThrough = writeThrough;
			return this;
		}
		public Builder element(boolean element) {
			node.element = element;
			return this;
		}
		public Builder lockOwner(ValueConfigNode lockOwner) {
			node.lockOwner = lockOwner;
			return this;
		}
		public Builder triggerBinding(TriggerBinding triggerBinding) {
			node.triggerBinding = triggerBinding;
			return this;
		}
		public Builder elementParent(ValueConfigNode elementParent) {
			node.elementParent = elementParent;
			return this;
		}
		public Builder baselineValue(@Nullable Object baselineValue) {
			node.baselineValue = baselineValue;
			return this;
		}
		public ValueConfigNode build() {
			var n = node;
			List.of(n.name, n.path, n.valueType, n.title, n.valueReader, n.valueWriter).forEach(Objects::requireNonNull);
			if (n.elementType != null && n.elementType.isCollection())
				throw new IllegalArgumentException("Option '%s' declares a nested collection, which is not supported".formatted(n.path));
			node = null;
			return n;
		}
	}
}
