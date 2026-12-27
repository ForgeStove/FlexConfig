package io.github.forgestove.flexconfig.foundation.client.screen;
import io.github.forgestove.flexconfig.api.menu.Accent;
import io.github.forgestove.flexconfig.foundation.ConfigHandler;
import io.github.forgestove.flexconfig.foundation.client.ClientUtil;
import io.github.forgestove.flexconfig.foundation.client.Translation;
import io.github.forgestove.flexconfig.foundation.ui.ConfigActions;
import io.github.forgestove.flexconfig.foundation.ui.UiInputEvent.Char;
import io.github.forgestove.flexconfig.foundation.ui.UiInputEvent.Key;
import io.github.forgestove.flexconfig.foundation.ui.UiInputEvent.MouseDown;
import io.github.forgestove.flexconfig.foundation.ui.UiInputEvent.MouseDrag;
import io.github.forgestove.flexconfig.foundation.ui.UiInputEvent.MouseUp;
import io.github.forgestove.flexconfig.foundation.ui.UiInputEvent.Scroll;
import io.github.forgestove.flexconfig.foundation.ui.UiView;
import io.github.forgestove.flexconfig.foundation.ui.core.UiContext;
import io.github.forgestove.flexconfig.foundation.ui.core.UiPainter;
import io.github.forgestove.flexconfig.foundation.ui.core.UiPrefs;
import io.github.forgestove.flexconfig.foundation.ui.core.UiText;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import org.jspecify.annotations.NonNull;

import java.util.Objects;
import java.util.function.IntConsumer;
public class MinecraftScreen extends Screen implements ConfigActions {
	protected final UiContext ui = new UiContext();
	protected final Screen parent;
	private final UiText uiTitle;
	private UiView view;
	private int zoom = 1;
	protected MinecraftScreen(UiText title, Screen parent) {
		super(Translation.toComponent(title));
		this.parent = parent;
		uiTitle = title;
	}
	private static float seconds() {
		var delta = ClientUtil.mc.getDeltaFrameTime();
		return (delta > 7F ? 0.5F : delta) / 20F;
	}
	protected final void setView(UiView view) {
		this.view = view;
	}
	protected final UiText uiTitle() {
		return uiTitle;
	}
	protected final UiView view() {
		return Objects.requireNonNull(view, "view has not been set");
	}
	@Override
	public boolean shiftDown() {
		return hasShiftDown();
	}
	@Override
	public void close() {
		ClientUtil.mc.setScreen(parent);
	}
	@Override
	public Accent accent() {
		return Accent.DEFAULT;
	}
	@Override
	public void openConfig(ConfigHandler<?> handler) {
		ClientUtil.mc.setScreen(new ConfigScreen<>(handler));
	}
	@Override
	public void openColorPicker(int color, boolean alpha, IntConsumer onSelected) {
		ClientUtil.mc.setScreen(new ColorPickerScreen(this, color, alpha, onSelected));
	}
	@Override
	public void copyToClipboard(String text) {
		ClientUtil.mc.keyboardHandler.setClipboard(text);
	}
	@Override
	public boolean inWorld() {
		return ClientUtil.mc.level != null;
	}
	@Override
	public boolean localServer() {
		return ClientUtil.mc.isLocalServer();
	}
	@Override
	public void disconnectGame() {
		if (ClientUtil.mc.level != null) ClientUtil.mc.level.disconnect();
		ClientUtil.mc.clearLevel();
	}
	@Override
	public void stopGame() {
		ClientUtil.mc.stop();
	}
	private void updateViewport() {
		zoom = UiPrefs.zoom(width, height);
		ui.viewport(Math.max(1, width / zoom), Math.max(1, height / zoom));
	}
	private double logicalX(double mouseX) {
		return mouseX / zoom;
	}
	private double logicalY(double mouseY) {
		return mouseY / zoom;
	}
	@Override
	public void render(@NonNull GuiGraphics graphics, int mouseX, int mouseY, float delta) {
		renderBackground(graphics);
		ui.beginFrame(new UiPainter(graphics), seconds(), logicalX(mouseX), logicalY(mouseY));
		ui.painter.pushScale(zoom);
		view().frame();
		if (view().showTooltip()) ui.renderTooltip();
		ui.painter.popScale();
	}
	@Override
	public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
		return view().input(new Key(keyCode, scanCode, modifiers));
	}
	@Override
	public void onClose() {
		view().onClose();
	}
	@Override
	protected void init() {
		updateViewport();
		view().init();
	}
	@Override
	public void removed() {
		view().onRemoved();
	}
	@Override
	public void resize(@NonNull Minecraft minecraft, int width, int height) {
		super.resize(minecraft, width, height);
		updateViewport();
		view().resize();
	}
	@Override
	public boolean mouseClicked(double mouseX, double mouseY, int button) {
		return view().input(new MouseDown(logicalX(mouseX), logicalY(mouseY), button));
	}
	@Override
	public boolean mouseReleased(double mouseX, double mouseY, int button) {
		return view().input(new MouseUp(logicalX(mouseX), logicalY(mouseY), button));
	}
	@Override
	public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
		return view().input(new MouseDrag(logicalX(mouseX), logicalY(mouseY), button, logicalX(dragX), logicalY(dragY)));
	}
	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double scrollY) {
		return view().input(new Scroll(logicalX(mouseX), logicalY(mouseY), 0, scrollY));
	}
	@Override
	public boolean charTyped(char codePoint, int modifiers) {
		return view().input(new Char(codePoint, modifiers));
	}
}
