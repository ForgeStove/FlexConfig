package io.github.forgestove.flexconfig.foundation.ui;
import io.github.forgestove.flexconfig.api.RestartType;
import io.github.forgestove.flexconfig.foundation.ConfigText;
import io.github.forgestove.flexconfig.foundation.client.Translation;
import io.github.forgestove.flexconfig.foundation.ui.core.UiContext;
import io.github.forgestove.flexconfig.foundation.ui.core.UiMotion;
import io.github.forgestove.flexconfig.foundation.ui.core.UiText;
import io.github.forgestove.flexconfig.foundation.ui.core.UiTween;
import io.github.forgestove.flexconfig.foundation.ui.model.ConfigUiModel;
import io.github.forgestove.flexconfig.foundation.ui.model.EditingSession;
import io.github.forgestove.flexconfig.foundation.ui.screen.DialogView;
import io.github.forgestove.flexconfig.foundation.ui.screen.DialogView.Choice;
import io.github.forgestove.flexconfig.foundation.ui.widget.UiButton.Style;
import org.jetbrains.annotations.Nullable;

import java.util.function.Supplier;
public class CloseFlow {
	private final ConfigActions host;
	private final UiContext ui;
	private final EditingSession<?, ?> session;
	private final DialogView dialog;
	private final Supplier<ConfigUiModel> model;
	private final Runnable dismissTransients;
	private final UiTween closeAnim = new UiTween(1);
	private boolean closing;
	private @Nullable Runnable closeAction;
	public CloseFlow(
		ConfigActions host,
		UiContext ui,
		EditingSession<?, ?> session,
		DialogView dialog,
		Supplier<ConfigUiModel> model,
		Runnable dismissTransients
	) {
		this.host = host;
		this.ui = ui;
		this.session = session;
		this.dialog = dialog;
		this.model = model;
		this.dismissTransients = dismissTransients;
	}
	public boolean closing() {
		return closing;
	}
	public float closeFactor() {
		return closeAnim.value();
	}
	public boolean tick(float delta) {
		closeAnim.update(delta);
		if (!closing || !closeAnim.done()) return false;
		var action = closeAction;
		closing = false;
		closeAction = null;
		if (action != null) action.run();
		return true;
	}
	public void requestClose() {
		if (closing) return;
		dismissTransients.run();
		if (session.isActiveValue()) {
			beginClose(host::close);
			return;
		}
		showQuitDialog();
	}
	public void done() {
		if (!session.editable() || session.isActiveValue()) {
			requestClose();
			return;
		}
		saveAndQuit();
	}
	public @Nullable UiText blockedReason() {
		if (!session.editable()) return Translation.tooltip(Translation.SAVE_UNAVAILABLE, Translation.SAVE_UNAVAILABLE_READ_ONLY);
		if (validate() != null || model.get().hasError())
			return Translation.tooltip(Translation.SAVE_UNAVAILABLE, Translation.SAVE_UNAVAILABLE_INVALID);
		return null;
	}
	public void resetForReopen() {
		closing = false;
		closeAction = null;
		closeAnim.snap(1);
	}
	private void showQuitDialog() {
		var blocked = blockedReason();
		dialog.open(
			Translation.QUIT_TITLE,
			Translation.QUIT_WARNING,
			null,
			new Choice(Translation.CANCEL_LABEL, Style.SECONDARY, () -> {}),
			new Choice(Translation.QUIT_DISCARD_LABEL, Style.SECONDARY, this::discardAndClose),
			new Choice(Translation.QUIT_SAVE_LABEL, Style.PRIMARY, this::saveAndQuit, blocked == null, blocked)
		);
		ui.focus.clear();
	}
	private void discardAndClose() {
		session.restoreTriggerKeybinds();
		beginClose(host::close);
	}
	private void beginClose(Runnable action) {
		closing = true;
		closeAction = action;
		closeAnim.start(1, 0, UiMotion.EXIT);
	}
	private void saveAndQuit() {
		if (!session.editable() || validate() != null || model.get().hasError()) return;
		var restartType = session.restartType();
		if (!session.save()) return;
		if (restartType == RestartType.WORLD && !host.inWorld()) restartType = null;
		if (restartType == null) {
			beginClose(host::close);
			return;
		}
		if (restartType == RestartType.WORLD) {
			showRestartDialog(
				Translation.RESTART_REQUIRED_WORLD,
				host.localServer() ? Translation.RETURN_TO_MENU : UiText.translatable("menu.disconnect"),
				() -> beginClose(host::disconnectGame)
			);
			return;
		}
		showRestartDialog(Translation.RESTART_REQUIRED_LABEL, Translation.QUIT_GAME, () -> beginClose(host::stopGame));
	}
	private void showRestartDialog(UiText body, UiText confirmLabel, Runnable confirmAction) {
		dismissTransients.run();
		ui.focus.clear();
		dialog.open(
			Translation.RESTART_REQUIRED_TITLE,
			body,
			() -> beginClose(host::close),
			new Choice(confirmLabel, Style.PRIMARY, confirmAction),
			new Choice(Translation.IGNORE_RESTART_LABEL, Style.SECONDARY, () -> beginClose(host::close))
		);
	}
	private @Nullable ConfigText validate() {
		return session.validate();
	}
}
