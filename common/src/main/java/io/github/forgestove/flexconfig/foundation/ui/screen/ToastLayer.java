package io.github.forgestove.flexconfig.foundation.ui.screen;
import io.github.forgestove.flexconfig.foundation.ui.core.UiBounds;
import io.github.forgestove.flexconfig.foundation.ui.core.UiContext;
import io.github.forgestove.flexconfig.foundation.ui.core.UiMotion;
import io.github.forgestove.flexconfig.foundation.ui.core.UiOverlay;
import io.github.forgestove.flexconfig.foundation.ui.core.UiText;
import io.github.forgestove.flexconfig.foundation.ui.core.UiTheme;
import io.github.forgestove.flexconfig.foundation.ui.core.UiTween;
import org.jetbrains.annotations.Nullable;
public class ToastLayer implements UiOverlay {
	private static final int HEIGHT = 20, PAD = 6, MAX_WIDTH = 315, Z = 400;
	private final UiTween in = new UiTween(0);
	private final UiTween swap = new UiTween(1);
	private @Nullable Message current;
	private @Nullable Message previous;
	private UiBounds bounds = UiBounds.EMPTY;
	private float remainingMs, totalMs;
	private boolean leaving, pressed;
	public void info(UiText text) {
		show(new Message(text, null, null, false));
	}
	public void info(UiText text, UiText actionLabel, Runnable action) {
		show(new Message(text, actionLabel, action, true));
	}
	private void show(Message next) {
		if (current != null && !leaving) {
			previous = current;
			swap.start(0, 1, UiMotion.POPUP_IN);
		} else {
			previous = null;
			swap.snap(1);
			in.start(in.value(), 1, UiMotion.POPUP_IN);
		}
		current = next;
		leaving = false;
		totalMs = next.undo() ? 8000F : 6000F;
		remainingMs = totalMs;
	}
	public void dismiss() {
		if (current == null || leaving) return;
		leaving = true;
		in.start(in.value(), 0, UiMotion.POPUP_OUT);
	}
	@Override
	public Space space() {
		return Space.SCREEN;
	}
	@Override
	public int z() {
		return Z;
	}
	@Override
	public boolean visible() {
		return current != null;
	}
	@Override
	public boolean mouseDown(UiContext ui, double mouseX, double mouseY, int button) {
		if (current == null || leaving || button != 0 || current.action() == null || !bounds.contains(mouseX, mouseY)) return false;
		pressed = true;
		return true;
	}
	@Override
	public void mouseUp(UiContext ui, double mouseX, double mouseY, int button) {
		if (!pressed) return;
		pressed = false;
		if (current == null || leaving || button != 0 || current.action() == null || !bounds.contains(mouseX, mouseY)) return;
		var action = current.action();
		dismiss();
		action.run();
	}
	@Override
	public void clearInput() {
		pressed = false;
	}
	@Override
	public void tick(UiContext ui) {
		in.update(ui.delta);
		swap.update(ui.delta);
		if (swap.done()) previous = null;
		if (current == null) return;
		if (leaving) {
			if (in.done()) {
				current = null;
				previous = null;
				leaving = false;
			}
			return;
		}
		if (!pressed && !bounds.contains(ui.mouseX, ui.mouseY)) {
			remainingMs -= ui.delta * 1000F;
			if (remainingMs <= 0F) dismiss();
		}
	}
	@Override
	public void render(UiContext ui) {
		render(ui, ui.viewportWidth(), ui.viewportHeight());
	}
	public void render(UiContext ui, int screenWidth, int screenHeight) {
		if (current == null) return;
		var painter = ui.painter;
		if (previous != null) {
			painter.pushAlpha(in.value() * (1F - swap.value()));
			draw(ui, previous, screenWidth, screenHeight, false);
			painter.popAlpha();
		}
		painter.pushAlpha(in.value() * (previous == null ? 1F : swap.value()));
		painter.pushTranslate(0, (1F - in.value()) * 4F);
		draw(ui, current, screenWidth, screenHeight, true);
		painter.popTranslate();
		painter.popAlpha();
	}
	private void draw(UiContext ui, Message message, int screenWidth, int screenHeight, boolean live) {
		var painter = ui.painter;
		var action = message.actionLabel();
		var buttonWidth = action == null ? 0 : painter.textWidth(action) + 10;
		var actionWidth = action == null ? 0 : buttonWidth + 6;
		var boxLimit = Math.min(MAX_WIDTH, screenWidth - 8);
		var maxText = Math.max(6, boxLimit - 3 - 12 - actionWidth);
		var text = painter.trim(message.text().getString(), maxText);
		var width = Math.min(screenWidth - 8, 9 + painter.textWidth(text) + 6 + actionWidth);
		var x = (screenWidth - width) / 2;
		var y = screenHeight - HEIGHT - PAD;
		if (live) bounds = new UiBounds(x, y, width, HEIGHT);
		painter.rect(x + 2, y + 2, width, HEIGHT, UiTheme.SHADOW);
		painter.border(x, y, width, HEIGHT, UiTheme.WINDOW_EDGE);
		painter.rect(x + 1, y + 1, width - 2, 1, UiTheme.GROOVE_LIGHT);
		painter.rect(x + 1, y + 2, width - 2, HEIGHT - 3, UiTheme.SIDEBAR);
		painter.rect(x + 1, y + 1, 3, HEIGHT - 2, ui.accent().base());
		painter.text(text, x + 10, y + 7, UiTheme.TEXT);
		if (action != null) {
			var hovered = live && bounds.contains(ui.mouseX, ui.mouseY);
			var down = live && pressed;
			var buttonX = x + width - PAD - buttonWidth;
			var faceColor = down ? UiTheme.SECONDARY_PRESSED : hovered ? UiTheme.SECONDARY_HOVER : UiTheme.SECONDARY_FACE;
			var face = painter.bevel(
				new UiBounds(buttonX, y + 3, buttonWidth, HEIGHT - 5),
				UiTheme.WINDOW_EDGE,
				faceColor,
				UiTheme.SECONDARY_TOP,
				UiTheme.SECONDARY_SHINE,
				UiTheme.SECONDARY_LIP,
				UiTheme.CONTROL_DEPTH,
				down
			);
			painter.text(action, buttonX + 5, face.y() + (face.height() - 7) / 2, UiTheme.TITLE_INK);
		}
		if (live && remainingMs > 0F) {
			var lineWidth = Math.round((width - 6) * (remainingMs / Math.max(1F, totalMs)));
			painter.rect(x + 4, y + HEIGHT - 2, lineWidth, 1, UiTheme.mulAlpha(ui.accent().base(), 0.6F));
		}
	}
	private record Message(UiText text, @Nullable UiText actionLabel, @Nullable Runnable action, boolean undo) {}
}
