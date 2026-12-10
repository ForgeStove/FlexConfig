package io.github.forgestove.flexconfig.foundation.ui.model;
import io.github.forgestove.flexconfig.api.ConfigTranslationKeys;
import io.github.forgestove.flexconfig.foundation.schema.Cell;
import io.github.forgestove.flexconfig.foundation.schema.ConfigValue;
import io.github.forgestove.flexconfig.foundation.schema.ElementSchema;
import io.github.forgestove.flexconfig.foundation.schema.Group;
import io.github.forgestove.flexconfig.foundation.ui.core.UiText;
import io.github.forgestove.flexconfig.foundation.ui.row.ConfigRow;
import io.github.forgestove.flexconfig.foundation.ui.row.GroupHeaderRow;
import org.jetbrains.annotations.Nullable;

import java.util.List;
public class GroupRows {
	public static void appendGroup(RowContext ctx, ConfigValue collection, Cell cell, int index, int depth, List<ConfigRow> out) {
		var path = collection.getPath() + "[" + index + "]";
		var key = ConfigTranslationKeys.option(ctx.modId(), collection.getPath()) + "." + cell.value().getClass().getSimpleName();
		var header = new GroupHeaderRow(ctx, path, UiText.translatable(key), depth, true, () -> CollectionRows.remove(ctx, collection, cell));
		header.stableKey(cell.key());
		out.add(header);
		var schema = collection.option().elementSchema();
		if (schema == null) return;
		var defaults = collection.session().defaultElement(collection.option(), index);
		appendChildren(ctx, collection, cell, schema.roots(), schema, path, index, depth + 1, out, cell.value(), defaults);
	}
	private static void appendChildren(
		RowContext ctx,
		ConfigValue collection,
		Cell cell,
		List<String> children,
		ElementSchema schema,
		String path,
		int index,
		int depth,
		List<ConfigRow> out,
		Object target,
		@Nullable Object defaults
	) {
		for (var child : children) {
			var group = schema.group(child);
			if (group != null) {
				var groupPath = path + "." + (group.field() == null ? group.key() : group.field().getName());
				var header = new GroupHeaderRow(ctx, groupPath, UiText.from(group.title()), depth, false, null);
				header.stableKey(cell.key() + "#" + group.key());
				out.add(header);
				var childTarget = childTarget(group, target);
				if (childTarget == null) continue;
				var childDefaults = defaults == null ? null : group.read(defaults);
				appendChildren(ctx, collection, cell, group.children(), schema, groupPath, index, depth + 1, out, childTarget, childDefaults);
				continue;
			}
			var option = schema.option(child);
			if (option == null) continue;
			var view = ConfigValue.field(option, collection.session(), cell, collection, target, index);
			var fieldPath = path + "." + option.name();
			var defaultValue = defaults == null ? option.defaultValue() : option.read(defaults);
			view.updateDisplay(index, fieldPath, option.name(), option.title(), defaultValue, true);
			out.addAll(RowRegistry.get(ctx, view, depth));
		}
	}
	private static @Nullable Object childTarget(Group group, Object target) {
		var child = group.read(target);
		if (child != null) return child;
		child = group.create();
		if (child != null) group.write(target, child);
		return child;
	}
}
