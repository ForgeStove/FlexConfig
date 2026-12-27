package io.github.forgestove.flexconfig.foundation.ui.widget;
import com.mojang.blaze3d.platform.InputConstants;
import io.github.forgestove.flexconfig.foundation.ui.UiInputEvent.Key;
import io.github.forgestove.flexconfig.foundation.ui.core.UiContext;
import io.github.forgestove.flexconfig.foundation.ui.core.UiSound;
import io.github.forgestove.flexconfig.foundation.ui.core.UiTheme;

import java.util.function.IntSupplier;
public class UiColorSwatch extends UiControl {
	private final IntSupplier color;
	private final Runnable onClick;
	public UiColorSwatch(IntSupplier color, Runnable onClick) {
		this.color = color;
		this.onClick = onClick;
	}
	@Override
	public void render(UiContext ctx) {
		if (!visible) return;
		var argb = (enabled ? color.getAsInt() : 0xFF555555) | 0xFF000000;
		ctx.painter.rect(bounds(), argb);
		ctx.painter.border(bounds(), hovered(ctx) ? UiTheme.BORDER_LIGHT : UiTheme.BORDER);
		if (down) ctx.painter.border(bounds(), ctx.accent().light());
		showTooltip(ctx);
	}
	@Override
	public boolean mouseClicked(UiContext ctx, double mouseX, double mouseY, int button) {
		if (button != 0 || !focusable() || !hovered(ctx)) return false;
		ctx.focus.set(this);
		down = true;
		return true;
	}
	@Override
	public boolean keyPressed(UiContext ctx, Key key) {
		if (!focusable() || !ctx.focus.is(this)) return false;
		var keyCode = key.keyCode();
		if (keyCode != InputConstants.KEY_RETURN && keyCode != InputConstants.KEY_NUMPADENTER && keyCode != InputConstants.KEY_SPACE)
			return false;
		UiSound.click();
		onClick.run();
		return true;
	}
	@Override
	public boolean mouseReleased(UiContext ctx, double mouseX, double mouseY, int button) {
		if (!down) return false;
		down = false;
		if (button != 0 || !enabled || !releasedWithin(mouseX, mouseY)) return true;
		UiSound.click();
		onClick.run();
		return true;
	}
}
