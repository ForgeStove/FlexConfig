package io.github.forgestove.flexconfig.foundation.ui.model;
import io.github.forgestove.flexconfig.foundation.ui.compat.SearchMatcher;
import io.github.forgestove.flexconfig.foundation.ui.core.UiText;
import io.github.forgestove.flexconfig.foundation.ui.row.ConfigRow;
import io.github.forgestove.flexconfig.foundation.ui.row.SearchHeaderRow;
import io.github.forgestove.flexconfig.foundation.ui.row.ValueRow;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
public class SearchIndex {
	public static List<ConfigRow> search(RowContext ctx, ConfigUiModel model, String query, boolean changedOnly) {
		var needle = query.trim().toLowerCase(Locale.ROOT);
		var out = new ArrayList<ConfigRow>();
		if (needle.isEmpty() && !changedOnly) return out;
		for (var tab : model.tabs()) {
			var matches = new ArrayList<ValueRow>();
			for (var row : tab.rows) {
				if (!(row instanceof ValueRow valueRow)) continue;
				if (changedOnly && valueRow.isDefaultValue()) continue;
				if (needle.isEmpty() || containsQuery(valueRow, needle)) {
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
	private static boolean containsQuery(ValueRow valueRow, String needle) {
		var node = valueRow.node();
		if (SearchMatcher.contains(UiText.from(node.getTitle()).getString().toLowerCase(Locale.ROOT), needle)) return true;
		if (SearchMatcher.contains(node.getPath().toLowerCase(Locale.ROOT), needle)) return true;
		var tooltip = UiText.fromNullable(node.getTooltip());
		return tooltip != null && SearchMatcher.contains(tooltip.getString().toLowerCase(Locale.ROOT), needle);
	}
	public static void clearHighlights(ConfigUiModel model) {
		for (var tab : model.tabs()) for (var row : tab.rows) if (row instanceof ValueRow valueRow) valueRow.setHighlight("");
	}
}
