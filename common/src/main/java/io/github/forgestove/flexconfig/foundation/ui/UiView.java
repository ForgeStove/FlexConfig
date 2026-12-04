package io.github.forgestove.flexconfig.foundation.ui;
import net.minecraft.client.gui.GuiGraphics;
import org.jetbrains.annotations.NotNull;
public interface UiView {
	void init();
	void resize();
	void frame(@NotNull GuiGraphics gui, int mouseX, int mouseY, float seconds);
	boolean input(UiInputEvent event);
	void onClose();
	void onRemoved();
	void refresh();
	boolean closed();
}
