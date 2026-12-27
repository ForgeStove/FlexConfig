package io.github.forgestove.flexconfig.foundation.ui.model;
import io.github.forgestove.flexconfig.foundation.client.ClientLockManager;
import io.github.forgestove.flexconfig.foundation.client.ClientUtil;
import io.github.forgestove.flexconfig.foundation.schema.ConfigValue;
import io.github.forgestove.flexconfig.foundation.ui.core.UiText;
import net.minecraft.server.permissions.Permissions;
import org.jspecify.annotations.Nullable;
public class ValueRowState {
	public @Nullable UiText validationError;
	public boolean changed, defaultValue = true, locked, readOnly, hasPendingLock, canLock, showLock;
	public void refresh(ConfigValue node, RowContext ctx) {
		locked = node.effectiveLocked();
		readOnly = locked || !ctx.editable();
		hasPendingLock = node.hasPendingLock();
		var error = node.validate();
		validationError = error == null ? null : UiText.from(error);
		changed = hasPendingLock || !readOnly && !node.isActiveValue();
		defaultValue = node.isDefaultValue();
		canLock = ClientUtil.mc.player != null && ClientUtil.mc.player.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER);
		showLock = shouldShowLockButton(node, ctx);
	}
	private boolean shouldShowLockButton(ConfigValue node, RowContext ctx) {
		if (!ctx.lockable() || !node.isLockOwner()) return false;
		if (ClientUtil.mc.player == null) return false;
		if (ClientUtil.mc.isSingleplayer()) return false;
		return ClientLockManager.hasReceivedSync();
	}
}
