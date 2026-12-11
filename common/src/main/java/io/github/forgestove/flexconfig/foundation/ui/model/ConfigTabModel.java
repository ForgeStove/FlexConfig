package io.github.forgestove.flexconfig.foundation.ui.model;
import io.github.forgestove.flexconfig.foundation.schema.Group;
import io.github.forgestove.flexconfig.foundation.ui.core.UiText;
import io.github.forgestove.flexconfig.foundation.ui.row.ConfigRow;
import net.minecraft.util.Mth;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
public class ConfigTabModel implements ConfigStatus {
	public final Group group;
	public final UiText title;
	public final List<ConfigRow> rows = new ArrayList<>();
	public double scroll;
	public int changedCount;
	public int defaultChangedCount;
	private boolean error;
	public ConfigTabModel(Group group) {
		this.group = group;
		title = UiText.from(group.title());
	}
	public void build(RowContext ctx) {
		var previous = new HashMap<Object, ConfigRow>();
		for (var row : rows) {
			var key = row.stableKey();
			if (key != null) previous.putIfAbsent(key, row);
		}
		var built = new ArrayList<ConfigRow>();
		RowBuilder.buildInto(ctx, group, built);
		var next = new ArrayList<ConfigRow>(built.size());
		var reused = new HashSet<>();
		for (var row : built) {
			var key = row.stableKey();
			var old = key == null ? null : previous.get(key);
			if (old != null && reused.add(key)) {
				old.rebind(row);
				next.add(old);
			} else next.add(row);
		}
		rows.clear();
		rows.addAll(next);
		refresh();
	}
	public void refresh() {
		error = false;
		changedCount = 0;
		defaultChangedCount = 0;
		for (var row : rows) row.refresh();
		for (var row : rows) {
			if (row.hasError()) error = true;
			if (row.isChanged()) changedCount++;
			if (!row.isDefaultValue()) defaultChangedCount++;
		}
	}
	public void refreshKeybinds() {
		for (var row : rows) if (row instanceof KeybindConflictAware) row.refresh();
		error = false;
		changedCount = 0;
		defaultChangedCount = 0;
		for (var row : rows) {
			if (row.hasError()) error = true;
			if (row.isChanged()) changedCount++;
			if (!row.isDefaultValue()) defaultChangedCount++;
		}
	}
	@Override
	public boolean hasError() {
		return error;
	}
	@Override
	public boolean isChanged() {
		return changedCount > 0;
	}
	@Override
	public boolean isDefaultValue() {
		return defaultChangedCount == 0;
	}
	public int contentHeight(int width) {
		var height = 0;
		for (var row : rows) height += row.heightFor(width);
		return height;
	}
	public void clampScroll(int viewportHeight, int width) {
		var max = Math.max(0, contentHeight(width) - viewportHeight);
		scroll = Mth.clamp(scroll, 0, max);
	}
}
