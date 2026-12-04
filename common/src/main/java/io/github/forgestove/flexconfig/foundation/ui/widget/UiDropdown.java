package io.github.forgestove.flexconfig.foundation.ui.widget;
import com.mojang.blaze3d.platform.InputConstants;
import io.github.forgestove.flexconfig.foundation.ui.compat.SearchMatcher;
import io.github.forgestove.flexconfig.foundation.ui.UiInputEvent.Key;
import io.github.forgestove.flexconfig.foundation.ui.UiInputEvent.MouseDown;
import io.github.forgestove.flexconfig.foundation.ui.UiInputEvent.MouseUp;
import io.github.forgestove.flexconfig.foundation.ui.core.UiAnim;
import io.github.forgestove.flexconfig.foundation.ui.core.UiBounds;
import io.github.forgestove.flexconfig.foundation.ui.core.UiContext;
import io.github.forgestove.flexconfig.foundation.ui.core.UiMotion;
import io.github.forgestove.flexconfig.foundation.ui.core.UiSound;
import io.github.forgestove.flexconfig.foundation.ui.core.UiText;
import io.github.forgestove.flexconfig.foundation.ui.core.UiTheme;
import io.github.forgestove.flexconfig.foundation.ui.core.UiTween;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Supplier;
public class UiDropdown extends UiControl implements UiPopup {
	private static final int ROW_HEIGHT = 16, MAX_ROWS = 8, PAD = 4, FILTER_HEIGHT = 16;
	private final List<Option> options;
	private final Supplier<Object> selected;
	private final Consumer<Object> onSelect;
	private final Consumer<UiDropdown> opener;
	private final Runnable onClose;
	private final UiTextField filter = new UiTextField();
	private final UiTween openAnim = new UiTween(0);
	private final UiAnim highlightAnim = new UiAnim(0, UiMotion.SELECT);
	private boolean open, closing, above;
	private int highlight;
	private int pressedOption = -1;
	private UiBounds popup = UiBounds.EMPTY;
	private UiBounds viewport = UiBounds.EMPTY;
	public UiDropdown(
		List<Option> options,
		Supplier<Object> selected,
		Consumer<Object> onSelect,
		Consumer<UiDropdown> opener,
		Runnable onClose
	) {
		this.options = options;
		this.selected = selected;
		this.onSelect = onSelect;
		this.opener = opener;
		this.onClose = onClose;
	}
	public UiTextField filterField() {
		return filter;
	}
	public void setViewport(UiBounds viewport) {
		this.viewport = viewport;
	}
	public void setOpen(boolean open) {
		this.open = open;
		if (open) {
			closing = false;
			filter.setValue("");
			openAnim.start(0, 1, UiMotion.POPUP_IN);
			highlight = Math.max(0, filtered().indexOf(currentOption()));
			highlightAnim.snap(highlight * (double) ROW_HEIGHT);
		} else openAnim.snap(0);
	}
	public void beginClose() {
		if (!open) return;
		open = false;
		closing = true;
		openAnim.start(1, 0, UiMotion.POPUP_OUT);
	}
	private @Nullable Option currentOption() {
		var value = selected.get();
		for (var option : options) if (Objects.equals(option.value(), value)) return option;
		return null;
	}
	private List<Option> filtered() {
		var query = filter.value().trim().toLowerCase();
		if (query.isEmpty()) return options;
		var result = new ArrayList<Option>();
		for (var option : options) if (SearchMatcher.contains(option.label().getString().toLowerCase(), query)) result.add(option);
		return result;
	}
	@Override
	public void render(UiContext ctx) {
		if (!visible) return;
		var pressed = open || down;
		var face = !enabled
			? 0xFF6E6A5C
			: pressed ? UiTheme.SECONDARY_PRESSED : hovered(ctx) ? UiTheme.SECONDARY_HOVER : UiTheme.SECONDARY_FACE;
		var inner = ctx.painter.bevel(
			bounds(),
			open ? UiTheme.OUTLINE : UiTheme.WINDOW_EDGE,
			face,
			UiTheme.SECONDARY_TOP,
			UiTheme.SECONDARY_SHINE,
			UiTheme.SECONDARY_LIP,
			2,
			pressed
		);
		var current = currentOption();
		var label = current == null ? UiText.empty() : current.label();
		var text = ctx.painter.trim(label.getString(), bounds().width() - 20);
		var ink = enabled ? UiTheme.TITLE_INK : UiTheme.DISABLED;
		ctx.painter.text(text, bounds().x() + 5, inner.y() + (inner.height() - 7) / 2, ink);
		ctx.painter.chevron(bounds().right() - 12, inner.y() + (inner.height() - 4) / 2, ink);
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
	public boolean mouseReleased(UiContext ctx, MouseUp event) {
		var mouseX = event.x();
		var mouseY = event.y();
		var button = event.button();
		if (!down) return false;
		down = false;
		if (button != 0 || !enabled || !releasedWithin(mouseX, mouseY)) return true;
		UiSound.click();
		opener.accept(this);
		return true;
	}
	private void layoutPopup() {
		var rows = Mth.clamp(filtered().size(), 1, MAX_ROWS);
		var width = Math.max(bounds().width(), 140);
		var height = FILTER_HEIGHT + PAD * 2 + rows * ROW_HEIGHT + PAD;
		above = viewport.bottom() - bounds().bottom() < height;
		var y = above ? Math.max(viewport.y(), bounds().y() - height - 1) : bounds().bottom() + 1;
		popup = new UiBounds(bounds().x(), y, width, height);
	}
	private int visibleRows(int size) {
		return Mth.clamp(size, 1, MAX_ROWS);
	}
	private int scrollStart(int size, int visible) {
		return Mth.clamp(highlight - visible + 1, 0, Math.max(0, size - visible));
	}
	private int listTop() {
		return popup.y() + PAD + FILTER_HEIGHT + PAD;
	}
	@Override
	public void renderPopup(UiContext ctx) {
		if (!open && !closing) return;
		layoutPopup();
		openAnim.update(ctx.delta);
		if (closing && openAnim.done()) {
			closing = false;
			return;
		}
		var list = filtered();
		var visible = visibleRows(list.size());
		var start = scrollStart(list.size(), visible);
		var top = listTop();
		if (open && popup.contains(ctx.mouseX, ctx.mouseY)) {
			var row = (int) Math.floor((ctx.mouseY - top) / ROW_HEIGHT);
			if (row >= 0 && row < visible && start + row < list.size()) highlight = start + row;
		}
		highlightAnim.target(highlight * (double) ROW_HEIGHT);
		highlightAnim.update(ctx.delta);
		var t = openAnim.value();
		if (t <= 0.01F) return;
		var drawnHeight = Math.round(popup.height() * (0.92F + 0.08F * t));
		var drawnTop = above ? popup.bottom() - drawnHeight : popup.y();
		ctx.painter.pushZ(200);
		ctx.painter.pushAlpha(t);
		ctx.painter.border(new UiBounds(popup.x(), drawnTop, popup.width(), drawnHeight), UiTheme.WINDOW_EDGE);
		ctx.painter.rect(popup.x() + 1, drawnTop + 1, popup.width() - 2, 1, UiTheme.GROOVE_LIGHT);
		ctx.painter.rect(popup.x() + 1, drawnTop + 2, popup.width() - 2, Math.max(0, drawnHeight - 3), UiTheme.SIDEBAR);
		ctx.painter.scissorOn(new UiBounds(popup.x() + 1, drawnTop + 1, popup.width() - 2, Math.max(0, drawnHeight - 2)));
		filter.setBounds(new UiBounds(popup.x() + PAD, popup.y() + PAD, popup.width() - PAD * 2, FILTER_HEIGHT));
		filter.render(ctx);
		var highlightY = top + (int) Math.round(highlightAnim.get()) - start * ROW_HEIGHT;
		if (highlight >= 0 && highlight < list.size())
			ctx.painter.rect(new UiBounds(popup.x() + PAD, highlightY, popup.width() - PAD * 2, ROW_HEIGHT), UiTheme.ROW_HOVER);
		for (var i = 0; i < visible && start + i < list.size(); i++) {
			var index = start + i;
			var row = new UiBounds(popup.x() + PAD, top + i * ROW_HEIGHT, popup.width() - PAD * 2, ROW_HEIGHT);
			if (Objects.equals(list.get(index).value(), selected.get()))
				ctx.painter.rect(row.x(), row.y() + 2, 2, ROW_HEIGHT - 4, ctx.accent().base());
			ctx.painter.text(
				ctx.painter.trim(list.get(index).label().getString(), row.width() - 10),
				row.x() + 6,
				row.y() + (ROW_HEIGHT - ctx.painter.lineHeight()) / 2,
				index == highlight ? UiTheme.TEXT : UiTheme.TEXT_2
			);
		}
		ctx.painter.scissorOff();
		ctx.painter.popAlpha();
		ctx.painter.popZ();
	}
	@Override
	public boolean isOverPopup(double mouseX, double mouseY) {
		return open && popup.contains(mouseX, mouseY);
	}
	@Override
	public boolean popupMouseClicked(UiContext ctx, double mouseX, double mouseY, int button) {
		if (!isOverPopup(mouseX, mouseY)) return false;
		if (button != 0) return true;
		if (filter.bounds().contains(mouseX, mouseY)) return filter.mouseClicked(ctx, new MouseDown(mouseX, mouseY, button));
		var list = filtered();
		var visible = visibleRows(list.size());
		var start = scrollStart(list.size(), visible);
		var index = (int) Math.floor((mouseY - listTop()) / ROW_HEIGHT);
		pressedOption = index >= 0 && index < visible && start + index < list.size() ? start + index : -1;
		return true;
	}
	@Override
	public boolean popupMouseReleased(UiContext ctx, double mouseX, double mouseY, int button) {
		if (button != 0) return false;
		var index = pressedOption;
		pressedOption = -1;
		if (index < 0) return filter.mouseReleased(ctx, new MouseUp(mouseX, mouseY, button));
		var list = filtered();
		if (index < list.size() && isOverPopup(mouseX, mouseY)) select(list.get(index).value());
		return true;
	}
	@Override
	public boolean popupMouseScrolled(double amount) {
		var list = filtered();
		highlight = Mth.clamp(highlight - (int) Math.signum(amount), 0, Math.max(0, list.size() - 1));
		return true;
	}
	@Override
	public boolean popupKeyPressed(UiContext ctx, Key key) {
		if (!open) return false;
		var keyCode = key.keyCode();
		var list = filtered();
		if (keyCode == InputConstants.KEY_ESCAPE) {
			onClose.run();
			return true;
		}
		if (keyCode == InputConstants.KEY_UP) {
			highlight = Math.max(0, highlight - 1);
			return true;
		}
		if (keyCode == InputConstants.KEY_DOWN) {
			highlight = Mth.clamp(highlight + 1, 0, Math.max(0, list.size() - 1));
			return true;
		}
		if (keyCode == InputConstants.KEY_RETURN || keyCode == InputConstants.KEY_NUMPADENTER) {
			if (!list.isEmpty() && highlight >= 0 && highlight < list.size()) select(list.get(highlight).value());
			else onClose.run();
			return true;
		}
		return filter.keyPressed(ctx, key);
	}
	@Override
	public boolean popupCharTyped(UiContext ctx, char codePoint) {
		if (!open) return false;
		highlight = 0;
		return filter.charTyped(ctx, codePoint);
	}
	@Override
	public void close() {
		open = false;
		closing = false;
	}
	@Override
	public boolean closing() {
		return closing;
	}
	private void select(Object value) {
		UiSound.click();
		onSelect.accept(value);
		onClose.run();
	}
	public record Option(Object value, UiText label) {}
}
