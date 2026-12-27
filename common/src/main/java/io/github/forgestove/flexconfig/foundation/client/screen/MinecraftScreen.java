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
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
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
		return ClientUtil.mc.getDeltaTracker().getRealtimeDeltaTicks() / 20F;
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
		return ClientUtil.mc.hasShiftDown();
	}
	@Override
	public void close() {
		ClientUtil.mc.gui.setScreen(parent);
	}
	@Override
	public Accent accent() {
		return Accent.DEFAULT;
	}
	@Override
	public void openConfig(ConfigHandler<?> handler) {
		ClientUtil.mc.gui.setScreen(new ConfigScreen<>(handler));
	}
	@Override
	public void openColorPicker(int color, boolean alpha, IntConsumer onSelected) {
		ClientUtil.mc.gui.setScreen(new ColorPickerScreen(this, color, alpha, onSelected));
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
		ClientUtil.mc.disconnectWithProgressScreen();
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
	public void extractRenderState(@NonNull GuiGraphicsExtractor graphics) {
		var mouseX = graphics.mouseX();
		var mouseY = graphics.mouseY();
		ui.beginFrame(new UiPainter(graphics), seconds(), logicalX(mouseX), logicalY(mouseY));
		ui.painter.pushScale(zoom);
		view().frame();
		if (view().showTooltip()) ui.renderTooltip();
		ui.painter.popScale();
	}
	@Override
	public boolean keyPressed(KeyEvent event) {
		return view().input(new Key(event.key(), event.keycode(), event.modifiers()));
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
	public void resize(int width, int height) {
		super.resize(width, height);
		updateViewport();
		view().resize();
	}
	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
		return view().input(new MouseDown(logicalX(event.x()), logicalY(event.y()), event.button() - 1));
	}
	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		return view().input(new MouseUp(logicalX(event.x()), logicalY(event.y()), event.button() - 1));
	}
	@Override
	public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
		return view().input(new MouseDrag(logicalX(event.x()), logicalY(event.y()), event.button() - 1, logicalX(dragX), logicalY(dragY)));
	}
	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
		return view().input(new Scroll(logicalX(mouseX), logicalY(mouseY), scrollX, scrollY));
	}
	@Override
	public boolean charTyped(CharacterEvent event) {
		return view().input(new Char((char) event.codepoint(), 0));
	}
}
