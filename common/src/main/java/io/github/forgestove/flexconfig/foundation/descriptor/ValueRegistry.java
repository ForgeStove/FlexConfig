package io.github.forgestove.flexconfig.foundation.descriptor;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
public final class ValueRegistry {
	private final String modId;
	private final String fileName;
	private final Map<String, ValueDescriptor> values = new LinkedHashMap<>();
	private final Map<String, ValueDescriptor> valuesByPath = new HashMap<>();
	private final Map<String, DescriptorGroup> groups = new LinkedHashMap<>();
	private final List<String> rootGroups = new ArrayList<>();
	public ValueRegistry(String modId, String fileName) {
		this.modId = modId;
		this.fileName = fileName;
	}
	public @NotNull String modId() {
		return modId;
	}
	public @NotNull String fileName() {
		return fileName;
	}
	public void addGroup(DescriptorGroup group, boolean root) {
		groups.put(group.key(), group);
		if (root) rootGroups.add(group.key());
		else if (group.parentKey() != null) {
			var parent = groups.get(group.parentKey());
			if (parent != null) parent.addChild(group.key());
		}
	}
	public void addValue(ValueDescriptor descriptor) {
		values.put(descriptor.key(), descriptor);
		valuesByPath.put(descriptor.path(), descriptor);
		var group = groups.get(descriptor.groupKey());
		if (group != null) group.addChild(descriptor.key());
	}
	public @Nullable ValueDescriptor value(String key) {
		return values.get(key);
	}
	public @Nullable ValueDescriptor byPath(String path) {
		return valuesByPath.get(path);
	}
	public @Nullable DescriptorGroup group(String key) {
		return groups.get(key);
	}
	public @NotNull List<DescriptorGroup> groups() {
		var list = new ArrayList<DescriptorGroup>(rootGroups.size());
		for (var key : rootGroups) {
			var group = groups.get(key);
			if (group != null) list.add(group);
		}
		return list;
	}
	public @NotNull Collection<ValueDescriptor> values() {
		return Collections.unmodifiableCollection(values.values());
	}
}
