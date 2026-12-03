package io.github.forgestove.flexconfig.foundation.client;
import io.github.forgestove.flexconfig.api.ConfigTranslationKeys;
import io.github.forgestove.flexconfig.api.ConfigType;
import io.github.forgestove.flexconfig.api.FileKey;
import io.github.forgestove.flexconfig.api.registration.ConfigHandler;
import io.github.forgestove.flexconfig.foundation.tree.ValueConfigNode;
import io.github.forgestove.flexconfig.foundation.ui.core.UiStyle;
import io.github.forgestove.flexconfig.foundation.ui.core.UiText;
import io.github.forgestove.flexconfig.foundation.ui.factory.Keybinds;
import org.jetbrains.annotations.Nullable;
/** 不依赖配置界面的触发器动作，用于重启后按路径重建快捷键行为。 */
public class ClientTriggerActions {
	private ClientTriggerActions() {}
	public static @Nullable Runnable create(ConfigHandler<?, ?> handler, ValueConfigNode node) {
		var type = node.getValueType();
		if (type == Boolean.class) return () -> {
			if (!canTrigger(handler, node)) return;
			var config = handler.getConfig();
			var next = !Boolean.TRUE.equals(node.getTriggerValue(config));
			apply(handler, node, next);
			feedbackBoolean(node, next);
		};
		if (type.isEnum()) return () -> {
			if (!canTrigger(handler, node)) return;
			var config = handler.getConfig();
			var current = node.getTriggerValue(config);
			var constants = type.getEnumConstants();
			if (!(current instanceof Enum<?> value) || constants.length == 0) return;
			var next = (Enum<?>) constants[(value.ordinal() + 1) % constants.length];
			apply(handler, node, next);
			feedbackEnum(handler.getModId(), node, next);
		};
		return null;
	}
	/** 快捷键是否允许修改该配置：多人服务端配置与已锁定（或待锁定）的选项不响应。 */
	public static boolean canTrigger(ConfigHandler<?, ?> handler, ValueConfigNode node) {
		if (handler.getType() == ConfigType.SERVER && !Keybinds.support().singleplayerServer()) return false;
		var file = new FileKey(handler.getModId(), handler.getFileName());
		var pending = ClientLockManager.getPendingLock(file, node.getLockPath());
		if (pending != null) return !pending;
		return !ClientLockManager.isLocked(file, node.getLockPath());
	}
	private static void apply(ConfigHandler<?, ?> handler, ValueConfigNode node, Object next) {
		var config = handler.getConfig();
		node.setEditingValue(next);
		node.writeEditingToConfig(config);
		handler.cast().save(config);
	}
	public static void feedbackBoolean(ValueConfigNode node, boolean value) {
		var player = ClientUtil.mc.player;
		if (player == null) return;
		var title = node.getTitle().withStyle(UiStyle.WHITE);
		var label = (value ? Translation.ON_LABEL : Translation.OFF_LABEL).copy().withStyle(value ? UiStyle.GREEN : UiStyle.RED);
		player.displayClientMessage(Translation.toComponent(title.append(": ").append(label)), true);
	}
	public static void feedbackEnum(String modId, ValueConfigNode node, Enum<?> value) {
		var player = ClientUtil.mc.player;
		if (player == null) return;
		var title = node.getTitle().withStyle(UiStyle.WHITE);
		var valueText = UiText.translatable(ConfigTranslationKeys.enumValue(modId, value))
			.copy()
			.withStyle(UiStyle.UNDERLINE)
			.withStyle(UiStyle.BOLD);
		player.displayClientMessage(Translation.toComponent(title.append(": ").append(valueText)), true);
	}
}
