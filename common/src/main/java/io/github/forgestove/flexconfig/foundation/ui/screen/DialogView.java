package io.github.forgestove.flexconfig.foundation.ui.screen;
import com.mojang.blaze3d.platform.InputConstants;
import io.github.forgestove.flexconfig.foundation.ui.UiInputEvent.Key;
import io.github.forgestove.flexconfig.foundation.ui.core.UiBounds;
import io.github.forgestove.flexconfig.foundation.ui.core.UiContext;
import io.github.forgestove.flexconfig.foundation.ui.core.UiOverlay;
import io.github.forgestove.flexconfig.foundation.ui.core.UiPainter;
import io.github.forgestove.flexconfig.foundation.ui.core.UiPointerRouter;
import io.github.forgestove.flexconfig.foundation.ui.core.UiSound;
import io.github.forgestove.flexconfig.foundation.ui.core.UiStyle;
import io.github.forgestove.flexconfig.foundation.ui.core.UiText;
import io.github.forgestove.flexconfig.foundation.ui.core.UiTheme;
import io.github.forgestove.flexconfig.foundation.ui.widget.UiButton;
import io.github.forgestove.flexconfig.foundation.ui.widget.UiButton.Style;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
public class DialogView implements UiOverlay {
	private static final int MAX_WIDTH = 320, PAD = 8, MIN_BUTTON_WIDTH = 70, BUTTON_HEIGHT = 18, BUTTON_TEXT_PAD = 16, SEPARATOR = 2, Z = 300;
	private final List<UiButton> buttons = new ArrayList<>();
	private final UiPointerRouter pointer = new UiPointerRouter();
	private boolean open;
	private UiText title = UiText.empty(), body = UiText.empty();
	private @Nullable Choice defaultChoice;
	private @Nullable Runnable cancelAction;
	public void open(UiText title, UiText body, @Nullable Runnable cancelAction, Choice... choices) {
		this.title = title;
		this.body = body;
		this.cancelAction = cancelAction;
		defaultChoice = null;
		buttons.clear();
		for (var choice : choices) {
			var label = choice.style() == Style.PRIMARY ? choice.label().copy().withStyle(UiStyle.BOLD) : choice.label();
			var button = new UiButton(label, choice.style(), () -> choose(choice));
			button.setEnabled(choice.enabled());
			button.tooltip(choice.tooltip());
			if (defaultChoice == null && choice.style() == Style.PRIMARY) defaultChoice = choice;
			buttons.add(button);
		}
		open = true;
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
		return open;
	}
	@Override
	public void render(UiContext ui) {
		var logicalWidth = ui.viewportWidth();
		var logicalHeight = ui.viewportHeight();
		var painter = ui.painter;
		var maxContent = Math.max(MIN_BUTTON_WIDTH, Math.min(MAX_WIDTH, logicalWidth - 16) - PAD * 2);
		var widths = buttonWidths(painter, maxContent);
		var buttonSpan = UiTheme.GAP * Math.max(0, widths.length - 1);
		for (var width : widths) buttonSpan += width;
		var contentWidth = Math.max(
			0,
			Math.min(maxContent, Math.max(buttonSpan, Math.max(painter.textWidthEmphasis(title.getString()), painter.textWidth(body))))
		);
		var lines = painter.split(body, contentWidth);
		var lineHeight = painter.lineHeight();
		var panelWidth = contentWidth + PAD * 2;
		var panelHeight = UiTheme.HEADER_HEIGHT + PAD * 3 + SEPARATOR + lines.size() * lineHeight + BUTTON_HEIGHT + PAD;
		var panel = new UiBounds((logicalWidth - panelWidth) / 2, (logicalHeight - panelHeight) / 2, panelWidth, panelHeight);
		var titleBottom = panel.y() + UiTheme.HEADER_HEIGHT;
		var buttonY = panel.bottom() - PAD - BUTTON_HEIGHT;
		var grooveY = buttonY - PAD - SEPARATOR;
		painter.rect(0, 0, logicalWidth, logicalHeight, 0x99000000);
		painter.rect(panel.x() + 3, panel.y() + 3, panel.width(), panel.height(), UiTheme.SHADOW);
		painter.border(panel.x() - 1, panel.y() - 1, panel.width() + 2, panel.height() + 2, UiTheme.WINDOW_EDGE);
		painter.rect(panel.x(), panel.y(), panel.width(), panel.height(), UiTheme.PANEL);
		painter.rect(panel.x(), titleBottom, panel.width(), grooveY - titleBottom, UiTheme.SIDEBAR);
		painter.rect(panel.x(), panel.y(), panel.width(), UiTheme.HEADER_HEIGHT - 2, UiTheme.TITLEBAR);
		painter.rect(panel.x(), panel.y() + UiTheme.HEADER_HEIGHT - 2, panel.width(), 1, UiTheme.TITLEBAR_EDGE);
		painter.rect(panel.x(), panel.y() + UiTheme.HEADER_HEIGHT - 1, panel.width(), 1, UiTheme.WINDOW_EDGE);
		painter.groove(panel.x(), panel.right(), grooveY);
		painter.textEmphasis(title, panel.x() + PAD, panel.y() + 7, UiTheme.TITLE_INK);
		var textY = titleBottom + PAD;
		for (var line : lines) {
			painter.text(line, panel.x() + PAD, textY, UiTheme.TEXT);
			textY += lineHeight;
		}
		var buttonX = panel.right() - PAD - buttonSpan;
		for (var i = 0; i < buttons.size(); i++) {
			buttons.get(i).setBounds(new UiBounds(buttonX, buttonY, widths[i], BUTTON_HEIGHT));
			buttonX += widths[i] + UiTheme.GAP;
		}
		for (var button : buttons) button.render(ui);
	}
	@Override
	public boolean modal() {
		return true;
	}
	@Override
	public boolean mouseDown(UiContext ui, double mouseX, double mouseY, int button) {
		if (!open) return false;
		for (var each : buttons) if (pointer.press(ui, each, mouseX, mouseY, button)) return true;
		return true;
	}
	@Override
	public void mouseUp(UiContext ui, double mouseX, double mouseY, int button) {
		pointer.release(ui, mouseX, mouseY, button);
	}
	@Override
	public boolean scroll(UiContext ui, double mouseX, double mouseY, double amount) {
		return open;
	}
	@Override
	public boolean keyPressed(UiContext ui, Key key) {
		var keyCode = key.keyCode();
		if (keyCode == InputConstants.KEY_ESCAPE) cancel();
		else if (keyCode == InputConstants.KEY_RETURN || keyCode == InputConstants.KEY_NUMPADENTER) {
			var choice = defaultChoice;
			if (choice == null || !choice.enabled()) return true;
			UiSound.click();
			choose(choice);
		}
		return true;
	}
	@Override
	public boolean charTyped(UiContext ui, char codePoint) {
		return open;
	}
	@Override
	public void clearInput() {
		pointer.clear();
	}
	private int[] buttonWidths(UiPainter painter, int maxContent) {
		var widths = new int[buttons.size()];
		var gaps = UiTheme.GAP * Math.max(0, widths.length - 1);
		var natural = gaps;
		for (var i = 0; i < widths.length; i++) {
			widths[i] = Math.max(MIN_BUTTON_WIDTH, buttons.get(i).labelWidth(painter) + BUTTON_TEXT_PAD);
			natural += widths[i];
		}
		if (natural <= maxContent) return widths;
		var available = maxContent - gaps;
		var minTotal = MIN_BUTTON_WIDTH * widths.length;
		if (available <= minTotal) {
			Arrays.fill(widths, Math.max(1, available / widths.length));
			return widths;
		}
		var scale = (available - minTotal) / (double) (natural - gaps - minTotal);
		for (var i = 0; i < widths.length; i++) widths[i] = MIN_BUTTON_WIDTH + (int) Math.floor((widths[i] - MIN_BUTTON_WIDTH) * scale);
		return widths;
	}
	private void choose(Choice choice) {
		if (!open) return;
		open = false;
		cancelAction = null;
		choice.action().run();
	}
	private void cancel() {
		if (!open) return;
		open = false;
		var action = cancelAction;
		cancelAction = null;
		UiSound.click();
		if (action != null) action.run();
	}
	public record Choice(UiText label, Style style, Runnable action, boolean enabled, @Nullable UiText tooltip) {
		public Choice(UiText label, Style style, Runnable action) {
			this(label, style, action, true, null);
		}
	}
}
