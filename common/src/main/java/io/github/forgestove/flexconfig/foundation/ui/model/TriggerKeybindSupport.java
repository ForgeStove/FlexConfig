package io.github.forgestove.flexconfig.foundation.ui.model;
import com.mojang.blaze3d.platform.InputConstants;
import io.github.forgestove.flexconfig.foundation.tree.TriggerBinding;
import io.github.forgestove.flexconfig.foundation.tree.ValueConfigNode;
import io.github.forgestove.flexconfig.foundation.ui.factory.EntryKeybind;
import io.github.forgestove.flexconfig.foundation.ui.factory.Keybinds;
import org.jetbrains.annotations.Nullable;
public class TriggerKeybindSupport implements CaptureTarget {
	private final TriggerBinding binding;
	private final RowContext ctx;
	private boolean capturing;
	public TriggerKeybindSupport(ValueConfigNode node, RowContext ctx) {
		binding = node.triggerBinding();
		this.ctx = ctx;
	}
	public boolean capturing() {
		return capturing;
	}
	public void beginCapture() {
		capturing = true;
		ctx.beginCapture(this);
		ctx.refresh();
	}
	private void finishCapture() {
		capturing = false;
		ctx.endCapture(this);
		ctx.refresh();
	}
	public EntryKeybind current() {
		var serialized = binding.serialized();
		return serialized != null ? EntryKeybind.deserialize(serialized) : EntryKeybind.UNBOUND;
	}
	public @Nullable String serialized() {
		return binding.serialized();
	}
	public boolean changed() {
		return binding.changed();
	}
	@Override
	public boolean captureKey(int keyCode) {
		if (!capturing) return false;
		if (Keybinds.support().isModifier(keyCode)) return true;
		if (keyCode == InputConstants.KEY_ESCAPE) binding.set(null);
		else binding.set(Keybinds.support().captureKey(keyCode).serialize());
		finishCapture();
		return true;
	}
	@Override
	public void captureMouse(int button) {
		if (!capturing) return;
		binding.set(Keybinds.support().captureMouse(button).serialize());
		finishCapture();
	}
	public void resetToDefault() {
		binding.set(null);
	}
	public void resetToActive() {
		binding.restoreSession();
	}
}
