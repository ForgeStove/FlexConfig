package io.github.forgestove.flexconfig.foundation.ui.row;
import io.github.forgestove.flexconfig.foundation.descriptor.DescriptorGroup;
import io.github.forgestove.flexconfig.foundation.ui.core.UiContext;
import io.github.forgestove.flexconfig.foundation.ui.core.UiText;
import io.github.forgestove.flexconfig.foundation.ui.core.UiTheme;
import io.github.forgestove.flexconfig.foundation.ui.model.RowContext;
public class SectionRow extends ConfigRow {
	private final DescriptorGroup group;
	public SectionRow(RowContext ctx, DescriptorGroup group, int depth) {
		super(ctx);
		this.group = group;
		this.depth = depth;
		stableKey(group.key());
	}
	@Override
	public int height() {
		return UiTheme.SECTION_HEIGHT;
	}
	@Override
	public void render(UiContext ui) {
		var painter = ui.painter;
		var text = painter.trim(UiText.from(group.title()).getString().toUpperCase(), bounds().width() - UiTheme.PADDING * 2);
		var ty = bounds().bottom() - 13;
		var textX = bounds().x() + UiTheme.INDENT + depth * UiTheme.INDENT;
		painter.textEmphasis(text, textX, ty, UiTheme.TEXT);
		var ruleX = textX + painter.textWidthEmphasis(text) + 4;
		if (ruleX < bounds().right() - UiTheme.PADDING) painter.groove(ruleX, bounds().right() - UiTheme.PADDING, ty + 4);
		if (hovered(ui)) ui.hover(this, () -> UiText.fromNullable(group.tooltip()), bounds());
	}
}
