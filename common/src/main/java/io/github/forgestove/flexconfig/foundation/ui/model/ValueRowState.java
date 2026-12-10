package io.github.forgestove.flexconfig.foundation.ui.model;
import io.github.forgestove.flexconfig.foundation.client.ClientLockManager;
import io.github.forgestove.flexconfig.foundation.client.ClientUtil;
import io.github.forgestove.flexconfig.foundation.tree.ValueConfigNode;
import io.github.forgestove.flexconfig.foundation.ui.core.UiText;
import org.jetbrains.annotations.Nullable;
public class ValueRowState {
	public @Nullable UiText validationError;
	public boolean changed, defaultValue = true, locked, readOnly, hasPendingLock, canLock, showLock;
	public void refresh(ValueConfigNode node, RowContext ctx) {
		locked = node.effectiveLocked();
		readOnly = locked || !ctx.editable();
		hasPendingLock = node.hasPendingLock();
		var error = node.validate(ctx.config());
		validationError = error == null ? null : UiText.from(error);
		changed = hasPendingLock || !readOnly && !node.isActiveValue(ctx.config());
		defaultValue = node.isDefaultValue(ctx.config());
		canLock = ClientUtil.mc.player != null && ClientUtil.mc.player.hasPermissions(2);
		showLock = shouldShowLockButton(node, ctx);
	}
	private boolean shouldShowLockButton(ValueConfigNode node, RowContext ctx) {
		if (!ctx.lockable() || !node.isLockOwner()) return false;
		if (ClientUtil.mc.player == null) return false;
		if (ClientUtil.mc.isSingleplayer()) return false;
		return ClientLockManager.hasReceivedSync();
	}
}
