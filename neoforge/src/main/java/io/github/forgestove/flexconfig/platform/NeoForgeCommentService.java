package io.github.forgestove.flexconfig.platform;
import io.github.forgestove.flexconfig.platform.services.CommentService;
import net.minecraft.client.resources.language.I18n;
import org.jetbrains.annotations.Nullable;
public class NeoForgeCommentService implements CommentService {
	@Override
	public @Nullable String get(String key) {
		return I18n.exists(key) ? I18n.get(key) : null;
	}
}
