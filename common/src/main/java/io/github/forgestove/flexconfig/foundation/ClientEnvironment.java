package io.github.forgestove.flexconfig.foundation;
import java.util.function.BooleanSupplier;
public final class ClientEnvironment {
	private static BooleanSupplier singleplayerServer = () -> false;
	private ClientEnvironment() {}
	public static void install(BooleanSupplier supplier) {
		singleplayerServer = supplier;
	}
	public static boolean singleplayerServer() {
		return singleplayerServer.getAsBoolean();
	}
}
