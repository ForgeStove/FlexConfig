package io.github.forgestove.flexconfig.foundation.demo;
import io.github.forgestove.flexconfig.api.registration.ConfigHandler;
import io.github.forgestove.flexconfig.platform.FlexConfigServices;
public class DemoRegistration {
	public static void registerClient() {
		var platform = FlexConfigServices.PLATFORM;
		if (!platform.isDevelopmentEnvironment() || !platform.isClient()) return;
		Client.register();
	}
	public static void registerServer() {
		if (!FlexConfigServices.PLATFORM.isDevelopmentEnvironment()) return;
		Server.register();
	}
	private static final class Client {
		static void register() {
			ConfigHandler.builder(DemoConfig.class).lockable(true).build();
		}
	}
	private static final class Server {
		static void register() {
			ConfigHandler.builder(DemoServerConfig.class).build();
		}
	}
}
