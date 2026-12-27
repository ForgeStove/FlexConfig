package io.github.forgestove.flexconfig.foundation.ui.model;
import io.github.forgestove.flexconfig.foundation.schema.Group;
import io.github.forgestove.flexconfig.foundation.ui.row.ConfigRow;
import io.github.forgestove.flexconfig.foundation.ui.row.SectionRow;

import java.util.List;
public class RowBuilder {
	public static void buildInto(RowContext ctx, Group group, List<ConfigRow> out) {
		addChildren(ctx, group, 0, out);
	}
	private static void addChildren(RowContext ctx, Group group, int depth, List<ConfigRow> out) {
		for (var childKey : group.children()) {
			var subgroup = ctx.schema().group(childKey);
			if (subgroup != null) {
				out.add(new SectionRow(ctx, subgroup, depth));
				addChildren(ctx, subgroup, depth + 1, out);
				continue;
			}
			var value = ctx.value(childKey);
			if (value != null) out.addAll(RowRegistry.get(ctx, value, depth));
		}
	}
}
