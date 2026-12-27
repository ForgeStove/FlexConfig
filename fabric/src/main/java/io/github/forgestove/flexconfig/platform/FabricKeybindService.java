package io.github.forgestove.flexconfig.platform;
import com.mojang.blaze3d.platform.InputConstants.Key;
import io.github.forgestove.flexconfig.platform.services.KeybindService;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
public class FabricKeybindService implements KeybindService {
	@Override
	public Key boundKey(KeyMapping mapping) {
		return KeyMappingHelper.getBoundKeyOf(mapping);
	}
}
