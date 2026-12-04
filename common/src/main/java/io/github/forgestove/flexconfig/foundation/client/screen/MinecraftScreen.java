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
import org.jetbrains.annotations.Nullable;
public class MinecraftScreen extends Screen {
	private final UiText uiTitle;
	private @Nullable UiView view;
	protected MinecraftScreen(UiText title) {
		super(Translation.toComponent(title));
		uiTitle = title;
	}
	private static float seconds() {
		return ClientUtil.mc.getTimer().getRealtimeDeltaTicks() / 20F;
	}
	protected final void setView(@Nullable UiView view) {
		this.view = view;
	}
	protected final UiText uiTitle() {
		return uiTitle;
	}
	@Override
	public void render(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float delta) {
		if (view == null) return;
		renderBackground(graphics, mouseX, mouseY, delta);
		view.frame(graphics, mouseX, mouseY, seconds());
	}
	@Override
	public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
		return view != null && view.input(new Key(keyCode, scanCode, modifiers));
	}
	@Override
	public void onClose() {
		if (view != null) view.onClose();
	}
	@Override
	protected void init() {
		if (view != null) view.init();
	}
	@Override
	public void removed() {
		if (view != null) view.onRemoved();
	}
	@Override
	public void resize(@NotNull Minecraft minecraft, int width, int height) {
		super.resize(minecraft, width, height);
		if (view != null) view.resize();
	}
	@Override
	public boolean mouseClicked(double mouseX, double mouseY, int button) {
		return view != null && view.input(new MouseDown(mouseX, mouseY, button));
	}
	@Override
	public boolean mouseReleased(double mouseX, double mouseY, int button) {
		return view != null && view.input(new MouseUp(mouseX, mouseY, button));
	}
	@Override
	public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
		return view != null && view.input(new MouseDrag(mouseX, mouseY, button, dragX, dragY));
	}
	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
		return view != null && view.input(new Scroll(mouseX, mouseY, scrollX, scrollY));
	}
	@Override
	public boolean charTyped(char codePoint, int modifiers) {
		return view != null && view.input(new Char(codePoint, modifiers));
	}
}
