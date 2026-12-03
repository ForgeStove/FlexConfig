package io.github.forgestove.flexconfig.foundation.ui.model;
import io.github.forgestove.flexconfig.foundation.ui.compat.SearchMatcher;
import io.github.forgestove.flexconfig.foundation.ui.row.ConfigRow;
import io.github.forgestove.flexconfig.foundation.ui.row.SearchHeaderRow;
import io.github.forgestove.flexconfig.foundation.ui.row.ValueRow;

import java.util.ArrayList;
import java.util.List;
public class SearchIndex {
	public static List<ConfigRow> search(RowContext ctx, ConfigUiModel model, String query, boolean changedOnly) {
		var needle = query.trim().toLowerCase();
		var out = new ArrayList<ConfigRow>();
		if (needle.isEmpty() && !changedOnly) return out;
		for (var tab : model.tabs()) {
			var matches = new ArrayList<ValueRow>();
			for (var row : tab.rows) {
				if (!(row instanceof ValueRow valueRow)) continue;
				if (changedOnly && valueRow.isDefaultValue()) continue;
				var node = valueRow.node();
				var title = node.getTitle().getString();
				var path = node.getPath();
				var tooltip = node.getTooltip() == null ? "" : node.getTooltip().getString();
				if (SearchMatcher.contains(title.toLowerCase(), needle)
					|| SearchMatcher.contains(path.toLowerCase(), needle)
					|| SearchMatcher.contains(tooltip.toLowerCase(), needle)) {
					valueRow.setHighlight(needle);
					matches.add(valueRow);
				}
			}
			if (matches.isEmpty()) continue;
			out.add(new SearchHeaderRow(ctx, tab.title, 0));
			out.addAll(matches);
		}
		return out;
	}
	public static void clearHighlights(ConfigUiModel model) {
		for (var tab : model.tabs()) for (var row : tab.rows) if (row instanceof ValueRow valueRow) valueRow.setHighlight("");
	}
}
