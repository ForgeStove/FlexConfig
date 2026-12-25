package io.github.forgestove.flexconfig.foundation.ui.row;
import com.mojang.blaze3d.platform.InputConstants;
import io.github.forgestove.flexconfig.foundation.keybind.EntryKeybind;
import io.github.forgestove.flexconfig.foundation.schema.ConfigValue;
import io.github.forgestove.flexconfig.foundation.ui.core.UiText;
import io.github.forgestove.flexconfig.foundation.ui.core.UiTheme;
import io.github.forgestove.flexconfig.foundation.ui.factory.KeybindState;
import io.github.forgestove.flexconfig.foundation.client.MinecraftKeybinds;
import io.github.forgestove.flexconfig.foundation.ui.model.CaptureTarget;
import io.github.forgestove.flexconfig.foundation.ui.model.KeybindConflictAware;
import io.github.forgestove.flexconfig.foundation.ui.model.RowContext;
import io.github.forgestove.flexconfig.foundation.ui.widget.UiButton;
import io.github.forgestove.flexconfig.foundation.ui.widget.UiButton.Style;

import java.util.List;
public class KeybindRow extends ValueRow implements CaptureTarget, KeybindConflictAware {
	private final UiButton button;
	private boolean capturing;
	private KeybindState keyState = KeybindState.BOUND;
	private List<UiText> conflicts = List.of();
	public KeybindRow(RowContext ctx, ConfigValue node) {
		super(ctx, node);
		button = new UiButton(UiText.empty(), Style.KEYBIND, this::beginCapture);
		actionBar.add(button, UiTheme.CONTROL_WIDTH);
	}
	private Object key() {
		return value();
	}
	private void beginCapture() {
		capturing = true;
		ctx.beginCapture(this);
		ctx.refresh();
	}
	@Override
	public boolean captureKey(int keyCode) {
		if (!capturing) return false;
		if (keyCode == InputConstants.KEY_ESCAPE) writeValue(MinecraftKeybinds.INSTANCE.unboundRawKey());
		else writeValue(MinecraftKeybinds.INSTANCE.rawKey(MinecraftKeybinds.INSTANCE.captureKey(keyCode)));
		finish();
		return true;
	}
	@Override
	public void captureMouse(int button) {
		if (!capturing) return;
		writeValue(MinecraftKeybinds.INSTANCE.rawKey(MinecraftKeybinds.INSTANCE.captureMouse(button)));
		finish();
	}
	private void finish() {
		capturing = false;
		ctx.endCapture(this);
		ctx.refresh();
	}
	@Override
	protected boolean allowLock() {
		return false;
	}
	@Override
	public void refresh() {
		super.refresh();
		button.setEnabled(!state.readOnly);
		button.setLabel(displayName());
		button.setActive(capturing);
		if (keyState == KeybindState.CONFLICT && !conflicts.isEmpty()) {
			var used = UiText.empty();
			for (var i = 0; i < conflicts.size(); i++) {
				if (i > 0) used = used.append(", ");
				used = used.append(conflicts.get(i));
			}
			button.tooltip(UiText.translatable("controls.keybinds.duplicateKeybinds", used));
		} else button.tooltip(null);
	}
	private UiText displayName() {
		var name = MinecraftKeybinds.INSTANCE.displayValue(key());
		return name != null ? name : UiText.literal(String.valueOf(key()));
	}
	@Override
	public EntryKeybind keybind() {
		return MinecraftKeybinds.INSTANCE.fromRaw(key());
	}
	@Override
	public UiText displayTitle() {
		return UiText.from(node.getTitle());
	}
	@Override
	public void applyConflict(KeybindState state, List<UiText> usages) {
		keyState = state;
		conflicts = usages;
	}
}
