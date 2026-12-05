package io.github.forgestove.flexconfig.foundation.ui.row;
import io.github.forgestove.flexconfig.foundation.ui.core.UiContext;
import io.github.forgestove.flexconfig.foundation.ui.core.UiText;
import io.github.forgestove.flexconfig.foundation.ui.core.UiTheme;
import io.github.forgestove.flexconfig.foundation.ui.model.RowContext;
public class InfoRow extends ConfigRow {
	private final UiText text;
	private final boolean error;
	public InfoRow(RowContext ctx, UiText text, int depth, boolean error) {
		super(ctx);
		this.text = text;
		this.depth = depth;
		this.error = error;
	}
	@Override
	public void render(UiContext ui) {
		ui.painter.text(
			text,
			bounds().x() + UiTheme.INDENT + depth * UiTheme.INDENT,
			bounds().y() + (bounds().height() - ui.painter.lineHeight()) / 2,
			error ? UiTheme.DANGER : UiTheme.MUTED
		);
	}
}
