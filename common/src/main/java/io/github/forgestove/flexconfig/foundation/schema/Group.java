package io.github.forgestove.flexconfig.foundation.schema;
import io.github.forgestove.flexconfig.api.CategoryIcon;
import io.github.forgestove.flexconfig.foundation.ConfigText;
import io.github.forgestove.flexconfig.foundation.FieldAccess;
import io.github.forgestove.flexconfig.foundation.schema.Option.Reader;
import io.github.forgestove.flexconfig.foundation.schema.Option.Writer;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
public final class Group {
	private final String key;
	private final @Nullable String parentKey;
	private final ConfigText title;
	private final @Nullable ConfigText tooltip;
	private final CategoryIcon icon;
	private final @Nullable Field field;
	private final @Nullable Reader reader;
	private final @Nullable Writer writer;
	private final List<String> children = new ArrayList<>();
	public Group(String key, @Nullable String parentKey, ConfigText title, @Nullable ConfigText tooltip, CategoryIcon icon) {
		this(key, parentKey, title, tooltip, icon, null, null, null);
	}
	public Group(
		String key,
		@Nullable String parentKey,
		ConfigText title,
		@Nullable ConfigText tooltip,
		CategoryIcon icon,
		@Nullable Field field, @Nullable Reader reader, @Nullable Writer writer
	) {
		this.key = key;
		this.parentKey = parentKey;
		this.title = title;
		this.tooltip = tooltip;
		this.icon = icon;
		this.field = field;
		this.reader = reader;
		this.writer = writer;
	}
	public @Nullable Field field() {
		return field;
	}
	public Object read(Object target) {
		return reader == null ? target : reader.read(target);
	}
	public void write(Object target, Object value) {
		if (writer != null) writer.write(target, value);
	}
	public @Nullable Object create() {
		return field == null ? null : FieldAccess.newInstance(field.getType());
	}
	public @NonNull String key() {
		return key;
	}
	public @Nullable String parentKey() {
		return parentKey;
	}
	public @NonNull ConfigText title() {
		return title;
	}
	public @Nullable ConfigText tooltip() {
		return tooltip;
	}
	public @NonNull CategoryIcon icon() {
		return icon;
	}
	public @NonNull List<String> children() {
		return Collections.unmodifiableList(children);
	}
	public void addChild(String key) {
		children.add(key);
	}
}
