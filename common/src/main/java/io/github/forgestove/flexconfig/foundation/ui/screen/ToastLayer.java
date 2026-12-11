package io.github.forgestove.flexconfig.foundation.ui.screen;
import io.github.forgestove.flexconfig.foundation.ui.UiInputEvent.Key;
import io.github.forgestove.flexconfig.foundation.ui.core.UiBounds;
import io.github.forgestove.flexconfig.foundation.ui.core.UiContext;
import io.github.forgestove.flexconfig.foundation.ui.core.UiFocus;
import io.github.forgestove.flexconfig.foundation.ui.core.UiFocus.Target;
import io.github.forgestove.flexconfig.foundation.ui.core.UiMotion;
import io.github.forgestove.flexconfig.foundation.ui.core.UiOverlay;
import io.github.forgestove.flexconfig.foundation.ui.core.UiText;
import io.github.forgestove.flexconfig.foundation.ui.core.UiTheme;
import io.github.forgestove.flexconfig.foundation.ui.core.UiTween;
import io.github.forgestove.flexconfig.foundation.ui.widget.UiButton;
import io.github.forgestove.flexconfig.foundation.ui.widget.UiButton.Style;
import org.jetbrains.annotations.Nullable;

import java.util.List;
public class ToastLayer implements UiOverlay {
	private static final int HEIGHT = 20, PAD = 6, MAX_WIDTH = 315, Z = 400;
	private final UiTween in = new UiTween(0);
	private final UiTween swap = new UiTween(1);
	private final UiButton actionButton = new UiButton(UiText.empty(), Style.SECONDARY, this::runAction);
	private final UiButton previousActionButton = new UiButton(UiText.empty(), Style.SECONDARY, () -> {});
	private @Nullable Message current;
	private @Nullable Message previous;
	private UiBounds bounds = UiBounds.EMPTY;
	private float remainingMs, totalMs;
	private boolean leaving;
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
	private void runAction() {
		var action = current == null ? null : current.action();
		if (action == null || leaving) return;
		dismiss();
		action.run();
	}
	public void dismiss() {
		if (current == null || leaving) return;
		leaving = true;
		in.start(in.value(), 0, UiMotion.POPUP_OUT);
	}
	public void focusAction(UiFocus focus) {
		if (current == null || current.action() == null || leaving) return;
		focus.set(actionButton);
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
	public void render(UiContext ui) {
		render(ui, ui.viewportWidth(), ui.viewportHeight());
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
		if (!bounds.contains(ui.mouseX, ui.mouseY) && !(current.action() != null && ui.focus.is(actionButton))) {
			remainingMs -= ui.delta * 1000F;
			if (remainingMs <= 0F) dismiss();
		}
	}
	@Override
	public boolean mouseDown(UiContext ui, double mouseX, double mouseY, int button) {
		if (current == null || leaving || button != 0 || current.action() == null || !bounds.contains(mouseX, mouseY)) return false;
		if (actionButton.mouseClicked(ui, mouseX, mouseY, button)) actionButton.markPressed();
		return true;
	}
	@Override
	public void mouseUp(UiContext ui, double mouseX, double mouseY, int button) {
		actionButton.mouseReleased(ui, mouseX, mouseY, button);
	}
	@Override
	public boolean keyPressed(UiContext ui, Key key) {
		return current != null && current.action() != null && !leaving && actionButton.keyPressed(ui, key);
	}
	@Override
	public void collectFocusables(List<Target> out) {
		if (visible() && current != null && current.action() != null && !leaving) out.add(actionButton);
	}
	@Override
	public void clearInput() {
		actionButton.clearPressed();
		previousActionButton.clearPressed();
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
		var button = live ? actionButton : previousActionButton;
		if (action != null) {
			button.setVisible(true);
			button.setBounds(new UiBounds(x + width - PAD - buttonWidth, y + 3, buttonWidth, HEIGHT - 5));
			button.setLabel(action);
			button.render(ui);
			if (live && ui.focus.is(actionButton)) {
				var b = actionButton.focusBounds().inset(-1);
				painter.border(b.x() - 1, b.y() - 1, b.width() + 2, b.height() + 2, 0x80000000);
				painter.border(b.x(), b.y(), b.width(), b.height(), UiTheme.TEXT);
			}
		} else if (live) actionButton.setVisible(false);
		if (live && remainingMs > 0F) {
			var lineWidth = Math.round((width - 6) * (remainingMs / Math.max(1F, totalMs)));
			painter.rect(x + 4, y + HEIGHT - 2, lineWidth, 1, UiTheme.mulAlpha(ui.accent().base(), 0.6F));
		}
	}
	private record Message(UiText text, @Nullable UiText actionLabel, @Nullable Runnable action, boolean undo) {}
}
