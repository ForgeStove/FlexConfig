package io.github.forgestove.flexconfig.foundation.ui.widget;
import io.github.forgestove.flexconfig.foundation.ui.core.UiAnim;
import io.github.forgestove.flexconfig.foundation.ui.UiInputEvent.Key;
import io.github.forgestove.flexconfig.foundation.ui.UiInputEvent.MouseDown;
import io.github.forgestove.flexconfig.foundation.ui.UiInputEvent.MouseUp;
import io.github.forgestove.flexconfig.foundation.ui.core.UiContext;
import io.github.forgestove.flexconfig.foundation.ui.core.UiSound;
import io.github.forgestove.flexconfig.foundation.ui.core.UiText;
import io.github.forgestove.flexconfig.foundation.ui.core.UiTheme;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;
public class UiIconButton extends UiControl {
	private final UiAnim hover = new UiAnim(0);
	private final Runnable action;
	private ResourceLocation icon;
	public UiIconButton(ResourceLocation icon, Runnable action) {
		this.icon = icon;
		this.action = action;
	}
	public void setIcon(ResourceLocation icon) {
		this.icon = icon;
	}
	public void setTooltip(@Nullable UiText tooltip) {
		tooltip(tooltip);
	}
	@Override
	public void render(UiContext ctx) {
		if (!visible) return;
		hover.target(focusable() && (hovered(ctx) || down) ? 1 : 0);
		hover.update(ctx.delta);
		var painter = ctx.painter;
		painter.bevel(
			bounds(),
			UiTheme.WINDOW_EDGE,
			fade(down ? UiTheme.SECONDARY_PRESSED : hover.get() > 0.5 ? UiTheme.SECONDARY_HOVER : UiTheme.SECONDARY_FACE),
			fade(UiTheme.SECONDARY_TOP),
			fade(UiTheme.SECONDARY_SHINE),
			fade(UiTheme.SECONDARY_LIP),
			2,
			down
		);
		painter.icon(icon, bounds().offset(0, down ? 1 : -1), enabled ? UiTheme.ICON_INK : UiTheme.DISABLED);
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
	private int fade(int color) {
		return enabled ? color : UiTheme.fadeToward(color, UiTheme.PANEL, 0.4F);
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
