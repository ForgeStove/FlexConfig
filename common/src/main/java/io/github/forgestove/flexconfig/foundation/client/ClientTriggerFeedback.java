package io.github.forgestove.flexconfig.foundation.client;
import io.github.forgestove.flexconfig.api.ConfigTranslationKeys;
import io.github.forgestove.flexconfig.foundation.keybind.TriggerFeedback;
import io.github.forgestove.flexconfig.foundation.schema.Option;
import io.github.forgestove.flexconfig.foundation.ui.core.UiStyle;
import io.github.forgestove.flexconfig.foundation.ui.core.UiText;
public class ClientTriggerFeedback implements TriggerFeedback {
	@Override
	public void show(Option option, Object value, String modId) {
		var player = ClientUtil.mc.player;
		if (player == null) return;
		var title = UiText.from(option.title()).withStyle(UiStyle.WHITE);
		UiText label;
		if (value instanceof Boolean bool)
			label = (bool ? Translation.ON_LABEL : Translation.OFF_LABEL).copy().withStyle(bool ? UiStyle.GREEN : UiStyle.RED);
		else if (value instanceof Enum<?> constant)
			label = UiText.translatable(ConfigTranslationKeys.enumValue(modId, constant)).withStyle(UiStyle.BOLD);
		else return;
		player.displayClientMessage(Translation.toComponent(title.append(": ").append(label)), true);
	}
}
