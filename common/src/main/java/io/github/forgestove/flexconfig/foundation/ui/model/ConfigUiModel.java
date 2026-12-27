package io.github.forgestove.flexconfig.foundation.ui.model;
import io.github.forgestove.flexconfig.foundation.schema.Group;
import io.github.forgestove.flexconfig.foundation.ui.row.ConfigRow;

import java.util.ArrayList;
import java.util.List;
public class ConfigUiModel implements ConfigStatus {
	private final RowContext ctx;
	private final List<ConfigTabModel> tabs = new ArrayList<>();
	private int active;
	public ConfigUiModel(RowContext ctx) {
		this.ctx = ctx;
	}
	public void build(List<Group> categories) {
		var previous = active < tabs.size() ? tabs.get(active).group.key() : null;
		tabs.clear();
		for (var category : categories) tabs.add(buildTab(category));
		active = 0;
		if (previous != null) for (var i = 0; i < tabs.size(); i++)
			if (tabs.get(i).group.key().equals(previous)) {
				active = i;
				break;
			}
		applyKeybindConflicts();
	}
	private void applyKeybindConflicts() {
		var rows = new ArrayList<ConfigRow>();
		for (var tab : tabs) rows.addAll(tab.rows);
		KeybindConflictIndex.apply(rows);
		for (var tab : tabs) tab.refreshKeybinds();
	}
	private ConfigTabModel buildTab(Group category) {
		var tab = new ConfigTabModel(category);
		tab.build(ctx);
		return tab;
	}
	public List<ConfigTabModel> tabs() {
		return tabs;
	}
	public int activeIndex() {
		return active;
	}
	public void setActive(int index) {
		if (index >= 0 && index < tabs.size()) active = index;
	}
	public ConfigTabModel activeTab() {
		return tabs.isEmpty() ? null : tabs.get(active);
	}
	public void refreshAll() {
		for (var tab : tabs) tab.refresh();
		applyKeybindConflicts();
	}
	public void rebuildAll() {
		for (var tab : tabs) tab.build(ctx);
		applyKeybindConflicts();
	}
	@Override
	public boolean hasError() {
		for (var tab : tabs) if (tab.hasError()) return true;
		return false;
	}
	@Override
	public boolean isChanged() {
		return changedCount() > 0;
	}
	@Override
	public boolean isDefaultValue() {
		return defaultChangedCount() == 0;
	}
	public int changedCount() {
		var count = 0;
		for (var tab : tabs) count += tab.changedCount;
		return count;
	}
	public int defaultChangedCount() {
		var count = 0;
		for (var tab : tabs) count += tab.defaultChangedCount;
		return count;
	}
}
