package io.github.forgestove.flexconfig.foundation.client.screen;
import io.github.forgestove.flexconfig.foundation.client.ClientUtil;
import io.github.forgestove.flexconfig.foundation.client.Translation;
import io.github.forgestove.flexconfig.foundation.ui.UiInputEvent.Char;
import io.github.forgestove.flexconfig.foundation.ui.UiInputEvent.Key;
import io.github.forgestove.flexconfig.foundation.ui.UiInputEvent.MouseDown;
import io.github.forgestove.flexconfig.foundation.ui.UiInputEvent.MouseDrag;
import io.github.forgestove.flexconfig.foundation.ui.UiInputEvent.MouseUp;
import io.github.forgestove.flexconfig.foundation.ui.UiInputEvent.Scroll;
import io.github.forgestove.flexconfig.foundation.ui.UiView;
import io.github.forgestove.flexconfig.foundation.ui.core.UiText;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;
public class MinecraftScreen extends Screen {
	private final UiText uiTitle;
	private UiView view;
	protected MinecraftScreen(UiText title) {
		super(Translation.toComponent(title));
		uiTitle = title;
	}
	private static float seconds() {
		var delta = ClientUtil.mc.getDeltaFrameTime();
		// 卡顿时单帧可能累计数秒，超过 7 tick 按半 tick 计，避免动画瞬间跳到终点
		return (delta > 7F ? 0.5F : delta) / 20F;
	}
	protected final void setView(UiView view) {
		this.view = view;
	}
	protected final UiText uiTitle() {
		return uiTitle;
	}
	private UiView view() {
		return Objects.requireNonNull(view, "view has not been set");
	}
	@Override
	public void render(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float delta) {
		renderBackground(graphics);
		view().frame(graphics, mouseX, mouseY, seconds());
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
		view().init();
	}
	@Override
	public void removed() {
		view().onRemoved();
	}
	@Override
	public void resize(@NotNull Minecraft minecraft, int width, int height) {
		super.resize(minecraft, width, height);
		view().resize();
	}
	@Override
	public boolean mouseClicked(double mouseX, double mouseY, int button) {
		return view().input(new MouseDown(mouseX, mouseY, button));
	}
	@Override
	public boolean mouseReleased(double mouseX, double mouseY, int button) {
		return view().input(new MouseUp(mouseX, mouseY, button));
	}
	@Override
	public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
		return view().input(new MouseDrag(mouseX, mouseY, button, dragX, dragY));
	}
	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double scrollY) {
		return view().input(new Scroll(mouseX, mouseY, 0, scrollY));
	}
	@Override
	public boolean charTyped(char codePoint, int modifiers) {
		return view().input(new Char(codePoint, modifiers));
	}
}
