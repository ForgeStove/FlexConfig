package io.github.forgestove.flexconfig.foundation.ui.row;
import io.github.forgestove.flexconfig.foundation.tree.ValueConfigNode;
import io.github.forgestove.flexconfig.foundation.ui.core.UiText;
import io.github.forgestove.flexconfig.foundation.ui.core.UiTheme;
import io.github.forgestove.flexconfig.foundation.ui.model.RowContext;
import io.github.forgestove.flexconfig.foundation.ui.widget.UiDropdown;
import io.github.forgestove.flexconfig.foundation.ui.widget.UiDropdown.Option;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
/** 任意候选集的下拉行，供自定义类型提供器使用。 */
@SuppressWarnings("unused")
public class SelectionRow extends ValueRow {
	public SelectionRow(RowContext ctx, ValueConfigNode node, List<?> candidates, Function<Object, UiText> text) {
		super(ctx, node);
		var options = new ArrayList<Option>();
		for (var candidate : candidates) options.add(new Option(candidate, text.apply(candidate)));
		var dropdown = new UiDropdown(options, this::value, this::setValue, ctx::openDropdown, ctx::closeDropdown);
		actionBar.add(dropdown, UiTheme.CONTROL_WIDTH);
	}
}
