package io.github.forgestove.flexconfig.foundation.ui;
import com.mojang.blaze3d.platform.InputConstants;
import io.github.forgestove.flexconfig.api.FileKey;
import io.github.forgestove.flexconfig.foundation.ConfigHandler;
import io.github.forgestove.flexconfig.foundation.client.Translation;
import io.github.forgestove.flexconfig.foundation.schema.ConfigSchema;
import io.github.forgestove.flexconfig.foundation.schema.ConfigValue;
import io.github.forgestove.flexconfig.foundation.ui.UiInputEvent.Char;
import io.github.forgestove.flexconfig.foundation.ui.UiInputEvent.Key;
import io.github.forgestove.flexconfig.foundation.ui.UiInputEvent.MouseDown;
import io.github.forgestove.flexconfig.foundation.ui.UiInputEvent.MouseDrag;
import io.github.forgestove.flexconfig.foundation.ui.UiInputEvent.MouseUp;
import io.github.forgestove.flexconfig.foundation.ui.UiInputEvent.Scroll;
import io.github.forgestove.flexconfig.foundation.ui.core.OverlayHost;
import io.github.forgestove.flexconfig.foundation.ui.core.UiBounds;
import io.github.forgestove.flexconfig.foundation.ui.core.UiContext;
import io.github.forgestove.flexconfig.foundation.ui.core.UiFocus.Target;
import io.github.forgestove.flexconfig.foundation.ui.core.UiFocusRing;
import io.github.forgestove.flexconfig.foundation.ui.core.UiMotion;
import io.github.forgestove.flexconfig.foundation.ui.core.UiOverlay.Space;
import io.github.forgestove.flexconfig.foundation.ui.core.UiPointerRouter;
import io.github.forgestove.flexconfig.foundation.ui.core.UiStyle;
import io.github.forgestove.flexconfig.foundation.ui.core.UiTheme;
import io.github.forgestove.flexconfig.foundation.ui.core.UiTween;
import io.github.forgestove.flexconfig.foundation.ui.model.CaptureTarget;
import io.github.forgestove.flexconfig.foundation.ui.model.ConfigUiModel;
import io.github.forgestove.flexconfig.foundation.ui.model.EditingSession;
import io.github.forgestove.flexconfig.foundation.ui.model.RowContext;
import io.github.forgestove.flexconfig.foundation.ui.model.SearchSession;
import io.github.forgestove.flexconfig.foundation.ui.row.ConfigRow;
import io.github.forgestove.flexconfig.foundation.ui.row.SearchEmptyRow;
import io.github.forgestove.flexconfig.foundation.ui.row.ValueRow;
import io.github.forgestove.flexconfig.foundation.ui.screen.DialogView;
import io.github.forgestove.flexconfig.foundation.ui.screen.FooterView;
import io.github.forgestove.flexconfig.foundation.ui.screen.HeaderBar;
import io.github.forgestove.flexconfig.foundation.ui.screen.HeaderBar.Info;
import io.github.forgestove.flexconfig.foundation.ui.screen.RowListView;
import io.github.forgestove.flexconfig.foundation.ui.screen.ScreenLayout;
import io.github.forgestove.flexconfig.foundation.ui.screen.ShowcaseView;
import io.github.forgestove.flexconfig.foundation.ui.screen.SidebarView;
import io.github.forgestove.flexconfig.foundation.ui.screen.ToastLayer;
import io.github.forgestove.flexconfig.foundation.ui.widget.UiButton;
import io.github.forgestove.flexconfig.foundation.ui.widget.UiButton.Style;
import io.github.forgestove.flexconfig.foundation.ui.widget.UiControl;
import io.github.forgestove.flexconfig.foundation.ui.widget.UiDropdown;
import io.github.forgestove.flexconfig.foundation.ui.widget.UiPopup;
import io.github.forgestove.flexconfig.foundation.ui.widget.UiPopupHost;
import io.github.forgestove.flexconfig.foundation.ui.widget.UiPopupMenu;
import io.github.forgestove.flexconfig.foundation.ui.widget.UiPopupMenu.Item;
import io.github.forgestove.flexconfig.foundation.ui.widget.UiTextField;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntConsumer;
public class ConfigShell implements UiView, RowContext {
	private static final int LAST_SELECTED_LIMIT = 64;
	private static final Map<FileKey, String> LAST_SELECTED = new LinkedHashMap<>();
	private final ConfigActions host;
	private final EditingSession<?> session;
	private final boolean backdropImmediate;
	private final UiContext ui;
	private final OverlayHost overlays = new OverlayHost();
	private final CloseFlow closeFlow;
	private final UiTween backdropAnim = new UiTween(0);
	private final UiTween windowAnim = new UiTween(0);
	private final UiTween riseAnim = new UiTween(UiMotion.RISE);
	private final UiFocusRing focusRing = new UiFocusRing();
	private final ToastLayer toast = new ToastLayer();
	private final UiTween pageOut = new UiTween(1);
	private final UiTween pageIn = new UiTween(1);
	private final UiPointerRouter pointer = new UiPointerRouter();
	private final UiPopupHost popups = new UiPopupHost();
	private final SearchSession search;
	private final List<LeavingRow> leaving = new ArrayList<>();
	private byte pageDirection = 1;
	private ScreenLayout layout;
	private ConfigUiModel model;
	private SidebarView sidebar;
	private ShowcaseView showcase;
	private FooterView footer;
	private RowListView contentPane;
	private UiButton doneButton;
	private HeaderBar header;
	private boolean opened;
	private List<ConfigRow> outgoingRows = List.of();
	private double outgoingScroll;
	private int modelVersion;
	private @Nullable CaptureTarget capture;
	private boolean ready;
	public ConfigShell(ConfigActions host, ConfigHandler<?> handler, boolean backdropImmediate, UiContext ui) {
		this.host = host;
		this.backdropImmediate = backdropImmediate;
		this.ui = ui;
		var dialog = new DialogView();
		overlays.add(popups).add(dialog).add(toast);
		session = new EditingSession<>(handler);
		search = new SearchSession(this, this::clearSearch);
		closeFlow = new CloseFlow(host, ui, session, dialog, () -> model, this::dismissTransients);
	}
	private void revealRows(List<ConfigRow> rows) {
		for (var i = 0; i < rows.size(); i++) {
			var stagger = Math.min(i, UiMotion.ROW_STAGGER_MAX) * UiMotion.ROW_STAGGER;
			rows.get(i).reveal(UiMotion.CONTENT_ROWS_DELAY + stagger);
		}
	}
	private static void rememberSelectedTab(FileKey key, String tabKey) {
		if (!LAST_SELECTED.containsKey(key) && LAST_SELECTED.size() >= LAST_SELECTED_LIMIT) {
			var oldest = LAST_SELECTED.keySet().iterator();
			oldest.next();
			oldest.remove();
		}
		LAST_SELECTED.put(key, tabKey);
	}
	private void selectRememberedTab() {
		var remembered = LAST_SELECTED.get(fileKey());
		if (remembered == null) return;
		var tabs = model.tabs();
		for (var i = 0; i < tabs.size(); i++)
			if (tabs.get(i).group.key().equals(remembered)) {
				model.setActive(i);
				return;
			}
	}
	private FileKey fileKey() {
		return new FileKey(session.modId(), session.fileName());
	}
	private void updateSearch(String query) {
		dropLeavingRows();
		search.setQuery(query);
		search.rebuild(model, modelVersion);
		var tab = model.activeTab();
		contentPane.setScroll(!search.filtering() && tab != null ? tab.scroll : 0);
		pageIn.start(0, 1, UiMotion.TAB_ROWS_IN);
		revealRows(search.rows());
	}
	private void rebuildSearchResults() {
		var before = search.filtering() ? List.copyOf(search.rows()) : null;
		search.rebuild(model, modelVersion);
		if (before == null || !search.filtering()) {
			dropLeavingRows();
			return;
		}
		leaveRows(before, search.rows());
	}
	private void leaveRows(List<ConfigRow> before, List<ConfigRow> after) {
		var afterSet = Collections.newSetFromMap(new IdentityHashMap<ConfigRow, Boolean>());
		afterSet.addAll(after);
		leaving.removeIf(item -> {
			var row = item.row();
			if (!afterSet.contains(row)) return false;
			row.cancelExit();
			return true;
		});
		for (var i = 0; i < before.size(); i++) {
			var row = before.get(i);
			if (row.exiting() || afterSet.contains(row)) continue;
			ConfigRow anchor = null;
			for (var j = i + 1; j < before.size() && anchor == null; j++) {
				var next = before.get(j);
				if (afterSet.contains(next)) anchor = next;
			}
			if (anchor == null && after.size() == 1 && after.get(0) instanceof SearchEmptyRow) anchor = after.get(0);
			row.onExit();
			leaving.add(new LeavingRow(row, anchor));
		}
	}
	private void dropLeavingRows() {
		for (var item : leaving) item.row().cancelExit();
		leaving.clear();
	}
	private void clearSearch() {
		search.clear();
		header.setChangedSelected(false);
		header.searchField().setValue("");
		updateSearch("");
	}
	private void toggleChanged() {
		search.setChangedOnly(!search.changedOnly());
		header.setChangedSelected(search.changedOnly());
		updateSearch(header.searchField().value());
	}
	private void openPageMenu() {
		var items = new ArrayList<Item>();
		var tab = model.activeTab();
		items.add(new Item(Translation.PAGE_RESET, tab != null && !tab.isDefaultValue(), false, this::resetPage));
		var menu = new UiPopupMenu(items, index -> items.get(index).action().run());
		menu.place(layout.panel, header.pageMenuBounds().x(), header.pageMenuBounds().bottom() + 2);
		openPopup(menu);
	}
	private void resetPage() {
		var tab = model.activeTab();
		if (tab == null) return;
		var restores = new ArrayList<Runnable>();
		for (var row : List.copyOf(tab.rows))
			if (row instanceof ValueRow valueRow && valueRow.canReset()) {
				var node = valueRow.node();
				var previous = node.copyForEditing(node.getEditingValue());
				valueRow.resetToDefault();
				restores.add(() -> node.setEditingValue(previous));
			}
		if (restores.isEmpty()) return;
		refresh();
		toast.info(
			Translation.pageResetToast(restores.size()), Translation.UNDO_TOOLTIP, () -> {
				for (var restore : restores) restore.run();
				rebuildActiveTab();
				toast.info(Translation.TOAST_UNDONE);
			}
		);
		toast.focusAction(ui.focus);
	}
	private void openRowMenu(ValueRow row, double mouseX, double mouseY) {
		var items = new ArrayList<Item>();
		items.add(new Item(row.resetLabel(), row.canReset(), false, row::resetToDefault));
		items.add(new Item(Translation.ROW_COPY, true, false, () -> host.copyToClipboard(row.valueText())));
		var menu = new UiPopupMenu(items, index -> items.get(index).action().run());
		menu.place(layout.panel, (int) mouseX, (int) mouseY);
		openPopup(menu);
	}
	private void selectTab(int index) {
		closeDropdown();
		var wasFiltering = search.filtering();
		if (index == model.activeIndex()) {
			ui.focus.clear();
			return;
		}
		var currentTab = model.activeTab();
		if (!wasFiltering) {
			pageDirection = (byte) Integer.signum(index - model.activeIndex());
			if (pageDirection == 0) pageDirection = 1;
			if (currentTab != null) {
				outgoingRows = currentTab.rows;
				outgoingScroll = contentPane.scroll();
				currentTab.scroll = contentPane.scroll();
				pageOut.start(1, 0, UiMotion.TAB_ROWS_IN);
				pageIn.start(0, 1, UiMotion.TAB_ROWS_IN);
			}
			header.searchField().setValue("");
			dropLeavingRows();
			search.clear();
			search.rebuild(model, modelVersion);
			header.setChangedSelected(false);
		}
		model.setActive(index);
		var next = model.activeTab();
		if (next == null) {
			ui.focus.clear();
			return;
		}
		rememberSelectedTab(fileKey(), next.group.key());
		if (!wasFiltering) {
			next.clampScroll(layout.content.height(), layout.content.width());
			contentPane.setScroll(next.scroll);
			revealRows(next.rows);
		}
		ui.focus.clear();
	}
	private boolean key(Key key) {
		if (closeFlow.closing()) return true;
		var keyCode = key.keyCode();
		if (overlays.keyPressed(ui, key)) return true;
		if (capture != null && capture.captureKey(keyCode)) return true;
		if (keyCode == InputConstants.KEY_ESCAPE) {
			var focused = ui.focus.current();
			if (focused instanceof UiTextField field) {
				if (field != header.searchField()) {
					field.keyPressed(ui, key);
					return true;
				}
				if (!field.value().isEmpty() || search.changedOnly()) {
					clearSearch();
					return true;
				}
				onClose();
				return true;
			}
			onClose();
			return true;
		}
		if (keyCode == InputConstants.KEY_TAB) {
			ui.setFocusVisible(true);
			ui.focus.move(host.shiftDown() ? -1 : 1);
			return true;
		}
		if (sidebar.handleKey(ui, keyCode)) return true;
		if (header.keyPressed(ui, key)) return true;
		var focused = ui.focus.current();
		if (focused instanceof UiControl control && control.navigationKey(ui, key)) return true;
		switch (keyCode) {
			case InputConstants.KEY_UP, InputConstants.KEY_DOWN, InputConstants.KEY_HOME, InputConstants.KEY_END -> {
				if (navigateRow(keyCode)) return true;
			}
			default -> {}
		}
		if (keyCode == InputConstants.KEY_PAGEUP || keyCode == InputConstants.KEY_PAGEDOWN) {
			var delta = keyCode == InputConstants.KEY_PAGEUP ? -layout.content.height() : layout.content.height();
			contentPane.scrollBy(delta);
			return true;
		}
		if (header.closeKeyPressed(ui, key)) return true;
		for (var row : activeRows()) if (row.keyPressed(ui, key)) return true;
		for (var control : footer.controls()) if (control.keyPressed(ui, key)) return true;
		if (keyCode == InputConstants.KEY_LEFT || keyCode == InputConstants.KEY_RIGHT) {
			ui.setFocusVisible(true);
			ui.focus.move(keyCode == InputConstants.KEY_LEFT ? -1 : 1);
			return true;
		}
		if (keyCode == InputConstants.KEY_BACKSPACE) {
			onClose();
			return true;
		}
		return false;
	}
	@Override
	public void init() {
		capture = null;
		pointer.clear();
		overlays.clearInput();
		popups.clear();
		dropLeavingRows();
		outgoingRows = List.of();
		ui.setDragOwner(null);
		ui.focus.clear();
		ui.setAccent(session.handler().getAccent());
		session.begin();
		if (!opened) {
			opened = true;
			if (backdropImmediate) backdropAnim.snap(1);
			else backdropAnim.start(0, 1, UiMotion.BACKDROP_IN);
			windowAnim.start(0, 1, UiMotion.ENTER);
			riseAnim.start(UiMotion.RISE, 0, UiMotion.ENTER);
		} else {
			closeFlow.resetForReopen();
			backdropAnim.snap(1);
			windowAnim.snap(1);
			riseAnim.snap(0);
		}
		layout = new ScreenLayout(ui.viewportWidth(), ui.viewportHeight(), session.handler().getMenuOptions().icon() != null);
		session.buildKeybindCategory();
		model = new ConfigUiModel(this);
		model.build(session.categories());
		modelVersion++;
		selectRememberedTab();
		doneButton = new UiButton(Translation.DONE_LABEL.copy().withStyle(UiStyle.BOLD), Style.PRIMARY, closeFlow::done);
		header = new HeaderBar(this::onClose, this::undoAll, this::openPageMenu, this::updateSearch, this::toggleChanged);
		sidebar = new SidebarView(model, this::selectTab);
		showcase = new ShowcaseView(session.handler().getMenuOptions().icon());
		sidebar.setBounds(layout.tabs);
		footer = new FooterView(doneButton);
		footer.setBounds(layout.footer);
		contentPane = new RowListView(layout.content, this::activeRows);
		contentPane.setBounds(contentPaneBounds());
		contentPane.setPitch(UiTheme.ROW_HEIGHT + UiTheme.ROW_GAP);
		search.clearQuery();
		search.rebuild(model, modelVersion);
		refresh();
		if (search.changedOnly()) updateSearch("");
		var activeTab = model.activeTab();
		revealRows(activeTab == null ? List.of() : activeTab.rows);
		ready = true;
	}
	@Override
	public void resize() {
		if (model == null) return;
		layout = new ScreenLayout(ui.viewportWidth(), ui.viewportHeight(), session.handler().getMenuOptions().icon() != null);
		sidebar.setBounds(layout.tabs);
		footer.setBounds(layout.footer);
		contentPane.setBounds(contentPaneBounds());
		contentPane.setContent(layout.content);
		var tab = model.activeTab();
		if (tab != null) {
			tab.clampScroll(layout.content.height(), layout.content.width());
			contentPane.setScroll(tab.scroll);
		}
	}
	@Override
	public void frame() {
		if (!ready) return;
		ui.onRefresh(this::refresh);
		backdropAnim.update(ui.delta);
		windowAnim.update(ui.delta);
		riseAnim.update(ui.delta);
		var painter = ui.painter;
		painter.rect(0, 0, ui.viewportWidth(), ui.viewportHeight(), UiTheme.mulAlpha(UiTheme.BACKDROP_TOP, backdropAnim.value()));
		if (closeFlow.tick(ui.delta)) return;
		if (layout == null) resize();
		var closeFactor = closeFlow.closeFactor();
		var rise = riseAnim.value() + (closeFlow.closing() ? (1F - closeFactor) * UiMotion.CLOSE_DROP : 0);
		painter.pushAlpha(windowAnim.value() * closeFactor);
		painter.pushTranslate(0, rise);
		painter.rect(layout.panel.x() + 4, layout.panel.y() + 4, layout.panel.width(), layout.panel.height(), UiTheme.SHADOW);
		painter.rect(layout.panel.x() + 2, layout.panel.y() + 2, layout.panel.width(), layout.panel.height(), UiTheme.SHADOW);
		painter.border(
			layout.panel.x() - 1,
			layout.panel.y() - 1,
			layout.panel.width() + 2,
			layout.panel.height() + 2,
			UiTheme.WINDOW_EDGE
		);
		painter.rect(layout.header.x(), layout.header.y(), layout.header.width(), layout.header.height() - 2, UiTheme.TITLEBAR);
		painter.rect(layout.header.x(), layout.header.bottom() - 2, layout.header.width(), 1, UiTheme.TITLEBAR_EDGE);
		painter.rect(layout.header.x(), layout.header.bottom() - 1, layout.header.width(), 1, UiTheme.WINDOW_EDGE);
		painter.rect(layout.sidebar, UiTheme.SIDEBAR);
		painter.rect(
			layout.sidebar.right(),
			layout.sidebar.y(),
			layout.panel.right() - layout.sidebar.right(),
			layout.sidebar.height(),
			UiTheme.PANEL
		);
		painter.rect(layout.sidebar.right(), layout.sidebar.y(), 1, layout.sidebar.height(), UiTheme.WINDOW_EDGE);
		header.render(ui, layout, headerInfo());
		showcase.render(ui, layout.showcase);
		sidebar.render(ui);
		if (search.needsRebuild(modelVersion) && ui.dragOwner() == null) rebuildSearchResults();
		var tab = model.activeTab();
		contentPane.updateContentHeight();
		pageOut.update(ui.delta);
		pageIn.update(ui.delta);
		if (!pageOut.done() && !outgoingRows.isEmpty()) renderOutgoing(ui, outgoingRows, outgoingScroll);
		ui.painter.pushAlpha(pageIn.value());
		ui.painter.pushTranslate((1F - pageIn.value()) * UiMotion.PAGE_SLIDE_IN * pageDirection, 0);
		contentPane.render(ui);
		for (var iterator = leaving.iterator(); iterator.hasNext(); ) {
			var row = iterator.next().row();
			if (!row.exited()) continue;
			row.cancelExit();
			iterator.remove();
		}
		ui.painter.popTranslate();
		ui.painter.popAlpha();
		var focusables = new ArrayList<Target>(sidebar.focusables());
		contentPane.addFocusables(focusables);
		focusables.addAll(header.focusables());
		for (var control : footer.controls()) if (control.focusable()) focusables.add(control);
		overlays.collectFocusables(focusables);
		ui.focus.setOrder(focusables);
		if (!search.filtering() && tab != null) tab.scroll = contentPane.scroll();
		footer.render(ui);
		focusRing.render(ui);
		overlays.tick(ui);
		overlays.render(ui, Space.WINDOW);
		painter.popTranslate();
		painter.popAlpha();
		overlays.render(ui, Space.SCREEN);
	}
	@Override
	public boolean input(UiInputEvent event) {
		if (!ready) {
			if (event instanceof Key key && key.keyCode() == InputConstants.KEY_ESCAPE) host.close();
			return true;
		}
		if (event instanceof MouseDown e) return mouseDown(e.x(), e.y(), e.button());
		if (event instanceof MouseUp e) return mouseUp(e.x(), e.y(), e.button());
		if (event instanceof MouseDrag e) return mouseDrag(e.x(), e.y(), e.button(), e.dragX(), e.dragY());
		if (event instanceof Scroll e) return scroll(e.x(), e.y(), e.scrollY());
		if (event instanceof Key e) return key(e);
		if (event instanceof Char e) return charType(e.codePoint());
		return false;
	}
	@Override
	public void onClose() {
		closeFlow.requestClose();
	}
	@Override
	public void onRemoved() {
		pointer.clear();
		overlays.clearInput();
		ui.setDragOwner(null);
		ui.clearTooltip();
	}
	@Override
	public void refresh() {
		if (model == null) return;
		model.refreshAll();
		if (doneButton == null) return;
		search.markDirty();
		var blockedReason = closeFlow.blockedReason();
		doneButton.tooltip(blockedReason);
		doneButton.setEnabled(blockedReason == null || !session.editable() || session.isActiveValue());
		var changed = model.changedCount();
		header.setUndo(changed, session.editable());
		header.setChanged(model.defaultChangedCount(), search.changedOnly());
	}
	@Override
	public boolean showTooltip() {
		return !closeFlow.closing();
	}
	public void reload() {
		if (model == null) return;
		closeDropdown();
		dropLeavingRows();
		outgoingRows = List.of();
		session.reload();
		model.build(session.categories());
		modelVersion++;
		search.markDirty();
		refresh();
		var tab = model.activeTab();
		if (tab != null) {
			tab.clampScroll(layout.content.height(), layout.content.width());
			contentPane.setScroll(tab.scroll);
		}
	}
	private UiBounds contentPaneBounds() {
		var content = layout.content;
		return new UiBounds(content.x(), content.y(), layout.scrollbar.right() - content.x(), content.height());
	}
	private Info headerInfo() {
		var tab = model.activeTab();
		return new Info(
			session.modId(),
			session.fileName(),
			session.restartType() != null,
			search.filtering(),
			search.count(),
			!search.filtering() && tab != null && !tab.isDefaultValue()
		);
	}
	private void renderOutgoing(UiContext ui, List<ConfigRow> rows, double scroll) {
		var y = layout.content.y() - (int) Math.round(scroll);
		var content = layout.content;
		ui.painter.pushAlpha(pageOut.value());
		ui.painter.pushTranslate(-(1F - pageOut.value()) * UiMotion.PAGE_SLIDE_OUT * pageDirection, 0);
		ui.painter.scissorOn(content);
		for (var row : rows) {
			var height = row.heightFor(content.width());
			var bounds = new UiBounds(content.x(), y, content.width(), height);
			row.setBounds(bounds);
			if (bounds.intersects(content)) row.render(ui);
			y += height;
		}
		ui.painter.scissorOff();
		ui.painter.popTranslate();
		ui.painter.popAlpha();
	}
	private boolean mouseDown(double mouseX, double mouseY, int button) {
		if (closeFlow.closing()) return true;
		ui.setFocusVisible(false);
		ui.pointer(mouseX, mouseY);
		if (overlays.mouseDown(ui, mouseX, mouseY, button)) return true;
		if (capture != null) {
			capture.captureMouse(button);
			return true;
		}
		if (button == 1) {
			closeDropdown();
			if (layout.content.contains(mouseX, mouseY)) {
				var row = contentPane.rowAt(ui, mouseY);
				if (row instanceof ValueRow valueRow && !row.exiting()) {
					openRowMenu(valueRow, mouseX, mouseY);
					return true;
				}
			}
			return false;
		}
		if (button != 0) return false;
		if (header.press(pointer, ui, mouseX, mouseY, button)) return true;
		if (pointer.press(ui, sidebar, mouseX, mouseY, button)) return true;
		for (var control : footer.controls()) if (pointer.press(ui, control, mouseX, mouseY, button)) return true;
		if (pointer.press(ui, contentPane, mouseX, mouseY, button)) return true;
		if (layout.content.contains(mouseX, mouseY)) {
			var row = contentPane.rowAt(ui, mouseY);
			if (pointer.press(ui, row, mouseX, mouseY, button)) return true;
		}
		ui.focus.clear();
		return false;
	}
	private boolean mouseUp(double mouseX, double mouseY, int button) {
		if (button != 0) return false;
		ui.pointer(mouseX, mouseY);
		if (overlays.mouseUp(ui, mouseX, mouseY, button)) return true;
		if (pointer.pressed() != null) return pointer.release(ui, mouseX, mouseY, button);
		var handled = contentPane.mouseReleased(ui, mouseX, mouseY, button);
		// 左键释放标志本次手势结束，无论控件是否消费都要清除拖拽主体，避免残留影响后续点击
		ui.setDragOwner(null);
		return handled;
	}
	private boolean mouseDrag(double mouseX, double mouseY, int button, double dragX, double dragY) {
		ui.pointer(mouseX, mouseY);
		if (overlays.capturesPointer()) return true;
		if (ui.dragOwner() instanceof UiControl control) return control.mouseDragged(ui, mouseX, mouseY, button, dragX, dragY);
		if (sidebar.mouseDragged(ui, mouseX, mouseY, button, dragX, dragY)) return true;
		return contentPane.mouseDragged(ui, mouseX, mouseY, button, dragX, dragY);
	}
	private boolean scroll(double mouseX, double mouseY, double scrollY) {
		if (overlays.scroll(ui, mouseX, mouseY, scrollY)) return true;
		if (layout.tabs.contains(mouseX, mouseY)) {
			sidebar.wheel(scrollY);
			return true;
		}
		return contentPane.mouseScrolled(ui, mouseX, mouseY, scrollY);
	}
	private boolean charType(char codePoint) {
		if (closeFlow.closing()) return true;
		if (overlays.charTyped(ui, codePoint)) return true;
		if (capture != null) return true;
		if (header.searchField().charTyped(ui, codePoint)) return true;
		for (var row : activeRows()) if (row.charTyped(ui, codePoint)) return true;
		return false;
	}
	private boolean navigateRow(int keyCode) {
		var rows = activeRows();
		var controls = new ArrayList<UiControl>();
		for (var row : rows) {
			if (!row.bounds().intersects(layout.content)) continue;
			for (var control : row.focusables()) if (control.focusable()) controls.add(control);
		}
		if (controls.isEmpty()) return false;
		var current = ui.focus.current();
		var index = current instanceof UiControl control ? controls.indexOf(control) : -1;
		int next;
		switch (keyCode) {
			case InputConstants.KEY_UP -> next = index <= 0 ? controls.size() - 1 : index - 1;
			case InputConstants.KEY_DOWN -> next = index < 0 || index >= controls.size() - 1 ? 0 : index + 1;
			case InputConstants.KEY_HOME -> next = 0;
			case InputConstants.KEY_END -> next = controls.size() - 1;
			default -> {
				return false;
			}
		}
		ui.setFocusVisible(true);
		ui.focus.set(controls.get(next));
		contentPane.ensureVisible(controls.get(next));
		return true;
	}
	private List<ConfigRow> activeRows() {
		List<ConfigRow> rows;
		if (search.filtering()) rows = search.rows();
		else {
			var tab = model.activeTab();
			rows = tab == null ? List.of() : tab.rows;
		}
		if (leaving.isEmpty()) return rows;
		var merged = new ArrayList<ConfigRow>(rows.size() + leaving.size());
		merged.addAll(rows);
		for (var item : leaving) {
			if (rows.contains(item.row())) continue;
			var index = item.anchor() == null ? -1 : merged.indexOf(item.anchor());
			merged.add(index < 0 ? merged.size() : index, item.row());
		}
		return merged;
	}
	private void dismissTransients() {
		closeDropdown();
		capture = null;
	}
	private void undoAll() {
		session.resetAll();
		rebuildActiveTab();
		for (var tab : model.tabs()) for (var row : tab.rows) if (row instanceof ValueRow valueRow) valueRow.wash();
		toast.info(Translation.TOAST_UNDONE);
	}
	public void rebuildActiveTab() {
		if (model == null) return;
		closeDropdown();
		dropLeavingRows();
		var tab = model.activeTab();
		var before = tab == null ? List.<ConfigRow>of() : List.copyOf(tab.rows);
		var oldIds = new HashSet<>();
		var expanding = new HashMap<Object, Float>();
		for (var each : model.tabs())
			for (var row : each.rows) {
				var id = row.stableKey();
				if (id == null) continue;
				oldIds.add(id);
				if (row.heightScale() < 1) expanding.put(id, row.heightScale());
			}
		model.rebuildAll();
		modelVersion++;
		var after = tab == null ? List.<ConfigRow>of() : List.copyOf(tab.rows);
		if (search.filtering()) dropLeavingRows();
		else leaveRows(before, after);
		for (var each : model.tabs())
			for (var row : each.rows) {
				var id = row.stableKey();
				if (id == null) continue;
				if (!oldIds.contains(id)) row.onEnter();
				else {
					var scale = expanding.get(id);
					if (scale != null) row.expandFrom(scale);
				}
			}
		if (tab != null && !search.filtering()) {
			tab.clampScroll(layout.content.height(), layout.content.width());
			contentPane.setScroll(tab.scroll);
		}
		refresh();
	}
	@Override
	public ConfigHandler<?> handler() {
		return session.handler();
	}
	@Override
	public ConfigSchema schema() {
		return session.schema();
	}
	@Override
	public ConfigValue value(String key) {
		return session.value(key);
	}
	@Override
	public Object config() {
		return session.config();
	}
	@Override
	public String modId() {
		return session.modId();
	}
	@Override
	public boolean editable() {
		return session.editable();
	}
	@Override
	public boolean lockable() {
		return session.lockable();
	}
	@Override
	public boolean supportsTriggerKeybinds() {
		return session.supportsTriggerKeybinds();
	}
	@Override
	public void rebuildTab() {
		rebuildActiveTab();
	}
	@Override
	public void beginCapture(CaptureTarget target) {
		closeDropdown();
		capture = target;
		ui.focus.clear();
	}
	@Override
	public void endCapture(CaptureTarget target) {
		if (capture == target) capture = null;
	}
	@Override
	public void openColorPicker(int color, boolean alpha, IntConsumer onSelected) {
		host.openColorPicker(color, alpha, onSelected);
	}
	@Override
	public void openDropdown(UiDropdown dropdown) {
		if (popups.openDropdown() == dropdown) {
			closeDropdown();
			return;
		}
		popups.open(dropdown, layout.content);
		ui.focus.set(dropdown.filterField());
	}
	@Override
	public void closeDropdown() {
		popups.close();
	}
	private void openPopup(UiPopup popup) {
		popups.open(popup);
	}
	private record LeavingRow(ConfigRow row, ConfigRow anchor) {}
}
