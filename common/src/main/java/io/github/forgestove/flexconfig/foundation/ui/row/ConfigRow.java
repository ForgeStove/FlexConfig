package io.github.forgestove.flexconfig.foundation.ui.row;
import io.github.forgestove.flexconfig.foundation.ui.UiInputEvent.Key;
import io.github.forgestove.flexconfig.foundation.ui.core.UiBounds;
import io.github.forgestove.flexconfig.foundation.ui.core.UiContext;
import io.github.forgestove.flexconfig.foundation.ui.core.UiMotion;
import io.github.forgestove.flexconfig.foundation.ui.core.UiPointerTarget;
import io.github.forgestove.flexconfig.foundation.ui.core.UiTheme;
import io.github.forgestove.flexconfig.foundation.ui.core.UiTween;
import io.github.forgestove.flexconfig.foundation.ui.model.ConfigStatus;
import io.github.forgestove.flexconfig.foundation.ui.model.RowContext;
import io.github.forgestove.flexconfig.foundation.ui.widget.UiControl;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
public abstract class ConfigRow implements UiPointerTarget, ConfigStatus {
	protected final RowContext ctx;
	private final UiTween reveal = new UiTween(1);
	private final UiTween heightAnim = new UiTween(1);
	protected int depth;
	private UiBounds bounds = UiBounds.EMPTY;
	private @Nullable Object stableKey;
	private boolean exiting;
	protected ConfigRow(RowContext ctx) {
		this.ctx = ctx;
	}
	public @Nullable String configPath() {
		return null;
	}
	public @Nullable Object identity() {
		return configPath();
	}
	public @Nullable Object stableKey() {
		return stableKey != null ? stableKey : identity();
	}
	public void stableKey(Object stableKey) {
		this.stableKey = stableKey;
	}
	public void rebind(ConfigRow fresh) {}
	public void reveal(float delayMs) {
		reveal.start(0, 1, UiMotion.CONTENT_ROWS_IN.durationMs(), UiMotion.CONTENT_ROWS_IN.easing(), delayMs);
	}
	public void updateReveal(float delta) {
		reveal.update(delta);
		heightAnim.update(delta);
	}
	public float revealValue() {
		return reveal.value();
	}
	public void onEnter() {}
	public void onExit() {}
	public boolean exited() {
		return true;
	}
	protected boolean heightSettled() {
		return heightAnim.target() == 0 && heightAnim.done();
	}
	public void expand() {
		expandFrom(0);
	}
	public void expandFrom(float value) {
		heightAnim.start(value, 1, UiMotion.CONTENT_ROWS_IN);
	}
	public void collapse() {
		exiting = true;
		heightAnim.start(1, 0, UiMotion.CONTENT_ROWS_IN);
	}
	/** 行只是暂时离开筛选结果、仍属于配置树时，退出动画结束后恢复正常高度。 */
	public void cancelExit() {
		exiting = false;
		heightAnim.snap(1);
	}
	public boolean exiting() {
		return exiting;
	}
	public float heightScale() {
		return heightAnim.value();
	}
	public int displayHeight(int width) {
		return Math.max(0, Math.round(heightFor(width) * heightAnim.value()));
	}
	public int depth() {
		return depth;
	}
	public void setDepth(int depth) {
		this.depth = depth;
	}
	public UiBounds bounds() {
		return bounds;
	}
	public void setBounds(UiBounds bounds) {
		this.bounds = bounds;
	}
	public int height() {
		return UiTheme.ROW_HEIGHT + UiTheme.ROW_GAP;
	}
	public int heightFor(int width) {
		return height();
	}
	public boolean hovered(UiContext ui) {
		return bounds.contains(ui.mouseX, ui.mouseY);
	}
	public void prepare(UiContext ui) {}
	public void layout() {}
	public abstract void render(UiContext ui);
	public List<UiControl> controls() {
		return List.of();
	}
	public List<UiControl> focusables() {
		var controls = new ArrayList<>(controls());
		controls.sort(Comparator.comparingInt((UiControl control) -> control.focusBounds().y()).thenComparingInt(control -> control.focusBounds().x()));
		return controls;
	}
	@Override
	public boolean mouseClicked(UiContext ui, double mouseX, double mouseY, int button) {
		if (exiting) return false;
		for (var control : controls())
			if (control.mouseClicked(ui, mouseX, mouseY, button)) {
				control.markPressed();
				return true;
			}
		return false;
	}
	@Override
	public boolean mouseReleased(UiContext ui, double mouseX, double mouseY, int button) {
		if (exiting) return false;
		for (var control : controls()) if (control.mouseReleased(ui, mouseX, mouseY, button)) return true;
		return false;
	}
	public boolean keyPressed(UiContext ui, Key key) {
		if (exiting) return false;
		for (var control : controls()) if (control.keyPressed(ui, key)) return true;
		return false;
	}
	public boolean charTyped(UiContext ui, char codePoint) {
		if (exiting) return false;
		for (var control : controls()) if (control.charTyped(ui, codePoint)) return true;
		return false;
	}
	public void refresh() {}
	@Override
	public boolean hasError() {
		return false;
	}
	@Override
	public boolean isChanged() {
		return false;
	}
	@Override
	public boolean isDefaultValue() {
		return true;
	}
}
