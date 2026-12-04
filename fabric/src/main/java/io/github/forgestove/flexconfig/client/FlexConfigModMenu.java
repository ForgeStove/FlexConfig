package io.github.forgestove.flexconfig.client;
import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import io.github.forgestove.flexconfig.FlexConfig;
import io.github.forgestove.flexconfig.api.client.FlexConfigScreenFactory;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
public class FlexConfigModMenu implements ModMenuApi {
	@Override
	@Environment(EnvType.CLIENT)
	public ConfigScreenFactory<?> getModConfigScreenFactory() {
		return parent -> FlexConfigScreenFactory.createConfigScreen(FlexConfig.ID);
	}
}
