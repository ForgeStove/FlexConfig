package io.github.forgestove.flexconfig;
import io.github.forgestove.flexconfig.foundation.demo.DemoRegistration;
import io.github.forgestove.flexconfig.platform.FlexConfigServices;
import net.neoforged.fml.common.Mod;
@Mod(FlexConfig.ID)
public class NeoForgeEntry {
	public NeoForgeEntry() {
		DemoRegistration.registerServer();
		if (FlexConfigServices.PLATFORM.isClient()) DemoRegistration.registerClient();
	}
}
