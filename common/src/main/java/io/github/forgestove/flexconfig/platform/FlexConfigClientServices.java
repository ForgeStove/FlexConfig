package io.github.forgestove.flexconfig.platform;
import io.github.forgestove.flexconfig.platform.services.ClientUiService;
import io.github.forgestove.flexconfig.platform.services.CommentService;
import io.github.forgestove.flexconfig.platform.services.KeybindService;
public class FlexConfigClientServices extends FlexConfigServices {
	public static final ClientUiService CLIENT_UI = load(ClientUiService.class);
	public static final KeybindService KEYBINDS = load(KeybindService.class);
	public static final CommentService COMMENTS = load(CommentService.class);
}
