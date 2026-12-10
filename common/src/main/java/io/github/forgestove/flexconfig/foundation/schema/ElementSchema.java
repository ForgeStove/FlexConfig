package io.github.forgestove.flexconfig.foundation.schema;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
public final class ElementSchema {
	private final Class<?> raw;
	private final Map<String, Option> options = new LinkedHashMap<>();
	private final Map<String, Group> groups = new LinkedHashMap<>();
	private final List<String> roots = new ArrayList<>();
	public ElementSchema(Class<?> raw) {
		this.raw = raw;
	}
	public @NotNull Class<?> raw() {
		return raw;
	}
	public void addOption(Option option) {
		options.put(option.key(), option);
		if (option.groupKey().isEmpty()) roots.add(option.key());
		else {
			var group = groups.get(option.groupKey());
			if (group != null) group.addChild(option.key());
		}
	}
	public void addGroup(Group group) {
		groups.put(group.key(), group);
		if (group.parentKey() == null) roots.add(group.key());
		else {
			var parent = groups.get(group.parentKey());
			if (parent != null) parent.addChild(group.key());
		}
	}
	public @Nullable Option option(String relativeKey) {
		return options.get(relativeKey);
	}
	public @Nullable Group group(String relativeKey) {
		return groups.get(relativeKey);
	}
	public @NotNull Collection<Option> options() {
		return Collections.unmodifiableCollection(options.values());
	}
	public @Nullable Object target(Object root, String relativeKey) {
		var current = root;
		var end = 0;
		while (true) {
			var dot = relativeKey.indexOf('.', end);
			if (dot < 0) break;
			var group = groups.get(relativeKey.substring(0, dot));
			if (group == null) break;
			current = group.read(current);
			if (current == null) return null;
			end = dot + 1;
		}
		return current;
	}
	public @NotNull List<String> roots() {
		return Collections.unmodifiableList(roots);
	}
}
