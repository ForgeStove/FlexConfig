package io.github.forgestove.flexconfig.foundation.ui.row;
import io.github.forgestove.flexconfig.foundation.client.ClientTriggerActions;
import io.github.forgestove.flexconfig.foundation.tree.ValueConfigNode;
import io.github.forgestove.flexconfig.foundation.ui.core.UiText;
import io.github.forgestove.flexconfig.foundation.ui.factory.EntryKeybind;
import io.github.forgestove.flexconfig.foundation.ui.factory.KeybindState;
import io.github.forgestove.flexconfig.foundation.ui.model.KeybindConflictAware;
import io.github.forgestove.flexconfig.foundation.ui.model.RowContext;
import io.github.forgestove.flexconfig.foundation.ui.model.TriggerKeybindAware;
import io.github.forgestove.flexconfig.foundation.ui.model.TriggerKeybindSupport;
import io.github.forgestove.flexconfig.foundation.ui.widget.UiButton;
import io.github.forgestove.flexconfig.foundation.ui.widget.UiButton.Style;
import io.github.forgestove.flexconfig.foundation.ui.widget.UiToggle;

import java.util.List;
public class BooleanRow extends ValueRow implements KeybindConflictAware, TriggerKeybindAware {
	private final TriggerKeybindSupport keybind;
	private final UiButton trigger;
	private KeybindState keyState = KeybindState.BOUND;
	private List<UiText> conflictUsages = List.of();
	public BooleanRow(RowContext ctx, ValueConfigNode node) {
		super(ctx, node);
		keybind = new TriggerKeybindSupport(node, ctx);
		trigger = new UiButton(UiText.empty(), Style.KEYBIND, keybind::beginCapture);
		var toggle = new UiToggle(this::booleanValue, this::setValue);
		actionBar.add(toggle, 34).add(trigger, 96);
		keybind.register(() -> {
			// 触发器读取生效值，避免继续使用界面里已放弃的编辑缓存
			var next = !Boolean.TRUE.equals(node.getTriggerValue(ctx.config()));
			writeValue(next);
			ClientTriggerActions.feedbackBoolean(node, next);
		});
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
		return keybind.serialized() != null;
	}
	@Override
	public EntryKeybind keybind() {
		return keybind.current();
	}
	@Override
	public UiText displayTitle() {
		return node.getTitle();
	}
	@Override
	public void applyConflict(KeybindState state, List<UiText> usages) {
		keyState = state;
		conflictUsages = usages;
	}
	@Override
	public void resetToDefault() {
		keybind.resetToDefault();
		super.resetToDefault();
	}
	@Override
	public void resetToActive() {
		keybind.resetToActive();
		super.resetToActive();
	}
	@Override
	public void refresh() {
		super.refresh();
		trigger.setEnabled(!state.readOnly);
		trigger.setLabel(keybind.current().getDisplayName());
		trigger.setActive(keybind.capturing());
		if (keyState == KeybindState.CONFLICT && !conflictUsages.isEmpty()) trigger.tooltip(conflictTooltip(conflictUsages));
		else trigger.tooltip(null);
		if (keybind.changed() && !state.readOnly) state.changed = true;
	}
}
