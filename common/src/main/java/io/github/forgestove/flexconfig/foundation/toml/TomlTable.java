package io.github.forgestove.flexconfig.foundation.toml;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Objects;
import java.util.Set;
/** 有序的 TOML 表，键是字面名称，带点号的键不会被拆分。 */
public class TomlTable {
	private final Map<String, Object> values = new LinkedHashMap<>();
	private final Map<String, String> comments = new LinkedHashMap<>();
	private TomlTable() {}
	public static TomlTable create() {
		return new TomlTable();
	}
	public @Nullable Object get(String key) {
		return values.get(key);
	}
	public @Nullable TomlTable getTable(String key) {
		return values.get(key) instanceof TomlTable table ? table : null;
	}
	public @Nullable Number getNumber(String key) {
		return values.get(key) instanceof Number number ? number : null;
	}
	public boolean containsKey(String key) {
		return values.containsKey(key);
	}
	public boolean isEmpty() {
		return values.isEmpty();
	}
	public Set<String> keys() {
		return Collections.unmodifiableSet(values.keySet());
	}
	public Set<Entry<String, Object>> entrySet() {
		return Collections.unmodifiableSet(values.entrySet());
	}
	public void set(String key, Object value) {
		values.put(Objects.requireNonNull(key, "key"), Objects.requireNonNull(value, "value"));
	}
	/** 按段顺序写入子表，段名按字面处理；中间层不存在时创建。 */
	public void setPath(List<String> path, Object value) {
		if (path.isEmpty()) throw new IllegalArgumentException("path is empty");
		var parent = this;
		for (var index = 0; index < path.size() - 1; index++) parent = parent.child(path.get(index));
		parent.set(path.get(path.size() - 1), value);
	}
	public @Nullable Object remove(String key) {
		comments.remove(key);
		return values.remove(key);
	}
	/** 删除路径末端，并清掉因此变空的中间层。 */
	public @Nullable Object removePath(List<String> path) {
		if (path.isEmpty()) return null;
		var tables = new ArrayList<TomlTable>(path.size());
		var current = this;
		for (var index = 0; index < path.size() - 1; index++) {
			tables.add(current);
			if (!(current.get(path.get(index)) instanceof TomlTable next)) return null;
			current = next;
		}
		tables.add(current);
		var removed = current.remove(path.get(path.size() - 1));
		if (removed == null) return null;
		for (var index = tables.size() - 1; index > 0; index--) {
			if (!tables.get(index).isEmpty()) break;
			tables.get(index - 1).remove(path.get(index - 1));
		}
		return removed;
	}
	public void setComment(String key, String comment) {
		comments.put(key, comment);
	}
	public @Nullable String getComment(String key) {
		return comments.get(key);
	}
	private TomlTable child(String key) {
		var value = values.get(key);
		if (value == null) {
			var table = new TomlTable();
			values.put(key, table);
			return table;
		}
		if (value instanceof TomlTable table) return table;
		throw new IllegalArgumentException("'" + key + "' is not a table");
	}
}
