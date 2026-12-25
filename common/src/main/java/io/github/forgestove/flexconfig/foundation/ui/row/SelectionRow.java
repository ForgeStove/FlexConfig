package io.github.forgestove.flexconfig.foundation.ui.row;
import io.github.forgestove.flexconfig.foundation.schema.ConfigValue;
import io.github.forgestove.flexconfig.foundation.ui.core.UiText;
import io.github.forgestove.flexconfig.foundation.ui.core.UiTheme;
import io.github.forgestove.flexconfig.foundation.ui.model.RowContext;
import io.github.forgestove.flexconfig.foundation.ui.widget.UiDropdown;
import io.github.forgestove.flexconfig.foundation.ui.widget.UiDropdown.Option;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
@SuppressWarnings("unused")
public class SelectionRow extends ValueRow {
	public SelectionRow(RowContext ctx, ConfigValue node, List<?> candidates, Function<Object, UiText> text) {
		super(ctx, node);
		var options = new ArrayList<Option>();
		for (var candidate : candidates) options.add(new Option(candidate, text.apply(candidate)));
		var dropdown = new UiDropdown(options, this::value, this::setValue, ctx::openDropdown, ctx::closeDropdown);
		actionBar.add(dropdown, UiTheme.CONTROL_WIDTH);
	}
}
