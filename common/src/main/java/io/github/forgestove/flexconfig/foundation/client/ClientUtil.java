package io.github.forgestove.flexconfig.foundation.client;
import com.mojang.blaze3d.platform.InputConstants.Key;
import io.github.forgestove.flexconfig.platform.FlexConfigClientServices;
import io.github.forgestove.flexconfig.platform.FlexConfigServices;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
public class ClientUtil {
	public static final Minecraft mc = Minecraft.getInstance();
	public static Component modName(String modId) {
		var name = FlexConfigServices.PLATFORM.modDisplayName(modId);
		return Component.literal(name != null ? name : modId);
	}
	public static Key boundKey(KeyMapping mapping) {
		return FlexConfigClientServices.KEYBINDS.boundKey(mapping);
	}
	public static boolean isSingleplayer() {
		var server = mc.getSingleplayerServer();
		return server != null && !server.isPublished();
	}
}
