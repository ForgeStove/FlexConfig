package io.github.forgestove.flexconfig.foundation.ui.model;
import io.github.forgestove.flexconfig.foundation.schema.Cell;
import io.github.forgestove.flexconfig.foundation.schema.ConfigValue;
import io.github.forgestove.flexconfig.foundation.ui.core.UiText;
import io.github.forgestove.flexconfig.foundation.ui.core.UiTheme;
import io.github.forgestove.flexconfig.foundation.ui.row.CollectionHeaderRow;
import io.github.forgestove.flexconfig.foundation.ui.row.ConfigRow;
import io.github.forgestove.flexconfig.foundation.ui.row.ValueRow;
import io.github.forgestove.flexconfig.foundation.ui.widget.UiButton;
import io.github.forgestove.flexconfig.foundation.ui.widget.UiButton.Style;

import java.util.ArrayList;
import java.util.List;
public class CollectionRows {
	public static List<ConfigRow> rows(RowContext ctx, ConfigValue collection, int depth) {
		var out = new ArrayList<ConfigRow>();
		var header = new CollectionHeaderRow(ctx, collection);
		header.setDepth(depth);
		header.stableKey(collection);
		out.add(header);
		appendElements(ctx, collection, depth + 1, out);
		return out;
	}
	public static void add(RowContext ctx, ConfigValue collection) {
		if (isReadOnly(ctx, collection)) return;
		var element = collection.session().newElement(collection.option());
		if (element == null) return;
		var cell = collection.addElement(null, element);
		cell.trigger().initialize(null);
		ctx.rebuildTab();
	}
	public static void remove(RowContext ctx, ConfigValue collection, Cell cell) {
		if (isReadOnly(ctx, collection)) return;
		collection.removeElement(null, cell);
		ctx.rebuildTab();
	}
	private static boolean isReadOnly(RowContext ctx, ConfigValue collection) {
		return !ctx.editable() || collection.effectiveLocked();
	}
	private static void appendElements(RowContext ctx, ConfigValue collection, int depth, List<ConfigRow> out) {
		var option = collection.option();
		var shape = option.elementType();
		if (shape == null) return;
		var elements = collection.getElements(null);
		for (var i = 0; i < elements.size(); i++) {
			var cell = elements.get(i);
			cell.trigger().initialize(ctx.handler().triggerKeybinds().get(collection.getPath() + "[" + i + "]"));
			if (shape.isSimple()) {
				var view = ConfigValue.cell(collection, cell, i);
				var rows = RowRegistry.get(ctx, view, depth);
				if (!rows.isEmpty()) addDelete(rows.getFirst(), ctx, collection, cell);
				out.addAll(rows);
				continue;
			}
			GroupRows.appendGroup(ctx, collection, cell, i, depth, out);
		}
	}
	private static void addDelete(ConfigRow row, RowContext ctx, ConfigValue collection, Cell cell) {
		if (!(row instanceof ValueRow valueRow)) return;
		var delete = new UiButton(UiText.literal("-"), Style.DANGER, () -> remove(ctx, collection, cell));
		delete.setEnabled(!isReadOnly(ctx, collection));
		valueRow.addAction(delete, UiTheme.ACTION_SIZE);
	}
}
