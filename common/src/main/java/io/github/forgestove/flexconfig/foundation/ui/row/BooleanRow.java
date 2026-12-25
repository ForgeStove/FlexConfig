package io.github.forgestove.flexconfig.foundation.ui.row;
import io.github.forgestove.flexconfig.foundation.keybind.EntryKeybind;
import io.github.forgestove.flexconfig.foundation.schema.ConfigValue;
import io.github.forgestove.flexconfig.foundation.ui.core.UiText;
import io.github.forgestove.flexconfig.foundation.ui.factory.KeybindState;
import io.github.forgestove.flexconfig.foundation.client.MinecraftKeybinds;
import io.github.forgestove.flexconfig.foundation.ui.model.KeybindConflictAware;
import io.github.forgestove.flexconfig.foundation.ui.model.RowContext;
import io.github.forgestove.flexconfig.foundation.ui.model.TriggerKeybindAware;
import io.github.forgestove.flexconfig.foundation.ui.model.TriggerKeybindSupport;
import io.github.forgestove.flexconfig.foundation.ui.widget.UiButton;
import io.github.forgestove.flexconfig.foundation.ui.widget.UiButton.Style;
import io.github.forgestove.flexconfig.foundation.ui.widget.UiToggle;
import org.jspecify.annotations.Nullable;

import java.util.List;
public class BooleanRow extends ValueRow implements KeybindConflictAware, TriggerKeybindAware {
	private final @Nullable TriggerKeybindSupport keybind;
	private final @Nullable UiButton trigger;
	private KeybindState keyState = KeybindState.BOUND;
	private List<UiText> conflictUsages = List.of();
	public BooleanRow(RowContext ctx, ConfigValue node) {
		super(ctx, node);
		if (ctx.supportsTriggerKeybinds()) {
			keybind = new TriggerKeybindSupport(node, ctx);
			trigger = new UiButton(UiText.empty(), Style.KEYBIND, keybind::beginCapture);
		} else {
			keybind = null;
			trigger = null;
		}
		var toggle = new UiToggle(this::booleanValue, this::setValue);
		actionBar.add(toggle, 34);
		if (trigger != null) actionBar.add(trigger, 96);
	}
	private static UiText conflictTooltip(List<UiText> usages) {
		var used = UiText.empty();
		for (var i = 0; i < usages.size(); i++) {
			if (i > 0) used = used.append(", ");
			used = used.append(usages.get(i));
		}
		return UiText.translatable("controls.keybinds.duplicateKeybinds", used);
	}
	private boolean booleanValue() {
		return Boolean.TRUE.equals(value());
	}
	@Override
	public boolean hasTriggerKeybind() {
		return keybind != null && keybind.serialized() != null;
	}
	@Override
	public EntryKeybind keybind() {
		return keybind == null ? EntryKeybind.UNBOUND : keybind.current();
	}
	@Override
	public UiText displayTitle() {
		return UiText.from(node.getTitle());
	}
	@Override
	public void applyConflict(KeybindState state, List<UiText> usages) {
		if (keybind == null) return;
		keyState = state;
		conflictUsages = usages;
	}
	@Override
	public void resetToDefault() {
		if (keybind != null) keybind.resetToDefault();
		super.resetToDefault();
	}
	@Override
	public void resetToActive() {
		if (keybind != null) keybind.resetToActive();
		super.resetToActive();
	}
	@Override
	public void refresh() {
		super.refresh();
		if (keybind == null || trigger == null) return;
		trigger.setEnabled(!state.readOnly);
		trigger.setLabel(MinecraftKeybinds.INSTANCE.displayName(keybind.current()));
		trigger.setActive(keybind.capturing());
		if (keyState == KeybindState.CONFLICT && !conflictUsages.isEmpty()) trigger.tooltip(conflictTooltip(conflictUsages));
		else trigger.tooltip(null);
		if (keybind.changed() && !state.readOnly) state.changed = true;
	}
}
