package io.github.forgestove.flexconfig.foundation.descriptor;
import io.github.forgestove.flexconfig.api.CategoryIcon;
import io.github.forgestove.flexconfig.foundation.ConfigText;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
public final class DescriptorGroup {
	private final String key;
	private final @Nullable String parentKey;
	private final ConfigText title;
	private final @Nullable ConfigText tooltip;
	private final CategoryIcon icon;
	private final List<String> children = new ArrayList<>();
	public DescriptorGroup(
		String key,
		@Nullable String parentKey,
		ConfigText title,
		@Nullable ConfigText tooltip,
		CategoryIcon icon
	) {
		this.key = key;
		this.parentKey = parentKey;
		this.title = title;
		this.tooltip = tooltip;
		this.icon = icon;
	}
	public @NotNull String key() {
		return key;
	}
	public @Nullable String parentKey() {
		return parentKey;
	}
	public @NotNull ConfigText title() {
		return title;
	}
	public @Nullable ConfigText tooltip() {
		return tooltip;
	}
	public @NotNull CategoryIcon icon() {
		return icon;
	}
	public @NotNull List<String> children() {
		return Collections.unmodifiableList(children);
	}
	public void addChild(String key) {
		children.add(key);
	}
}
