package io.github.forgestove.flexconfig.foundation.ui;
import net.minecraft.client.gui.GuiGraphics;
import org.jetbrains.annotations.NotNull;
public interface UiView {
	default void init() {}
	default void resize() {}
	void frame(@NotNull GuiGraphics gui, int mouseX, int mouseY, float seconds);
	boolean input(UiInputEvent event);
	void onClose();
	default void onRemoved() {}
	default void refresh() {}
}
