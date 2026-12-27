package io.github.forgestove.flexconfig.api.menu;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;
public record MenuOptions(@Nullable Identifier icon) {
	public static final MenuOptions NONE = new MenuOptions(null);
}
