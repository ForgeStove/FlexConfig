package io.github.forgestove.flexconfig.foundation.client.screen;
import io.github.forgestove.flexconfig.api.menu.Accent;
import io.github.forgestove.flexconfig.foundation.client.Translation;
import io.github.forgestove.flexconfig.foundation.ui.ColorPickerView;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import org.jetbrains.annotations.NotNull;

import java.util.function.IntConsumer;
public class ColorPickerScreen extends MinecraftScreen {
	public ColorPickerScreen(Screen parent, int initialColor, boolean hasAlpha, IntConsumer onColorSelected) {
		super(Translation.COLOR_PICKER_TOOLTIP, parent);
		setView(new ColorPickerView(this, ui, initialColor, hasAlpha, onColorSelected));
	}
	@Override
	public Accent accent() {
		return parent instanceof ConfigScreen<?, ?> screen ? screen.accent() : Accent.DEFAULT;
	}
	@Override
	public void resize(@NotNull Minecraft minecraft, int width, int height) {
		parent.resize(minecraft, width, height);
		super.resize(minecraft, width, height);
	}
}
