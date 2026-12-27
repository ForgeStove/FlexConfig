package io.github.forgestove.flexconfig.foundation.ui.row;
import io.github.forgestove.flexconfig.foundation.client.Translation;
import io.github.forgestove.flexconfig.foundation.ui.core.UiBounds;
import io.github.forgestove.flexconfig.foundation.ui.core.UiContext;
import io.github.forgestove.flexconfig.foundation.ui.core.UiText;
import io.github.forgestove.flexconfig.foundation.ui.core.UiTheme;
import io.github.forgestove.flexconfig.foundation.ui.model.RowContext;
import io.github.forgestove.flexconfig.foundation.ui.widget.UiButton;
import io.github.forgestove.flexconfig.foundation.ui.widget.UiButton.Style;
import io.github.forgestove.flexconfig.foundation.ui.widget.UiControl;

import java.util.List;
public class SearchEmptyRow extends ConfigRow {
	private static final int CLEAR_WIDTH = 48;
	private final UiText message;
	private final UiButton clear;
	public SearchEmptyRow(RowContext ctx, UiText message, Runnable onClear) {
		super(ctx);
		this.message = message;
		clear = new UiButton(Translation.SEARCH_CLEAR, Style.SECONDARY, onClear);
	}
	@Override
	public void layout() {
		var b = bounds();
		clear.setBounds(new UiBounds(
			b.right() - UiTheme.PADDING - CLEAR_WIDTH,
			b.y() + (b.height() - UiTheme.CONTROL_HEIGHT) / 2,
			CLEAR_WIDTH,
			UiTheme.CONTROL_HEIGHT
		));
	}
	@Override
	public void render(UiContext ui) {
		var b = bounds();
		var painter = ui.painter;
		painter.rect(b.x(), b.y(), b.width(), 1, UiTheme.GROOVE_LIGHT);
		painter.rect(b.x(), b.bottom() - 1, b.width(), 1, UiTheme.SEP);
		var textX = b.x() + UiTheme.INDENT;
		var text = painter.trim(message.getString(), clear.bounds().x() - 8 - textX);
		painter.text(text, textX, b.y() + (b.height() - painter.lineHeight()) / 2, UiTheme.TEXT);
		clear.render(ui);
	}
	@Override
	public List<UiControl> controls() {
		return List.of(clear);
	}
}
