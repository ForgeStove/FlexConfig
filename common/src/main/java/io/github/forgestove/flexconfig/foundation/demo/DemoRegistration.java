package io.github.forgestove.flexconfig.foundation.demo;
import io.github.forgestove.flexconfig.api.registration.ConfigHandler;
import io.github.forgestove.flexconfig.platform.FlexConfigServices;
/**
 * 演示配置的注册入口。只在开发环境注册，并按 {@code ConfigType} 分端：
 * CLIENT 配置由客户端入口注册，SERVER 配置由两端共用的入口注册。
 */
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
	/** 独立成类，避免专用服务端加载引用了客户端类的 {@link DemoConfig}。 */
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
