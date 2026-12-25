package io.github.forgestove.flexconfig.platform;
import io.github.forgestove.flexconfig.platform.services.ClientUiService;
import io.github.forgestove.flexconfig.platform.services.CommentService;
import io.github.forgestove.flexconfig.platform.services.KeybindService;

import java.util.ServiceLoader;
/** 客户端专属平台服务；不继承 {@link FlexConfigServices}，触碰它不会顺带加载 PLATFORM 与 NETWORK。 */
public class FlexConfigClientServices {
	public static final ClientUiService CLIENT_UI = load(ClientUiService.class);
	public static final KeybindService KEYBINDS = load(KeybindService.class);
	public static final CommentService COMMENTS = load(CommentService.class);
	private static <T> T load(Class<T> clazz) {
		return ServiceLoader.load(clazz, FlexConfigClientServices.class.getClassLoader())
			.findFirst()
			.orElseThrow(() -> new IllegalStateException("Failed to load service " + clazz.getName()));
	}
}
