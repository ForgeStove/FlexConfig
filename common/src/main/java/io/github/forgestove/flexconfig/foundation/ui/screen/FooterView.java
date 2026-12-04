package io.github.forgestove.flexconfig.foundation.ui.screen;
import io.github.forgestove.flexconfig.foundation.ui.UiInputEvent.MouseDown;
import io.github.forgestove.flexconfig.foundation.ui.core.UiBounds;
import io.github.forgestove.flexconfig.foundation.ui.core.UiContext;
import io.github.forgestove.flexconfig.foundation.ui.widget.UiButton;
import io.github.forgestove.flexconfig.foundation.ui.widget.UiControl;

import java.util.List;
public class FooterView {
	private static final int BUTTON_HEIGHT = 18;
	private final UiButton done;
	private UiBounds bounds = UiBounds.EMPTY;
	public FooterView(UiButton done) {
		this.done = done;
	}
	public void setBounds(UiBounds bounds) {
		this.bounds = bounds;
	}
	public List<UiControl> controls() {
		return List.of(done);
	}
	public void layout() {
		done.setBounds(new UiBounds(bounds.x(), bounds.y(), bounds.width(), BUTTON_HEIGHT));
	}
	public void render(UiContext ui) {
		layout();
		done.render(ui);
	}
	public boolean mouseClicked(UiContext ui, MouseDown event) {
		return done.mouseClicked(ui, event);
	}
}
