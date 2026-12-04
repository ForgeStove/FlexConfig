package io.github.forgestove.flexconfig.foundation.ui.screen;
import io.github.forgestove.flexconfig.foundation.ui.ConfigHost;
import io.github.forgestove.flexconfig.foundation.ui.UiView;
import io.github.forgestove.flexconfig.foundation.ui.UiInputEvent.MouseDown;
import io.github.forgestove.flexconfig.foundation.ui.UiInputEvent.MouseDrag;
import io.github.forgestove.flexconfig.foundation.ui.UiInputEvent.MouseUp;
import io.github.forgestove.flexconfig.foundation.ui.core.UiContext;
import io.github.forgestove.flexconfig.foundation.ui.core.UiPainter;
import io.github.forgestove.flexconfig.foundation.ui.core.UiPrefs;
import io.github.forgestove.flexconfig.foundation.ui.core.UiText;
import io.github.forgestove.flexconfig.foundation.ui.widget.UiControl;
import net.minecraft.client.gui.GuiGraphics;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.Predicate;
public abstract class UiScreenView implements UiView {
	protected final UiContext ui = new UiContext();
	protected final ConfigHost host;
	private final UiText title;
	protected int zoom = 1, logicalWidth, logicalHeight;
	protected @Nullable UiControl pressedControl;
	protected UiScreenView(ConfigHost host, UiText title) {
		this.host = host;
		this.title = title;
	}
	public final UiText title() {
		return title;
	}
	protected abstract void renderUi(UiContext ui, int mouseX, int mouseY, float seconds);
	protected boolean showTooltip() {
		return true;
	}
	@Override
	public void resize() {}
	@Override
	public final void frame(@NotNull GuiGraphics gui, int mouseX, int mouseY, float seconds) {
		zoom = UiPrefs.zoom(host.guiWidth(), host.guiHeight());
		logicalWidth = Math.max(1, host.guiWidth() / zoom);
		logicalHeight = Math.max(1, host.guiHeight() / zoom);
		ui.beginFrame(gui, seconds, logicalX(mouseX), logicalY(mouseY));
		ui.viewport(logicalWidth, logicalHeight);
		ui.painter.pushScale(zoom);
		renderUi(ui, mouseX, mouseY, seconds);
		if (showTooltip()) ui.renderTooltip();
		ui.painter.popScale();
	}
	protected final double logicalX(double mouseX) {
		return mouseX / zoom;
	}
	protected final double logicalY(double mouseY) {
		return mouseY / zoom;
	}
	protected final boolean pressControl(List<? extends UiControl> controls, double mouseX, double mouseY, int button) {
		var x = logicalX(mouseX);
		var y = logicalY(mouseY);
		ui.setFocusVisible(false);
		ui.pointer(x, y);
		if (button != 0) return false;
		var event = new MouseDown(x, y, button);
		for (var control : controls)
			if (control.mouseClicked(ui, event)) {
				if (control.down()) pressedControl = control;
				return true;
			}
		return false;
	}
	protected final boolean releaseControl(double mouseX, double mouseY, int button) {
		var x = logicalX(mouseX);
		var y = logicalY(mouseY);
		ui.pointer(x, y);
		if (pressedControl != null) {
			var control = pressedControl;
			pressedControl = null;
			control.mouseReleased(ui, new MouseUp(x, y, button));
			return true;
		}
		if (ui.dragOwner() instanceof UiControl control) {
			var handled = control.mouseReleased(ui, new MouseUp(x, y, button));
			ui.setDragOwner(null);
			return handled;
		}
		return false;
	}
	protected final boolean dragControl(double mouseX, double mouseY, int button, double dragX, double dragY) {
		var x = logicalX(mouseX);
		var y = logicalY(mouseY);
		ui.pointer(x, y);
		return ui.dragOwner() instanceof UiControl control && control.mouseDragged(ui, new MouseDrag(x, y, button, dragX, dragY));
	}
	protected final void renderFocusRing(UiPainter painter, Predicate<UiControl> filter) {
		var current = ui.focus.current();
		if (ui.focusVisible() && current instanceof UiControl control && filter.test(control))
			painter.border(control.focusBounds().inset(-1), ui.accent().light());
	}
	protected final void renderFocusRing(UiPainter painter) {
		renderFocusRing(painter, ignored -> true);
	}
}
