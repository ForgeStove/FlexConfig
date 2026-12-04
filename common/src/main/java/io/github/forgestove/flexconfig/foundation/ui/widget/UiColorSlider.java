package io.github.forgestove.flexconfig.foundation.ui.widget;
import io.github.forgestove.flexconfig.foundation.ui.UiInputEvent.Key;
import io.github.forgestove.flexconfig.foundation.ui.UiInputEvent.MouseDown;
import io.github.forgestove.flexconfig.foundation.ui.UiInputEvent.MouseDrag;
import io.github.forgestove.flexconfig.foundation.ui.UiInputEvent.MouseUp;
import io.github.forgestove.flexconfig.foundation.ui.core.UiAnim;
import io.github.forgestove.flexconfig.foundation.ui.core.UiBounds;
import io.github.forgestove.flexconfig.foundation.ui.core.UiContext;
import io.github.forgestove.flexconfig.foundation.ui.core.UiPainter;
import io.github.forgestove.flexconfig.foundation.ui.core.UiSound;
import io.github.forgestove.flexconfig.foundation.ui.core.UiTheme;
import net.minecraft.util.Mth;
import com.mojang.blaze3d.platform.InputConstants;

import java.util.function.DoubleConsumer;
import java.util.function.DoubleSupplier;
public class UiColorSlider extends UiControl {
	private static final int KNOB_W = 10, KNOB_H = 12;
	private final DoubleSupplier value;
	private final DoubleConsumer onChange;
	private final Track track;
	private final UiAnim hover = new UiAnim(0);
	private boolean dragging;
	private double dragStart;
	public UiColorSlider(DoubleSupplier value, DoubleConsumer onChange, Track track) {
		this.value = value;
		this.onChange = onChange;
		this.track = track;
	}
	@Override
	public void render(UiContext ctx) {
		if (!visible) return;
		hover.target(focusable() && (hovered(ctx) || dragging) ? 1 : 0);
		hover.update(ctx.delta);
		var painter = ctx.painter;
		var trackBounds = trackBounds();
		painter.rect(trackBounds, UiTheme.WINDOW_EDGE);
		track.render(painter, trackBounds.inset(1, 1));
		var knobX = Math.round(knobCenter()) - KNOB_W / 2;
		var face = dragging ? 0xFFB1B2B5 : hover.get() > 0.5 ? 0xFFF4F6F9 : 0xFFD0D1D4;
		painter.bevel(
			new UiBounds(knobX, bounds().y() + (bounds().height() - KNOB_H) / 2 - 1, KNOB_W, KNOB_H),
			UiTheme.WINDOW_EDGE,
			face,
			0xFFECECED,
			0xFFE2E3E5,
			0xFF58585A,
			2,
			dragging
		);
	}
	@Override
	public boolean mouseClicked(UiContext ctx, MouseDown event) {
		var mouseX = event.x();
		var button = event.button();
		if (button != 0 || !focusable() || !hovered(ctx)) return false;
		ctx.focus.set(this);
		dragging = true;
		dragStart = value.getAsDouble();
		ctx.setDragOwner(this);
		apply(mouseX);
		return true;
	}
	@Override
	public boolean keyPressed(UiContext ctx, Key key) {
		if (!focusable() || !ctx.focus.is(this)) return false;
		var delta = switch (key.keyCode()) {
			case InputConstants.KEY_LEFT, InputConstants.KEY_DOWN -> -0.01;
			case InputConstants.KEY_RIGHT, InputConstants.KEY_UP -> 0.01;
			default -> 0D;
		};
		if (delta == 0) return false;
		onChange.accept(Mth.clamp(value.getAsDouble() + delta, 0D, 1D));
		return true;
	}
	private UiBounds trackBounds() {
		return new UiBounds(bounds().x(), bounds().y() + (bounds().height() - 6) / 2, bounds().width(), 6);
	}
	private float knobCenter() {
		return bounds().x() + KNOB_W / 2F + (float) Mth.clamp(value.getAsDouble(), 0D, 1D) * Math.max(1, bounds().width() - KNOB_W);
	}
	@Override
	public boolean mouseDragged(UiContext ctx, MouseDrag event) {
		var mouseX = event.x();
		var button = event.button();
		if (!dragging || button != 0) return false;
		apply(mouseX);
		return true;
	}
	@Override
	public boolean mouseReleased(UiContext ctx, MouseUp event) {
		if (!dragging) return false;
		dragging = false;
		if (value.getAsDouble() != dragStart) UiSound.click(1.6F);
		return true;
	}
	private void apply(double mouseX) {
		var ratio = Mth.clamp((float) ((mouseX - bounds().x() - KNOB_W / 2F) / Math.max(1, bounds().width() - KNOB_W)), 0F, 1F);
		onChange.accept(ratio);
	}
	public interface Track {
		void render(UiPainter painter, UiBounds bounds);
	}
}
