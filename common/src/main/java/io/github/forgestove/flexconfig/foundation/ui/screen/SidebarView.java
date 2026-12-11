package io.github.forgestove.flexconfig.foundation.ui.screen;
import com.mojang.blaze3d.platform.InputConstants;
import io.github.forgestove.flexconfig.foundation.ui.core.FlexGuiTextures;
import io.github.forgestove.flexconfig.foundation.ui.core.UiAnim;
import io.github.forgestove.flexconfig.foundation.ui.core.UiBounds;
import io.github.forgestove.flexconfig.foundation.ui.core.UiContext;
import io.github.forgestove.flexconfig.foundation.ui.core.UiFocus.Target;
import io.github.forgestove.flexconfig.foundation.ui.core.UiMotion;
import io.github.forgestove.flexconfig.foundation.ui.core.UiPainter;
import io.github.forgestove.flexconfig.foundation.ui.core.UiSound;
import io.github.forgestove.flexconfig.foundation.ui.core.UiTheme;
import io.github.forgestove.flexconfig.foundation.ui.core.UiTween;
import io.github.forgestove.flexconfig.foundation.ui.model.ConfigUiModel;
import io.github.forgestove.flexconfig.foundation.ui.widget.UiScrollPane;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;
public class SidebarView extends UiScrollPane {
	private static final int ICON_SIZE = 12, ICON_GAP = 4, LABEL_INSET = 6, SWEEP_REACH = 3, MARKER_SIZE = 14;
	private final ConfigUiModel model;
	private final IntConsumer onSelect;
	private final List<UiAnim> hovers = new ArrayList<>();
	private final List<TabTarget> focusTargets = new ArrayList<>();
	private final UiTween sweep = new UiTween(1);
	private int pressedIndex = -1, sweepIndex = -1, lastActive;
	private boolean activeKnown;
	public SidebarView(ConfigUiModel model, IntConsumer onSelect) {
		this.model = model;
		this.onSelect = onSelect;
		setPitch(UiTheme.TAB_PITCH);
	}
	private static void paintTab(UiContext ui, UiBounds item, int fill) {
		ui.painter.rect(item.x(), item.y(), item.width(), 1, UiTheme.BORDER);
		ui.painter.rect(item.x(), item.y() + 1, item.width(), item.height() - 2, fill);
		ui.painter.rect(item.x(), item.bottom() - 1, item.width(), 1, UiTheme.GROOVE_LIGHT);
	}
	private static void paintIconSweep(UiPainter painter, UiBounds box, float progress) {
		var runX = box.width() - 1;
		var runY = box.height() - 1;
		if (runX < 0 || runY < 0) return;
		var total = runX + runY;
		if (total == 0) {
			painter.rect(box, UiTheme.TEXT);
			return;
		}
		var center = Math.round(progress * total);
		for (var step = center - SWEEP_REACH; step <= center + SWEEP_REACH; step++) {
			if (step < 0 || step > total) continue;
			if (step <= runX) painter.rect(box.x() + step, box.y(), 1, 1, UiTheme.TEXT);
			else painter.rect(box.right() - 1, box.y() + step - runX, 1, 1, UiTheme.TEXT);
			if (step <= runY) painter.rect(box.x(), box.y() + step, 1, 1, UiTheme.TEXT);
			else painter.rect(box.x() + step - runY, box.bottom() - 1, 1, 1, UiTheme.TEXT);
		}
	}
	public UiBounds tabBounds(int index) {
		var width = bounds().width() - (shown() ? UiTheme.SCROLLBAR_WIDTH + 2 : 0);
		return new UiBounds(bounds().x(), bounds().y() + index * UiTheme.TAB_PITCH - (int) Math.round(scroll()), width, UiTheme.TAB_PITCH);
	}
	public List<TabTarget> focusables() {
		var size = model.tabs().size();
		while (focusTargets.size() < size) focusTargets.add(new TabTarget(focusTargets.size()));
		if (focusTargets.size() > size) focusTargets.subList(size, focusTargets.size()).clear();
		return focusTargets;
	}
	public boolean handleKey(UiContext ui, int keyCode) {
		var current = ui.focus.current();
		if (!(current instanceof TabTarget target) || target.index >= focusTargets.size() || focusTargets.get(target.index) != target)
			return false;
		var index = target.index;
		if (keyCode == InputConstants.KEY_RETURN || keyCode == InputConstants.KEY_NUMPADENTER || keyCode == InputConstants.KEY_SPACE) {
			if (index != model.activeIndex()) {
				onSelect.accept(index);
				UiSound.click();
			}
			ui.focus.set(target);
			return true;
		}
		int next;
		switch (keyCode) {
			case InputConstants.KEY_UP -> next = index - 1;
			case InputConstants.KEY_DOWN -> next = index + 1;
			case InputConstants.KEY_HOME -> next = 0;
			case InputConstants.KEY_END -> next = focusTargets.size() - 1;
			default -> {
				return false;
			}
		}
		focusTab(ui, next);
		return true;
	}
	private void focusTab(UiContext ui, int index) {
		var next = Math.floorMod(index, focusTargets.size());
		ui.focus.set(focusTargets.get(next));
		var tab = tabBounds(next);
		if (tab.y() < bounds().y()) scrollBy(tab.y() - bounds().y());
		else if (tab.bottom() > bounds().bottom()) scrollBy(tab.bottom() - bounds().bottom());
	}
	private void trackSelection(int tabCount) {
		var active = model.activeIndex();
		if (!activeKnown) {
			activeKnown = true;
			lastActive = active;
			return;
		}
		if (active == lastActive) return;
		lastActive = active;
		if (active < 0 || active >= tabCount || UiMotion.reducedMotion()) return;
		sweepIndex = active;
		sweep.start(0F, 1F, UiMotion.ICON_SWEEP);
	}
	@Override
	protected void renderContent(UiContext ui) {
		var tabs = model.tabs();
		while (hovers.size() < tabs.size()) hovers.add(new UiAnim(0, UiMotion.HOVER_IN));
		trackSelection(tabs.size());
		if (sweepIndex >= 0) sweep.update(ui.delta);
		for (var i = 0; i < tabs.size(); i++) {
			var tab = tabs.get(i);
			var item = tabBounds(i);
			var active = i == model.activeIndex();
			var hover = hovers.get(i);
			var hot = item.contains(ui.mouseX, ui.mouseY);
			hover.retune(hot ? UiMotion.HOVER_IN : UiMotion.HOVER_OUT);
			hover.target(hot ? 1 : 0);
			hover.update(ui.delta);
			if (pressedIndex == i) paintTab(ui, item, UiTheme.TAB_PRESS);
			else if (active) paintTab(ui, item, UiTheme.PANEL);
			else if (hover.get() > 0.01) {
				var amount = (float) hover.get();
				ui.painter.rect(item.x(), item.y(), item.width(), 1, UiTheme.mulAlpha(UiTheme.GROOVE_LIGHT, amount));
				ui.painter.rect(item.x(), item.y() + 1, item.width(), item.height() - 2, UiTheme.mulAlpha(UiTheme.PANEL, amount));
				ui.painter.rect(item.x(), item.bottom() - 1, item.width(), 1, UiTheme.mulAlpha(UiTheme.BORDER, amount));
			}
			var icon = FlexGuiTextures.of(tab.group.icon());
			if (icon != null) {
				var iconBounds = new UiBounds(item.x() + LABEL_INSET, item.y() + (item.height() - ICON_SIZE) / 2, ICON_SIZE, ICON_SIZE);
				ui.painter.sprite(icon.id, iconBounds);
				if (sweepIndex == i) paintIconSweep(ui.painter, iconBounds, sweep.value());
			}
			var textInset = icon == null ? 10 : LABEL_INSET + ICON_SIZE + ICON_GAP;
			var label = ui.painter.trim(tab.title.getString(), item.width() - textInset - 16);
			ui.painter.text(
				label,
				item.x() + textInset,
				item.y() + (item.height() - ui.painter.lineHeight()) / 2,
				active || hover.get() > 0.5 ? UiTheme.TEXT : UiTheme.TEXT_2
			);
			var markerColor = tab.hasError() ? UiTheme.DANGER : tab.isChanged() ? ui.accent().bright() : 0;
			if (markerColor != 0) {
				var markerY = item.y() + (item.height() - MARKER_SIZE) / 2;
				ui.painter.rect(item.right() - 2, markerY, 2, MARKER_SIZE, markerColor);
			}
		}
		if (sweepIndex >= 0 && (sweep.done() || sweepIndex >= tabs.size())) sweepIndex = -1;
	}
	@Override
	public void render(UiContext ui) {
		setContentHeight(model.tabs().size() * UiTheme.TAB_PITCH);
		super.render(ui);
	}
	@Override
	public boolean mouseClicked(UiContext ui, double mouseX, double mouseY, int button) {
		if (button != 0 || !bounds().contains(mouseX, mouseY)) return false;
		if (super.mouseClicked(ui, mouseX, mouseY, button)) return true;
		var tabs = model.tabs();
		var index = (int) ((mouseY - bounds().y() + scroll()) / UiTheme.TAB_PITCH);
		if (index >= 0 && index < tabs.size() && index != model.activeIndex()) {
			pressedIndex = index;
			return true;
		}
		return true;
	}
	@Override
	public boolean mouseReleased(UiContext ui, double mouseX, double mouseY, int button) {
		super.mouseReleased(ui, mouseX, mouseY, button);
		if (pressedIndex < 0) return false;
		var index = pressedIndex;
		pressedIndex = -1;
		if (button != 0 || !tabBounds(index).contains(mouseX, mouseY) || index == model.activeIndex()) return true;
		onSelect.accept(index);
		UiSound.click();
		return true;
	}
	public final class TabTarget implements Target {
		private final int index;
		private TabTarget(int index) {
			this.index = index;
		}
		@Override
		public UiBounds focusBounds() {
			return tabBounds(index);
		}
	}
}
