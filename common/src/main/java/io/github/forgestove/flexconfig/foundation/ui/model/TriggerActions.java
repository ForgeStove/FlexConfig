package io.github.forgestove.flexconfig.foundation.ui.model;
import io.github.forgestove.flexconfig.api.ConfigTranslationKeys;
import io.github.forgestove.flexconfig.api.registration.ConfigHandler;
import io.github.forgestove.flexconfig.foundation.client.ClientUtil;
import io.github.forgestove.flexconfig.foundation.client.Translation;
import io.github.forgestove.flexconfig.foundation.tree.ValueConfigNode;
import io.github.forgestove.flexconfig.foundation.ui.core.UiStyle;
import io.github.forgestove.flexconfig.foundation.ui.core.UiText;
import org.jetbrains.annotations.Nullable;
public class TriggerActions {
	public static @Nullable Runnable create(ValueConfigNode node, ConfigHandler<?, ?> handler) {
		return supports(node) ? () -> toggle(node, handler) : null;
	}
	public static boolean supports(ValueConfigNode node) {
		return node.getValueType() == Boolean.class || node.getValueType().isEnum();
	}
	public static void toggle(ValueConfigNode node, ConfigHandler<?, ?> handler) {
		if (!handler.isEditable()) return;
		var typed = handler.cast();
		var config = typed.getConfig();
		var next = nextValue(node, config);
		if (next == null) return;
		node.setEditingValue(next);
		node.writeEditingToConfig(config);
		typed.save(config);
		feedback(node, next, typed.getModId());
	}
	private static @Nullable Object nextValue(ValueConfigNode node, Object config) {
		var type = node.getValueType();
		var current = node.getActiveValue(config);
		if (type == Boolean.class) return !Boolean.TRUE.equals(current);
		var constants = type.getEnumConstants();
		if (constants == null || constants.length == 0) return null;
		var ordinal = current instanceof Enum<?> value ? value.ordinal() : -1;
		return constants[(ordinal + 1) % constants.length];
	}
	private static void feedback(ValueConfigNode node, Object value, String modId) {
		var player = ClientUtil.mc.player;
		if (player == null) return;
		var title = node.getTitle().withStyle(UiStyle.WHITE);
		UiText label;
		if (value instanceof Boolean bool)
			label = (bool ? Translation.ON_LABEL : Translation.OFF_LABEL).copy().withStyle(bool ? UiStyle.GREEN : UiStyle.RED);
		else if (value instanceof Enum<?> constant)
			label = UiText.translatable(ConfigTranslationKeys.enumValue(modId, constant))
				.withStyle(UiStyle.BOLD);
		else return;
		player.displayClientMessage(Translation.toComponent(title.append(": ").append(label)), true);
	}
}
