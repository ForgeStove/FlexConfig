package io.github.forgestove.flexconfig.foundation.ui.model;
import io.github.forgestove.flexconfig.foundation.ui.row.ConfigRow;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
public class RemovalQueue {
	private final List<Pending> pending = new ArrayList<>();
	public boolean isEmpty() {
		return pending.isEmpty();
	}
	public boolean finished() {
		for (var item : pending) if (!item.finished()) return false;
		return true;
	}
	public boolean exitRow(Object identity, List<ConfigRow> rows, Runnable action) {
		var key = String.valueOf(identity);
		var matched = new ArrayList<ConfigRow>();
		for (var row : rows) {
			var id = row.identity();
			if (id == null) continue;
			var path = id.toString();
			if (path.equals(key) || path.startsWith(key + ".") || path.startsWith(key + "[")) matched.add(row);
		}
		if (matched.isEmpty()) {
			action.run();
			return true;
		}
		if (matched.stream().allMatch(ConfigRow::exiting)) return false;
		for (var row : matched) row.onExit();
		pending.add(new Pending(matched, action, null));
		return false;
	}
	public void exitElements(String collectionPath, List<ConfigRow> rows, Runnable action) {
		var prefix = collectionPath + "[";
		var matched = new ArrayList<ConfigRow>();
		for (var row : rows) {
			var id = row.identity();
			if (id != null && id.toString().startsWith(prefix)) matched.add(row);
		}
		if (!matched.isEmpty() && matched.stream().allMatch(ConfigRow::exiting)) return;
		for (var row : matched) row.onExit();
		pending.add(new Pending(matched, action, collectionPath));
	}
	public List<String> flush() {
		if (pending.isEmpty()) return List.of();
		var items = List.copyOf(pending);
		pending.clear();
		var expansions = new ArrayList<String>();
		for (var item : items) {
			item.action().run();
			if (item.expandPath() != null) expansions.add(item.expandPath());
		}
		return expansions;
	}
	private record Pending(List<ConfigRow> rows, Runnable action, @Nullable String expandPath) {
		boolean finished() {
			for (var row : rows) if (!row.exited()) return false;
			return true;
		}
	}
}
