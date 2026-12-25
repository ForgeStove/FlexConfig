package io.github.forgestove.flexconfig.client;
import io.github.forgestove.flexconfig.foundation.client.ClientConfigSyncHandler;
import io.github.forgestove.flexconfig.foundation.client.ClientLifecycleHandler;
import io.github.forgestove.flexconfig.foundation.client.FlexConfigScreenFactory;
import io.github.forgestove.flexconfig.foundation.demo.DemoRegistration;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
public class FabricClientEvents implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		DemoRegistration.registerClient();
		ClientConfigSyncHandler.register(new FabricClientPayloadReceiver());
		FlexConfigScreenFactory.registerRegisteredScreens();
		ClientTickEvents.END_CLIENT_TICK.register(client -> ClientLifecycleHandler.tick());
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> ClientLifecycleHandler.onLoggingOut());
	}
}
