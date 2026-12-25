package io.github.forgestove.flexconfig.client;
import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import io.github.forgestove.flexconfig.FlexConfig;
import io.github.forgestove.flexconfig.foundation.client.FlexConfigScreenFactory;
import io.github.forgestove.flexconfig.platform.FlexConfigServices;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import org.jspecify.annotations.Nullable;
public class FlexConfigModMenu implements ModMenuApi {
	@Override
	@Environment(EnvType.CLIENT)
	public @Nullable ConfigScreenFactory<?> getModConfigScreenFactory() {
		if (!FlexConfigServices.PLATFORM.isDevelopmentEnvironment()) return null;
		return parent -> FlexConfigScreenFactory.createConfigScreen(FlexConfig.ID);
	}
}
