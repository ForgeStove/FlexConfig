package io.github.forgestove.flexconfig.foundation.ui.model;
import io.github.forgestove.flexconfig.foundation.descriptor.DescriptorGroup;
import io.github.forgestove.flexconfig.foundation.ui.row.ConfigRow;
import io.github.forgestove.flexconfig.foundation.ui.row.SectionRow;

import java.util.List;
public class RowBuilder {
	public static void buildInto(RowContext ctx, DescriptorGroup group, List<ConfigRow> out) {
		addChildren(ctx, group, 0, out);
	}
	private static void addChildren(RowContext ctx, DescriptorGroup group, int depth, List<ConfigRow> out) {
		for (var childKey : group.children()) {
			var subgroup = ctx.registry().group(childKey);
			if (subgroup != null) {
				out.add(new SectionRow(ctx, subgroup, depth));
				addChildren(ctx, subgroup, depth + 1, out);
				continue;
			}
			var binding = ctx.binding(childKey);
			if (binding != null) out.addAll(RowRegistry.get(ctx, binding, depth));
		}
	}
}
