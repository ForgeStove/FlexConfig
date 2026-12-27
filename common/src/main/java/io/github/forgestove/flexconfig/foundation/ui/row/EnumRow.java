package io.github.forgestove.flexconfig.foundation.ui.row;
import io.github.forgestove.flexconfig.api.ConfigTranslationKeys;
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
import io.github.forgestove.flexconfig.foundation.ui.widget.UiDropdown;
import io.github.forgestove.flexconfig.foundation.ui.widget.UiDropdown.Option;
import io.github.forgestove.flexconfig.foundation.ui.widget.UiSegmented;
import net.minecraft.util.Mth;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
public class EnumRow extends ValueRow implements KeybindConflictAware, TriggerKeybindAware {
	private static final int TRIGGER_WIDTH = 96;
	private final @Nullable TriggerKeybindSupport keybind;
	private final @Nullable UiButton trigger;
	private final @Nullable UiSegmented segmented;
	private final Object[] constants;
	private KeybindState keyState = KeybindState.BOUND;
	private List<UiText> conflictUsages = List.of();
	public EnumRow(RowContext ctx, ConfigValue node) {
		super(ctx, node);
		constants = node.getValueType().getEnumConstants();
		if (ctx.supportsTriggerKeybinds()) {
			keybind = new TriggerKeybindSupport(node, ctx);
			trigger = new UiButton(UiText.empty(), Style.KEYBIND, keybind::beginCapture);
		} else {
			keybind = null;
			trigger = null;
		}
		var options = new ArrayList<Option>();
		var labels = new ArrayList<UiText>();
		for (var constant : constants) {
			var component = label((Enum<?>) constant);
			options.add(new Option(constant, component));
			labels.add(component);
		}
		if (constants.length <= 4) {
			segmented = new UiSegmented(labels, () -> ((Enum<?>) value()).ordinal(), index -> setValue(constants[index]));
			actionBar.add(segmented, Mth.clamp(constants.length * 50, 64, 150));
		} else {
			segmented = null;
			var dropdown = new UiDropdown(options, this::value, this::setValue, ctx::openDropdown, ctx::closeDropdown);
			actionBar.add(dropdown, dropdownWidth(options));
		}
		if (trigger != null) actionBar.add(trigger, TRIGGER_WIDTH);
	}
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
		if (segmented != null) segmented.show(((Enum<?>) value()).ordinal(), true);
		if (keybind == null || trigger == null) return;
		trigger.setEnabled(!state.readOnly);
		trigger.setLabel(MinecraftKeybinds.INSTANCE.displayName(keybind.current()));
		trigger.setActive(keybind.capturing());
		if (keyState == KeybindState.CONFLICT && !conflictUsages.isEmpty()) trigger.tooltip(conflictTooltip(conflictUsages));
		else trigger.tooltip(null);
		if (keybind.changed() && !state.readOnly) state.changed = true;
	}
}
