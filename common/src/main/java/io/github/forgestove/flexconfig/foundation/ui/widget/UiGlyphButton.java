package io.github.forgestove.flexconfig.foundation.ui.widget;
import io.github.forgestove.flexconfig.foundation.client.Translation;
import io.github.forgestove.flexconfig.foundation.ui.core.UiAnim;
import io.github.forgestove.flexconfig.foundation.ui.UiInputEvent.Key;
import io.github.forgestove.flexconfig.foundation.ui.UiInputEvent.MouseDown;
import io.github.forgestove.flexconfig.foundation.ui.UiInputEvent.MouseUp;
import io.github.forgestove.flexconfig.foundation.ui.core.UiContext;
import io.github.forgestove.flexconfig.foundation.ui.core.UiSound;
import io.github.forgestove.flexconfig.foundation.ui.core.UiText;
import io.github.forgestove.flexconfig.foundation.ui.core.UiTheme;
public class UiGlyphButton extends UiControl {
	private final UiAnim hover = new UiAnim(0);
	private final Glyph glyph;
	private final Runnable action;
	public UiGlyphButton(Glyph glyph, Runnable action) {
		this.glyph = glyph;
		this.action = action;
		tooltip(glyph == Glyph.CLOSE ? Translation.CLOSE_TOOLTIP : UiText.empty());
	}
	@Override
	public void render(UiContext ctx) {
		if (!visible) return;
		hover.target(focusable() && (hovered(ctx) || down) ? 1 : 0);
		hover.update(ctx.delta);
		if (hover.get() > 0.01 || down) {
			var alpha = (int) Math.round((down ? 1F : hover.get() * 0.55F) * 255);
			ctx.painter.rect(bounds(), alpha << 24 | 0xB1B2B5);
		}
		var painter = ctx.painter;
		if (glyph == Glyph.CLOSE) {
			var text = "✕";
			var x = bounds().x() + Math.round((bounds().width() - painter.textWidth(text)) / 2F);
			var y = bounds().y() + Math.round((bounds().height() - painter.lineHeight()) / 2F);
			painter.text(text, x, y, UiTheme.WINDOW_EDGE);
		}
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
	public enum Glyph {
		CLOSE
	}
}
