package io.github.forgestove.flexconfig.foundation.ui.core;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.logging.LogUtils;
import io.github.forgestove.flexconfig.foundation.client.ClientUtil;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.data.AtlasIds;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
public class UiPainter {
	private static final Logger LOGGER = LogUtils.getLogger();
	private static final Map<Identifier, Optional<int[]>> IMAGE_SIZES = new HashMap<>();
	private static final int MIN_TEXT_ALPHA = 8;
	private final GuiGraphicsExtractor gui;
	private final ArrayDeque<Float> alphaStack = new ArrayDeque<>();
	private float alpha = 1F;
	private int scaleDepth;
	public UiPainter(GuiGraphicsExtractor gui) {
		this.gui = gui;
	}
	public void pushAlpha(float factor) {
		alphaStack.push(alpha);
		alpha *= Math.clamp(factor, 0F, 1F);
	}
	public void popAlpha() {
		if (!alphaStack.isEmpty()) alpha = alphaStack.pop();
	}
	private int col(int argb) {
		var mapped = UiPrefs.highContrastColor(argb);
		var a = Math.round((mapped >>> 24 & 0xFF) * alpha);
		return a << 24 | mapped & 0xFFFFFF;
	}
	public void pushScale(float factor) {
		gui.pose().pushMatrix();
		if (factor != 1F) gui.pose().scale(factor);
		scaleDepth++;
	}
	public void popScale() {
		if (scaleDepth == 0) return;
		gui.pose().popMatrix();
		scaleDepth--;
	}
	public void pushTranslate(float x, float y) {
		gui.pose().pushMatrix();
		gui.pose().translate(x, y);
	}
	public void popTranslate() {
		gui.pose().popMatrix();
	}
	public void pushZ(float z) {
	}
	public void popZ() {
	}
	public void rect(UiBounds bounds, int color) {
		rect(bounds.x(), bounds.y(), bounds.width(), bounds.height(), color);
	}
	public void rect(int x, int y, int width, int height, int color) {
		if (width <= 0 || height <= 0 || alpha <= 0.004F) return;
		gui.fill(x, y, x + width, y + height, col(color));
	}
	@SuppressWarnings("resource")
	public int @Nullable [] spriteSize(@Nullable Identifier sprite) {
		if (sprite == null) return null;
		var contents = ClientUtil.mc.getAtlasManager().getAtlasOrThrow(AtlasIds.GUI).getSprite(sprite).contents();
		return new int[]{contents.width(), contents.height()};
	}
	public int @Nullable [] imageSize(@Nullable Identifier texture) {
		if (texture == null) return null;
		return IMAGE_SIZES.computeIfAbsent(
			texture, key -> {
				var resource = ClientUtil.mc.getResourceManager().getResource(key);
				if (resource.isEmpty()) {
					LOGGER.warn("Missing texture {}", key);
					return Optional.empty();
				}
				try (var image = NativeImage.read(resource.get().open())) {
					return Optional.of(new int[]{image.getWidth(), image.getHeight()});
				} catch (Exception e) {
					LOGGER.warn("Failed to read texture {}", key, e);
					return Optional.empty();
				}
			}
		).orElse(null);
	}
	public void sprite(@Nullable Identifier sprite, UiBounds bounds) {
		if (sprite == null || bounds.width() <= 0 || bounds.height() <= 0 || alpha <= 0.004F) return;
		gui.blitSprite(RenderPipelines.GUI_TEXTURED, sprite, bounds.x(), bounds.y(), bounds.width(), bounds.height());
	}
	public void image(@Nullable Identifier texture, UiBounds bounds) {
		if (texture == null || bounds.width() <= 0 || bounds.height() <= 0 || alpha <= 0.004F) return;
		var size = imageSize(texture);
		if (size == null) return;
		gui.blit(
			RenderPipelines.GUI_TEXTURED,
			texture,
			bounds.x(),
			bounds.y(),
			0F,
			0F,
			bounds.width(),
			bounds.height(),
			size[0],
			size[1],
			size[0],
			size[1],
			-1
		);
	}
	public void gradient(UiBounds bounds, int top, int bottom) {
		if (bounds.width() <= 0 || bounds.height() <= 0 || alpha <= 0.004F) return;
		gui.fillGradient(bounds.x(), bounds.y(), bounds.right(), bounds.bottom(), col(top), col(bottom));
	}
	public void border(UiBounds bounds, int color) {
		border(bounds.x(), bounds.y(), bounds.width(), bounds.height(), color);
	}
	public void border(int x, int y, int width, int height, int color) {
		if (width <= 0 || height <= 0) return;
		rect(x, y, width, 1, color);
		rect(x, y + height - 1, width, 1, color);
		rect(x, y + 1, 1, height - 2, color);
		rect(x + width - 1, y + 1, 1, height - 2, color);
	}
	public UiBounds bevel(UiBounds bounds, int outline, int face, int highlight, int shine, int depthColor, int depth, boolean pressed) {
		var top = pressed ? bounds.y() + depth : bounds.y();
		border(bounds.x(), top, bounds.width(), bounds.bottom() - top, outline);
		var fx0 = bounds.x() + 1;
		var fx1 = bounds.right() - 1;
		var fy0 = top + 1;
		var fy1 = bounds.bottom() - 1 - (pressed ? 0 : depth);
		if (fx1 - fx0 >= 2 && fy1 - fy0 >= 2) {
			rect(fx0, fy0, fx1 - fx0, 1, highlight);
			rect(fx0, fy0 + 1, 1, fy1 - fy0 - 2, highlight);
			rect(fx1 - 1, fy0 + 1, 1, fy1 - fy0 - 2, highlight);
			rect(fx0, fy1 - 1, fx1 - fx0, 1, pressed ? UiTheme.fadeToward(shine, face, 0.55F) : shine);
			rect(fx0 + 1, fy0 + 1, fx1 - fx0 - 2, fy1 - fy0 - 2, face);
			if (!pressed) rect(fx0, fy1, fx1 - fx0, bounds.bottom() - 1 - fy1, depthColor);
		} else rect(fx0, fy0, fx1 - fx0, bounds.bottom() - 1 - fy0, face);
		return new UiBounds(fx0, fy0, Math.max(0, fx1 - fx0), Math.max(0, fy1 - fy0));
	}
	public void groove(int x1, int x2, int y) {
		rect(x1, y, x2 - x1, 1, UiTheme.SEP);
		rect(x1, y + 1, x2 - x1, 1, UiTheme.GROOVE_LIGHT);
	}
	public void well(UiBounds bounds, int borderColor, float light) {
		rect(bounds, borderColor);
		rect(
			bounds.x() + 1,
			bounds.y() + 1,
			bounds.width() - 2,
			bounds.height() - 2,
			UiTheme.fadeToward(UiTheme.PANEL, UiTheme.SIDEBAR, light)
		);
		rect(bounds.x() + 1, bounds.y() + 1, bounds.width() - 2, 1, 0xFF242425);
	}
	public void chevron(int x, int y, int argb) {
		for (var i = 0; i < 4; i++) {
			rect(x + i, y + i, 1, 1, argb);
			rect(x + 6 - i, y + i, 1, 1, argb);
		}
	}
	public void text(String text, int x, int y, int color) {
		text(UiText.literal(text), x, y, color);
	}
	public void text(String text, int x, int y, int color, boolean shadow) {
		text(UiText.literal(text), x, y, color, shadow);
	}
	public void text(UiText text, int x, int y, int color) {
		text(text, x, y, color, false);
	}
	public void text(UiText text, int x, int y, int color, boolean shadow) {
		if (text == null || text.isEmpty()) return;
		var argb = col(color);
		if (argb >>> 24 < MIN_TEXT_ALPHA) return;
		gui.text(ClientUtil.mc.font, UiTexts.toComponent(text), x, y, argb, shadow);
	}
	public void textEmphasis(String text, int x, int y, int color) {
		text(UiText.literal(text).withStyle(UiStyle.BOLD), x, y, color);
	}
	public void textEmphasis(UiText text, int x, int y, int color) {
		text(text.copy().withStyle(UiStyle.BOLD), x, y, color);
	}
	public int textWidthEmphasis(String text) {
		return textWidth(UiText.literal(text).withStyle(UiStyle.BOLD));
	}
	public void textRight(UiText text, int right, int y, int color) {
		text(text, right - textWidth(text), y, color);
	}
	public int textWidth(String text) {
		return UiTexts.width(text);
	}
	public int textWidth(UiText text) {
		return UiTexts.width(text);
	}
	public int lineHeight() {
		return UiTexts.lineHeight();
	}
	public String trim(String text, int maxWidth) {
		return UiTexts.trim(text, maxWidth);
	}
	public List<UiText> split(UiText text, int maxWidth) {
		return UiTexts.split(text, maxWidth);
	}
	public void icon(@Nullable Identifier sprite, UiBounds bounds, int argb) {
		if (sprite == null || alpha <= 0.004F) return;
		var size = spriteSize(sprite);
		if (size == null) return;
		var x = bounds.x() + (bounds.width() - size[0]) / 2;
		var y = bounds.y() + (bounds.height() - size[1]) / 2;
		gui.blitSprite(RenderPipelines.GUI_TEXTURED, sprite, x, y, size[0], size[1], col(argb));
	}
	public void scissorOn(UiBounds bounds) {
		gui.enableScissor(bounds.x(), bounds.y(), bounds.right(), bounds.bottom());
	}
	public void scissorOff() {
		gui.disableScissor();
	}
}
