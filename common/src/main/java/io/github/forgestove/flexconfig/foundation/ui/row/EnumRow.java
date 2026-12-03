package io.github.forgestove.flexconfig.foundation.ui.row;
import io.github.forgestove.flexconfig.api.ConfigTranslationKeys;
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
import io.github.forgestove.flexconfig.foundation.ui.widget.UiDropdown;
import io.github.forgestove.flexconfig.foundation.ui.widget.UiDropdown.Option;
import io.github.forgestove.flexconfig.foundation.ui.widget.UiSegmented;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
public class EnumRow extends ValueRow implements KeybindConflictAware, TriggerKeybindAware {
	private static final int TRIGGER_WIDTH = 96;
	private final TriggerKeybindSupport keybind;
	private final UiButton trigger;
	private final @Nullable UiSegmented segmented;
	private final Object[] constants;
	private KeybindState keyState = KeybindState.BOUND;
	private List<UiText> conflictUsages = List.of();
	public EnumRow(RowContext ctx, ValueConfigNode node) {
		super(ctx, node);
		constants = node.getValueType().getEnumConstants();
		keybind = new TriggerKeybindSupport(node, ctx);
		var options = new ArrayList<Option>();
		var labels = new ArrayList<UiText>();
		for (var constant : constants) {
			var component = label((Enum<?>) constant);
			options.add(new Option(constant, component));
			labels.add(component);
		}
		trigger = new UiButton(UiText.empty(), Style.KEYBIND, keybind::beginCapture);
		if (constants.length <= 4) {
			segmented = new UiSegmented(labels, () -> ((Enum<?>) value()).ordinal(), index -> setValue(constants[index]));
			actionBar.add(segmented, Mth.clamp(constants.length * 50, 64, 150)).add(trigger, TRIGGER_WIDTH);
		} else {
			segmented = null;
			var dropdown = new UiDropdown(options, this::value, this::setValue, ctx::openDropdown, ctx::closeDropdown);
			actionBar.add(dropdown, dropdownWidth(options)).add(trigger, TRIGGER_WIDTH);
		}
		keybind.register(() -> {
			var next = nextValue();
			if (next == null) return;
			writeValue(next);
			ClientTriggerActions.feedbackEnum(ctx.modId(), node, next);
		});
	}
	/** 默认与按键按钮同宽，选项文字更长时按最长项加左右留白放宽。 */
	private static int dropdownWidth(List<Option> options) {
		var widest = 0;
		for (var option : options) widest = Math.max(widest, option.label().width());
		return Math.max(TRIGGER_WIDTH, widest + 20);
	}
	private static UiText conflictTooltip(List<UiText> usages) {
		var used = UiText.empty();
		for (var i = 0; i < usages.size(); i++) {
			if (i > 0) used = used.append(", ");
			used = used.append(usages.get(i));
		}
		return UiText.translatable("controls.keybinds.duplicateKeybinds", used);
	}
	private UiText label(Enum<?> value) {
		return UiText.translatable(ConfigTranslationKeys.enumValue(ctx.modId(), value));
	}
	private @Nullable Enum<?> nextValue() {
		// 触发器读取生效值，避免继续使用界面里已放弃的编辑缓存
		if (!(node.getTriggerValue(ctx.config()) instanceof Enum<?> current) || constants.length == 0) return null;
		return (Enum<?>) constants[(current.ordinal() + 1) % constants.length];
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
		if (segmented != null) segmented.show(((Enum<?>) value()).ordinal(), true);
		trigger.setEnabled(!state.readOnly);
		trigger.setLabel(keybind.current().getDisplayName());
		trigger.setActive(keybind.capturing());
		if (keyState == KeybindState.CONFLICT && !conflictUsages.isEmpty()) trigger.tooltip(conflictTooltip(conflictUsages));
		else trigger.tooltip(null);
		if (keybind.changed() && !state.readOnly) state.changed = true;
	}
}
