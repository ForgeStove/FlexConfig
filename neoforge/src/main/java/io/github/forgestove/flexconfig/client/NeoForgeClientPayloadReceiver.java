package io.github.forgestove.flexconfig.client;
import io.github.forgestove.flexconfig.platform.NeoForgePayloads;
import io.github.forgestove.flexconfig.platform.NetworkPayload;
import io.github.forgestove.flexconfig.platform.services.ClientPayloadReceiver;
import io.github.forgestove.flexconfig.platform.services.PayloadHandler;
public class NeoForgeClientPayloadReceiver implements ClientPayloadReceiver {
	@Override
	public <P extends NetworkPayload> void serverToClient(String channel, Class<P> type, PayloadHandler<P> handler) {
		NeoForgePayloads.registerClientHandler(channel, handler);
	}
}
