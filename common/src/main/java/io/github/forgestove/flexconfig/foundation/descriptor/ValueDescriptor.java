package io.github.forgestove.flexconfig.foundation.descriptor;
import io.github.forgestove.flexconfig.api.RestartType;
import io.github.forgestove.flexconfig.api.annotation.ColorValue;
import io.github.forgestove.flexconfig.foundation.ConfigText;
import io.github.forgestove.flexconfig.foundation.ElementType;
import io.github.forgestove.flexconfig.foundation.tree.ValueConfigNode;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.lang.reflect.Field;
public final class ValueDescriptor {
	private final String key;
	private final String path;
	private final String groupKey;
	private final int order;
	private final String name;
	private final ConfigText title;
	private final ConfigText tooltip;
	private final boolean warnCheat;
	private final Class<?> valueType;
	private final Field field;
	private final @Nullable ElementType elementType;
	private final @Nullable RestartType restartType;
	private final @Nullable ColorValue colorValue;
	private final @Nullable ValueConfigNode.SliderRange sliderRange;
	private final ValueConfigNode.ValueReader reader;
	private final ValueConfigNode.ValueWriter writer;
	private final @Nullable ValueConfigNode.ValueValidator validator;
	private final @Nullable ValueConfigNode.ConfigChangeCallback changeCallback;
	private final Object defaultValue;
	private final boolean hasDefault;
	public ValueDescriptor(
		String key,
		String path,
		String groupKey,
		int order,
		String name,
		ConfigText title,
		ConfigText tooltip,
		boolean warnCheat,
		Class<?> valueType,
		Field field,
		@Nullable ElementType elementType,
		@Nullable RestartType restartType,
		@Nullable ColorValue colorValue,
		@Nullable ValueConfigNode.SliderRange sliderRange,
		ValueConfigNode.ValueReader reader,
		ValueConfigNode.ValueWriter writer,
		@Nullable ValueConfigNode.ValueValidator validator,
		@Nullable ValueConfigNode.ConfigChangeCallback changeCallback,
		Object defaultValue,
		boolean hasDefault
	) {
		this.key = key;
		this.path = path;
		this.groupKey = groupKey;
		this.order = order;
		this.name = name;
		this.title = title;
		this.tooltip = tooltip;
		this.warnCheat = warnCheat;
		this.valueType = valueType;
		this.field = field;
		this.elementType = elementType;
		this.restartType = restartType;
		this.colorValue = colorValue;
		this.sliderRange = sliderRange;
		this.reader = reader;
		this.writer = writer;
		this.validator = validator;
		this.changeCallback = changeCallback;
		this.defaultValue = defaultValue;
		this.hasDefault = hasDefault;
	}
	public @NotNull String key() {
		return key;
	}
	public @NotNull String path() {
		return path;
	}
	public @NotNull String groupKey() {
		return groupKey;
	}
	public int order() {
		return order;
	}
	public @NotNull String name() {
		return name;
	}
	public @NotNull ConfigText title() {
		return title;
	}
	public @NotNull ConfigText tooltip() {
		return tooltip;
	}
	public boolean warnCheat() {
		return warnCheat;
	}
	public @NotNull Class<?> valueType() {
		return valueType;
	}
	public @NotNull Field field() {
		return field;
	}
	public @Nullable ElementType elementType() {
		return elementType;
	}
	public @Nullable RestartType restartType() {
		return restartType;
	}
	public @Nullable ColorValue colorValue() {
		return colorValue;
	}
	public @Nullable ValueConfigNode.SliderRange sliderRange() {
		return sliderRange;
	}
	public @NotNull ValueConfigNode.ValueReader reader() {
		return reader;
	}
	public @NotNull ValueConfigNode.ValueWriter writer() {
		return writer;
	}
	public @Nullable ValueConfigNode.ValueValidator validator() {
		return validator;
	}
	public @Nullable ValueConfigNode.ConfigChangeCallback changeCallback() {
		return changeCallback;
	}
	public Object defaultValue() {
		return defaultValue;
	}
	public boolean hasDefault() {
		return hasDefault;
	}
}
