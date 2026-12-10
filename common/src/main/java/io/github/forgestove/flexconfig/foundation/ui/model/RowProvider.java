package io.github.forgestove.flexconfig.foundation.ui.model;
import io.github.forgestove.flexconfig.foundation.tree.ValueConfigNode;
import io.github.forgestove.flexconfig.foundation.ui.row.ConfigRow;

import java.util.List;
@FunctionalInterface
public interface RowProvider {
	List<ConfigRow> provide(RowContext ctx, ValueConfigNode node, int depth);
}
