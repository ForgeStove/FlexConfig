package io.github.forgestove.flexconfig.foundation.ui.widget;
import io.github.forgestove.flexconfig.foundation.ui.UiInputEvent.Key;
import io.github.forgestove.flexconfig.foundation.ui.core.UiBounds;
import io.github.forgestove.flexconfig.foundation.ui.core.UiContext;
import io.github.forgestove.flexconfig.foundation.ui.core.UiFocus.Target;
import io.github.forgestove.flexconfig.foundation.ui.core.UiPointerTarget;
import io.github.forgestove.flexconfig.foundation.ui.core.UiText;
import io.github.forgestove.flexconfig.foundation.ui.core.UiTheme;
import org.jetbrains.annotations.Nullable;
public abstract class UiControl implements Target, UiPointerTarget {
	protected boolean enabled = true, visible = true;
	protected boolean down;
	private UiBounds bounds = UiBounds.EMPTY;
	private UiBounds visualBounds = UiBounds.EMPTY;
	private UiBounds pressBounds = UiBounds.EMPTY;
	private UiText tooltip;
	public UiBounds bounds() {
		return bounds;
	}
	public void setBounds(UiBounds bounds) {
		this.bounds = bounds;
		visualBounds = bounds;
	}
	protected void setVisualBounds(UiBounds bounds) {
		visualBounds = bounds;
	}
	protected void pressedBounds(UiBounds bounds, boolean pressed) {
		if (!pressed) {
			visualBounds = bounds;
			return;
		}
		var top = bounds.y() + UiTheme.CONTROL_DEPTH;
		visualBounds = new UiBounds(bounds.x(), top, bounds.width(), bounds.height() - UiTheme.CONTROL_DEPTH);
	}
	@Override
	public UiBounds focusBounds() {
		return visualBounds;
	}
	public boolean visible() {
		return visible;
	}
	public void setVisible(boolean visible) {
		this.visible = visible;
	}
	public boolean enabled() {
		return enabled;
	}
	public void setEnabled(boolean enabled) {
		this.enabled = enabled;
	}
	public boolean focusable() {
		return visible && enabled;
	}
	public boolean down() {
		return down;
	}
	public void clearPressed() {
		down = false;
	}
	public boolean releasedWithin(double mouseX, double mouseY) {
		return bounds.contains(mouseX, mouseY) || pressBounds.contains(mouseX, mouseY);
	}
	public void tooltip(@Nullable UiText tooltip) {
		this.tooltip = tooltip;
	}
	public @Nullable UiText tooltip() {
		return tooltip;
	}
	public boolean hovered(UiContext ctx) {
		return visible && bounds.contains(ctx.mouseX, ctx.mouseY);
	}
	public abstract void render(UiContext ctx);
	@Override
	public boolean mouseClicked(UiContext ctx, double mouseX, double mouseY, int button) {
		return false;
	}
	@Override
	public void markPressed() {
		pressBounds = bounds;
	}
	public boolean navigationKey(UiContext ctx, Key key) {
		return false;
	}
	public boolean keyPressed(UiContext ctx, Key key) {
		return false;
	}
	public boolean mouseScrolled(UiContext ctx, double mouseX, double mouseY, double amount) {
		return false;
	}
	public boolean charTyped(UiContext ctx, char codePoint) {
		return false;
	}
	protected void showTooltip(UiContext ctx) {
		if (tooltip == null) return;
		if (hovered(ctx)) ctx.hover(this, this::tooltip, focusBounds());
		else if (ctx.focus.is(this)) ctx.focusTarget(this, this::tooltip, focusBounds());
	}
}
