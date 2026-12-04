package io.github.forgestove.flexconfig.foundation.ui.widget;
import io.github.forgestove.flexconfig.foundation.ui.core.UiAnim;
import io.github.forgestove.flexconfig.foundation.ui.UiInputEvent.Key;
import io.github.forgestove.flexconfig.foundation.ui.UiInputEvent.MouseDown;
import io.github.forgestove.flexconfig.foundation.ui.UiInputEvent.MouseUp;
import io.github.forgestove.flexconfig.foundation.ui.core.UiContext;
import io.github.forgestove.flexconfig.foundation.ui.core.UiSound;
import io.github.forgestove.flexconfig.foundation.ui.core.UiText;
import io.github.forgestove.flexconfig.foundation.ui.core.UiTheme;
public class UiChip extends UiControl {
	private final UiAnim hover = new UiAnim(0);
	private final Runnable action;
	private UiText label;
	private boolean selected;
	public UiChip(UiText label, Runnable action) {
		this.label = label;
		this.action = action;
	}
	public void setLabel(UiText label) {
		this.label = label;
	}
	public void setSelected(boolean selected) {
		this.selected = selected;
	}
	public int preferredWidth() {
		return label.width() + 14;
	}
	@Override
	public void render(UiContext ctx) {
		if (!visible) return;
		hover.target(focusable() && (hovered(ctx) || down) ? 1 : 0);
		hover.update(ctx.delta);
		var accent = ctx.accent();
		var pressed = selected || down;
		var face = !enabled
			? 0xFF6E6A5C
			: selected
				? down ? accent.darkest() : hover.get() > 0.5 ? accent.base() : accent.strong()
				: down ? UiTheme.SECONDARY_PRESSED : hover.get() > 0.5 ? UiTheme.SECONDARY_HOVER : UiTheme.SECONDARY_FACE;
		var highlight = selected ? accent.light() : UiTheme.SECONDARY_TOP;
		var shine = selected ? 0xFFF7F7F9 : UiTheme.SECONDARY_SHINE;
		var depth = selected ? accent.darkest() : UiTheme.SECONDARY_LIP;
		var inner = ctx.painter.bevel(bounds(), UiTheme.WINDOW_EDGE, face, highlight, shine, depth, 2, pressed);
		var text = ctx.painter.trim(label.getString(), bounds().width() - 10);
		var ink = selected ? accent.ink() : UiTheme.TITLE_INK;
		ctx.painter.text(
			text,
			bounds().x() + (bounds().width() - ctx.painter.textWidth(text)) / 2,
			inner.y() + (inner.height() - 7) / 2,
			ink
		);
		showTooltip(ctx);
	}
	@Override
	public boolean mouseClicked(UiContext ctx, MouseDown event) {
		var button = event.button();
		if (button != 0 || !focusable() || !hovered(ctx)) return false;
		ctx.focus.set(this);
		down = true;
		return true;
	}
	@Override
	public boolean keyPressed(UiContext ctx, Key key) {
		var keyCode = key.keyCode();
		if (!focusable() || !ctx.focus.is(this) || keyCode != 257 && keyCode != 32) return false;
		UiSound.click();
		action.run();
		return true;
	}
	@Override
	public boolean mouseReleased(UiContext ctx, MouseUp event) {
		var mouseX = event.x();
		var mouseY = event.y();
		var button = event.button();
		if (!down) return false;
		down = false;
		if (button != 0 || !enabled || !releasedWithin(mouseX, mouseY)) return true;
		UiSound.click();
		action.run();
		return true;
	}
}
