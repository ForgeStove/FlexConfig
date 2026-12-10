package io.github.forgestove.flexconfig.foundation.schema;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
public final class ConfigSchema {
	private final String modId;
	private final String fileName;
	private final Map<String, Option> options = new LinkedHashMap<>();
	private final Map<String, Option> optionsByPath = new HashMap<>();
	private final Map<String, Group> groups = new LinkedHashMap<>();
	private final List<String> roots = new ArrayList<>();
	public ConfigSchema(String modId, String fileName) {
		this.modId = modId;
		this.fileName = fileName;
	}
	public @NotNull String modId() {
		return modId;
	}
	public @NotNull String fileName() {
		return fileName;
	}
	public void addGroup(Group group, boolean root) {
		groups.put(group.key(), group);
		if (root) roots.add(group.key());
		else if (group.parentKey() != null) {
			var parent = groups.get(group.parentKey());
			if (parent != null) parent.addChild(group.key());
		}
	}
	public void addOption(Option option) {
		options.put(option.key(), option);
		optionsByPath.put(option.path(), option);
		var group = groups.get(option.groupKey());
		if (group != null) group.addChild(option.key());
	}
	public @Nullable Option option(String key) {
		return options.get(key);
	}
	public @Nullable Option byPath(String path) {
		return optionsByPath.get(path);
	}
	public @Nullable Group group(String key) {
		return groups.get(key);
	}
	public @NotNull List<Group> groups() {
		var list = new ArrayList<Group>(roots.size());
		for (var key : roots) {
			var group = groups.get(key);
			if (group != null) list.add(group);
		}
		return list;
	}
	public @NotNull Collection<Option> options() {
		return Collections.unmodifiableCollection(options.values());
	}
}
