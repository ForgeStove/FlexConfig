package io.github.forgestove.flexconfig.foundation.ui.screen;
import io.github.forgestove.flexconfig.foundation.ui.ConfigHost;
import io.github.forgestove.flexconfig.foundation.ui.UiView;
import io.github.forgestove.flexconfig.foundation.ui.core.UiContext;
import io.github.forgestove.flexconfig.foundation.ui.core.UiPainter;
import io.github.forgestove.flexconfig.foundation.ui.core.UiText;
import io.github.forgestove.flexconfig.foundation.ui.widget.UiControl;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.Predicate;
public abstract class UiScreenView implements UiView {
	protected final UiContext ui;
	protected final ConfigHost host;
	private final UiText title;
	protected @Nullable UiControl pressedControl;
	protected UiScreenView(ConfigHost host, UiContext ui, UiText title) {
		this.host = host;
		this.ui = ui;
		this.title = title;
	}
	public final UiText title() {
		return title;
	}
	protected abstract void renderUi(UiContext ui);
	@Override
	public final void frame() {
		renderUi(ui);
	}
	protected final boolean pressControl(List<? extends UiControl> controls, double mouseX, double mouseY, int button) {
		ui.setFocusVisible(false);
		ui.pointer(mouseX, mouseY);
		if (button != 0) return false;
		for (var control : controls)
			if (control.mouseClicked(ui, mouseX, mouseY, button)) {
				if (control.down()) pressedControl = control;
				return true;
			}
		return false;
	}
	protected final boolean releaseControl(double mouseX, double mouseY, int button) {
		ui.pointer(mouseX, mouseY);
		if (pressedControl != null) {
			var control = pressedControl;
			pressedControl = null;
			control.mouseReleased(ui, mouseX, mouseY, button);
			return true;
		}
		if (ui.dragOwner() instanceof UiControl control) {
			var handled = control.mouseReleased(ui, mouseX, mouseY, button);
			ui.setDragOwner(null);
			return handled;
		}
		return false;
	}
	protected final boolean dragControl(double mouseX, double mouseY, int button, double dragX, double dragY) {
		ui.pointer(mouseX, mouseY);
		return ui.dragOwner() instanceof UiControl control && control.mouseDragged(ui, mouseX, mouseY, button, dragX, dragY);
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
