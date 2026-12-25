package io.github.forgestove.flexconfig.foundation.network;
import io.github.forgestove.flexconfig.platform.NetworkPayload;
import net.minecraft.network.FriendlyByteBuf;
public record ServerConfigPayload(String modId, String fileName, String tomlContent) implements NetworkPayload {
	public static final String CHANNEL = "server_config";
	public static ServerConfigPayload decode(FriendlyByteBuf buf) {
		return new ServerConfigPayload(buf.readUtf(), buf.readUtf(), buf.readUtf());
	}
	@Override
	public String channel() {
		return CHANNEL;
	}
	@Override
	public void encode(FriendlyByteBuf buf) {
		buf.writeUtf(modId);
		buf.writeUtf(fileName);
		buf.writeUtf(tomlContent);
	}
}
