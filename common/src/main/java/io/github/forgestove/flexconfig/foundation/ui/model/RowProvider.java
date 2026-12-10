package io.github.forgestove.flexconfig.foundation.ui.model;
import io.github.forgestove.flexconfig.foundation.schema.ConfigValue;
import io.github.forgestove.flexconfig.foundation.ui.row.ConfigRow;

import java.util.List;
@FunctionalInterface
public interface RowProvider {
	List<ConfigRow> provide(RowContext ctx, ConfigValue node, int depth);
}
